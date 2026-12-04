package org.kenjinx.android.viewmodels

import android.content.SharedPreferences
import androidx.compose.runtime.MutableState
import androidx.documentfile.provider.DocumentFile
import androidx.preference.PreferenceManager
import com.anggrayudi.storage.file.FileFullPath
import com.anggrayudi.storage.file.extension
import com.anggrayudi.storage.file.getAbsolutePath
import com.anggrayudi.storage.file.openInputStream
import net.lingala.zip4j.io.inputstream.ZipInputStream
import org.kenjinx.android.LogLevel
import org.kenjinx.android.MainActivity
import org.kenjinx.android.KenjinxNative
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.concurrent.thread
import androidx.core.content.edit

// Import enums
import org.kenjinx.android.SystemLanguage
import org.kenjinx.android.RegionCode

class SettingsViewModel(val activity: MainActivity) {
    var selectedFirmwareVersion: String = ""
    private var previousFileCallback: ((requestCode: Int, files: List<DocumentFile>) -> Unit)?
    private var previousFolderCallback: ((requestCode: Int, folder: DocumentFile) -> Unit)?
    private var sharedPref: SharedPreferences
    var selectedKeyFile: DocumentFile? = null
    var selectedFirmwareFile: DocumentFile? = null

    init {
        sharedPref = getPreferences()
        previousFolderCallback = activity.storageHelper!!.onFolderSelected
        previousFileCallback = activity.storageHelper!!.onFileSelected
    }

    private fun getPreferences(): SharedPreferences {
        return PreferenceManager.getDefaultSharedPreferences(activity)
    }

    fun initializeState(
        memoryManagerMode: MutableState<MemoryManagerMode>,
        useNce: MutableState<Boolean>,
        memoryConfiguration: MutableState<MemoryConfiguration>,
        vSyncMode: MutableState<VSyncMode>,
        enableDocked: MutableState<Boolean>,
        enablePptc: MutableState<Boolean>,
        enableLowPowerPptc: MutableState<Boolean>,
        enableJitCacheEviction: MutableState<Boolean>,
        enableFsIntegrityChecks: MutableState<Boolean>,
        fsGlobalAccessLogMode: MutableState<Int>,
        ignoreMissingServices: MutableState<Boolean>,
        enableShaderCache: MutableState<Boolean>,
        enableTextureRecompression: MutableState<Boolean>,
        enableMacroHLE: MutableState<Boolean>,
        aspectRatio: MutableState<QuickSettings.AspectRatio>,
        resScale: MutableState<Float>,
        maxAnisotropy: MutableState<Float>,
        useVirtualController: MutableState<Boolean>,
        isGrid: MutableState<Boolean>,
        useSwitchLayout: MutableState<Boolean>,
        enableMotion: MutableState<Boolean>,
        enablePerformanceMode: MutableState<Boolean>,
        controllerStickSensitivity: MutableState<Float>,
        enableStubLogs: MutableState<Boolean>,
        enableInfoLogs: MutableState<Boolean>,
        enableWarningLogs: MutableState<Boolean>,
        enableErrorLogs: MutableState<Boolean>,
        enableGuestLogs: MutableState<Boolean>,
        enableFsAccessLogs: MutableState<Boolean>,
        enableTraceLogs: MutableState<Boolean>,
        enableDebugLogs: MutableState<Boolean>,
        enableGraphicsLogs: MutableState<Boolean>,
        systemLanguage: MutableState<SystemLanguage>,
        regionCode: MutableState<RegionCode>
    ) {
        memoryManagerMode.value = MemoryManagerMode.entries.toTypedArray()[sharedPref.getInt("memoryManagerMode", MemoryManagerMode.HostMappedUnsafe.ordinal).coerceIn(0, MemoryManagerMode.entries.size - 1)]
        useNce.value = sharedPref.getBoolean("useNce", false)
        memoryConfiguration.value = MemoryConfiguration.entries.toTypedArray()[sharedPref.getInt("memoryConfiguration", MemoryConfiguration.MemoryConfiguration4GiB.ordinal).coerceIn(0, MemoryConfiguration.entries.size - 1)]
        vSyncMode.value = VSyncMode.entries.toTypedArray()[sharedPref.getInt("vSyncMode", VSyncMode.Switch.ordinal).coerceIn(0, VSyncMode.entries.size - 1)]
        enableDocked.value = sharedPref.getBoolean("enableDocked", true)
        enablePptc.value = sharedPref.getBoolean("enablePptc", true)
        enableLowPowerPptc.value = sharedPref.getBoolean("enableLowPowerPptc", false)
        enableJitCacheEviction.value = sharedPref.getBoolean("enableJitCacheEviction", false)
        enableFsIntegrityChecks.value = sharedPref.getBoolean("enableFsIntegrityChecks", false)
        fsGlobalAccessLogMode.value = sharedPref.getInt("fsGlobalAccessLogMode", 0)
        ignoreMissingServices.value = sharedPref.getBoolean("ignoreMissingServices", false)
        enableShaderCache.value = sharedPref.getBoolean("enableShaderCache", true)
        enableTextureRecompression.value = sharedPref.getBoolean("enableTextureRecompression", false)
        enableMacroHLE.value = sharedPref.getBoolean("enableMacroHLE", false)
        // Aspect ratio: new "aspectRatio" int key; fall back to the old
        // "stretchToFullscreen" boolean once (true -> Stretch, false -> 16:9).
        aspectRatio.value = if (sharedPref.contains("aspectRatio")) {
            QuickSettings.AspectRatio.entries[
                sharedPref.getInt("aspectRatio", QuickSettings.AspectRatio.Ratio16x9.ordinal)
                    .coerceIn(0, QuickSettings.AspectRatio.entries.size - 1)
            ]
        } else {
            if (sharedPref.getBoolean("stretchToFullscreen", false)) QuickSettings.AspectRatio.Stretch
            else QuickSettings.AspectRatio.Ratio16x9
        }
        resScale.value = sharedPref.getFloat("resScale", 1f)
        maxAnisotropy.value = sharedPref.getFloat("maxAnisotropy", 0f)
        useVirtualController.value = sharedPref.getBoolean("useVirtualController", true)
        isGrid.value = sharedPref.getBoolean("isGrid", true)
        useSwitchLayout.value = sharedPref.getBoolean("useSwitchLayout", true)
        enableMotion.value = sharedPref.getBoolean("enableMotion", true)
        enablePerformanceMode.value = sharedPref.getBoolean("enablePerformanceMode", false)
        controllerStickSensitivity.value = sharedPref.getFloat("controllerStickSensitivity", 1.0f)
        enableStubLogs.value = sharedPref.getBoolean("enableStubLogs", false)
        enableInfoLogs.value = sharedPref.getBoolean("enableInfoLogs", true)
        enableWarningLogs.value = sharedPref.getBoolean("enableWarningLogs", true)
        enableErrorLogs.value = sharedPref.getBoolean("enableErrorLogs", true)
        enableGuestLogs.value = sharedPref.getBoolean("enableGuestLogs", true)
        enableFsAccessLogs.value = sharedPref.getBoolean("enableFsAccessLogs", false)
        enableTraceLogs.value = sharedPref.getBoolean("enableTraceLogs", false)
        enableDebugLogs.value = sharedPref.getBoolean("enableDebugLogs", false)
        enableGraphicsLogs.value = sharedPref.getBoolean("enableGraphicsLogs", false)

        // Load language/region (strings, fallback to defaults, then .valueOf)
        val langName = sharedPref.getString("system_language", "AmericanEnglish") ?: "AmericanEnglish"
        val regionName = sharedPref.getString("region_code", "USA") ?: "USA"
        systemLanguage.value = runCatching { SystemLanguage.valueOf(langName) }.getOrElse { SystemLanguage.AmericanEnglish }
        regionCode.value = runCatching { RegionCode.valueOf(regionName) }.getOrElse { RegionCode.USA }
    }

    // Persists the current settings immediately. Called on every change,
    // so the settings screen and the rest of the app always read the same values.
    fun persistSettings(
        memoryManagerMode: MutableState<MemoryManagerMode>,
        useNce: MutableState<Boolean>,
        memoryConfiguration: MutableState<MemoryConfiguration>,
        vSyncMode: MutableState<VSyncMode>,
        enableDocked: MutableState<Boolean>,
        enablePptc: MutableState<Boolean>,
        enableLowPowerPptc: MutableState<Boolean>,
        enableJitCacheEviction: MutableState<Boolean>,
        enableFsIntegrityChecks: MutableState<Boolean>,
        fsGlobalAccessLogMode: MutableState<Int>,
        ignoreMissingServices: MutableState<Boolean>,
        enableShaderCache: MutableState<Boolean>,
        enableTextureRecompression: MutableState<Boolean>,
        enableMacroHLE: MutableState<Boolean>,
        aspectRatio: MutableState<QuickSettings.AspectRatio>,
        resScale: MutableState<Float>,
        maxAnisotropy: MutableState<Float>,
        useVirtualController: MutableState<Boolean>,
        isGrid: MutableState<Boolean>,
        useSwitchLayout: MutableState<Boolean>,
        enableMotion: MutableState<Boolean>,
        enablePerformanceMode: MutableState<Boolean>,
        controllerStickSensitivity: MutableState<Float>,
        enableStubLogs: MutableState<Boolean>,
        enableInfoLogs: MutableState<Boolean>,
        enableWarningLogs: MutableState<Boolean>,
        enableErrorLogs: MutableState<Boolean>,
        enableGuestLogs: MutableState<Boolean>,
        enableFsAccessLogs: MutableState<Boolean>,
        enableTraceLogs: MutableState<Boolean>,
        enableDebugLogs: MutableState<Boolean>,
        enableGraphicsLogs: MutableState<Boolean>,
        systemLanguage: MutableState<SystemLanguage>,
        regionCode: MutableState<RegionCode>
    ) {
        sharedPref.edit {
            putInt("memoryManagerMode", memoryManagerMode.value.ordinal)
            putBoolean("useNce", useNce.value)
            putInt("memoryConfiguration", memoryConfiguration.value.ordinal)
            putInt("vSyncMode", vSyncMode.value.ordinal)
            putBoolean("enableDocked", enableDocked.value)
            putBoolean("enablePptc", enablePptc.value)
            putBoolean("enableLowPowerPptc", enableLowPowerPptc.value)
            putBoolean("enableJitCacheEviction", enableJitCacheEviction.value)
            putBoolean("enableFsIntegrityChecks", enableFsIntegrityChecks.value)
            putInt("fsGlobalAccessLogMode", fsGlobalAccessLogMode.value)
            putBoolean("ignoreMissingServices", ignoreMissingServices.value)
            putBoolean("enableShaderCache", enableShaderCache.value)
            putBoolean("enableTextureRecompression", enableTextureRecompression.value)
            putBoolean("enableMacroHLE", enableMacroHLE.value)
            putInt("aspectRatio", aspectRatio.value.ordinal)
            remove("stretchToFullscreen")
            putFloat("resScale", resScale.value)
            putFloat("maxAnisotropy", maxAnisotropy.value)
            putBoolean("useVirtualController", useVirtualController.value)
            putBoolean("isGrid", isGrid.value)
            putBoolean("useSwitchLayout", useSwitchLayout.value)
            putBoolean("enableMotion", enableMotion.value)
            putBoolean("enablePerformanceMode", enablePerformanceMode.value)
            putFloat("controllerStickSensitivity", controllerStickSensitivity.value)
            putBoolean("enableStubLogs", enableStubLogs.value)
            putBoolean("enableInfoLogs", enableInfoLogs.value)
            putBoolean("enableWarningLogs", enableWarningLogs.value)
            putBoolean("enableErrorLogs", enableErrorLogs.value)
            putBoolean("enableGuestLogs", enableGuestLogs.value)
            putBoolean("enableFsAccessLogs", enableFsAccessLogs.value)
            putBoolean("enableTraceLogs", enableTraceLogs.value)
            putBoolean("enableDebugLogs", enableDebugLogs.value)
            putBoolean("enableGraphicsLogs", enableGraphicsLogs.value)

            // Save language/region as string (enum name)
            putString("system_language", systemLanguage.value.name)
            putString("region_code", regionCode.value.name)
        }

        KenjinxNative.loggingSetEnabled(LogLevel.Info, enableInfoLogs.value)
        KenjinxNative.loggingSetEnabled(LogLevel.Stub, enableStubLogs.value)
        KenjinxNative.loggingSetEnabled(LogLevel.Warning, enableWarningLogs.value)
        KenjinxNative.loggingSetEnabled(LogLevel.Error, enableErrorLogs.value)
        KenjinxNative.loggingSetEnabled(LogLevel.AccessLog, enableFsAccessLogs.value)
        KenjinxNative.loggingSetEnabled(LogLevel.Guest, enableGuestLogs.value)
        KenjinxNative.loggingSetEnabled(LogLevel.Trace, enableTraceLogs.value)
        KenjinxNative.loggingSetEnabled(LogLevel.Debug, enableDebugLogs.value)
        KenjinxNative.loggingEnabledGraphicsLog(enableGraphicsLogs.value)
    }

    fun save(
        memoryManagerMode: MutableState<MemoryManagerMode>,
        useNce: MutableState<Boolean>,
        memoryConfiguration: MutableState<MemoryConfiguration>,
        vSyncMode: MutableState<VSyncMode>,
        enableDocked: MutableState<Boolean>,
        enablePptc: MutableState<Boolean>,
        enableLowPowerPptc: MutableState<Boolean>,
        enableJitCacheEviction: MutableState<Boolean>,
        enableFsIntegrityChecks: MutableState<Boolean>,
        fsGlobalAccessLogMode: MutableState<Int>,
        ignoreMissingServices: MutableState<Boolean>,
        enableShaderCache: MutableState<Boolean>,
        enableTextureRecompression: MutableState<Boolean>,
        enableMacroHLE: MutableState<Boolean>,
        aspectRatio: MutableState<QuickSettings.AspectRatio>,
        resScale: MutableState<Float>,
        maxAnisotropy: MutableState<Float>,
        useVirtualController: MutableState<Boolean>,
        isGrid: MutableState<Boolean>,
        useSwitchLayout: MutableState<Boolean>,
        enableMotion: MutableState<Boolean>,
        enablePerformanceMode: MutableState<Boolean>,
        controllerStickSensitivity: MutableState<Float>,
        enableStubLogs: MutableState<Boolean>,
        enableInfoLogs: MutableState<Boolean>,
        enableWarningLogs: MutableState<Boolean>,
        enableErrorLogs: MutableState<Boolean>,
        enableGuestLogs: MutableState<Boolean>,
        enableFsAccessLogs: MutableState<Boolean>,
        enableTraceLogs: MutableState<Boolean>,
        enableDebugLogs: MutableState<Boolean>,
        enableGraphicsLogs: MutableState<Boolean>,
        systemLanguage: MutableState<SystemLanguage>,
        regionCode: MutableState<RegionCode>
    ) {
        persistSettings(
            memoryManagerMode,
            useNce,
            memoryConfiguration,
            vSyncMode,
            enableDocked,
            enablePptc,
            enableLowPowerPptc,
            enableJitCacheEviction,
            enableFsIntegrityChecks,
            fsGlobalAccessLogMode,
            ignoreMissingServices,
            enableShaderCache,
            enableTextureRecompression,
            enableMacroHLE,
            aspectRatio,
            resScale,
            maxAnisotropy,
            useVirtualController,
            isGrid,
            useSwitchLayout,
            enableMotion,
            enablePerformanceMode,
            controllerStickSensitivity,
            enableStubLogs,
            enableInfoLogs,
            enableWarningLogs,
            enableErrorLogs,
            enableGuestLogs,
            enableFsAccessLogs,
            enableTraceLogs,
            enableDebugLogs,
            enableGraphicsLogs,
            systemLanguage,
            regionCode
        )
        activity.storageHelper!!.onFolderSelected = previousFolderCallback
    }

    fun openGameFolder(onDone: (() -> Unit)? = null) {
        val path = sharedPref.getString("gameFolder", "") ?: ""

        activity.storageHelper!!.onFolderSelected = { _, folder ->
            val p = folder.getAbsolutePath(activity)
            sharedPref.edit {
                putString("gameFolder", p)
            }
            runCatching {
                MainActivity.mainViewModel?.defaultGameFolderUri = folder.uri
            }
            activity.storageHelper!!.onFolderSelected = previousFolderCallback
            onDone?.invoke()
        }

        if (path.isEmpty())
            activity.storageHelper?.storage?.openFolderPicker()
        else
            activity.storageHelper?.storage?.openFolderPicker(
                activity.storageHelper!!.storage.requestCodeFolderPicker,
                FileFullPath(activity, path)
            )
    }

    fun openUpdatesFolder() {
        val path = sharedPref.getString("updatesFolder", "") ?: ""

        activity.storageHelper!!.onFolderSelected = { _, folder ->
            val p = folder.getAbsolutePath(activity)
            sharedPref.edit {
                putString("updatesFolder", p)
            }
            activity.storageHelper!!.onFolderSelected = previousFolderCallback
            
            // Trigger a reload of the game list to apply the new updates/DLC folder
            MainActivity.mainViewModel?.homeViewModel?.requestReload()
            MainActivity.mainViewModel?.homeViewModel?.ensureReloadIfNecessary()
        }

        if (path.isEmpty())
            activity.storageHelper?.storage?.openFolderPicker()
        else
            activity.storageHelper?.storage?.openFolderPicker(
                activity.storageHelper!!.storage.requestCodeFolderPicker,
                FileFullPath(activity, path)
            )
    }

    fun selectKey(installState: MutableState<KeyInstallState>) {
        if (installState.value != KeyInstallState.File)
            return

        activity.storageHelper!!.onFileSelected = { _, files ->
            val file = files.firstOrNull()
            file?.apply {
                if (name.equals("prod.keys", ignoreCase = true)) {
                    selectedKeyFile = file
                    installState.value = KeyInstallState.Query
                } else {
                    installState.value = KeyInstallState.Cancelled
                }
            }
            activity.storageHelper!!.onFileSelected = previousFileCallback
        }
        activity.storageHelper?.storage?.openFilePicker()
    }

    fun installKey(installState: MutableState<KeyInstallState>) {
        if (installState.value != KeyInstallState.Query)
            return
        if (selectedKeyFile == null) {
            installState.value = KeyInstallState.File
            return
        }
        selectedKeyFile?.apply {
            val outputFolder = File(MainActivity.AppPath + "/system")
            val outputFile = File(MainActivity.AppPath + "/system/" + name)
            outputFile.delete()
            installState.value = KeyInstallState.Install
            thread {
                Thread.sleep(1000)
                try {
                    val input = this.openInputStream(activity)
                    if (input == null) {
                        installState.value = KeyInstallState.Cancelled
                    } else {
                        input.use { stream ->
                            outputFile.outputStream().use { output ->
                                stream.copyTo(output)
                            }
                        }

                        KenjinxNative.deviceReloadFilesystem()
                        installState.value = KeyInstallState.Done
                    }
                } catch (e: Exception) {
                    installState.value = KeyInstallState.Cancelled
                }
            }
        }
    }

    fun clearKeySelection(installState: MutableState<KeyInstallState>) {
        selectedKeyFile = null
        installState.value = KeyInstallState.File
    }

    fun selectFirmware(installState: MutableState<FirmwareInstallState>) {
        if (installState.value != FirmwareInstallState.File)
            return

        activity.storageHelper!!.onFileSelected = { _, files ->
            val file = files.firstOrNull()
            file?.apply {
                val ext = extension?.lowercase()
                if (ext == "xci" || ext == "zip") {
                    installState.value = FirmwareInstallState.Verifying
                    thread {
                        val descriptor = activity.contentResolver.openFileDescriptor(file.uri, "rw")
                        if (descriptor == null) {
                            installState.value = FirmwareInstallState.Cancelled
                        } else {
                            descriptor.use { d ->
                                selectedFirmwareVersion = KenjinxNative.deviceVerifyFirmware(d.fd, ext == "xci")
                                selectedFirmwareFile = file
                                if (!selectedFirmwareVersion.isEmpty()) {
                                    installState.value = FirmwareInstallState.Query
                                } else {
                                    installState.value = FirmwareInstallState.Cancelled
                                }
                            }
                        }
                    }
                } else {
                    installState.value = FirmwareInstallState.Cancelled
                }
            }
            activity.storageHelper!!.onFileSelected = previousFileCallback
        }
        activity.storageHelper?.storage?.openFilePicker()
    }

    fun installFirmware(installState: MutableState<FirmwareInstallState>) {
        if (installState.value != FirmwareInstallState.Query)
            return
        if (selectedFirmwareFile == null) {
            installState.value = FirmwareInstallState.File
            return
        }
        selectedFirmwareFile?.apply {
            val descriptor = activity.contentResolver.openFileDescriptor(uri, "rw")

            if(descriptor != null)
            {
                installState.value = FirmwareInstallState.Install
                thread {
                    Thread.sleep(1000)

                    try {
                        KenjinxNative.deviceInstallFirmware(descriptor.fd,extension?.lowercase() == "xci")
                        installState.value = FirmwareInstallState.Done
                    } catch (_: Exception) {
                        installState.value = FirmwareInstallState.Cancelled
                    } finally {
                        MainActivity.mainViewModel?.refreshFirmwareVersion()
                        runCatching { descriptor.close() }
                    }
                }
            }
        }
    }

    fun clearFirmwareSelection(installState: MutableState<FirmwareInstallState>) {
        selectedFirmwareFile = null
        selectedFirmwareVersion = ""
        installState.value = FirmwareInstallState.File
    }

    fun resetAppData(
        dataResetState: MutableState<DataResetState>
    ) {
        dataResetState.value = DataResetState.Reset
        thread {
            Thread.sleep(1000)

            try {
                MainActivity.StorageHelper?.apply {
                    val folders = listOf("bis", "games", "profiles", "system")
                    for (f in folders) {
                        val dir = File(MainActivity.AppPath + "${File.separator}${f}")
                        if (dir.exists()) {
                            dir.deleteRecursively()
                        }

                        dir.mkdirs()
                    }
                }
            } finally {
                dataResetState.value = DataResetState.Done
                KenjinxNative.deviceReloadFilesystem()
                MainActivity.mainViewModel?.refreshFirmwareVersion()
            }
        }
    }

    fun importAppData(
        file: DocumentFile,
        dataImportState: MutableState<DataImportState>
    ) {
        dataImportState.value = DataImportState.Import
        thread {
            Thread.sleep(1000)

            val appPath = MainActivity.AppPath
            val folders = listOf("bis", "games", "profiles", "system")
            val tempDir = File(appPath, "import_tmp")
            runCatching { if (tempDir.exists()) tempDir.deleteRecursively() }
            tempDir.mkdirs()
            var ok = false
            try {
                MainActivity.StorageHelper?.apply {
                    val stream = file.openInputStream(storage.context)
                        ?: throw IllegalStateException("Could not open backup file")
                    stream.use {
                        ZipInputStream(stream).use { zip ->
                            var extracted = 0
                            while (true) {
                                val header = zip.nextEntry ?: break
                                val entryName = header.fileName.replace('\\', '/').trimStart('/')
                                val top = entryName.substringBefore('/')
                                if (top !in folders) {
                                    continue
                                }
                                if (!header.isDirectory && !entryName.contains('/')) {
                                    continue
                                }
                                val dest = File(tempDir, entryName)
                                if (!this@SettingsViewModel.ensureInside(tempDir, dest)) {
                                    continue
                                }
                                if (!header.isDirectory) {
                                    dest.parentFile?.mkdirs()
                                    val bos = BufferedOutputStream(FileOutputStream(dest))
                                    val bytesIn = ByteArray(4096)
                                    var read = 0
                                    while (zip.read(bytesIn).also { read = it } > 0) {
                                        bos.write(bytesIn, 0, read)
                                    }
                                    bos.close()
                                    extracted++
                                } else {
                                    dest.mkdirs()
                                }
                            }
                            if (extracted == 0) {
                                throw IllegalStateException("Backup contains no app data")
                            }
                        }
                    }
                } ?: throw IllegalStateException("Storage helper unavailable")

                for (f in folders) {
                    val dest = File(appPath + "${File.separator}${f}")
                    if (dest.exists()) {
                        dest.deleteRecursively()
                    }
                    val src = File(tempDir, f)
                    if (src.exists()) {
                        if (!src.renameTo(dest)) {
                            dest.mkdirs()
                            src.copyRecursively(dest, overwrite = true)
                            src.deleteRecursively()
                        }
                    } else {
                        dest.mkdirs()
                    }
                }
                ok = true
            } catch (_: Throwable) {
                ok = false
            } finally {
                runCatching { tempDir.deleteRecursively() }
            }

            if (ok) {
                dataImportState.value = DataImportState.Done
                KenjinxNative.deviceReloadFilesystem()
                MainActivity.mainViewModel?.refreshFirmwareVersion()
            } else {
                dataImportState.value = DataImportState.Failed
            }
        }
    }

    private fun ensureInside(base: File, child: File): Boolean =
        try {
            val basePath = base.canonicalPath
            val childPath = child.canonicalPath
            childPath.startsWith(basePath + File.separator)
        } catch (_: Throwable) { false }
}

enum class KeyInstallState {
    File,
    Cancelled,
    Query,
    Install,
    Done
}

enum class FirmwareInstallState {
    File,
    Cancelled,
    Verifying,
    Query,
    Install,
    Done
}

enum class DataResetState {
    Query,
    Reset,
    Done
}

enum class DataImportState {
    File,
    Query,
    Import,
    Done,
    Failed
}
