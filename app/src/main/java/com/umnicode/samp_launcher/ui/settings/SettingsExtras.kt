package com.umnicode.samp_launcher.ui.settings

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.widget.SwitchCompat

/** Dipanggil dari SettingsFragment lama; tidak mengubah logika nickname/ping/installer bawaan. */
object SettingsExtras {

    fun bind(root: View) {
        val ctx = root.context

        // Sinkronkan nickname lama (nickname_edit) ke AppSettings untuk cek wajib-nama sebelum Play
        val nick: EditText = root.findViewById(com.umnicode.samp_launcher.R.id.nickname_edit)
        AppSettings.setNickname(ctx, nick.text.toString())
        nick.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                AppSettings.setNickname(ctx, s?.toString() ?: "")
            }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })

        sw(root, com.umnicode.samp_launcher.R.id.sw_keyboard, AppSettings.KEYBOARD, false)
        sw(root, com.umnicode.samp_launcher.R.id.sw_voice, AppSettings.VOICE, true)
        sw(root, com.umnicode.samp_launcher.R.id.sw_fps, AppSettings.FPS_SHOW, true)
        sw(root, com.umnicode.samp_launcher.R.id.sw_modified, AppSettings.MODDED, false)
        sw(root, com.umnicode.samp_launcher.R.id.sw_cleo, AppSettings.CLEO, false)
        sw(root, com.umnicode.samp_launcher.R.id.sw_aml, AppSettings.AML, false)

        seek(root, com.umnicode.samp_launcher.R.id.seek_chat, com.umnicode.samp_launcher.R.id.txt_chat,
                AppSettings.CHAT_LINES, 6, 1, 20)
        seek(root, com.umnicode.samp_launcher.R.id.seek_fps, com.umnicode.samp_launcher.R.id.txt_fps,
                AppSettings.FPS_LIMIT, 60, 20, 144)

        // Tombol: buka halaman izin aplikasi game (untuk izin mikrofon)
        root.findViewById<View>(com.umnicode.samp_launcher.R.id.btn_mic_permission)
            .setOnClickListener {
                val pkg = ctx.getString(com.umnicode.samp_launcher.R.string.SAMP_package_name)
                try {
                    val i = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:$pkg"))
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    ctx.startActivity(i)
                } catch (e: Exception) {
                    Toast.makeText(ctx, "Game belum terpasang", Toast.LENGTH_SHORT).show()
                }
            }
    }

    private fun sw(root: View, id: Int, key: String, def: Boolean) {
        val ctx = root.context
        val s: SwitchCompat = root.findViewById(id)
        s.isChecked = AppSettings.getBool(ctx, key, def)
        s.setOnCheckedChangeListener { _, v -> AppSettings.setBool(ctx, key, v) }
    }

    private fun seek(root: View, seekId: Int, txtId: Int, key: String, def: Int, min: Int, max: Int) {
        val ctx = root.context
        val sb: SeekBar = root.findViewById(seekId)
        val t: TextView = root.findViewById(txtId)
        sb.max = max - min
        val cur = AppSettings.getInt(ctx, key, def).coerceIn(min, max)
        sb.progress = cur - min
        t.text = cur.toString()
        sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                t.text = (p + min).toString()
                AppSettings.setInt(ctx, key, p + min)
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
    }
}
