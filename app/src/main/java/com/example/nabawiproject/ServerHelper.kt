package com.example.nabawiproject

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Mesin Komunikasi VVIP ke Google Apps Script (Anti Time-Out & Auto Handle GET Redirect)
 */
suspend fun KirimPayloadKeServer(
    payload: JSONObject,
    onSelesai: (sukses: Boolean, respon: String) -> Unit
) {
    val urlAppsScript = "URL APP SCRIPT"

    withContext(Dispatchers.IO) {
        var sukses = false
        var pesanRespon = "Gagal menghubungi server"

        var redirectSisa = 5
        var urlSaatIni = urlAppsScript
        var isPostMethod = true

        try {
            while (redirectSisa > 0) {
                val conn = URL(urlSaatIni).openConnection() as HttpURLConnection
                conn.requestMethod = if (isPostMethod) "POST" else "GET"
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")

                conn.connectTimeout = 30_000
                conn.readTimeout  = 30_000
                conn.instanceFollowRedirects = false

                if (isPostMethod) {
                    conn.doOutput = true
                    val writer = OutputStreamWriter(conn.outputStream, "UTF-8")
                    writer.write(payload.toString())
                    writer.flush()
                    writer.close()
                }

                val kodeRespon = conn.responseCode

                // 🟢 FIX: 302 sudah terwakili oleh HTTP_MOVED_TEMP, jadi tidak redundan lagi
                if (kodeRespon == HttpURLConnection.HTTP_MOVED_TEMP ||
                    kodeRespon == HttpURLConnection.HTTP_MOVED_PERM ||
                    kodeRespon == 303 ||
                    kodeRespon == 307 ||
                    kodeRespon == 308
                ) {
                    val lokasiHeader = conn.getHeaderField("Location") ?: break
                    urlSaatIni = lokasiHeader
                    isPostMethod = false
                    redirectSisa--
                    conn.disconnect()
                    continue
                }

                if (kodeRespon == HttpURLConnection.HTTP_OK) {
                    val reader = BufferedReader(InputStreamReader(conn.inputStream, "UTF-8"))
                    val sb = StringBuilder()
                    var baris: String?
                    while (reader.readLine().also { baris = it } != null) sb.append(baris)
                    reader.close()
                    pesanRespon = sb.toString()
                    sukses = true
                } else {
                    pesanRespon = "HTTP Error: $kodeRespon"
                }

                conn.disconnect()
                break
            }
        } catch (e: Exception) {
            pesanRespon = "Exception: ${e.message}"
            Log.e("NNI_SERVER", "KirimPayload gagal: ${e.message}")
        }

        withContext(Dispatchers.Main) {
            onSelesai(sukses, pesanRespon)
        }
    }
}