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
}
