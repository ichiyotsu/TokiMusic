param(
    [Parameter(Mandatory = $true)]
    [string]$Launcher
)
$ErrorActionPreference = 'Stop'
Add-Type @"
using System;
using System.Runtime.InteropServices;
public static class TokiWindowProbe {
    [StructLayout(LayoutKind.Sequential)] public struct Rect {
        public int Left, Top, Right, Bottom;
    }
    [DllImport("user32.dll")] public static extern bool GetWindowRect(IntPtr hwnd, out Rect rect);
}
"@
$exe = (Resolve-Path -LiteralPath $Launcher).Path
$isolation = Join-Path ([IO.Path]::GetTempPath()) ("toki-smoke-" + [Guid]::NewGuid().ToString('N'))
[void](New-Item -Path $isolation -ItemType Directory)
$oldOptions = $env:JAVA_TOOL_OPTIONS
$env:JAVA_TOOL_OPTIONS = "-Duser.home=`"$isolation`""
$process = $null
try {
    $process = Start-Process -FilePath $exe -WorkingDirectory (Split-Path -Parent $exe) -PassThru
    $clock = [Diagnostics.Stopwatch]::StartNew()
    $splashHandle = [IntPtr]::Zero
    $splashSeenAt = $null
    while ($clock.Elapsed.TotalSeconds -lt 35) {
        $process.Refresh()
        if ($process.HasExited) { throw "Packaged launcher exited early (code $($process.ExitCode))" }
        $h = $process.MainWindowHandle
        if ($h -ne [IntPtr]::Zero) {
            $box = New-Object TokiWindowProbe+Rect
            if ([TokiWindowProbe]::GetWindowRect($h, [ref]$box)) {
                $width = $box.Right - $box.Left
                $height = $box.Bottom - $box.Top
                $aspect = if ($height -gt 0) { $width / $height } else { 0 }
                if ($aspect -ge 1.8 -and $aspect -le 2.05 -and $splashHandle -eq [IntPtr]::Zero) {
                    $splashHandle = $h
                    $splashSeenAt = $clock.ElapsedMilliseconds
                }
                if ($aspect -ge 1.25 -and $aspect -le 1.65 -and $h -ne $splashHandle -and $splashHandle -ne [IntPtr]::Zero) {
                    $elapsed = $clock.ElapsedMilliseconds - $splashSeenAt
                    if ($elapsed -lt 1200) { throw "Main window replaced the splash too early (${elapsed}ms)" }
                    "Packaged launcher drew a separate splash ($splashHandle), then opened main ($h) after ${elapsed}ms."
                    exit 0
                }
            }
        }
        Start-Sleep -Milliseconds 80
    }
    throw "Did not observe both splash and main windows in the packaged process."
}
finally {
    $env:JAVA_TOOL_OPTIONS = $oldOptions
    if ($process -and -not $process.HasExited) { Stop-Process -Id $process.Id -Force }
    $crash = Join-Path $isolation '.tokimusic-desktop/startup-error.log'
    if (Test-Path -LiteralPath $crash) {
        # App logs in this smoke run are generated in a fresh, credential-free profile.
        Get-Content -LiteralPath $crash -Tail 20
    }
}
