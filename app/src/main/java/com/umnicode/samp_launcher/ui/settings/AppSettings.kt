package com.umnicode.samp_launcher.ui.settings

import android.content.Context

object AppSettings {
    private const val FILE = "ryze_settings"
    private val NICK_REGEX = Regex("^[A-Za-z0-9_\\[\\]().$@=]{3,20}$")

    private fun p(c: Context) = c.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun getNickname(c: Context): String = p(c).getString("nickname", "") ?: ""
    fun setNickname(c: Context, v: String) = p(c).edit().putString("nickname", v.trim()).apply()
    fun isValidNickname(n: String) = NICK_REGEX.matches(n.trim())

    fun getBool(c: Context, key: String, def: Boolean) = p(c).getBoolean(key, def)
    fun setBool(c: Context, key: String, v: Boolean) = p(c).edit().putBoolean(key, v).apply()
    fun getInt(c: Context, key: String, def: Int) = p(c).getInt(key, def)
    fun setInt(c: Context, key: String, v: Int) = p(c).edit().putInt(key, v).apply()

    // key names
    const val KEYBOARD = "android_keyboard"
    const val VOICE = "voice_chat"
    const val FPS_SHOW = "display_fps"
    const val MODDED = "modified_data"
    const val CLEO = "cleo"
    const val AML = "aml"
    const val CHAT_LINES = "chat_messages"
    const val FPS_LIMIT = "fps_limit"
}
