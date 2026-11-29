package com.example.domain

import com.example.data.local.CubeSessionEntity
import com.example.data.local.CubeSolveEntity

data class ImportedCsTimerSolve(
    val rawTimeMs: Long,
    val penalty: SolvePenalty,
    val scramble: String,
    val note: String,
    val createdAtMs: Long,
    val splitsMs: List<Long> = emptyList(),
)

data class ImportedCsTimerSession(
    val name: String,
    val puzzleType: PuzzleType,
    val solves: List<ImportedCsTimerSolve>,
)

data class CsTimerImportResult(
    val sessions: List<ImportedCsTimerSession>,
) {
    val totalSolves: Int get() = sessions.sumOf { it.solves.size }
}

object CsTimerCodec {

    fun toCsTimerScrambleType(puzzle: PuzzleType): String = when (puzzle) {
        PuzzleType.CUBE_3X3 -> "333"
        PuzzleType.CUBE_2X2 -> "222so"
        PuzzleType.CUBE_4X4 -> "444wca"
        PuzzleType.CUBE_5X5 -> "555wca"
        PuzzleType.CUBE_6X6 -> "666wca"
        PuzzleType.CUBE_7X7 -> "777wca"
        PuzzleType.CUBE_3X3_OH -> "333oh"
        PuzzleType.CUBE_3X3_BLD -> "333ni"
        PuzzleType.MEGAMINX -> "mgmp"
        PuzzleType.PYRAMINX -> "pyrso"
        PuzzleType.SKEWB -> "skbso"
        PuzzleType.SQUARE_1 -> "sqrs"
        PuzzleType.CLOCK -> "clkwca"
    }

    fun fromCsTimerScrambleType(scrType: String?): PuzzleType {
        val clean = scrType?.trim()?.lowercase().orEmpty()
        return when {
            clean == "222so" || clean.startsWith("222") -> PuzzleType.CUBE_2X2
            clean == "444wca" || clean.startsWith("444") -> PuzzleType.CUBE_4X4
            clean == "555wca" || clean.startsWith("555") -> PuzzleType.CUBE_5X5
            clean == "666wca" || clean.startsWith("666") -> PuzzleType.CUBE_6X6
            clean == "777wca" || clean.startsWith("777") -> PuzzleType.CUBE_7X7
            clean == "333oh" -> PuzzleType.CUBE_3X3_OH
            clean == "333ni" || clean == "333bld" -> PuzzleType.CUBE_3X3_BLD
            clean.startsWith("mgm") -> PuzzleType.MEGAMINX
            clean.startsWith("pyr") -> PuzzleType.PYRAMINX
            clean.startsWith("skb") -> PuzzleType.SKEWB
            clean.startsWith("sq") -> PuzzleType.SQUARE_1
            clean.startsWith("clk") -> PuzzleType.CLOCK
            else -> PuzzleType.CUBE_3X3
        }
    }

    /**
     * Exports sessions and solves in csTimer's native JSON backup format:
     * {
     *   "session1": [ [[penaltyCode, rawTimeMs, ...], scramble, comment, epochSeconds], ... ],
     *   "properties": { "sessionData": "{\"1\":{\"name\":...,\"opt\":{\"scrType\":...},\"rank\":1}}" }
     * }
     */
    fun exportSessions(
        sessions: List<CubeSessionEntity>,
        solvesBySession: Map<String, List<CubeSolveEntity>>,
    ): String {
        val sb = StringBuilder()
        sb.append('{')

        val sessionMetaEntries = mutableListOf<String>()
        sessions.forEachIndexed { idx, session ->
            val sessionNum = idx + 1
            val key = "session$sessionNum"
            if (idx > 0) sb.append(',')
            sb.append('"').append(escapeJson(key)).append("\":[")

            // csTimer stores solves chronologically oldest -> newest
            val chronoSolves = solvesBySession[session.id].orEmpty().sortedBy { it.createdAtMs }
            chronoSolves.forEachIndexed { sIdx, solve ->
                if (sIdx > 0) sb.append(',')
                val penCode = when (SolvePenalty.fromName(solve.penalty)) {
                    SolvePenalty.NONE -> 0
                    SolvePenalty.PLUS_TWO -> 2000
                    SolvePenalty.DNF -> -1
                }
                val rawMs = solve.rawTimeMs.coerceAtLeast(0L)
                val tsSec = (solve.createdAtMs / 1000L).coerceAtLeast(0L)
                sb.append("[[")
                sb.append(penCode).append(',').append(rawMs)
                // Preserve multiphase cumulative checkpoints if present (reverse order matches csTimer)
                val splits = solve.splitsMs
                if (splits.size > 1) {
                    var cumulative = 0L
                    val cumulatives = splits.dropLast(1).map {
                        cumulative += it
                        cumulative
                    }
                    cumulatives.reversed().forEach { cp ->
                        sb.append(',').append(cp)
                    }
                }
                sb.append("],")
                sb.append('"').append(escapeJson(solve.scramble)).append("\",")
                sb.append('"').append(escapeJson(solve.note)).append("\",")
                sb.append(tsSec)
                sb.append(']')
            }
            sb.append(']')

            val scrType = toCsTimerScrambleType(PuzzleType.fromName(session.puzzleType))
            val metaObj = buildString {
                append('"').append(sessionNum).append("\":{")
                append("\"name\":\"").append(escapeJson(session.name)).append("\",")
                append("\"opt\":{\"scrType\":\"").append(escapeJson(scrType)).append("\"},")
                append("\"rank\":").append(sessionNum)
                append('}')
            }
            sessionMetaEntries.add(metaObj)
        }

        if (sessions.isNotEmpty()) sb.append(',')
        val sessionDataStr = "{" + sessionMetaEntries.joinToString(",") + "}"
        sb.append("\"properties\":{\"sessionData\":\"")
        sb.append(escapeJson(sessionDataStr))
        sb.append("\"}")
        sb.append('}')
        return sb.toString()
    }

    fun importFromText(
        rawText: String,
        defaultSessionName: String = "csTimer Import",
        defaultPuzzle: PuzzleType = PuzzleType.CUBE_3X3,
    ): Result<CsTimerImportResult> = runCatching {
        val trimmed = rawText.trim().removePrefix("\uFEFF")
        require(trimmed.isNotEmpty()) { "Import file is empty" }

        if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            val parsed = MiniJsonParser(trimmed).parseValue()
            when (parsed) {
                is Map<*, *> -> importJsonObject(parsed, defaultSessionName, defaultPuzzle)
                is List<*> -> {
                    val solves = parseSolveList(parsed)
                    require(solves.isNotEmpty()) { "No valid solves found in JSON array" }
                    CsTimerImportResult(
                        listOf(
                            ImportedCsTimerSession(
                                name = defaultSessionName,
                                puzzleType = defaultPuzzle,
                                solves = solves,
                            )
                        )
                    )
                }
                else -> error("Unsupported csTimer JSON structure")
            }
        } else {
            importCsv(trimmed, defaultSessionName, defaultPuzzle)
        }
    }

    private fun importJsonObject(
        root: Map<*, *>,
        defaultSessionName: String,
        defaultPuzzle: PuzzleType,
    ): CsTimerImportResult {
        val sessionMetaMap = parseSessionDataMeta(root["properties"])
        val importedSessions = mutableListOf<ImportedCsTimerSession>()

        val sessionKeys = root.keys
            .filterIsInstance<String>()
            .filter { it.startsWith("session") && it.removePrefix("session").all(Char::isDigit) }
            .sortedBy { it.removePrefix("session").toIntOrNull() ?: Int.MAX_VALUE }

        sessionKeys.forEach { key ->
            val idxStr = key.removePrefix("session")
            val rawArray = root[key] as? List<*> ?: return@forEach
            val solves = parseSolveList(rawArray)
            if (solves.isEmpty()) return@forEach

            val meta = sessionMetaMap[idxStr]
            val name = meta?.first?.takeIf { it.isNotBlank() } ?: "$defaultSessionName $idxStr"
            val puzzle = meta?.second ?: defaultPuzzle
            importedSessions.add(
                ImportedCsTimerSession(
                    name = name,
                    puzzleType = puzzle,
                    solves = solves,
                )
            )
        }

        require(importedSessions.isNotEmpty()) {
            "No non-empty csTimer sessions found in file"
        }
        return CsTimerImportResult(importedSessions)
    }

    private fun parseSessionDataMeta(propertiesRaw: Any?): Map<String, Pair<String, PuzzleType>> {
        val props = propertiesRaw as? Map<*, *> ?: return emptyMap()
        val sessionDataVal = props["sessionData"] ?: return emptyMap()
        val sessionDataMap = when (sessionDataVal) {
            is String -> runCatching {
                MiniJsonParser(sessionDataVal).parseValue() as? Map<*, *>
            }.getOrNull()
            is Map<*, *> -> sessionDataVal
            else -> null
        } ?: return emptyMap()

        val result = mutableMapOf<String, Pair<String, PuzzleType>>()
        sessionDataMap.forEach { (k, v) ->
            val keyStr = k?.toString() ?: return@forEach
            val obj = v as? Map<*, *> ?: return@forEach
            val name = obj["name"]?.toString()?.trim().orEmpty()
            val opt = obj["opt"] as? Map<*, *>
            val scrType = opt?.get("scrType")?.toString()
            result[keyStr] = name to fromCsTimerScrambleType(scrType)
        }
        return result
    }

    private fun parseSolveList(rawList: List<*>): List<ImportedCsTimerSolve> {
        val out = mutableListOf<ImportedCsTimerSolve>()
        val baseFallback = System.currentTimeMillis() - rawList.size * 60_000L
        rawList.forEachIndexed { idx, entry ->
            val row = entry as? List<*> ?: return@forEachIndexed
            val timeArr = row.getOrNull(0) as? List<*> ?: return@forEachIndexed
            val penCode = (timeArr.getOrNull(0) as? Number)?.toInt() ?: 0
            val rawMs = (timeArr.getOrNull(1) as? Number)?.toLong()?.coerceAtLeast(0L) ?: return@forEachIndexed
            val penalty = when (penCode) {
                2000 -> SolvePenalty.PLUS_TWO
                -1 -> SolvePenalty.DNF
                else -> SolvePenalty.NONE
            }

            // Optional multiphase checkpoints [pen, totalMs, cp_k, ..., cp_1]
            val splitsMs = if (timeArr.size > 2 && rawMs > 0L) {
                val checkpoints = timeArr.drop(2)
                    .mapNotNull { (it as? Number)?.toLong() }
                    .filter { it in 1L until rawMs }
                    .sorted()
                if (checkpoints.isNotEmpty()) {
                    val deltas = mutableListOf<Long>()
                    var prev = 0L
                    checkpoints.forEach { cp ->
                        if (cp > prev) {
                            deltas.add(cp - prev)
                            prev = cp
                        }
                    }
                    if (rawMs > prev) deltas.add(rawMs - prev)
                    if (deltas.size > 1) deltas else emptyList()
                } else {
                    emptyList()
                }
            } else {
                emptyList()
            }

            val scramble = row.getOrNull(1)?.toString()?.trim().orEmpty()
            val note = row.getOrNull(2)?.toString()?.trim().orEmpty()
            val tsNum = (row.getOrNull(3) as? Number)?.toLong()
            val createdAtMs = when {
                tsNum == null || tsNum <= 0L -> baseFallback + idx * 1000L
                tsNum > 10_000_000_000L -> tsNum
                else -> tsNum * 1000L
            }

            out.add(
                ImportedCsTimerSolve(
                    rawTimeMs = rawMs,
                    penalty = penalty,
                    scramble = scramble,
                    note = note,
                    createdAtMs = createdAtMs,
                    splitsMs = splitsMs,
                )
            )
        }
        return out
    }

    private fun importCsv(
        csvText: String,
        defaultSessionName: String,
        defaultPuzzle: PuzzleType,
    ): CsTimerImportResult {
        val lines = csvText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        require(lines.isNotEmpty()) { "CSV contains no lines" }
        val delimiter = if (lines.first().count { it == ';' } >= lines.first().count { it == ',' }) ';' else ','
        val startIndex = if (lines.first().lowercase().contains("time") || lines.first().lowercase().startsWith("no.")) 1 else 0
        val solves = mutableListOf<ImportedCsTimerSolve>()
        val nowBase = System.currentTimeMillis() - lines.size * 1000L

        lines.drop(startIndex).forEachIndexed { idx, line ->
            val cols = parseCsvLine(line, delimiter)
            if (cols.size < 2) return@forEachIndexed
            val timeStr = cols[1].trim()
            val (rawMs, pen) = parseDisplayTime(timeStr) ?: return@forEachIndexed
            val note = cols.getOrNull(2)?.trim().orEmpty()
            val scramble = cols.getOrNull(3)?.trim().orEmpty()
            solves.add(
                ImportedCsTimerSolve(
                    rawTimeMs = rawMs,
                    penalty = pen,
                    scramble = scramble,
                    note = note,
                    createdAtMs = nowBase + idx * 1000L,
                )
            )
        }

        require(solves.isNotEmpty()) { "No valid solves found in csTimer CSV" }
        return CsTimerImportResult(
            listOf(
                ImportedCsTimerSession(
                    name = defaultSessionName,
                    puzzleType = defaultPuzzle,
                    solves = solves,
                )
            )
        )
    }

    private fun parseCsvLine(line: String, delimiter: Char): List<String> {
        val cols = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    cols.add(current.toString())
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        cols.add(current.toString())
        return cols
    }

    private fun parseDisplayTime(raw: String): Pair<Long, SolvePenalty>? {
        val clean = raw.trim()
        if (clean.isEmpty()) return null
        if (clean.equals("DNF", ignoreCase = true) || clean.startsWith("DNF(", ignoreCase = true)) {
            val inner = clean.substringAfter("(", "").substringBefore(")")
            val innerMs = parseSecondsOrMinutes(inner) ?: 0L
            return innerMs to SolvePenalty.DNF
        }
        val plusTwo = clean.endsWith("+")
        val numeric = clean.removeSuffix("+").trim()
        val ms = parseSecondsOrMinutes(numeric) ?: return null
        val rawMs = if (plusTwo) (ms - 2000L).coerceAtLeast(1L) else ms
        return rawMs to if (plusTwo) SolvePenalty.PLUS_TWO else SolvePenalty.NONE
    }

    private fun parseSecondsOrMinutes(str: String): Long? {
        if (str.isBlank()) return null
        return try {
            if (str.contains(":")) {
                val parts = str.split(":")
                if (parts.size != 2) return null
                val mins = parts[0].toLong()
                val secs = parts[1].toDouble()
                ((mins * 60.0 + secs) * 1000.0).toLong().coerceAtLeast(1L)
            } else {
                (str.toDouble() * 1000.0).toLong().coerceAtLeast(1L)
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun escapeJson(value: String): String = buildString(value.length + 8) {
        value.forEach { ch ->
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                else -> append(ch)
            }
        }
    }
}

private class MiniJsonParser(private val src: String) {
    private var pos = 0

    fun parseValue(): Any? {
        skipWhitespace()
        if (pos >= src.length) error("Unexpected end of JSON")
        return when (val ch = src[pos]) {
            '{' -> parseObject()
            '[' -> parseArray()
            '"' -> parseString()
            't', 'f' -> parseBoolean()
            'n' -> parseNull()
            '-', in '0'..'9' -> parseNumber()
            else -> error("Unexpected token '$ch' at $pos")
        }
    }

    private fun parseObject(): Map<String, Any?> {
        pos++ // '{'
        val map = LinkedHashMap<String, Any?>()
        skipWhitespace()
        if (pos < src.length && src[pos] == '}') {
            pos++
            return map
        }
        while (pos < src.length) {
            skipWhitespace()
            val key = parseString()
            skipWhitespace()
            require(pos < src.length && src[pos] == ':') { "Expected ':' after key at $pos" }
            pos++
            map[key] = parseValue()
            skipWhitespace()
            if (pos < src.length && src[pos] == ',') {
                pos++
            } else if (pos < src.length && src[pos] == '}') {
                pos++
                return map
            } else {
                error("Expected ',' or '}' at $pos")
            }
        }
        error("Unterminated JSON object")
    }

    private fun parseArray(): List<Any?> {
        pos++ // '['
        val list = ArrayList<Any?>()
        skipWhitespace()
        if (pos < src.length && src[pos] == ']') {
            pos++
            return list
        }
        while (pos < src.length) {
            list.add(parseValue())
            skipWhitespace()
            if (pos < src.length && src[pos] == ',') {
                pos++
            } else if (pos < src.length && src[pos] == ']') {
                pos++
                return list
            } else {
                error("Expected ',' or ']' at $pos")
            }
        }
        error("Unterminated JSON array")
    }

    private fun parseString(): String {
        require(pos < src.length && src[pos] == '"') { "Expected '\"' at $pos" }
        pos++
        val sb = StringBuilder()
        while (pos < src.length) {
            val ch = src[pos++]
            when (ch) {
                '"' -> return sb.toString()
                '\\' -> {
                    require(pos < src.length) { "Unterminated escape" }
                    when (val esc = src[pos++]) {
                        '"', '\\', '/' -> sb.append(esc)
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            require(pos + 4 <= src.length) { "Invalid unicode escape" }
                            val hex = src.substring(pos, pos + 4)
                            sb.append(hex.toInt(16).toChar())
                            pos += 4
                        }
                        else -> sb.append(esc)
                    }
                }
                else -> sb.append(ch)
            }
        }
        error("Unterminated JSON string")
    }

    private fun parseBoolean(): Boolean {
        return if (src.startsWith("true", pos)) {
            pos += 4
            true
        } else if (src.startsWith("false", pos)) {
            pos += 5
            false
        } else {
            error("Invalid boolean at $pos")
        }
    }

    private fun parseNull(): Any? {
        require(src.startsWith("null", pos)) { "Invalid null at $pos" }
        pos += 4
        return null
    }

    private fun parseNumber(): Number {
        val start = pos
        if (src[pos] == '-') pos++
        while (pos < src.length && src[pos].isDigit()) pos++
        var isDouble = false
        if (pos < src.length && src[pos] == '.') {
            isDouble = true
            pos++
            while (pos < src.length && src[pos].isDigit()) pos++
        }
        if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
            isDouble = true
            pos++
            if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
            while (pos < src.length && src[pos].isDigit()) pos++
        }
        val token = src.substring(start, pos)
        return if (isDouble) token.toDouble() else token.toLong()
    }

    private fun skipWhitespace() {
        while (pos < src.length && src[pos].isWhitespace()) pos++
    }
}
