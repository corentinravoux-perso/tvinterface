package fr.tvinterface.calme

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SceneTest {
    private fun at(month: Int, hour: Int) = sceneAt(LocalDateTime.of(2026, month, 15, hour, 30)).part

    @Test
    fun winterEveningIsAlreadyDusk() {
        assertEquals(Part.DAY, at(11, 16))
        assertEquals(Part.DUSK, at(11, 17))
        assertEquals(Part.NIGHT, at(11, 19))
    }

    @Test
    fun summerEveningStaysLight() {
        assertEquals(Part.DAY, at(7, 19))
        assertEquals(Part.DUSK, at(7, 21))
        assertEquals(Part.NIGHT, at(7, 23))
    }

    @Test
    fun seasonsFollowTheMonth() {
        val s = { m: Int -> sceneAt(LocalDateTime.of(2026, m, 15, 12, 0)).season }
        assertEquals(Season.AUTUMN, s(10))
        assertEquals(Season.WINTER, s(12))
        assertEquals(Season.WINTER, s(2))
        assertEquals(Season.SPRING, s(3))
        assertEquals(Season.SUMMER, s(8))
    }

    @Test
    fun everyMomentHasAPhotoForItsLight() {
        for (month in 1..12) for (hour in 0..23) {
            val time = LocalDateTime.of(2026, month, 10, hour, 0)
            val part = photoAt(time).part
            when (sceneAt(time).part) {
                Part.NIGHT, Part.DUSK -> assertTrue(part == Part.DUSK || part == Part.NIGHT)
                else -> assertTrue(part == Part.DAY || part == Part.DAWN)
            }
        }
    }

    @Test
    fun seasonalPhotosStayInTheirSeason() {
        for (day in 1..30) for (minute in 0 until 60 step 3) {
            val season = photoAt(LocalDateTime.of(2026, 7, day, 12, minute)).season
            assertTrue(season == null || season == Season.SUMMER)
        }
    }

    @Test
    fun thePhotoChangesEveryThreeMinutes() {
        val a = photoAt(LocalDateTime.of(2026, 7, 10, 12, 0))
        assertEquals(a, photoAt(LocalDateTime.of(2026, 7, 10, 12, 2)))
        assertNotEquals(a, photoAt(LocalDateTime.of(2026, 7, 10, 12, 3)))
    }

    @Test
    fun earlyMorningIsNightThenDawn() {
        assertEquals(Part.NIGHT, at(1, 3))
        assertEquals(Part.DAWN, at(1, 7))
        assertEquals(Part.DAWN, at(6, 5))
    }
}

class ResolveTest {
    private val installed = listOf(
        InstalledApp("com.netflix.ninja", "Netflix"),
        InstalledApp("net.oqee.androidtv", "OQEE by Free"),
        InstalledApp("com.amazon.avod", "Prime Video"),
    )

    private fun app(label: String) = ENTRIES.first { it.label == label }.target as Target.App

    @Test
    fun packageNameWins() {
        assertEquals("com.netflix.ninja", resolve(app("Netflix"), installed))
    }

    @Test
    fun freeTvIsFoundByLabelWhenPackageDiffers() {
        assertEquals("net.oqee.androidtv", resolve(app("Free"), installed))
    }

    @Test
    fun missingAppResolvesToNull() {
        assertNull(resolve(app("VLC"), installed))
    }
}

class NasTest {
    @Test
    fun wakeSignalIsSixFfThenTheAddressSixteenTimes() {
        val p = wakePacket("6c:1f:f7:ab:5a:c1").map { it.toInt() and 0xff }
        assertEquals(102, p.size)
        assertTrue(p.take(6).all { it == 0xff })
        assertTrue(p.drop(6).chunked(6).all { it == listOf(0x6c, 0x1f, 0xf7, 0xab, 0x5a, 0xc1) })
    }
}
