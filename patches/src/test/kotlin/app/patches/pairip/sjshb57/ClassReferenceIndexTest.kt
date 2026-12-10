package app.patches.pairip.sjshb57

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ClassReferenceIndexTest {
    @Test
    fun emptyCandidates() {
        assertEquals(emptySet(), ClassReferenceIndex(emptyMap()).removableSubset(emptySet()))
    }

    @Test
    fun selfReferenceDoesNotPreventRemoval() {
        val index = ClassReferenceIndex(mapOf("A" to setOf("A")))
        assertFalse(index.isReferencedOutside("A", emptySet()))
        assertEquals(setOf("A"), index.removableSubset(setOf("A")))
    }

    @Test
    fun mutuallyReferencingCandidatesCanBeRemovedTogether() {
        val index = ClassReferenceIndex(mapOf("A" to setOf("B"), "B" to setOf("A")))
        assertEquals(setOf("A", "B"), index.removableSubset(setOf("A", "B")))
    }

    @Test
    fun retainedCandidateAlsoRetainsItsDependencies() {
        val index = ClassReferenceIndex(
            mapOf("A" to setOf("External"), "B" to setOf("A"), "C" to setOf("B")),
        )
        assertEquals(setOf("D"), index.removableSubset(setOf("A", "B", "C", "D")))
    }

    @Test
    fun referencesFromAlreadyRemovedClassesAreIgnored() {
        val index = ClassReferenceIndex(mapOf("A" to setOf("Removed")))
        assertTrue(index.isReferencedOutside("A", emptySet()))
        assertEquals(setOf("A"), index.removableSubset(setOf("A"), setOf("Removed")))
    }
}
