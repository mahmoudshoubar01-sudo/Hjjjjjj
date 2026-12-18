package com.example.system

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class RemoteVmProbeResult(
    val reachable: Boolean,
    val statusCode: Int,
    val latencyMs: Long,
    val message: String
)

enum class StreamConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    ERROR
}

data class RemoteStreamUiState(
    val state: StreamConnectionState = StreamConnectionState.DISCONNECTED,
    val statusMessage: String = "Not connected",
    val frameBitmap: Bitmap? = null,
    val framesReceived: Long = 0L,
    val inputEventsSent: Long = 0L,
    val resolutionLabel: String = ""
)

/**
 * Real OkHttp HTTPS + WebSocket client for connecting to a user-hosted Android 17 cloud VM
 * (Cuttlefish / QEMU / Redroid gateway):
 *   - GET  https://<host>/health       -> HTTP 200 readiness check
 *   - WSS  wss://<host>/stream         -> Binary JPEG/PNG/WebP video frames -> Bitmap
 *   - SEND JSON text frames over WSS   -> Touch (down/move/up/tap normalized 0..1) and nav keys
 *
 * Never fabricates frames or simulates a fake guest stream when offline or unreachable.
 */
class RemoteVmClient {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .pingInterval(20, TimeUnit.SECONDS)
        .build()

    private val _streamState = MutableStateFlow(RemoteStreamUiState())
    val streamState: StateFlow<RemoteStreamUiState> = _streamState.asStateFlow()

    private var activeSocket: WebSocket? = null

    suspend fun probeHealth(baseUrl: String, bearerToken: String): RemoteVmProbeResult =
        withContext(Dispatchers.IO) {
            val normalized = baseUrl.trim().trimEnd('/')
            if (normalized.isEmpty()) {
                return@withContext RemoteVmProbeResult(
                    reachable = false,
                    statusCode = 0,
                    latencyMs = 0,
                    message = "No cloud VM endpoint configured."
                )
            }
            if (!normalized.startsWith("https://")) {
                return@withContext RemoteVmProbeResult(
                    reachable = false,
                    statusCode = 0,
                    latencyMs = 0,
                    message = "Use an https:// gateway URL for encrypted VM streaming."
                )
            }

            val start = System.currentTimeMillis()
            val reqBuilder = Request.Builder().url("$normalized/health")
            if (bearerToken.isNotBlank()) {
                reqBuilder.addHeader("Authorization", "Bearer $bearerToken")
            }

            try {
                httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                    val elapsed = System.currentTimeMillis() - start
                    RemoteVmProbeResult(
                        reachable = resp.isSuccessful,
                        statusCode = resp.code,
                        latencyMs = elapsed,
                        message = if (resp.isSuccessful) {
                            "Remote VM gateway responded (${resp.code}) in ${elapsed}ms."
                        } else {
                            "Gateway returned HTTP ${resp.code}. Verify server path and auth token."
                        }
                    )
                }
            } catch (e: Exception) {
                RemoteVmProbeResult(
                    reachable = false,
                    statusCode = 0,
                    latencyMs = System.currentTimeMillis() - start,
                    message = "Connection failed: ${e.message ?: "Host unreachable"}"
                )
            }
        }

    fun connectStream(baseUrl: String, bearerToken: String) {
        disconnectStream()
        val normalized = baseUrl.trim().trimEnd('/')
        if (!normalized.startsWith("https://")) {
            _streamState.value = RemoteStreamUiState(
                state = StreamConnectionState.ERROR,
                statusMessage = "Stream requires an https:// gateway URL (upgraded to wss://)."
            )
            return
        }
        val wsUrl = normalized.replaceFirst("https://", "wss://") + "/stream"
        _streamState.value = RemoteStreamUiState(
            state = StreamConnectionState.CONNECTING,
            statusMessage = "Connecting to $wsUrl…"
        )

        val reqBuilder = Request.Builder().url(wsUrl)
        if (bearerToken.isNotBlank()) {
            reqBuilder.addHeader("Authorization", "Bearer $bearerToken")
        }

        activeSocket = httpClient.newWebSocket(reqBuilder.build(), object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                _streamState.value = _streamState.value.copy(
                    state = StreamConnectionState.CONNECTED,
                    statusMessage = "Connected • Waiting for guest frames"
                )
            }

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                val arr = bytes.toByteArray()
                val bmp = BitmapFactory.decodeByteArray(arr, 0, arr.size)
                if (bmp != null) {
                    val cur = _streamState.value
                    _streamState.value = cur.copy(
                        state = StreamConnectionState.CONNECTED,
                        frameBitmap = bmp,
                        framesReceived = cur.framesReceived + 1,
                        resolutionLabel = "${bmp.width}×${bmp.height}",
                        statusMessage = "Streaming live (${bmp.width}×${bmp.height})"
                    )
                }
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                _streamState.value = _streamState.value.copy(
                    statusMessage = text.take(120)
                )
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                _streamState.value = _streamState.value.copy(
                    state = StreamConnectionState.ERROR,
                    statusMessage = "Stream error: ${t.message ?: "Connection dropped"}"
                )
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                _streamState.value = _streamState.value.copy(
                    state = StreamConnectionState.DISCONNECTED,
                    statusMessage = "Disconnected ($code)"
                )
            }
        })
    }

    fun sendTouchEvent(action: String, normX: Float, normY: Float): Boolean {
        val ws = activeSocket ?: return false
        val payload = JSONObject().apply {
            put("type", "touch")
            put("action", action) // "down", "move", "up", "tap"
            put("x", normX.coerceIn(0f, 1f).toDouble())
            put("y", normY.coerceIn(0f, 1f).toDouble())
            put("ts", System.currentTimeMillis())
        }.toString()
        val sent = ws.send(payload)
        if (sent) {
            val cur = _streamState.value
            _streamState.value = cur.copy(inputEventsSent = cur.inputEventsSent + 1)
        }
        return sent
    }

    fun sendNavKey(key: String): Boolean {
        val ws = activeSocket ?: return false
        val payload = JSONObject().apply {
            put("type", "key")
            put("key", key) // "BACK", "HOME", "RECENTS", "POWER"
            put("ts", System.currentTimeMillis())
        }.toString()
        val sent = ws.send(payload)
        if (sent) {
            val cur = _streamState.value
            _streamState.value = cur.copy(inputEventsSent = cur.inputEventsSent + 1)
        }
        return sent
    }

    fun disconnectStream() {
        runCatching { activeSocket?.close(1000, "Client closed") }
        activeSocket = null
        _streamState.value = RemoteStreamUiState(
            state = StreamConnectionState.DISCONNECTED,
            statusMessage = "Not connected"
        )
    }
}
