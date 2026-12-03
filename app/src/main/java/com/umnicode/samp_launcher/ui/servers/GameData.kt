package com.umnicode.samp_launcher.ui.servers

import android.content.Context
import android.os.Environment
import com.umnicode.samp_launcher.R
import java.io.File

/** Cek apakah game dan data game sudah dipasang manual (lewat ZArchiver / File manager). */
object GameData {

    fun gamePackage(ctx: Context): String = ctx.getString(R.string.SAMP_package_name)

    fun isGameInstalled(ctx: Context): Boolean = try {
        ctx.packageManager.getPackageInfo(gamePackage(ctx), 0)
        true
    } catch (e: Exception) {
        false
    }

    private fun hasFiles(dir: File): Boolean =
        dir.exists() && dir.isDirectory && (dir.list()?.isNotEmpty() == true)

    /** Folder yang dicek. Nama folder game = package name APK game. */
    fun dataFolders(ctx: Context): List<File> {
        val root = Environment.getExternalStorageDirectory()
        val pkg = gamePackage(ctx)
        return listOf(
            File(root, "Android/data/$pkg/files"),
            File(root, "Android/obb/$pkg"),
            // Folder cadangan milik launcher (selalu bisa dibaca di semua versi Android)
            File(root, ctx.getString(R.string.app_root_directory_name) + "/Data")
        )
    }

    fun hasData(ctx: Context): Boolean = dataFolders(ctx).any { hasFiles(it) }

    /**
     * Folder tujuan unduhan: folder data game kalau bisa ditulis,
     * kalau tidak (Android 11+) pakai folder cadangan launcher.
     */
    fun targetDir(ctx: Context): File {
        val folders = dataFolders(ctx)
        val primary = folders[0]
        val ok = try {
            (primary.exists() || primary.mkdirs()) && primary.canWrite()
        } catch (e: Exception) { false }
        if (ok) return primary
        return folders[2].also { it.mkdirs() }
    }

    fun isFallbackDir(ctx: Context, dir: File): Boolean = dir == dataFolders(ctx)[2]
}
