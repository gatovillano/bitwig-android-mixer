package com.bitwig.androidmixer.network

import com.bitwig.androidmixer.model.DiscoveredHost
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.SocketTimeoutException

object LanDiscovery {
    private const val DISCOVERY_PORT = 8091
    private const val QUERY = "BITWIG_MIXER_DISCOVER"
    private const val PREFIX = "BITWIG_MIXER_HERE:"

    suspend fun discover(timeoutMs: Int = 900): List<DiscoveredHost> = withContext(Dispatchers.IO) {
        val found = linkedMapOf<String, DiscoveredHost>()
        var socket: DatagramSocket? = null
        try {
            socket = DatagramSocket().apply {
                broadcast = true
                soTimeout = 300
            }
            val payload = QUERY.toByteArray(Charsets.UTF_8)
            val broadcastAddr = InetAddress.getByName("255.255.255.255")
            socket.send(DatagramPacket(payload, payload.size, broadcastAddr, DISCOVERY_PORT))

            val deadline = System.currentTimeMillis() + timeoutMs
            val buf = ByteArray(512)
            while (System.currentTimeMillis() < deadline) {
                try {
                    val packet = DatagramPacket(buf, buf.size)
                    socket.receive(packet)
                    val msg = String(packet.data, 0, packet.length, Charsets.UTF_8).trim()
                    if (msg.startsWith(PREFIX)) {
                        val parts = msg.removePrefix(PREFIX).split(":", limit = 2)
                        val port = parts.getOrNull(0)?.toIntOrNull() ?: 8090
                        val name = parts.getOrNull(1)?.ifBlank { "Bitwig PC" } ?: "Bitwig PC"
                        val ip = packet.address.hostAddress ?: continue
                        found[ip] = DiscoveredHost(name = name, host = ip, port = port)
                    }
                } catch (_: SocketTimeoutException) {
                    // Keep listening until deadline
                }
            }
        } catch (_: Exception) {
        } finally {
            socket?.close()
        }
        found.values.toList()
    }
}
