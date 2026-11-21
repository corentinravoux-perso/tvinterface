package fr.tvinterface.calme

import java.time.LocalDateTime
import kotlin.random.Random

enum class Part { DAWN, DAY, DUSK, NIGHT }

enum class Season { SPRING, SUMMER, AUTUMN, WINTER }

/** A season at a part of the day. */
data class Scene(val season: Season, val part: Part)

/**
 * A photograph for one part of the day. [season] is set only for photos that
 * belong to one season (snow); the others serve all year.
 */
data class Photo(val slug: String, val place: String, val part: Part, val season: Season?) {
    val asset get() = "photos/$slug.webp"
}

/**
 * Hours (start of dawn, start of day, start of dusk, start of night) by month,
 * roughly following daylight in France.
 */
private fun boundaries(month: Int): IntArray = when (month) {
    11, 12, 1, 2 -> intArrayOf(7, 9, 17, 19)
    3, 4, 9, 10 -> intArrayOf(6, 8, 18, 20)
    else -> intArrayOf(5, 7, 20, 22)
}

/** Meteorological seasons: winter is December to February. */
private fun season(month: Int): Season = when (month) {
    3, 4, 5 -> Season.SPRING
    6, 7, 8 -> Season.SUMMER
    9, 10, 11 -> Season.AUTUMN
    else -> Season.WINTER
}

fun sceneAt(time: LocalDateTime): Scene {
    val (dawn, day, dusk, night) = boundaries(time.monthValue)
    val part = when (time.hour) {
        in dawn until day -> Part.DAWN
        in day until dusk -> Part.DAY
        in dusk until night -> Part.DUSK
        else -> Part.NIGHT
    }
    return Scene(season(time.monthValue), part)
}

/** Minutes each photo stays on screen. */
const val PHOTO_MINUTES = 3

/**
 * The photo for this moment: one that suits the part of the day, changing
 * every [PHOTO_MINUTES] minutes, in an order shuffled afresh each day.
 * Photos tied to a season only appear in that season.
 */
fun photoAt(time: LocalDateTime, photos: List<Photo> = PHOTOS): Photo {
    val scene = sceneAt(time)
    val parts = when (scene.part) {
        Part.NIGHT, Part.DUSK -> setOf(Part.DUSK, Part.NIGHT)
        Part.DAWN, Part.DAY -> setOf(Part.DAWN, Part.DAY)
    }
    val pool = photos.filter { it.part in parts && (it.season == null || it.season == scene.season) }
    val order = pool.shuffled(Random(time.year * 1000L + time.dayOfYear))
    val slot = (time.hour * 60 + time.minute) / PHOTO_MINUTES
    return order[slot % order.size]
}
