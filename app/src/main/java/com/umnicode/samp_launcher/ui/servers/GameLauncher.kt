package com.umnicode.samp_launcher.ui.servers

import android.app.Activity
import android.content.Intent
import android.widget.Toast
import com.umnicode.samp_launcher.LauncherApplication
import com.umnicode.samp_launcher.R
import com.umnicode.samp_launcher.ui.settings.AppSettings

object GameLauncher {
    fun launch(activity: Activity, server: SavedServer): Boolean {
        val packageName = activity.getString(R.string.SAMP_package_name)
        val intent = activity.packageManager.getLaunchIntentForPackage(packageName)

        if (intent == null) {
            Toast.makeText(activity, "Game belum terpasang", Toast.LENGTH_SHORT).show()
            return false
        }

        // Nama dari Settings baru; kalau kosong pakai nama lama (userConfig)
        val nickname = AppSettings.getNickname(activity).ifBlank {
            (activity.application as LauncherApplication).userConfig.Nickname ?: ""
        }

        // Info server dikirim sebagai extra. Belum tentu dibaca oleh klien game.
        intent.putExtra("ip", server.ip)
        intent.putExtra("port", server.port)
        intent.putExtra("password", server.password)
        intent.putExtra("nickname", nickname)

        // Pengaturan dari halaman Settings
        intent.putExtra("android_keyboard", AppSettings.getBool(activity, AppSettings.KEYBOARD, false))
        intent.putExtra("voice_chat", AppSettings.getBool(activity, AppSettings.VOICE, true))
        intent.putExtra("display_fps", AppSettings.getBool(activity, AppSettings.FPS_SHOW, true))
        intent.putExtra("modified_data", AppSettings.getBool(activity, AppSettings.MODDED, false))
        intent.putExtra("cleo", AppSettings.getBool(activity, AppSettings.CLEO, false))
        intent.putExtra("aml", AppSettings.getBool(activity, AppSettings.AML, false))
        intent.putExtra("chat_messages", AppSettings.getInt(activity, AppSettings.CHAT_LINES, 6))
        intent.putExtra("fps_limit", AppSettings.getInt(activity, AppSettings.FPS_LIMIT, 60))

        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        activity.startActivity(intent)
        return true
    }
}