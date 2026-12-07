package org.koitharu.bmslib.util

import android.os.CancellationSignal
import android.os.OperationCanceledException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.time.Duration

suspend fun <T> runCancellable(
    block: (CancellationSignal) -> T
): T = suspendCancellableCoroutine<T> { cont ->
    val signal = CancellationSignal()
    cont.invokeOnCancellation { signal.cancel() }
    try {
        val result = block(signal)
        cont.resume(result)
    } catch (e: OperationCanceledException) {
        cont.cancel(e)
    } catch (e: Throwable) {
        cont.resumeWithException(e)
    }
}

fun tickerFlow(delay: Duration): Flow<Long> = channelFlow {
    while (isActive && !trySend(System.currentTimeMillis()).isClosed) {
        delay(delay)
    }
}