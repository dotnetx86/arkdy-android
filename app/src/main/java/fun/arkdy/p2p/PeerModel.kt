package `fun`.arkdy.p2p

import android.app.Application
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import bridge.Bridge
import bridge.Node
import bridge.Listener
import java.util.concurrent.Executors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ChatMessage(val text: String, val mine: Boolean, val failed: Boolean = false)

data class PeerState(
    val relay: String = "",
    val status: String = "Starting…",
    val busy: Boolean = false,
    val addresses: String = "",
    val result: String = "",
    val chats: Map<String, List<ChatMessage>> = emptyMap(),
    val connected: Boolean = false,
)

private fun PeerState.record(id: String, message: ChatMessage? = null): PeerState {
    if (message == null && id in chats) return this
    val history = chats[id].orEmpty()
    val messages = if (message == null) history else (listOf(message) + history).take(200)
    return copy(chats = mapOf(id to messages) + (chats - id))
}

class PeerModel(app: Application) : AndroidViewModel(app) {
    private val preferences = app.getSharedPreferences("network", 0)
    private val current = MutableStateFlow(PeerState())
    val state = current.asStateFlow()

    // Serialize all access to the Go host, including replacement and shutdown.
    private val worker = Executors.newSingleThreadExecutor()
    private var node: Node? = null

    init {
        configure(preferences.getString("relay", "").orEmpty())
    }

    fun configure(relay: String) {
        if (current.value.busy) return
        current.update { it.copy(busy = true, status = "Starting…") }
        worker.execute {
            try {
                val next = Bridge.open(relay)
                val previous = node
                node = next
                runCatching { previous?.close() }
                preferences.edit { putString("relay", relay) }
                current.update {
                    PeerState(relay, if (relay.isEmpty()) "Ready" else "Relay configured", chats = it.chats)
                }
                next.watch(object : Listener {
                    override fun connected(id: String) {
                        current.update { it.record(id) }
                    }

                    override fun received(id: String, text: String) {
                        current.update { it.record(id, ChatMessage(text, mine = false)) }
                    }
                })
            } catch (e: Exception) {
                current.update { it.copy(busy = false, status = "Setup failed: ${e.message}") }
            } catch (e: LinkageError) {
                current.update { it.copy(busy = false, status = "Cannot load Arkdy: ${e.message}") }
            }
        }
    }

    fun refreshAddresses() {
        worker.execute {
            val text = node?.addresses()?.ifBlank { "No addresses available." }
                ?: "Host unavailable. Check your relay settings."
            current.update { it.copy(addresses = text) }
        }
    }

    fun connect(address: String) {
        if (current.value.busy) return
        current.update { it.copy(busy = true, result = "Connecting…") }
        worker.execute {
            try {
                val peer = checkNotNull(node) { "Host unavailable. Check your relay settings." }
                    .connect(address.trim())
                current.update { it.record(peer).copy(busy = false, connected = true, result = "") }
            } catch (e: Exception) {
                current.update { it.copy(busy = false, result = "Connection failed: ${e.message}") }
            }
        }
    }

    fun resetConnectionResult() {
        current.update { it.copy(connected = false, result = "") }
    }

    fun send(id: String, text: String) {
        if (text.isBlank()) return
        worker.execute {
            val failed = try {
                checkNotNull(node).send(id, text)
                false
            } catch (_: Exception) {
                true
            }
            current.update { it.record(id, ChatMessage(text, mine = true, failed = failed)) }
        }
    }

    override fun onCleared() {
        worker.execute { node?.close() }
        worker.shutdown()
    }
}
