package com.tokimusic.desktop.platform

import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.WString
import com.sun.jna.platform.win32.COM.Unknown
import com.sun.jna.platform.win32.Guid
import com.sun.jna.platform.win32.KnownFolders
import com.sun.jna.platform.win32.Ole32
import com.sun.jna.platform.win32.Shell32Util
import com.sun.jna.ptr.IntByReference
import com.sun.jna.ptr.PointerByReference
import com.sun.jna.win32.StdCallLibrary
import java.awt.EventQueue
import java.awt.Window
import java.io.File
import javax.swing.JFileChooser

private fun onWindows(): Boolean =
    System.getProperty("os.name").orEmpty().startsWith("Windows", ignoreCase = true)

internal fun defaultDownloadFolder(): File {
    val known = if (onWindows()) runCatching {
        Shell32Util.getKnownFolderPath(KnownFolders.FOLDERID_Downloads)
    }.getOrNull() else null
    val downloads = known?.takeIf { it.isNotBlank() }?.let(::File)
        ?: File(System.getProperty("user.home"), "Downloads")
    return File(downloads, "TokiMusic").absoluteFile.normalize()
}

internal fun chooseDownloadFolder(owner: Window, initial: File): File? {
    fun choose(): File? {
        val start = generateSequence(initial.absoluteFile) { it.parentFile }.firstOrNull { it.isDirectory }
        val native = if (onWindows() && owner.isDisplayable) runCatching {
            WindowsFolderDialog.choose(owner, start)
        } else null
        // A successful null is cancellation, not a reason to reopen another chooser.
        if (native != null && native.isSuccess) return native.getOrNull()
        val chooser = JFileChooser(start).apply {
            dialogTitle = "选择下载文件夹"
            fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
            isAcceptAllFileFilterUsed = false
        }
        return if (chooser.showOpenDialog(owner) == JFileChooser.APPROVE_OPTION) {
            chooser.selectedFile?.takeIf { it.isDirectory }?.absoluteFile?.normalize()
        } else null
    }

    if (EventQueue.isDispatchThread()) return choose()
    var selected: File? = null
    EventQueue.invokeAndWait { selected = choose() }
    return selected
}

/** Windows Common Item Dialog (IFileOpenDialog), owned by the Compose AWT window. */
private object WindowsFolderDialog {
    private val CLSID_FILE_OPEN_DIALOG = Guid.GUID("{DC1C5A9C-E88A-4DDE-A5A1-60F82A20AEF7}")
    private val IID_FILE_OPEN_DIALOG = Guid.GUID("{D57C7288-D4AD-4768-BE02-9D969532D960}")
    private val IID_SHELL_ITEM = Guid.GUID("{43826D1E-E718-42EE-BC55-A1E261C37BFE}")
    private const val CLSCTX_INPROC_SERVER = 1
    private const val FOS_PICKFOLDERS = 0x20
    private const val FOS_FORCEFILESYSTEM = 0x40
    private const val FOS_DONTADDTORECENT = 0x02000000
    private val SIGDN_FILESYSPATH = 0x80058000.toInt()
    private val ERROR_CANCELLED = 0x800704C7.toInt()

    // COM vtable indices from IModalWindow, IFileDialog and IShellItem.
    private const val SHOW = 3
    private const val SET_OPTIONS = 9
    private const val GET_OPTIONS = 10
    private const val SET_DEFAULT_FOLDER = 11
    private const val SET_TITLE = 17
    private const val GET_RESULT = 20
    private const val GET_DISPLAY_NAME = 5

    interface ShellItems : StdCallLibrary {
        fun SHCreateItemFromParsingName(
            path: WString,
            binding: Pointer?,
            interfaceId: Guid.GUID,
            item: PointerByReference,
        ): Int
    }

    private val shellItems: ShellItems by lazy { Native.load("shell32", ShellItems::class.java) }
    private class ComObject(pointer: Pointer) : Unknown(pointer) {
        fun call(index: Int, vararg parameters: Any): Int =
            _invokeNativeInt(index, arrayOf(pointer, *parameters))
    }

    fun choose(owner: Window, initial: File?): File? {
        val ole = Ole32.INSTANCE
        requireSuccess(ole.CoInitializeEx(null, Ole32.COINIT_APARTMENTTHREADED).toInt())
        try {
            val result = PointerByReference()
            requireSuccess(ole.CoCreateInstance(CLSID_FILE_OPEN_DIALOG, null, CLSCTX_INPROC_SERVER, IID_FILE_OPEN_DIALOG, result).toInt())
            val dialog = ComObject(checkNotNull(result.value))
            try {
                val options = IntByReference()
                requireSuccess(dialog.call(GET_OPTIONS, options))
                requireSuccess(dialog.call(SET_OPTIONS, options.value or FOS_PICKFOLDERS or FOS_FORCEFILESYSTEM or FOS_DONTADDTORECENT))
                requireSuccess(dialog.call(SET_TITLE, WString("选择下载文件夹")))
                initial?.let { folder ->
                    val initialItem = PointerByReference()
                    if (shellItems.SHCreateItemFromParsingName(WString(folder.path), null, IID_SHELL_ITEM, initialItem) >= 0) {
                        initialItem.value?.let { pointer ->
                            val item = ComObject(pointer)
                            try {
                                dialog.call(SET_DEFAULT_FOLDER, pointer)
                            } finally {
                                item.Release()
                            }
                        }
                    }
                }

                val shown = dialog.call(SHOW, Native.getWindowPointer(owner))
                if (shown == ERROR_CANCELLED) return null
                requireSuccess(shown)
                val selected = PointerByReference()
                requireSuccess(dialog.call(GET_RESULT, selected))
                val item = ComObject(checkNotNull(selected.value))
                try {
                    val path = PointerByReference()
                    requireSuccess(item.call(GET_DISPLAY_NAME, SIGDN_FILESYSPATH, path))
                    val buffer = checkNotNull(path.value)
                    try {
                        return File(buffer.getWideString(0)).absoluteFile.normalize().takeIf { it.isDirectory }
                    } finally {
                        ole.CoTaskMemFree(buffer)
                    }
                } finally {
                    item.Release()
                }
            } finally {
                dialog.Release()
            }
        } finally {
            ole.CoUninitialize()
        }
    }

    private fun requireSuccess(result: Int) {
        check(result >= 0) { "Windows folder picker failed (HRESULT 0x${result.toUInt().toString(16)})" }
    }
}
