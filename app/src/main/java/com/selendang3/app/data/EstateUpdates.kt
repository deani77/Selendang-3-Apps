package com.selendang3.app.data

import androidx.room.withTransaction
import java.net.URL
import javax.net.ssl.HttpsURLConnection

class EstateUpdates(private val db: EstateDatabase) {
    suspend fun apply(update: EstatePackage, source: String) = db.withTransaction {
        val dao = db.estateDao()
        val previous = dao.currentSnapshot()
        EstatePackages.requireNewer(update.revision, previous?.revision)
        val now = System.currentTimeMillis()
        if (previous != null) dao.putSnapshot(previous.copy(slot = 2))
        dao.putSnapshot(EstateSnapshot(revision = update.revision, content = update.json,
            updatedAt = now, source = source))
        if (source == "VPS") dao.putSync(SyncState(lastSuccessEpochMillis = now))
    }
}

object EstateServer {
    fun download(address: String, accessToken: String): String {
        val url = URL(address.trim())
        require(url.protocol == "https" && url.host.isNotBlank() && url.userInfo == null &&
            url.query == null && url.ref == null) { "Use a full HTTPS update address without credentials or query parameters." }
        require(accessToken.isNotBlank() && accessToken.none { it == '\r' || it == '\n' }) { "Enter your server access token." }
        val connection = url.openConnection() as HttpsURLConnection
        try {
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 15000
            connection.readTimeout = 15000
            connection.setRequestProperty("Authorization", "Bearer ${accessToken.trim()}")
            connection.setRequestProperty("Accept", "application/json")
            val status = connection.responseCode
            if (status != 200) throw EstateDownloadException(
                if (status == 401 || status == 403) "Server rejected the access token (HTTP $status). Ask the administrator to check access."
                else "Estate server returned HTTP $status. Try again later or contact the administrator."
            )
            return connection.inputStream.use { EstatePackages.read(it) }
        } finally { connection.disconnect() }
    }
}

class EstateDownloadException(message: String) : java.io.IOException(message)

// Fixed messages avoid exposing server addresses, credentials or response bodies.
fun estateDownloadFailure(failure: Exception): String = when (failure) {
    is EstateDownloadException -> failure.message!!
    is java.net.SocketTimeoutException -> "Estate download timed out. Check your connection and try again."
    is javax.net.ssl.SSLException -> "Could not verify a secure connection. Check the trusted server address and certificate."
    is java.net.MalformedURLException -> "Enter a valid full HTTPS update address."
    is java.nio.charset.CharacterCodingException -> "The downloaded snapshot is not valid UTF-8. Ask the administrator to validate it."
    is java.io.IOException -> "Could not connect to the estate server. Check your connection and server address."
    is IllegalArgumentException, is org.json.JSONException, is java.time.DateTimeException ->
        "The address, token or downloaded snapshot is invalid. Check the connection details or ask the administrator to validate the snapshot."
    else -> "Estate download failed. Try again or contact the administrator."
} + " Saved estate data is unchanged."
