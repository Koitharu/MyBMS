package org.koitharu.bmslib.model

enum class ConnectionState {

    CONNECTING,
    CONNECTED,
    DISCONNECTED,
    DISCONNECTED_BY_USER;

    val isConnectedOrConnecting: Boolean
        get() = this == CONNECTED || this == CONNECTING
}