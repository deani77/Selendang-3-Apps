package com.selendang3.app.data

import org.junit.Assert.*
import org.junit.Test

class EstateDownloadFailureTest {
    @Test fun failuresGiveUsefulAdviceWithoutLeakingExceptionDetails() {
        val cases = listOf(
            java.net.SocketTimeoutException("private-token") to "timed out",
            javax.net.ssl.SSLHandshakeException("private-token") to "secure connection",
            java.net.MalformedURLException("private-token") to "valid full HTTPS",
            java.io.IOException("private-token") to "Could not connect",
            org.json.JSONException("private-token") to "snapshot is invalid",
            IllegalArgumentException("private-token") to "snapshot is invalid",
            IllegalStateException("private-token") to "contact the administrator"
        )
        cases.forEach { (failure, expected) ->
            val message = estateDownloadFailure(failure)
            assertTrue(message, message.contains(expected))
            assertTrue(message.endsWith("Saved estate data is unchanged."))
            assertFalse(message.contains("private-token"))
        }
    }
    @Test fun controlledServerAndRevisionErrorsRetainTheirAdvice() {
        val message = estateDownloadFailure(EstateDownloadException("Server rejected the access token (HTTP 403)."))
        assertTrue(message.contains("HTTP 403"))
        assertTrue(message.contains("Saved estate data is unchanged."))
    }
}
