package com.example.serversimulator.data.network

import java.io.IOException
import java.security.GeneralSecurityException
import javax.net.ssl.SSLPeerUnverifiedException
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import retrofit2.HttpException
suspend fun <T> retryIO(
    times: Int = NetworkConfig.RETRY_ATTEMPTS,
    initialDelay: Long = NetworkConfig.RETRY_INITIAL_DELAY_MS,
    block: suspend () -> T,
): T {
    var pause = initialDelay
    repeat(times - 1) {
        try {
            return block()
        } catch (e: IOException) {
            if (e.isPermanent()) throw e
        } catch (e: HttpException) {
            if (!e.isTransient()) throw e
        }
        delay(pause.milliseconds)
        pause *= NetworkConfig.RETRY_DELAY_FACTOR
    }
    return block()
}

private fun IOException.isPermanent(): Boolean =
    this is SSLPeerUnverifiedException ||
        generateSequence<Throwable>(this) { it.cause }.any { it is GeneralSecurityException }

private fun HttpException.isTransient(): Boolean =
    code() == NetworkConfig.HTTP_REQUEST_TIMEOUT ||
        code() == NetworkConfig.HTTP_TOO_MANY_REQUESTS ||
        code() >= NetworkConfig.HTTP_SERVER_ERROR
