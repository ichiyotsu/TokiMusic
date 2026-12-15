param(
    [Parameter(Mandatory = $true)]
    [string]$Launcher
)
$ErrorActionPreference = 'Stop'
Add-Type @"
using System;
using System.Runtime.InteropServices;
using System.Collections.Generic;
using System.Text;
public static class TokiWindowProbe {
    [StructLayout(LayoutKind.Sequential)] public struct Rect {
        public int Left, Top, Right, Bottom;
    }
    private delegate bool EnumWindowProc(IntPtr hwnd, IntPtr arg);
    [DllImport("user32.dll")] private static extern bool EnumWindows(EnumWindowProc callback, IntPtr arg);
    [DllImport("user32.dll")] private static extern bool IsWindowVisible(IntPtr hwnd);
    [DllImport("user32.dll")] private static extern uint GetWindowThreadProcessId(IntPtr hwnd, out uint pid);
    [DllImport("user32.dll")] private static extern bool GetClientRect(IntPtr hwnd, out Rect rect);
    [DllImport("user32.dll", CharSet = CharSet.Unicode)] private static extern int GetWindowText(IntPtr hwnd, StringBuilder text, int count);
    public sealed class Window {
        public IntPtr Handle;
        public int Width, Height;
        public string Title;
    }
    public static Window[] Find(uint pid) {
        var result = new List<Window>();
        EnumWindows((hwnd, arg) => {
            uint owner;
            GetWindowThreadProcessId(hwnd, out owner);
            Rect area;
            if (owner != pid || !IsWindowVisible(hwnd) || !GetClientRect(hwnd, out area)) return true;
            var title = new StringBuilder(256);
            GetWindowText(hwnd, title, title.Capacity);
            result.Add(new Window { Handle = hwnd, Width = area.Right - area.Left,
                Height = area.Bottom - area.Top, Title = title.ToString() });
            return true;
        }, IntPtr.Zero);
        return result.ToArray();
    }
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
    $observed = [System.Collections.Generic.HashSet[string]]::new()
    Write-Host "Launcher PID=$($process.Id) session=$($process.SessionId) interactive=$([Environment]::UserInteractive)"
    while ($clock.Elapsed.TotalSeconds -lt 45) {
        $process.Refresh()
        if ($process.HasExited) { throw "Packaged launcher exited early (code $($process.ExitCode))" }
        $windows = @([TokiWindowProbe]::Find([uint32]$process.Id))
        foreach ($w in $windows) {
            $label = "HWND $($w.Handle): $($w.Width)x$($w.Height) $($w.Title)"
            if ($observed.Add($label)) { Write-Host "$($clock.ElapsedMilliseconds)ms $label" }
            if ($w.Title -ne "TokiMusic" -or $w.Height -le 0) { continue }
            $aspect = $w.Width / $w.Height
            if ($aspect -ge 1.8 -and $aspect -le 2.05 -and $splashHandle -eq [IntPtr]::Zero) {
                $splashHandle = $w.Handle
                $splashSeenAt = $clock.ElapsedMilliseconds
            }
            if ($aspect -ge 1.25 -and $aspect -le 1.65 -and $w.Handle -ne $splashHandle -and $splashHandle -ne [IntPtr]::Zero) {
                if ($windows.Handle -contains $splashHandle) { throw "Main window appeared before the splash closed" }
                $elapsed = $clock.ElapsedMilliseconds - $splashSeenAt
                if ($elapsed -lt 1200) { throw "Main window replaced the splash too early ($elapsed ms)" }
                Write-Host "Separate splash ($splashHandle) closed; main ($($w.Handle)) opened after $elapsed ms."
                exit 0
            }
        }
        Start-Sleep -Milliseconds 80
    }
    throw "Did not observe both splash and main windows in the packaged process (visible windows: $($observed.Count))."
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
