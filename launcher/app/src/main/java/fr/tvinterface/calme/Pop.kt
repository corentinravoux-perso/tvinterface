package fr.tvinterface.calme

import android.content.Context
import android.content.Intent
import android.util.Log
import kotlin.concurrent.thread

/**
 * The TV (Fire OS) only shows the Freebox Pop, plugged into HDMI 1.
 *
 * Fire OS keeps its input player to system apps, but the service behind the
 * remote's input keys is open to any app: input type 2 is HDMI 1. The real
 * player then runs, so the picture and HDMI-CEC behave as on a plain TV.
 */
private const val INPUTS = "com.amazon.tv.inputpreference.service"
private const val INPUT_SWITCH = "$INPUTS.KaminoInputSwitchService"
private const val HDMI_1 = 2

/** The Freebox Pop, at a fixed address on the home network. */
const val POP_HOST = "192.168.1.155"

/**
 * Brings the Pop back to Calme, then puts the TV on the Pop. The Pop is told
 * over the network (ADB) to press its own Home key, so the TV lands on Calme
 * rather than on the app the Pop had open.
 */
fun showCalme(context: Context) {
    val app = context.applicationContext
    thread(name = "pop-home") {
        runCatching { adbShell(app, POP_HOST, "input keyevent KEYCODE_HOME") }
            .onFailure { Log.w("Calme", "Pop unreachable", it) }
    }
    showPop(context)
}

/** True on the TV, false on the Freebox Pop. */
fun isFireTv(context: Context): Boolean =
    runCatching { context.packageManager.getPackageInfo(INPUTS, 0) }.isSuccess

/** Switches the TV to the Freebox Pop. Returns false if Fire OS refused. */
fun showPop(context: Context): Boolean = runCatching {
    context.startService(Intent().setClassName(INPUTS, INPUT_SWITCH).putExtra("inputType", HDMI_1)) != null
}.getOrDefault(false)
