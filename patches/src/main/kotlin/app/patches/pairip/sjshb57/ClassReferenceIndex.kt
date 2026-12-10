package app.patches.pairip.sjshb57

/** 候选类型的反向引用索引。 */
internal class ClassReferenceIndex(
    private val incoming: Map<String, Set<String>>,
) {
    fun isReferencedOutside(type: String, ignoredTypes: Set<String>): Boolean =
        incoming[type]?.any { it != type && it !in ignoredTypes } == true

    /**
     * 逐步排除仍被外部引用的候选，直到剩余候选之间不存在悬空引用风险。
     * ignoredTypes 仅包含其他已确定删除的类型。
     */
    fun removableSubset(
        candidates: Set<String>,
        ignoredTypes: Set<String> = emptySet(),
    ): Set<String> {
        val remaining = candidates.toMutableSet()
        while (remaining.isNotEmpty()) {
            val ignored = ignoredTypes + remaining
            val blocked = remaining.filter { isReferencedOutside(it, ignored) }
            if (blocked.isEmpty()) break
            remaining.removeAll(blocked.toSet())
        }
        return remaining
    }
}
