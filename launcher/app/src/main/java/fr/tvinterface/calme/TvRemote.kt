package fr.tvinterface.calme

import android.content.Context
import dadb.AdbKeyPair
import dadb.Dadb
import java.io.File

/**
 * Talks to the TV (Fire OS) from the Freebox Pop over the network, through
 * ADB. The Pop cannot change the TV's input by itself (HDMI-CEC only lets it
 * claim its own input), so it asks the TV to.
 *
 * The first time, the TV shows "Autoriser le débogage ?": tick "Toujours
 * autoriser" and accept with the TV remote.
 */
class TvRemote(private val context: Context, private val host: String = TV_HOST) {

    /** The TV's inputs, each marked with whether something is plugged in. */
    fun sources(): List<TvSource> {
        val states = shell("dumpsys tv_input")
            .lineSequence()
            .mapNotNull { STATE.find(it) }
            .associate { it.groupValues[1] to (it.groupValues[2] == "0") }
        return TV_SOURCES.map { s -> s.copy(connected = s.inputId == null || states[s.inputId] == true) }
    }

    /** Shows [source] on the TV. */
    fun show(source: TvSource) {
        shell(source.command)
    }

    private fun shell(command: String): String = adbShell(context, host, command)

    private companion object {
        val STATE = Regex("""^\s*(\S+): info: TvInputInfo\{.*\}; state: (\d)""")
    }
}

/**
 * Runs [command] on another device of the home network through ADB over
 * TCP. Each device keeps its own key; the other device asks once to allow it.
 */
fun adbShell(context: Context, host: String, command: String): String {
    val private = File(context.filesDir, "adbkey")
    val public = File(context.filesDir, "adbkey.pub")
    if (!private.exists() || !public.exists()) AdbKeyPair.generate(private, public)
    val keys = AdbKeyPair.read(private, public)
    // Bounded waits: a connection left waiting for the other device's
    // approval must not hold up the next one.
    return Dadb.create(host, ADB_PORT, keys, connectTimeout = TIMEOUT_MS, socketTimeout = TIMEOUT_MS)
        .use { it.shell(command).allOutput }
}

private const val ADB_PORT = 5555
private const val TIMEOUT_MS = 8_000

/** The TV, at a fixed address on the home network (DHCP lease of the Freebox). */
const val TV_HOST = "192.168.1.165"

/**
 * One input of the TV. [inputId] is the TV's own id, used to tell whether
 * something is plugged in; the antenna has none and always counts as there.
 */
data class TvSource(val label: String, val command: String, val inputId: String?, val connected: Boolean = true)

private const val SWITCH =
    "am startservice -n com.amazon.tv.inputpreference.service/.KaminoInputSwitchService --ei inputType"
private const val HDMI = "com.mediatek.tvinput/.hdmi.HDMIInputService"

/**
 * HDMI 1 is the Pop itself, so it is not listed. Input types of Fire OS's
 * switch service: 3 is HDMI 2 (checked), 4 and 10 are HDMI 3 and 4 (from the
 * service's own list, not checked: nothing is plugged in there), 11 is AV.
 */
val TV_SOURCES = listOf(
    TvSource("Antenne", "am start -n com.amazon.tv.livetv/.DttIconWrapperActivity", null),
    TvSource("HDMI 2", "$SWITCH 3", "$HDMI/HW5"),
    TvSource("HDMI 3", "$SWITCH 4", "$HDMI/HW6"),
    TvSource("HDMI 4", "$SWITCH 10", "$HDMI/HW7"),
    TvSource("Prise AV", "$SWITCH 11", "com.mediatek.tvinput/.composite.CompositeInputService/HW1"),
)
