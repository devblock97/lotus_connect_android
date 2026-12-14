package devblock.tech.lotus_connect_android.core.network

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

interface SessionEventNotifier {
    fun markSessionActive()
    fun notifySessionExpired()
}

class SessionEventBus : SessionEventNotifier {
    private val _sessionExpiredChannel = Channel<Unit>(Channel.CONFLATED)
    val sessionExpiredEvents: Flow<Unit> = _sessionExpiredChannel.receiveAsFlow()

    @Volatile
    private var isSessionExpiredNotified = false

    override fun markSessionActive() {
        synchronized(this) {
            isSessionExpiredNotified = false
            // Drop any unconsumed expiration event once a fresh login/refresh succeeds
            _sessionExpiredChannel.tryReceive()
        }
    }

    override fun notifySessionExpired() {
        synchronized(this) {
            if (!isSessionExpiredNotified) {
                isSessionExpiredNotified = true
                _sessionExpiredChannel.trySend(Unit)
            }
        }
    }
}

object SessionManager : SessionEventNotifier {
    private val bus = SessionEventBus()
    val sessionExpiredEvents: Flow<Unit> = bus.sessionExpiredEvents

    override fun markSessionActive() = bus.markSessionActive()

    override fun notifySessionExpired() = bus.notifySessionExpired()
}
