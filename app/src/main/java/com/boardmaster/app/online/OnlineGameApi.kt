package com.boardmaster.app.online

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import com.boardmaster.app.BoardMasterSupabase
import com.boardmaster.app.BuildConfig
import io.github.jan.supabase.gotrue.gotrue
import io.github.jan.supabase.gotrue.currentSessionOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object OnlineGameApi {
    suspend fun call(context: Context, action: String, values: Map<String, Any?> = emptyMap()): JSONObject =
        withContext(Dispatchers.IO) {
            val session = BoardMasterSupabase.client.gotrue.currentSessionOrNull()
                ?: error("Sign in to use online play.")
            val payload = JSONObject().put("action", action)
            values.forEach { (key, value) -> payload.put(key, value) }
            val connection = (URL("${BuildConfig.SUPABASE_URL}/functions/v1/boardmaster-game").openConnection() as HttpURLConnection)
            try {
                connection.requestMethod = "POST"
                connection.connectTimeout = 12_000
                connection.readTimeout = 18_000
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.setRequestProperty("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
                connection.setRequestProperty("Authorization", "Bearer ${session.accessToken}")
                connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val response = JSONObject(stream?.bufferedReader()?.use { it.readText() }.orEmpty())
                if (code !in 200..299) error(response.optString("error", "Online request failed ($code)."))
                response
            } finally {
                connection.disconnect()
            }
        }

    fun copyMatchCode(context: Context, code: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("BoardMaster match code", code))
    }

    fun sessionsFrom(response: JSONObject): List<JSONObject> {
        val array = response.optJSONArray("sessions") ?: JSONArray()
        return (0 until array.length()).mapNotNull { array.optJSONObject(it) }
    }
}
