package io.github.swopnil.birthmark.core.update

internal fun compareVersions(left: String, right: String): Int {
    val leftParts = parseVersion(left)
    val rightParts = parseVersion(right)
    val coreResult = compareNumericParts(leftParts.core, rightParts.core)
    if (coreResult != 0) return coreResult

    return when {
        leftParts.preRelease == null && rightParts.preRelease == null -> 0
        leftParts.preRelease == null -> 1
        rightParts.preRelease == null -> -1
        else -> comparePreRelease(leftParts.preRelease, rightParts.preRelease)
    }
}

private data class ParsedVersion(
    val core: List<Int>,
    val preRelease: String?,
)

private fun parseVersion(raw: String): ParsedVersion {
    val normalized = raw.trim().removePrefix("v")
    val separator = normalized.indexOf('-')
    val core = if (separator >= 0) normalized.substring(0, separator) else normalized
    val preRelease = if (separator >= 0) {
        normalized.substring(separator + 1).takeIf { it.isNotBlank() }
    } else {
        null
    }
    return ParsedVersion(
        core = core.split('.').map { part ->
            part.takeWhile(Char::isDigit).toIntOrNull() ?: 0
        },
        preRelease = preRelease,
    )
}

private fun compareNumericParts(left: List<Int>, right: List<Int>): Int {
    val size = maxOf(left.size, right.size)
    repeat(size) { index ->
        val result = (left.getOrNull(index) ?: 0).compareTo(right.getOrNull(index) ?: 0)
        if (result != 0) return result
    }
    return 0
}

private fun comparePreRelease(left: String, right: String): Int {
    val leftParts = left.split('.')
    val rightParts = right.split('.')
    val size = maxOf(leftParts.size, rightParts.size)
    repeat(size) { index ->
        val leftPart = leftParts.getOrNull(index).orEmpty()
        val rightPart = rightParts.getOrNull(index).orEmpty()
        if (leftPart == rightPart) return@repeat

        val leftNumber = leftPart.toIntOrNull()
        val rightNumber = rightPart.toIntOrNull()
        return when {
            leftNumber != null && rightNumber != null -> leftNumber.compareTo(rightNumber)
            leftNumber != null -> -1
            rightNumber != null -> 1
            else -> leftPart.compareTo(rightPart)
        }
    }
    return 0
}
