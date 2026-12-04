package org.kenjinx.android.cheats

import android.app.Activity
import android.util.Log
import java.io.File
import java.nio.charset.Charset
import android.net.Uri
import android.provider.OpenableColumns
import android.content.Intent

data class CheatItem(val buildId: String, val name: String) {
    val key get() = name
}

/* -------- Build ID -------- */

private fun isHexChar(c: Char): Boolean = c.isDigit() || c.lowercaseChar() in 'a'..'f'

internal fun isBuildIdStem(stem: String): Boolean =
    stem.length == 16 && stem.all(::isHexChar)

// First word is exactly 8 hex chars.
private fun isCheatInstruction(text: String): Boolean {
    val first = text.trimStart().split(Regex("\\s+")).firstOrNull().orEmpty()
    return first.length == 8 && first.all(::isHexChar)
}

// A line that is, or comments out, a cheat instruction.
private fun isInstructionLikeLine(line: String): Boolean {
    val t = line.trim()
    if (t.isEmpty()) return false
    if (isCheatInstruction(t)) return true
    return t.startsWith(";") && isCheatInstruction(t.drop(1))
}

private fun isMasterCodesLine(line: String): Boolean =
    line.trim().equals("{master codes}", ignoreCase = true)

/* -------- Paths -------- */

private fun cheatsDirExternal(activity: Activity, titleId: String): File {
    val base = activity.getExternalFilesDir(null) // /storage/emulated/0/Android/data/<pkg>/files
    val contents = File(base, "mods/contents")
    // Match the title directory case-insensitively, mirroring the core lookup.
    val match = runCatching {
        contents.listFiles { f -> f.isDirectory && f.name.equals(titleId, ignoreCase = true) }?.firstOrNull()
    }.getOrNull()
    val titleDir = match ?: File(contents, titleId)
    return File(titleDir, "cheats")
}

private fun allCheatDirs(activity: Activity, titleId: String): List<File> {
    return listOf(cheatsDirExternal(activity, titleId))
        .filter { it.exists() && it.isDirectory }
}

/* -------- Parser -------- */

private fun parseCheatNames(text: String): List<String> {
    // Trim BOM, CRLF tolerant
    val clean = text.replace("\uFEFF", "")
    val names = mutableListOf<String>()
    var currentName: String? = null
    var currentIsMaster = false
    var sawDefaultInstruction = false

    fun flush() {
        val name = currentName ?: return
        if (!currentIsMaster && name.isNotEmpty()) names += name
        currentName = null
        currentIsMaster = false
    }

    for (raw in clean.lines()) {
        if (isSectionHeader(raw)) {
            flush()
            val name = sectionNameFromHeader(raw)
            currentName = name
            currentIsMaster = name.contains("master codes", ignoreCase = true)
        } else if (currentName == null) {
            // Loose instructions before any section belong to the default section.
            if (isInstructionLikeLine(raw)) sawDefaultInstruction = true
        } else {
            if (isMasterCodesLine(raw)) currentIsMaster = true
        }
    }
    flush()

    if (sawDefaultInstruction) names.add(0, "Default")
    return names
}

/* -------- Public: Loading Cheats -------- */

fun loadCheatsFromDisk(activity: Activity, titleId: String): List<CheatItem> {
    val dirs = allCheatDirs(activity, titleId)
    if (dirs.isEmpty()) {
        Log.d("CheatFs", "No cheat dirs for $titleId (checked external).")
        return emptyList()
    }

    val out = mutableListOf<CheatItem>()
    for (dir in dirs) {
        dir.listFiles { f -> f.isFile && f.name.endsWith(".txt", ignoreCase = true) }?.forEach { file ->
            val buildId = file.nameWithoutExtension
            if (isBuildIdStem(buildId)) {
                val text = runCatching { file.readText(Charset.forName("UTF-8")) }.getOrElse { "" }
                val names = parseCheatNames(text)
                if (names.isEmpty()) {
                    Log.w("CheatFs", "Cheat file ${file.name} for $titleId has no sections.")
                    out += CheatItem(buildId, buildId)
                } else {
                    names.forEach { nm ->
                        out += CheatItem(buildId, nm)
                    }
                }
            }
        }
    }

    return out
        .sortedWith(compareBy({ it.name.lowercase() }, { it.buildId.lowercase() }))
        .distinctBy { it.key.lowercase() }
}

/* -------- Public: Apply selection to disk IMMEDIATELY -------- */

fun applyCheatSelectionOnDisk(activity: Activity, titleId: String, enabledKeys: Set<String>): Boolean {
    // Rewrite every build-ID file, applying only the enabled set for that file.
    val dirs = allCheatDirs(activity, titleId)
    val allTxt = dirs.flatMap { d ->
        d.listFiles { f -> f.isFile && f.name.endsWith(".txt", ignoreCase = true) }?.toList() ?: emptyList()
    }.filter { isBuildIdStem(it.nameWithoutExtension) }
    if (allTxt.isEmpty()) {
        Log.d("CheatFs", "applyCheatSelectionOnDisk: no *.txt found for $titleId")
        return true
    }

    var ok = true
    val staged = mutableListOf<Pair<File, File>>()
    for (file in allTxt) {
        val buildId = file.nameWithoutExtension.lowercase()
        val read = runCatching { file.readText(Charset.forName("UTF-8")) }
        if (read.isFailure) {
            Log.w("CheatFs", "Failed to read ${file.absolutePath}: ${read.exceptionOrNull()?.message}")
            ok = false
            continue
        }
        val text = read.getOrNull().orEmpty()
        if (text.isEmpty()) continue

        val enabledSections = enabledSectionsForFile(enabledKeys, buildId)
        val rewritten = rewriteCheatFile(text, enabledSections)

        val tmp = File(file.parentFile, "${file.name}.tmp")
        runCatching {
            tmp.writeText(rewritten, Charset.forName("UTF-8"))
        }.onFailure {
            Log.w("CheatFs", "Failed to write ${tmp.absolutePath}: ${it.message}")
            ok = false
            continue
        }
        staged += tmp to file
    }
    if (!ok) {
        staged.forEach { (tmp, _) -> runCatching { tmp.delete() } }
        return false
    }
    for ((tmp, target) in staged) {
        if (!tmp.renameTo(target)) {
            Log.w("CheatFs", "Failed to rename ${tmp.absolutePath} to ${target.absolutePath}")
            ok = false
            break
        }
    }
    if (!ok) {
        staged.forEach { (tmp, _) -> runCatching { tmp.delete() } }
        return false
    }
    return ok
}

// Keys are section names, or legacy "<buildId>-<section name>" keys scoped to one file.
private fun enabledSectionsForFile(enabledKeys: Set<String>, buildId: String): Set<String> {
    val out = mutableSetOf<String>()
    for (key in enabledKeys) {
        val dash = key.indexOf('-')
        if (dash == 16 && isBuildIdStem(key.substring(0, 16))) {
            if (key.substring(0, 16).equals(buildId, ignoreCase = true)) {
                out += key.substring(17).trim().lowercase()
            }
        } else {
            out += key.trim().lowercase()
        }
    }
    return out
}

/* -------- Implementation: Apply selection (only ';' is treated as a comment) -------- */

private fun isSectionHeader(line: String): Boolean {
    val t = line.trim()
    return t.length > 2 && t.first() == '[' && t.endsWith(']')
}

private fun sectionNameFromHeader(line: String): String {
    val t = line.trim()
    return if (t.startsWith("[") && t.endsWith("]") && t.length > 2) t.substring(1, t.length - 1).trim() else ""
}

/**
 * Removes a leading comment character (';') + optional whitespace.
 * Only when the rest of the line is a cheat instruction; other ';' lines stay as-is.
 */
private fun uncommentOnce(raw: String): String {
    if (raw.isEmpty()) return raw
    val trimmed = raw.trimStart()
    if (!trimmed.startsWith(";")) return raw
    if (!isCheatInstruction(trimmed.drop(1))) return raw
    val leading = raw.substring(0, raw.length - trimmed.length)
    val rest = trimmed.drop(1).let { if (it.startsWith(" ")) it.drop(1) else it }
    return leading + rest
}

/**
 * Comment out the line if it doesn't already start with ';'.
 * Atmosphere uses ';', which is what we use exclusively.
 */
private fun commentOut(raw: String): String {
    val t = raw.trimStart()
    if (t.isEmpty()) return raw
    if (t.startsWith(";")) return raw
    return "; $raw"
}

// Utility functions: trim trailing blank lines / normalize headers
private fun trimTrailingBlankLines(lines: MutableList<String>) {
    while (lines.isNotEmpty() && lines.last().trim().isEmpty()) {
        lines.removeAt(lines.lastIndex)
    }
}

private fun joinHeaderBufferOnce(header: List<String>): String {
    // Header lines remain unchanged, but remove trailing blanks and add exactly one blank line afterwards
    val buf = header.toMutableList()
    trimTrailingBlankLines(buf)
    return if (buf.isEmpty()) "" else buf.joinToString("\n") + "\n\n"
}

/**
 * Rewrites the file:
 * - No markers are inserted.
 * - For each section, the body is commented out/uncommented according to its enabled/disabled status (enabledSections)
 * - Pure comment lines and empty lines are preserved.
 * - Exactly ONE blank line between sections, and exactly ONE newline at the end.
 */
private fun rewriteCheatFile(original: String, enabledSections: Set<String>): String {
    val lines = original.replace("\uFEFF", "").lines()

    val out = StringBuilder(original.length + 1024)

    var currentSection: String? = null
    val currentBlock = ArrayList<String>()
    var currentIsMaster = false
    val headerBuffer = ArrayList<String>()
    val defaultBlock = ArrayList<String>()
    var sawAnySection = false
    var sawDefaultInstruction = false
    var wroteAnySection = false

    fun writeBlock(block: List<String>, enabled: Boolean) {
        if (enabled) {
            for (l in block) out.append(uncommentOnce(l)).append('\n')
        } else {
            for (l in block) out.append(commentOut(l)).append('\n')
        }
    }

    // Loose instructions before any section belong to the default section.
    fun flushDefault() {
        if (defaultBlock.isEmpty()) return

        // Remove trailing blank lines in the block to prevent double spacing from occurring
        trimTrailingBlankLines(defaultBlock)

        val enabled = enabledSections.contains("default") || enabledSections.contains("<default>")
        writeBlock(defaultBlock, enabled)

        wroteAnySection = true
        defaultBlock.clear()
    }

    fun flushCurrent() {
        val sec = currentSection ?: return

        // Remove trailing blank lines in the block to prevent double spacing from occurring
        trimTrailingBlankLines(currentBlock)

        val enabled = enabledSections.contains(sec.lowercase())

        // Insert exactly one blank line between sections (but not before the first one)
        if (wroteAnySection) out.append('\n')

        out.append('[').append(sec).append(']').append('\n')

        if (currentIsMaster) {
            // Master codes stay as-is; they are not a toggleable cheat.
            for (l in currentBlock) out.append(l).append('\n')
        } else {
            writeBlock(currentBlock, enabled)
        }

        wroteAnySection = true
        currentSection = null
        currentBlock.clear()
        currentIsMaster = false
    }

    for (raw in lines) {
        if (isSectionHeader(raw)) {
            if (!sawAnySection) flushDefault()
            flushCurrent()
            val name = sectionNameFromHeader(raw)
            currentSection = name
            currentIsMaster = name.contains("master codes", ignoreCase = true)
            sawAnySection = true
            continue
        }

        if (!sawAnySection) {
            if (isInstructionLikeLine(raw)) {
                sawDefaultInstruction = true
                defaultBlock.add(raw)
            } else if (sawDefaultInstruction) {
                defaultBlock.add(raw)
            } else {
                headerBuffer.add(raw)
            }
        } else {
            if (isMasterCodesLine(raw)) currentIsMaster = true
            currentBlock.add(raw)
        }
    }
    flushCurrent()
    if (!sawAnySection) flushDefault()

    // Insert the header at the beginning (with exactly one blank line after it, if present)
    val headerText = joinHeaderBufferOnce(headerBuffer)
    if (headerText.isNotEmpty()) {
        out.insert(0, headerText)
    }

    // Global normalization: 3+ newlines -> 2, and exactly ONE '\n' at the end
    var result = out.toString()
        .replace(Regex("\n{3,}"), "\n\n") // no more than 1 blank line between sections
        .trimEnd() + "\n"                 // exactly one newline at the end

    return result
}
private fun cheatsDirPreferredForWrite(activity: Activity, titleId: String): File {
    val dir = cheatsDirExternal(activity, titleId)
    if (!dir.exists()) dir.mkdirs()
    return dir
}

private fun getDisplayName(activity: Activity, uri: Uri): String? {
    return runCatching {
        val cr = activity.contentResolver
        cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()
}

private fun buildIdFromContent(content: String): String? {
    val rx = Regex("""(?<![0-9A-Fa-f])BID:\s*([0-9A-Fa-f]{16})\b""", RegexOption.IGNORE_CASE)
    return rx.find(content)?.groupValues?.getOrNull(1)
}

/**
 * Imports a .txt file from a SAF URI into the title's cheats folder.
 * Returns the target file object if successful.
 */
fun importCheatTxt(activity: Activity, titleId: String, source: Uri): Result<File> {
    return runCatching {
        // Ensure read access is permanently secured, if necessary
        try {
            activity.contentResolver.takePersistableUriPermission(
                source,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Throwable) {}

        val targetDir = cheatsDirPreferredForWrite(activity, titleId)

        val bytes = activity.contentResolver.openInputStream(source).use { ins ->
            requireNotNull(ins) { "InputStream null" }
            ins.readBytes()
        }
        val content = runCatching { String(bytes, Charset.forName("UTF-8")) }.getOrElse { "" }

        // The file name must be a 16-hex build ID, or the build ID must be in the file.
        val displayStem = getDisplayName(activity, source)
            ?.substringBeforeLast(".")?.trim().orEmpty()
        val stem = if (isBuildIdStem(displayStem)) {
            displayStem
        } else {
            buildIdFromContent(content)
                ?: throw IllegalArgumentException("Cheat file name must be a 16-digit build ID, e.g. 96109F9C83B26235.txt")
        }

        // Only a file with at least one cheat section may replace the existing one.
        val hasSection = content.lines().any { isSectionHeader(it) }
        if (!hasSection && parseCheatNames(content).isEmpty()) {
            throw IllegalArgumentException("Cheat file contains no cheat sections.")
        }

        // Re-importing the same build ID replaces the file.
        val target = File(targetDir, "$stem.txt")
        if (target.exists()) {
            target.copyTo(File(targetDir, "$stem.txt.bak"), overwrite = true)
        }
        target.outputStream().use { outs ->
            outs.write(bytes)
        }

        // After import: immediate re-reading/normalization would be possible,
        // but we leave the file as delivered.
        target
    }
}
