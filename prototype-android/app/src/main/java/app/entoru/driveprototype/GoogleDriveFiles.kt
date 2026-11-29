package app.entoru.driveprototype

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

internal class GoogleDriveFiles(private val token: String) {
    fun matching(prefix: String): ProgressDrive = object : ProgressDrive {
        override fun list(): List<DriveFile> {
            val files = mutableListOf<DriveFile>()
            val query = encode("name contains '$prefix' and trashed = false")
            var pageToken: String? = null
            do {
                val page = pageToken?.let { "&pageToken=${encode(it)}" }.orEmpty()
                val response = JSONObject(get("$FILES_URL?spaces=appDataFolder&q=$query&fields=nextPageToken%2Cfiles(id%2Cname)&pageSize=100$page"))
                val entries = response.getJSONArray("files")
                for (index in 0 until entries.length()) {
                    val file = entries.getJSONObject(index)
                    files.add(DriveFile(file.getString("id"), file.getString("name")))
                }
                pageToken = response.optString("nextPageToken").takeIf { it.isNotBlank() }
            } while (pageToken != null)
            return files
        }

        override fun read(id: String) = JSONObject(get("$FILES_URL/${encode(id)}?alt=media"))

        override fun write(name: String, data: JSONObject) = upload(name, data)
    }

    private fun get(url: String): String {
        val connection = connect(url, "GET")
        try {
            val code = connection.responseCode
            check(code in 200..299) { "Google Диск вернул HTTP $code. Проверьте доступ и настройки API." }
            return connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun upload(name: String, data: JSONObject) {
        val boundary = "entoru_${UUID.randomUUID().toString().replace("-", "")}"
        val metadata = JSONObject()
            .put("name", name)
            .put("parents", JSONArray().put("appDataFolder"))
            .put("mimeType", "application/json")
        val part = "--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n"
        val body = "$part$metadata\r\n$part$data\r\n--$boundary--"
        val connection = connect("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,name", "POST")
        try {
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            check(code in 200..299) { "Google Диск вернул HTTP $code. Изменение не подтверждено." }
        } finally {
            connection.disconnect()
        }
    }

    private fun connect(url: String, method: String) = (URL(url).openConnection() as HttpURLConnection).apply {
        requestMethod = method
        connectTimeout = 15000
        readTimeout = 15000
        setRequestProperty("Authorization", "Bearer $token")
    }

    private fun encode(value: String) = URLEncoder.encode(value, "UTF-8")

    private companion object {
        const val FILES_URL = "https://www.googleapis.com/drive/v3/files"
    }
}
