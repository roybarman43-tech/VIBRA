package com.vibra.app

import android.content.Context
import android.net.Uri
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit

/** Supabase REST/Auth/Storage client. Publishable/anon key is intended for client use;
 * never put a service_role/secret key in this Android app. Enforce RLS on every table. */
class Supabase(private val context: Context) {
    companion object {
        const val PROJECT_URL = "https://omuhzqrnfeybzqdkhzey.supabase.co"
        const val PUBLISHABLE_KEY = "sb_publishable_lgbv-tfQXLBruF4KPyLNyA_TxRvzkNu"
        private const val PREFS = "vibra_session"
    }
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS).readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS).build()
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    var accessToken: String?
        get() = prefs.getString("access", null)
        private set(value) { prefs.edit().putString("access", value).apply() }
    var userId: String?
        get() = prefs.getString("uid", null)
        private set(value) { prefs.edit().putString("uid", value).apply() }
    val isSignedIn: Boolean get() = !accessToken.isNullOrBlank() && !userId.isNullOrBlank()

    private fun request(url: String, method: String, body: String? = null, auth: Boolean = true, contentType: String = "application/json"): String {
        val builder = Request.Builder().url(url)
            .addHeader("apikey", PUBLISHABLE_KEY)
            .addHeader("Authorization", "Bearer ${if (auth) accessToken ?: PUBLISHABLE_KEY else PUBLISHABLE_KEY}")
        if (body != null) builder.method(method, body.toRequestBody(contentType.toMediaType())) else builder.method(method, null)
        client.newCall(builder.build()).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IOException("Supabase ${response.code}: $text")
            return text
        }
    }

    fun signUp(email: String, password: String): String {
        val body = JSONObject().put("email", email).put("password", password).toString()
        val result = JSONObject(request("$PROJECT_URL/auth/v1/signup", "POST", body, false))
        val user = result.optJSONObject("user") ?: result
        val id = user.optString("id")
        val token = result.optString("access_token")
        if (id.isNotBlank()) userId = id
        if (token.isNotBlank()) accessToken = token
        return if (token.isBlank()) "Account created. Check your email to confirm, then sign in." else "Account created and signed in."
    }

    fun signIn(email: String, password: String) {
        val body = JSONObject().put("email", email).put("password", password).toString()
        val result = JSONObject(request("$PROJECT_URL/auth/v1/token?grant_type=password", "POST", body, false))
        accessToken = result.getString("access_token")
        userId = result.getJSONObject("user").getString("id")
    }

    fun signOut() { prefs.edit().clear().apply() }

    fun uploadVideo(uri: Uri, title: String, description: String, type: String): String {
        val uid = userId ?: error("Please sign in first")
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error("Cannot read selected video")
        require(bytes.size <= 50 * 1024 * 1024) { "This project is currently limited to 50 MB per video by the configured Supabase bucket/plan. Compress the video or upgrade the storage limit." }
        val fileName = "${UUID.randomUUID()}.mp4"
        val path = "$uid/$fileName"
        val upload = Request.Builder().url("$PROJECT_URL/storage/v1/object/videos/$path")
            .addHeader("apikey", PUBLISHABLE_KEY)
            .addHeader("Authorization", "Bearer ${accessToken ?: error("Please sign in")}")
            .addHeader("x-upsert", "false")
            .post(bytes.toRequestBody("video/mp4".toMediaType())).build()
        client.newCall(upload).execute().use { r ->
            val responseText = r.body?.string().orEmpty()
            if (!r.isSuccessful) throw IOException("Video upload failed ${r.code}: $responseText")
        }
        val publicUrl = "$PROJECT_URL/storage/v1/object/public/videos/$path"
        val row = JSONArray().put(JSONObject()
            .put("user_id", uid).put("title", title).put("description", description)
            .put("video_url", publicUrl).put("video_type", type)
            .put("duration_seconds", 0).put("status", "published"))
        request("$PROJECT_URL/rest/v1/videos", "POST", row.toString())
        return publicUrl
    }


    /** Returns true only when the signed-in user is explicitly listed in public.app_admins. */
    fun isAdmin(): Boolean {
        val uid = userId ?: return false
        val result = request("$PROJECT_URL/rest/v1/app_admins?select=user_id&user_id=eq.$uid&limit=1", "GET")
        return JSONArray(result).length() > 0
    }

    fun loadAdminVideos(): List<Video> {
        val json = request("$PROJECT_URL/rest/v1/videos?select=id,title,description,video_url,video_type,user_id,created_at,status&order=created_at.desc&limit=100", "GET")
        val arr = JSONArray(json)
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Video(o.optString("id"), o.optString("title"), o.optString("description"), o.optString("video_url"), o.optString("video_type"), o.optString("user_id"))
        }
    }

    /** Admin delete is authorized by Supabase RLS policies, never by a client-side flag. */
    fun adminDeleteVideo(video: Video) {
        request("$PROJECT_URL/rest/v1/videos?id=eq.${video.id}", "DELETE")
        val marker = "/storage/v1/object/public/videos/"
        val path = video.url.substringAfter(marker, "")
        if (path.isNotBlank()) {
            val encodedPath = path.split("/").joinToString("/") { java.net.URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
            request("$PROJECT_URL/storage/v1/object/videos/$encodedPath", "DELETE")
        }
    }

    fun loadVideos(): List<Video> {
        val json = request("$PROJECT_URL/rest/v1/videos?select=id,title,description,video_url,video_type,user_id,created_at&status=eq.published&order=created_at.desc&limit=50", "GET")
        val arr = JSONArray(json)
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Video(o.optString("id"), o.optString("title"), o.optString("description"), o.optString("video_url"), o.optString("video_type"), o.optString("user_id"))
        }
    }
}

data class Video(val id: String, val title: String, val description: String, val url: String, val type: String, val userId: String)
