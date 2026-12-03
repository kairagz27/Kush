package kz.kush

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LocalProfileTest {
    @Test fun namesAndOptionalNotesRoundTripAcrossLanguagesAndDelimiters() {
        val profile = LocalProfile("Ағзам", 19, ProfileGoal.STRENGTH, "10% | 140 кг\nСынақ %0A")
        assertEquals(profile, readLocalProfile(serializeLocalProfile(profile)))
    }
    @Test fun optionalAgeRoundTrips() {
        val profile = LocalProfile("Ағзам", null, ProfileGoal.MUSCLE)
        assertEquals(profile, readLocalProfile(serializeLocalProfile(profile)))
    }
    @Test fun malformedOrOutOfRangeProfileDoesNotLoad() {
        assertNull(readLocalProfile(""))
        assertNull(readLocalProfile("KUSH-P0|Ағзам|19|STRENGTH|"))
        assertNull(readLocalProfile("KUSH-P1|123|19|STRENGTH|"))
        assertNull(readLocalProfile("KUSH-P1|Ағзам|12|STRENGTH|"))
        assertNull(readLocalProfile("KUSH-P1|Agzam|121|STRENGTH|"))
        assertNull(readLocalProfile("KUSH-P1|Agzam|19|FUTURE|"))
    }

    @Test fun upgradesOriginalProfileWithoutLosingNameAgeGoalOrNote() {
        val original = readLocalProfile("KUSH-P1|Ағзам Қайырбек|19|STRENGTH|Мақсат%7C140 кг")!!
        assertEquals("Ағзам Қайырбек", original.displayName)
        assertEquals(19, original.age)
        assertEquals(ProfileGoal.STRENGTH, original.goal)
        assertEquals("Мақсат|140 кг", original.note)
        val serialized = serializeLocalProfile(original)
        assertTrue(serialized.startsWith("KUSH-P2|"))
        assertEquals(original, readLocalProfile(serialized))
    }

    @Test fun optionalProfileFieldsRoundTripAndCanBeRemoved() {
        val added = LocalProfile("Мария", null, ProfileGoal.OTHER, "Lift 10%\nNew goal",
            lastName = "Каирбек", weightKg = 67.25, avatar = "/9j/2Q==", sex = ProfileSex.FEMALE)
        assertEquals("Мария Каирбек", added.displayName)
        assertEquals(added, readLocalProfile(serializeLocalProfile(added)))
        val removed = added.copy(lastName = "", weightKg = null, avatar = null, sex = null)
        assertEquals(removed, readLocalProfile(serializeLocalProfile(removed)))
    }

    @Test fun validatesDecimalAndBoundsWithoutRequiringWeight() {
        assertEquals(67.25, parseProfileWeight("67,25"))
        assertEquals(20.0, parseProfileWeight("20"))
        assertEquals(500.0, parseProfileWeight("500.00"))
        listOf("", "19.99", "500,01", "NaN", "Infinity", "6E1", "67,255", "-85", "1.2.3").forEach {
            assertNull(parseProfileWeight(it))
        }
    }

    @Test fun damagedOptionalPhotoOrWeightDoesNotLoseLegacyPersonalDetails() {
        val recovered = readLocalProfile("KUSH-P2|Agzam|19|MUSCLE|Lift more|Kairbek|NaN|broken!")!!
        assertEquals("Agzam Kairbek", recovered.displayName)
        assertEquals("Lift more", recovered.note)
        assertNull(recovered.avatar)
        assertNull(recovered.weightKg)
    }
}
