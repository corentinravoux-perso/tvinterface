package fr.tvinterface.calme

/** What an entry on the home screen opens. */
sealed interface Target {
    /** An app, found by package name first, then by its label. The first package is its store page. */
    data class App(val packages: List<String>, val labelPattern: Regex) : Target

    data object Settings : Target

    /** The TV's own inputs (antenna, other HDMI ports), listed in place of the apps. */
    data object Sources : Target
}

/** [onNas]: the app reads from the NAS, which is switched on first if it is off. */
data class Entry(val label: String, val target: Target, val onNas: Boolean = false)

/** An app the TV can launch: package name and the label it shows. */
data class InstalledApp(val packageName: String, val label: String)

val ENTRIES = listOf(
    Entry("Free", Target.App(listOf("net.oqee.androidtv", "net.oqee.androidtv.amazon"), Regex("(?i)free tv|freebox|oqee"))),
    Entry("Netflix", Target.App(listOf("com.netflix.ninja"), Regex("(?i)^netflix"))),
    // Android TV (Freebox Pop) first; the Fire TV build of Prime only opens the Amazon home.
    Entry("Prime", Target.App(listOf("com.amazon.amazonvideo.livingroom", "com.amazon.avod"), Regex("(?i)prime video"))),
    Entry("TF1+", Target.App(listOf("fr.tf1.mytf1.free", "fr.tf1.mytf1"), Regex("(?i)^tf1"))),
    Entry("M6+", Target.App(listOf("fr.m6.m6replay.free", "fr.m6.m6replay"), Regex("(?i)^m6"))),
    Entry("YouTube", Target.App(listOf("com.google.android.youtube.tv"), Regex("(?i)^youtube$"))),
    // The films and series of the NAS.
    Entry("Jellyfin", Target.App(listOf("org.jellyfin.androidtv"), Regex("(?i)^jellyfin")), onNas = true),
    Entry("VLC", Target.App(listOf("org.videolan.vlc"), Regex("(?i)^vlc"))),
)

val SOURCES_ENTRY = Entry("Sources", Target.Sources)
val SETTINGS_ENTRY = Entry("Réglages", Target.Settings)

/** The installed package an app entry opens, or null if it is not installed. */
fun resolve(target: Target.App, installed: List<InstalledApp>): String? {
    val byPackage = installed.map { it.packageName }.toSet()
    target.packages.firstOrNull { it in byPackage }?.let { return it }
    return installed.firstOrNull { target.labelPattern.containsMatchIn(it.label) }?.packageName
}
