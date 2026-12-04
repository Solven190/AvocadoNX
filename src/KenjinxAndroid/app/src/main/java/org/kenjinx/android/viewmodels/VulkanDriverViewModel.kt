package org.kenjinx.android.viewmodels

import android.widget.Toast
import androidx.compose.runtime.MutableState
import com.anggrayudi.storage.file.extension
import com.anggrayudi.storage.file.openInputStream
import com.google.gson.Gson
import org.kenjinx.android.MainActivity
import org.kenjinx.android.R
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

class VulkanDriverViewModel(val activity: MainActivity) {
    var selected: String = ""

    companion object {
        const val DriverRequestCode: Int = 1003
        const val DriverFolder: String = "drivers"
    }

    private fun getAppPath(): String {
        return MainActivity.AppPath + "/"
    }

    fun ensureDriverPath(): File {
        val driverPath = getAppPath() + DriverFolder

        val driverFolder = File(driverPath)

        if (!driverFolder.exists())
            driverFolder.mkdirs()

        return driverFolder
    }

    fun getAvailableDrivers(): MutableList<DriverMetadata> {
        val driverFolder = ensureDriverPath()

        val folders = driverFolder.walkTopDown()

        val drivers = mutableListOf<DriverMetadata>()

        val selectedDriverFile = File(driverFolder.absolutePath + "/selected")
        if (selectedDriverFile.exists()) {
            selected = runCatching { selectedDriverFile.readText() }.getOrNull() ?: ""

            if (selected.isNotEmpty() && !File(selected).exists()) {
                selected = ""
                saveSelected()
            }
        }

        val gson = Gson()

        for (folder in folders) {
            if (folder.isDirectory && folder.parent == driverFolder.absolutePath) {
                runCatching {
                    val meta = File(folder.absolutePath + "/meta.json")

                    if (meta.exists()) {
                        val metadata = gson.fromJson(meta.readText(), DriverMetadata::class.java)
                        if (metadata.name.isNotEmpty()) {
                            val driver = folder.absolutePath + "/${metadata.libraryName}"
                            metadata.driverPath = driver
                            if (File(driver).exists())
                                drivers.add(metadata)
                        }
                    }
                }
            }
        }

        return drivers
    }

    fun saveSelected() {
        val driverFolder = ensureDriverPath()

        val selectedDriverFile = File(driverFolder.absolutePath + "/selected")
        selectedDriverFile.writeText(selected)
    }

    // Remove one driver folder; clears the selection if it was selected.
    fun remove(driver: DriverMetadata) {
        val folder = File(driver.driverPath).parentFile
        folder?.deleteRecursively()
        if (selected == driver.driverPath) {
            selected = ""
            saveSelected()
        }
    }

    fun add(refresh: MutableState<Boolean>) {
        activity.storageHelper?.apply {

            val callBack = this.onFileSelected

            onFileSelected = { requestCode, files ->
                run {
                    onFileSelected = callBack
                    if (requestCode == DriverRequestCode) {
                        val file = files.firstOrNull()
                        var imported = false
                        file?.apply {
                            if (file.extension?.lowercase() != "zip") {
                                this@VulkanDriverViewModel.showImportFailed()
                                return@apply
                            }
                            val stream = file.openInputStream(storage.context)
                            if (stream == null) {
                                this@VulkanDriverViewModel.showImportFailed()
                            } else {
                                stream.use {
                                    val name = file.name?.removeSuffix("." + file.extension) ?: ""
                                    val driverFolder = ensureDriverPath()
                                    val extractionFolder = File(driverFolder.absolutePath + "/${name}")
                                    if (name.isBlank() || !this@VulkanDriverViewModel.ensureInside(driverFolder, extractionFolder)) {
                                        this@VulkanDriverViewModel.showImportFailed()
                                    } else {
                                        try {
                                            extractionFolder.deleteRecursively()
                                            extractionFolder.mkdirs()
                                            var entries = 0
                                            ZipInputStream(stream).use { zip ->
                                                var entry = zip.nextEntry
                                                while (entry != null) {
                                                    entries++
                                                    val dest = File(extractionFolder, entry.name)
                                                    if (!this@VulkanDriverViewModel.ensureInside(extractionFolder, dest)) {
                                                        zip.closeEntry()
                                                        entry = zip.nextEntry
                                                        continue
                                                    }

                                                    if (!entry.isDirectory) {
                                                        dest.parentFile?.mkdirs()
                                                        File(dest.absolutePath).delete()
                                                        val bos =
                                                            BufferedOutputStream(FileOutputStream(dest))
                                                        val bytesIn = ByteArray(4096)
                                                        var read: Int
                                                        while (zip.read(bytesIn)
                                                                .also { read = it } != -1
                                                        ) {
                                                            bos.write(bytesIn, 0, read)
                                                        }
                                                        bos.close()
                                                    } else {
                                                        dest.mkdirs()
                                                    }

                                                    entry = zip.nextEntry
                                                }
                                            }
                                            if (entries == 0 || !File(extractionFolder, "meta.json").exists()) {
                                                runCatching { extractionFolder.deleteRecursively() }
                                                this@VulkanDriverViewModel.showImportFailed()
                                            } else {
                                                imported = true
                                            }
                                        } catch (_: Throwable) {
                                            runCatching { extractionFolder.deleteRecursively() }
                                            this@VulkanDriverViewModel.showImportFailed()
                                        }
                                    }
                                }
                            }
                        }

                        if (imported) refresh.value = true
                    }
                }
            }
            openFilePicker(
                DriverRequestCode,
                filterMimeTypes = arrayOf("application/zip")
            )
        }
    }

    private fun showImportFailed() {
        Toast.makeText(activity, activity.getString(R.string.import_failed), Toast.LENGTH_LONG).show()
    }

    private fun ensureInside(base: File, child: File): Boolean =
        try {
            val basePath = base.canonicalPath
            val childPath = child.canonicalPath
            childPath.startsWith(basePath + File.separator)
        } catch (_: Throwable) { false }
}

data class DriverMetadata(
    var schemaVersion: Int = 0,
    var name: String = "",
    var description: String = "",
    var author: String = "",
    var packageVersion: String = "",
    var vendor: String = "",
    var driverVersion: String = "",
    var minApi: Int = 0,
    var libraryName: String = "",
    var driverPath: String = ""
)