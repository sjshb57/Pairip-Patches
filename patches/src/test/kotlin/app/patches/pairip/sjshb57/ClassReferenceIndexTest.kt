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

    @Test
    fun deferredCandidatesCanBeRemovedAfterTheirExternalReferencesDisappear() {
        val helpers = setOf("Helper")
        val holders = setOf("HolderA", "HolderB")
        val candidates = helpers + holders
        val initial = ClassReferenceIndex(
            mapOf("HolderA" to setOf("RestoreSource"), "HolderB" to setOf("HolderA")),
        )
        val removed = initial.removableSubset(candidates)
        assertEquals(helpers, removed)

        val pending = candidates - removed
        val final = ClassReferenceIndex(mapOf("HolderB" to setOf("HolderA")))
        assertEquals(holders, final.removableSubset(pending))
    }

    @Test
    fun deferredCandidatesRemainWhenTheirExternalReferencesSurvive() {
        val candidates = setOf("Helper", "Holder")
        val index = ClassReferenceIndex(mapOf("Holder" to setOf("External")))
        val removed = index.removableSubset(candidates)
        assertEquals(setOf("Helper"), removed)
        assertEquals(emptySet(), index.removableSubset(candidates - removed))
    }
}
