package com.umnicode.samp_launcher.ui.servers

import android.app.Activity
import android.content.Intent
import android.widget.Toast
import com.umnicode.samp_launcher.LauncherApplication
import com.umnicode.samp_launcher.R

object GameLauncher {
    fun launch(activity: Activity, server: SavedServer): Boolean {
        val packageName = activity.getString(R.string.SAMP_package_name)
        val intent = activity.packageManager.getLaunchIntentForPackage(packageName)

        if (intent == null) {
            Toast.makeText(activity, "Game belum terpasang", Toast.LENGTH_SHORT).show()
            return false
        }

        val nickname = (activity.application as LauncherApplication).userConfig.Nickname

        // Info server dikirim sebagai extra. Belum tentu dibaca oleh klien game.
        intent.putExtra("ip", server.ip)
        intent.putExtra("port", server.port)
        intent.putExtra("password", server.password)
        intent.putExtra("nickname", nickname)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        activity.startActivity(intent)
        return true
    }
}