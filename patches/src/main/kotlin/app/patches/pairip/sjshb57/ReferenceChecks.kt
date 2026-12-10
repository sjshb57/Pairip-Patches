package app.patches.pairip.sjshb57

/**
 * 逐步排除仍被外部引用的候选类，避免保留下来的候选类引用已删除的类。
 * ignoredTypes 仅包含已确定要删除的其他类。
 */
internal fun unreferencedClassSubset(
    candidates: Set<String>,
    ignoredTypes: Set<String> = emptySet(),
): Set<String> {
    val remaining = candidates.toMutableSet()
    while (remaining.isNotEmpty()) {
        val ignored = ignoredTypes + remaining
        val referenced = remaining.filter {
            isReferencedOutside(it, ignored, includePairipClasses = true)
        }
        if (referenced.isEmpty()) break
        remaining.removeAll(referenced.toSet())
    }
    return remaining
}
