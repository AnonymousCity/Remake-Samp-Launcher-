package com.umnicode.samp_launcher.ui.servers

import android.content.Context
import com.umnicode.samp_launcher.R
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Cek file data yang kurang berdasarkan daftar (manifest JSON) lalu unduh sisanya.
 *
 * Format manifest:
 * {
 *   "base": "https://contoh.com/data/",
 *   "files": [ { "path": "texdb/gta3.img", "size": 123456 },
 *              { "path": "x/y.dat", "size": 99, "url": "https://lain.com/y.dat" } ]
 * }
 */
object DataSync {
    data class Entry(val path: String, val size: Long, val url: String)
    data class Plan(val root: File, val missing: List<Entry>, val totalBytes: Long)

    private fun safePath(p: String) =
        p.isNotBlank() && !p.startsWith("/") && !p.contains("..") && !p.contains("\\")

    fun fetchManifest(ctx: Context): List<Entry> {
        val manifestUrl = ctx.getString(R.string.data_manifest_url)
        require(manifestUrl.startsWith("https://")) { "Manifest harus https" }

        val conn = URL(manifestUrl).openConnection() as HttpURLConnection
        conn.connectTimeout = 15000
        conn.readTimeout = 20000
        val text = conn.inputStream.bufferedReader().use { it.readText() }
        conn.disconnect()

        val json = JSONObject(text)
        val base = json.optString("base", "")
        val arr = json.getJSONArray("files")
        val list = ArrayList<Entry>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val path = o.getString("path")
            if (!safePath(path)) continue
            val url = o.optString("url", "").ifBlank { base + path }
            if (!url.startsWith("https://")) continue
            list.add(Entry(path, o.getLong("size"), url))
        }
        return list
    }

    fun computePlan(ctx: Context, entries: List<Entry>): Plan {
        val root = GameData.targetDir(ctx)
        val missing = entries.filter {
            val f = File(root, it.path)
            !f.exists() || f.length() != it.size
        }
        return Plan(root, missing, missing.fold(0L) { total, e -> total + e.size })
    }

    /** Unduh semua file yang kurang, bisa dilanjutkan (resume). Panggil dari thread background. */
    fun download(
        plan: Plan,
        cancel: AtomicBoolean,
        onProgress: (done: Long, total: Long, file: String) -> Unit
    ): Boolean {
        val rootCanon = plan.root.canonicalPath
        var doneBefore = 0L
        var lastReport = 0L

        for (e in plan.missing) {
            if (cancel.get()) return false
            val dest = File(plan.root, e.path)
            if (!dest.canonicalPath.startsWith(rootCanon)) return false
            dest.parentFile?.mkdirs()

            val part = File(dest.path + ".part")
            if (part.exists() && part.length() > e.size) part.delete()
            var existing = if (part.exists()) part.length() else 0L

            val conn = URL(e.url).openConnection() as HttpURLConnection
            conn.connectTimeout = 15000
            conn.readTimeout = 20000
            if (existing > 0) conn.setRequestProperty("Range", "bytes=$existing-")

            val code = conn.responseCode
            if (code != 200 && code != 206) { conn.disconnect(); return false }
            if (code == 200) { existing = 0L; part.delete() } // server tidak mendukung resume

            conn.inputStream.use { input ->
                FileOutputStream(part, existing > 0).use { out ->
                    val buf = ByteArray(64 * 1024)
                    var written = existing
                    while (true) {
                        if (cancel.get()) { conn.disconnect(); return false }
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        written += n
                        val now = System.currentTimeMillis()
                        if (now - lastReport > 200) {
                            lastReport = now
                            onProgress(doneBefore + written, plan.totalBytes, e.path)
                        }
                    }
                }
            }
            conn.disconnect()

            if (part.length() != e.size) return false
            if (dest.exists()) dest.delete()
            if (!part.renameTo(dest)) return false
            doneBefore += e.size
            onProgress(doneBefore, plan.totalBytes, e.path)
        }
        return true
    }
}
