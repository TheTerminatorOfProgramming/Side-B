package com.ttop.audiodeck.playback.cast

import android.content.Context
import android.net.Uri
import android.util.Log
import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.Collections
import java.util.LinkedHashMap
import java.util.UUID
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Lightweight local HTTP/1.1 media server used exclusively while casting local audio files
 * (`content://` or `file://`) to a Google Cast receiver on the same LAN.
 *
 * Supports HTTP Range requests (`206 Partial Content`) so Cast receivers can seek accurately,
 * and serves both audio streams (`/audio/<id>`) and embedded/provider artwork (`/art/<id>`).
 */
class LocalCastMediaServer(private val context: Context) {

    private data class ServedEntry(
        val uri: Uri,
        val mimeType: String
    )

    private val sessionToken = UUID.randomUUID().toString().replace("-", "").take(12)
    private val audioEntries = createBoundedEntryMap()
    private val artEntries = createBoundedEntryMap()

    @Volatile
    private var serverSocket: ServerSocket? = null

    @Volatile
    private var running = false

    private var acceptThread: Thread? = null
    private var workerPool: ExecutorService? = null

    @Synchronized
    fun ensureStarted(): Int {
        if (running && serverSocket != null && serverSocket?.isClosed == false) {
            return serverSocket!!.localPort
        }
        val socket = ServerSocket(0)
        serverSocket = socket
        running = true
        workerPool = Executors.newCachedThreadPool()
        acceptThread = Thread({
            while (running && !socket.isClosed) {
                try {
                    val client = socket.accept()
                    workerPool?.execute { handleClient(client) }
                } catch (_: Exception) {
                    if (!running) break
                }
            }
        }, "Side-B-CastServer").apply {
            isDaemon = true
            start()
        }
        Log.i(TAG, "Local Cast media server started on port ${socket.localPort}")
        return socket.localPort
    }

    @Synchronized
    fun stop() {
        running = false
        try {
            serverSocket?.close()
        } catch (_: Exception) {
        }
        serverSocket = null
        workerPool?.shutdownNow()
        workerPool = null
        acceptThread = null
        audioEntries.clear()
        artEntries.clear()
    }

    fun registerAudio(key: String, uri: Uri, mimeType: String): String? {
        val port = runCatching { ensureStarted() }.getOrNull() ?: return null
        val host = findLocalIpv4Address() ?: return null
        val safeKey = key.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        audioEntries[safeKey] = ServedEntry(uri, mimeType)
        return "http://$host:$port/$sessionToken/audio/$safeKey"
    }

    fun registerArtwork(key: String, uri: Uri, mimeType: String = "image/jpeg"): String? {
        val port = runCatching { ensureStarted() }.getOrNull() ?: return null
        val host = findLocalIpv4Address() ?: return null
        val safeKey = key.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        artEntries[safeKey] = ServedEntry(uri, mimeType)
        return "http://$host:$port/$sessionToken/art/$safeKey"
    }

    private fun handleClient(socket: Socket) {
        socket.use { client ->
            client.soTimeout = 15_000
            try {
                val reader = BufferedReader(InputStreamReader(client.getInputStream()))
                val requestLine = reader.readLine() ?: return
                val parts = requestLine.split(" ")
                if (parts.size < 2) return
                val method = parts[0].uppercase()
                val rawPath = parts[1].substringBefore("?")

                var rangeHeader: String? = null
                while (true) {
                    val headerLine = reader.readLine() ?: break
                    if (headerLine.isEmpty()) break
                    if (headerLine.startsWith("Range:", ignoreCase = true)) {
                        rangeHeader = headerLine.substringAfter(":").trim()
                    }
                }

                val out = client.getOutputStream()
                if (method == "OPTIONS") {
                    val corsPreflight = buildString {
                        append("HTTP/1.1 204 No Content\r\n")
                        append("Access-Control-Allow-Origin: *\r\n")
                        append("Access-Control-Allow-Methods: GET, HEAD, OPTIONS\r\n")
                        append("Access-Control-Allow-Headers: Range, Content-Type\r\n")
                        append("Content-Length: 0\r\n")
                        append("Connection: close\r\n\r\n")
                    }
                    out.write(corsPreflight.toByteArray(Charsets.UTF_8))
                    out.flush()
                    return
                }

                if (method != "GET" && method != "HEAD") {
                    writeSimpleResponse(out, 405, "Method Not Allowed")
                    return
                }

                val prefix = "/$sessionToken/"
                if (!rawPath.startsWith(prefix)) {
                    writeSimpleResponse(out, 404, "Not Found")
                    return
                }

                val relative = rawPath.removePrefix(prefix)
                val entry = when {
                    relative.startsWith("audio/") -> audioEntries[relative.removePrefix("audio/")]
                    relative.startsWith("art/") -> artEntries[relative.removePrefix("art/")]
                    else -> null
                }

                if (entry == null) {
                    writeSimpleResponse(out, 404, "Not Found")
                    return
                }

                serveContent(out, entry, method == "HEAD", rangeHeader)
            } catch (e: Exception) {
                Log.d(TAG, "Cast client connection ended: ${e.message}")
            }
        }
    }

    private fun serveContent(
        out: OutputStream,
        entry: ServedEntry,
        headOnly: Boolean,
        rangeHeader: String?
    ) {
        val resolver = context.contentResolver
        var afdOpened = false
        val totalLength = try {
            resolver.openAssetFileDescriptor(entry.uri, "r")?.use { afd ->
                afdOpened = true
                afd.length.takeIf { it >= 0 }
            } ?: -1L
        } catch (_: java.io.FileNotFoundException) {
            writeSimpleResponse(out, 404, "Not Found")
            return
        } catch (_: SecurityException) {
            writeSimpleResponse(out, 404, "Not Found")
            return
        } catch (_: Exception) {
            -1L
        }

        val (rangeStart, rangeEnd, isPartial) = parseRange(rangeHeader, totalLength)
        if (rangeStart == -2L) {
            val response = buildString {
                append("HTTP/1.1 416 Range Not Satisfiable\r\n")
                if (totalLength >= 0) {
                    append("Content-Range: bytes */$totalLength\r\n")
                }
                append("Content-Length: 0\r\n")
                append("Connection: close\r\n\r\n")
            }
            out.write(response.toByteArray(Charsets.UTF_8))
            out.flush()
            return
        }

        val rawStream = if (!headOnly) {
            runCatching { resolver.openInputStream(entry.uri) }.getOrNull() ?: run {
                writeSimpleResponse(out, 404, "Not Found")
                return
            }
        } else {
            if (!afdOpened) {
                val readable = runCatching {
                    resolver.openInputStream(entry.uri)?.use { true } ?: false
                }.getOrDefault(false)
                if (!readable) {
                    writeSimpleResponse(out, 404, "Not Found")
                    return
                }
            }
            null
        }

        val headers = StringBuilder()
        if (isPartial && totalLength > 0) {
            val contentLength = rangeEnd - rangeStart + 1
            headers.append("HTTP/1.1 206 Partial Content\r\n")
            headers.append("Content-Type: ${entry.mimeType}\r\n")
            headers.append("Accept-Ranges: bytes\r\n")
            headers.append("Content-Range: bytes $rangeStart-$rangeEnd/$totalLength\r\n")
            headers.append("Content-Length: $contentLength\r\n")
            headers.append("Access-Control-Allow-Origin: *\r\n")
            headers.append("Connection: close\r\n\r\n")
        } else {
            headers.append("HTTP/1.1 200 OK\r\n")
            headers.append("Content-Type: ${entry.mimeType}\r\n")
            if (totalLength > 0) {
                headers.append("Accept-Ranges: bytes\r\n")
                headers.append("Content-Length: $totalLength\r\n")
            }
            headers.append("Access-Control-Allow-Origin: *\r\n")
            headers.append("Connection: close\r\n\r\n")
        }

        if (rawStream == null) {
            out.write(headers.toString().toByteArray(Charsets.UTF_8))
            out.flush()
            return
        }

        rawStream.use { streamSource ->
            out.write(headers.toString().toByteArray(Charsets.UTF_8))
            out.flush()
            val stream = BufferedInputStream(streamSource, BUFFER_SIZE)
            if (isPartial && rangeStart > 0) {
                skipFully(stream, rangeStart)
            }
            val buffer = ByteArray(BUFFER_SIZE)
            var remaining = if (isPartial && totalLength > 0) (rangeEnd - rangeStart + 1) else Long.MAX_VALUE
            while (remaining > 0) {
                val toRead = minOf(buffer.size.toLong(), remaining).toInt()
                val read = stream.read(buffer, 0, toRead)
                if (read <= 0) break
                out.write(buffer, 0, read)
                if (remaining != Long.MAX_VALUE) {
                    remaining -= read
                }
            }
            out.flush()
        }
    }

    private fun parseRange(rangeHeader: String?, totalLength: Long): Triple<Long, Long, Boolean> {
        if (rangeHeader.isNullOrBlank() || totalLength <= 0 || !rangeHeader.startsWith("bytes=")) {
            return Triple(0L, (totalLength - 1).coerceAtLeast(0L), false)
        }
        val spec = rangeHeader.removePrefix("bytes=").substringBefore(",").trim()
        val dashIndex = spec.indexOf('-')
        if (dashIndex < 0) return Triple(0L, totalLength - 1, false)

        val startStr = spec.substring(0, dashIndex).trim()
        val endStr = spec.substring(dashIndex + 1).trim()
        val start = if (startStr.isEmpty()) {
            val suffix = endStr.toLongOrNull() ?: return Triple(-2L, 0L, false)
            (totalLength - suffix).coerceAtLeast(0L)
        } else {
            startStr.toLongOrNull() ?: return Triple(-2L, 0L, false)
        }
        val end = if (startStr.isEmpty() || endStr.isEmpty()) {
            totalLength - 1
        } else {
            (endStr.toLongOrNull() ?: (totalLength - 1)).coerceAtMost(totalLength - 1)
        }
        if (start < 0 || start > end || start >= totalLength) {
            return Triple(-2L, 0L, false)
        }
        return Triple(start, end, true)
    }

    private fun skipFully(stream: BufferedInputStream, bytesToSkip: Long) {
        var remaining = bytesToSkip
        val discard = ByteArray(8192)
        while (remaining > 0) {
            val skipped = stream.skip(remaining)
            if (skipped > 0) {
                remaining -= skipped
            } else {
                val read = stream.read(discard, 0, minOf(discard.size.toLong(), remaining).toInt())
                if (read <= 0) break
                remaining -= read
            }
        }
    }

    private fun writeSimpleResponse(out: OutputStream, statusCode: Int, statusText: String) {
        val response = "HTTP/1.1 $statusCode $statusText\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
        out.write(response.toByteArray(Charsets.UTF_8))
        out.flush()
    }

    private fun findLocalIpv4Address(): String? {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
            val candidates = mutableListOf<Pair<String, String>>()
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback || iface.isVirtual) continue
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                        val host = addr.hostAddress ?: continue
                        candidates.add(iface.name to host)
                    }
                }
            }
            selectCastIpv4Host(candidates)
        } catch (e: Exception) {
            Log.e(TAG, "Unable to resolve local IPv4 address for Cast", e)
            null
        }
    }

    private fun createBoundedEntryMap(): MutableMap<String, ServedEntry> =
        Collections.synchronizedMap(
            object : LinkedHashMap<String, ServedEntry>(32, 0.75f, true) {
                override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ServedEntry>?): Boolean {
                    return size > MAX_SERVED_ENTRIES
                }
            }
        )

    companion object {
        private const val TAG = "LocalCastMediaServer"
        private const val BUFFER_SIZE = 32 * 1024
        private const val MAX_SERVED_ENTRIES = 256

        private val EXCLUDED_INTERFACE_PREFIXES = listOf(
            "tun", "tap", "ppp", "wg", "ipsec", "rmnet", "ccmni", "v4-rmnet", "dummy", "p2p"
        )

        internal fun selectCastIpv4Host(candidates: List<Pair<String, String>>): String? {
            val lanCandidates = candidates.filter { (ifaceName, _) ->
                val lower = ifaceName.lowercase()
                EXCLUDED_INTERFACE_PREFIXES.none { lower.startsWith(it) }
            }
            return lanCandidates.firstOrNull { (name, _) ->
                name.startsWith("wlan", ignoreCase = true)
            }?.second
                ?: lanCandidates.firstOrNull { (name, _) ->
                    name.startsWith("eth", ignoreCase = true)
                }?.second
                ?: lanCandidates.firstOrNull()?.second
        }
    }
}
