package fr.tvinterface.calme

import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** The NAS, at a fixed address on the home network, and its network card. */
private const val NAS_HOST = "192.168.1.105"
private const val NAS_BROADCAST = "192.168.1.255"
private const val NAS_MAC = "6c:1f:f7:ab:5a:c1"
private const val JELLYFIN_PORT = 8096
private const val WAKE_PORT = 9

private const val ANSWER_MS = 800
private const val SIGNAL_EVERY_MS = 3_000L

/** Longest wait for a NAS that was off; it usually takes about a minute. */
private const val WAKE_LIMIT_MS = 240_000L

/**
 * True once Jellyfin itself is ready. Its port opens a little earlier, on a
 * "starting" page that the TV app would take for an error.
 */
suspend fun jellyfinReady(): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        Socket().use { s ->
            s.connect(InetSocketAddress(NAS_HOST, JELLYFIN_PORT), ANSWER_MS)
            s.soTimeout = ANSWER_MS
            s.getOutputStream().write("GET /health HTTP/1.0\r\nHost: $NAS_HOST\r\n\r\n".toByteArray())
            s.getInputStream().bufferedReader().readLine().orEmpty().contains(" 200")
        }
    }.getOrDefault(false)
}

/** Switches the NAS on and waits for Jellyfin. False if it never answered. */
suspend fun wakeJellyfin(): Boolean = withTimeoutOrNull(WAKE_LIMIT_MS) {
    // Repeated: a NAS that is still switching off misses the first signals.
    while (!jellyfinReady()) {
        withContext(Dispatchers.IO) { runCatching { sendWakeSignal() } }
        delay(SIGNAL_EVERY_MS)
    }
    true
} ?: false

private fun sendWakeSignal() {
    val packet = wakePacket(NAS_MAC)
    DatagramSocket().use { s ->
        s.broadcast = true
        s.send(DatagramPacket(packet, packet.size, InetAddress.getByName(NAS_BROADCAST), WAKE_PORT))
    }
}

/** The Wake on LAN signal: six 0xff bytes, then the card's address sixteen times. */
fun wakePacket(mac: String): ByteArray {
    val card = mac.split(":").map { it.toInt(16).toByte() }.toByteArray()
    return ByteArray(6) { -1 } + ByteArray(16 * card.size) { card[it % card.size] }
}
