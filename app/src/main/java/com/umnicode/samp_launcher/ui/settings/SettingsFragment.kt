package com.umnicode.samp_launcher.ui.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.widget.SwitchCompat
import androidx.fragment.app.Fragment
import com.umnicode.samp_launcher.R

class SettingsFragment : Fragment() {
    private var nick: EditText? = null
    private var ping: EditText? = null

    override fun onCreateView(
            inflater: LayoutInflater,
            container: ViewGroup?,
            savedInstanceState: Bundle?
    ): View {
        val root = inflater.inflate(R.layout.fragment_settings, container, false)
        val ctx = requireContext()

        // [1] ID diganti: set_nickname -> nickname_edit
        nick = root.findViewById(R.id.nickname_edit)
        nick?.setText(AppSettings.getNickname(ctx))

        // [2] Kolom ping timeout (ada di layout lamamu)
        ping = root.findViewById(R.id.ping_timeout_edit)
        ping?.setText(AppSettings.getInt(ctx, "ping_timeout", 3000).toString())

        bindSwitch(root, R.id.sw_keyboard, AppSettings.KEYBOARD, false)
        bindSwitch(root, R.id.sw_voice, AppSettings.VOICE, true)
        bindSwitch(root, R.id.sw_fps, AppSettings.FPS_SHOW, true)
        bindSwitch(root, R.id.sw_modified, AppSettings.MODDED, false)
        bindSwitch(root, R.id.sw_cleo, AppSettings.CLEO, false)
        bindSwitch(root, R.id.sw_aml, AppSettings.AML, false)

        bindSeek(root, R.id.seek_chat, R.id.txt_chat, AppSettings.CHAT_LINES, 6, 1, 20)
        bindSeek(root, R.id.seek_fps, R.id.txt_fps, AppSettings.FPS_LIMIT, 60, 20, 144)

        // [3] Blok btn_save DIHAPUS (tombolnya tidak ada lagi di layout)
        return root
    }

    private fun bindSwitch(root: View, id: Int, key: String, def: Boolean) {
        val ctx = requireContext()
        val sw: SwitchCompat = root.findViewById(id)
        sw.isChecked = AppSettings.getBool(ctx, key, def)
        sw.setOnCheckedChangeListener { _, v -> AppSettings.setBool(ctx, key, v) }
    }

    private fun bindSeek(root: View, seekId: Int, txtId: Int, key: String, def: Int, min: Int, max: Int) {
        val ctx = requireContext()
        val seek: SeekBar = root.findViewById(seekId)
        val txt: TextView = root.findViewById(txtId)
        seek.max = max - min
        val cur = AppSettings.getInt(ctx, key, def).coerceIn(min, max)
        seek.progress = cur - min
        txt.text = cur.toString()
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                txt.text = (p + min).toString()
                AppSettings.setInt(ctx, key, p + min)
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
    }

    // Simpan nickname & ping otomatis saat keluar dari halaman
    override fun onPause() {
        super.onPause()
        val ctx = context ?: return
        val n = nick?.text?.toString()?.trim() ?: ""
        if (AppSettings.isValidNickname(n)) AppSettings.setNickname(ctx, n)
        else nick?.error = "Nama 3-20 karakter, contoh: Nama_Karakter"
        val p = ping?.text?.toString()?.toIntOrNull()
        if (p != null) AppSettings.setInt(ctx, "ping_timeout", p)
    }
}