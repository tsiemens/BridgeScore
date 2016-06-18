package com.tsiemens.bridgescore.api

import android.util.Log
import com.tsiemens.bridgescore.funcTag
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.URL
import javax.net.ssl.HttpsURLConnection

class Response(val code: Int, val data: String?)

fun requestData(host: String, path: String, data: String?=null): Response? {
    var conn: HttpsURLConnection? = null
    try {
        val method = if (data == null) "GET" else "POST"
        val url = URL("https://" + host + path)
        conn = url.openConnection() as HttpsURLConnection
        conn.requestMethod = method
        conn.useCaches = false
        conn.doInput = true
        conn.connectTimeout = 5000
        if (data != null) {
            conn.setRequestProperty("Content-Type", "application/json")
            conn.setRequestProperty("Content-Length", data.toByteArray().size.toString())
            conn.doOutput = true
            conn.outputStream.write(data.toByteArray())
            conn.outputStream.flush()
            conn.outputStream.close()
        } else {
            conn.doOutput = false
        }

        val reader = BufferedReader(InputStreamReader(conn.inputStream))
        val response = reader.readText()
        reader.close()
        return Response(conn.responseCode, response)
    } catch (e: Exception) {
        Log.e(funcTag(), "Failed to request $host$path, $data", e)
    } finally {
        if(conn != null) {
            conn.disconnect()
        }
    }
    return null
}

fun getSessions(host: String) {
    val resp = requestData(host, "/sessions")
    if(resp == null) {
        Log.d(funcTag(), "Unable to make request")
    } else {
        Log.d(funcTag(), "Got ${resp.code} \"${resp.data}\"")
    }
}
