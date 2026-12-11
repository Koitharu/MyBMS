package org.koitharu.bmslib.client

import java.nio.ByteBuffer
import java.nio.ByteOrder

internal class PingPongBuffer(capacity: Int) {

    private var activeBuffer = ByteBuffer.allocate(capacity).order(ByteOrder.LITTLE_ENDIAN)
    private var parsingBuffer = ByteBuffer.allocate(capacity).order(ByteOrder.LITTLE_ENDIAN)
    private val lock = Any()

    fun write(data: ByteArray) {
        synchronized(lock) {
            activeBuffer.put(data)
        }
    }

    fun clear() {
        return synchronized(lock) {
            activeBuffer.clear()
            parsingBuffer.clear()
        }
    }

    fun position() = synchronized(lock) {
        activeBuffer.position()
    }

    fun swapAndParse(parseAction: (ByteBuffer) -> Unit) {
        synchronized(lock) {
            val temp = activeBuffer
            activeBuffer = parsingBuffer
            parsingBuffer = temp
            activeBuffer.clear() // Reset the new write buffer immediately
        }

        parsingBuffer.flip()
        parseAction(parsingBuffer)
        parsingBuffer.clear()
    }
}
