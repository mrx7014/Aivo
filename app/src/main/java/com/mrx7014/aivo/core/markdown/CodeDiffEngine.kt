package com.mrx7014.aivo.core.markdown

enum class DiffLineKind {
    CONTEXT,
    ADDED,
    REMOVED
}

data class DiffLine(
    val kind: DiffLineKind,
    val oldLineNumber: Int?,
    val newLineNumber: Int?,
    val text: String
)

data class CodeDiffResult(
    val lines: List<DiffLine>,
    val addedCount: Int,
    val removedCount: Int,
    val unchangedCount: Int
) {
    val hasChanges: Boolean get() = addedCount > 0 || removedCount > 0
}

/**
 * Pure Kotlin line-level diff engine using LCS dynamic programming with a bounded
 * fallback for very large snippets so UI rendering stays responsive.
 */
object CodeDiffEngine {

    private const val MAX_DP_CELLS = 400_000

    fun diff(oldCode: String, newCode: String): CodeDiffResult {
        val oldLines = normalizeLines(oldCode)
        val newLines = normalizeLines(newCode)

        if (oldLines == newLines) {
            val unchanged = oldLines.mapIndexed { index, line ->
                DiffLine(
                    kind = DiffLineKind.CONTEXT,
                    oldLineNumber = index + 1,
                    newLineNumber = index + 1,
                    text = line
                )
            }
            return CodeDiffResult(
                lines = unchanged,
                addedCount = 0,
                removedCount = 0,
                unchangedCount = unchanged.size
            )
        }

        // Trim common prefix and suffix first to shrink DP table dramatically
        var prefix = 0
        val minSize = minOf(oldLines.size, newLines.size)
        while (prefix < minSize && oldLines[prefix] == newLines[prefix]) {
            prefix++
        }

        var suffix = 0
        while (suffix < (minSize - prefix) &&
            oldLines[oldLines.size - 1 - suffix] == newLines[newLines.size - 1 - suffix]
        ) {
            suffix++
        }

        val midOld = oldLines.subList(prefix, oldLines.size - suffix)
        val midNew = newLines.subList(prefix, newLines.size - suffix)

        val result = ArrayList<DiffLine>(oldLines.size + newLines.size)
        var added = 0
        var removed = 0
        var unchanged = 0

        for (i in 0 until prefix) {
            result.add(DiffLine(DiffLineKind.CONTEXT, i + 1, i + 1, oldLines[i]))
            unchanged++
        }

        val cells = midOld.size.toLong() * midNew.size.toLong()
        if (cells <= MAX_DP_CELLS) {
            val m = midOld.size
            val n = midNew.size
            val dp = Array(m + 1) { IntArray(n + 1) }
            for (i in m - 1 downTo 0) {
                for (j in n - 1 downTo 0) {
                    dp[i][j] = if (midOld[i] == midNew[j]) {
                        dp[i + 1][j + 1] + 1
                    } else {
                        maxOf(dp[i + 1][j], dp[i][j + 1])
                    }
                }
            }
            var i = 0
            var j = 0
            while (i < m && j < n) {
                when {
                    midOld[i] == midNew[j] -> {
                        result.add(
                            DiffLine(
                                kind = DiffLineKind.CONTEXT,
                                oldLineNumber = prefix + i + 1,
                                newLineNumber = prefix + j + 1,
                                text = midOld[i]
                            )
                        )
                        unchanged++
                        i++
                        j++
                    }
                    dp[i + 1][j] >= dp[i][j + 1] -> {
                        result.add(
                            DiffLine(
                                kind = DiffLineKind.REMOVED,
                                oldLineNumber = prefix + i + 1,
                                newLineNumber = null,
                                text = midOld[i]
                            )
                        )
                        removed++
                        i++
                    }
                    else -> {
                        result.add(
                            DiffLine(
                                kind = DiffLineKind.ADDED,
                                oldLineNumber = null,
                                newLineNumber = prefix + j + 1,
                                text = midNew[j]
                            )
                        )
                        added++
                        j++
                    }
                }
            }
            while (i < m) {
                result.add(DiffLine(DiffLineKind.REMOVED, prefix + i + 1, null, midOld[i]))
                removed++
                i++
            }
            while (j < n) {
                result.add(DiffLine(DiffLineKind.ADDED, null, prefix + j + 1, midNew[j]))
                added++
                j++
            }
        } else {
            // Bounded fallback for gigantic inputs: show removed block then added block
            midOld.forEachIndexed { idx, line ->
                result.add(DiffLine(DiffLineKind.REMOVED, prefix + idx + 1, null, line))
                removed++
            }
            midNew.forEachIndexed { idx, line ->
                result.add(DiffLine(DiffLineKind.ADDED, null, prefix + idx + 1, line))
                added++
            }
        }

        val oldTailStart = oldLines.size - suffix
        val newTailStart = newLines.size - suffix
        for (k in 0 until suffix) {
            result.add(
                DiffLine(
                    kind = DiffLineKind.CONTEXT,
                    oldLineNumber = oldTailStart + k + 1,
                    newLineNumber = newTailStart + k + 1,
                    text = oldLines[oldTailStart + k]
                )
            )
            unchanged++
        }

        return CodeDiffResult(
            lines = result,
            addedCount = added,
            removedCount = removed,
            unchangedCount = unchanged
        )
    }

    private fun normalizeLines(code: String): List<String> {
        if (code.isEmpty()) return emptyList()
        return code.replace("\r\n", "\n").replace('\r', '\n').split('\n')
    }
}
