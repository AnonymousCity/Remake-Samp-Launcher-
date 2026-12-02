package com.umnicode.samp_launcher.ui.servers

import android.content.Context
import com.google.gson.Gson
import com.umnicode.samp_launcher.LauncherApplication
import com.umnicode.samp_launcher.core.ServerConfig
import com.umnicode.samp_launcher.core.ServerResolveCallback

data class SavedServer(
        var ip: String = "",
        var port: Int = 7777,
        var password: String = "",
        var name: String = "",
        var players: Int = 0,
        var maxPlayers: Int = 0,
        var online: Boolean = false,
        var checked: Boolean = false
)

object ServerStore {
    private const val PREFS = "ServerStore"
    private const val KEY_LIST = "servers"
    private const val KEY_SELECTED = "selected"

    private val gson = Gson()

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun getAll(ctx: Context): MutableList<SavedServer> {
        val json = prefs(ctx).getString(KEY_LIST, null) ?: return mutableListOf()
        return try {
            gson.fromJson(json, Array<SavedServer>::class.java)?.toMutableList() ?: mutableListOf()
        } catch (e: Exception) {
            mutableListOf()
        }
    }

    private fun save(ctx: Context, list: List<SavedServer>) {
        prefs(ctx).edit().putString(KEY_LIST, gson.toJson(list)).apply()
    }

    fun add(ctx: Context, server: SavedServer) {
        val list = getAll(ctx)
        val index = list.indexOfFirst { it.ip == server.ip && it.port == server.port }
        if (index >= 0) list[index] = server else list.add(server)
        save(ctx, list)
    }

    fun remove(ctx: Context, server: SavedServer) {
        val list = getAll(ctx)
        list.removeAll { it.ip == server.ip && it.port == server.port }
        save(ctx, list)

        if (prefs(ctx).getString(KEY_SELECTED, null) == "${server.ip}:${server.port}") {
            prefs(ctx).edit().remove(KEY_SELECTED).apply()
        }
    }

    fun setSelected(ctx: Context, ip: String, port: Int) {
        prefs(ctx).edit().putString(KEY_SELECTED, "$ip:$port").apply()
    }

    // Server terpilih; kalau belum ada yang dipilih dan hanya ada satu server, pakai itu
    fun getSelected(ctx: Context): SavedServer? {
        val list = getAll(ctx)
        val key = prefs(ctx).getString(KEY_SELECTED, null)
        if (key != null) {
            val found = list.firstOrNull { "${it.ip}:${it.port}" == key }
            if (found != null) return found
        }
        return if (list.size == 1) list[0] else null
    }

    // Pair(total pemain online, jumlah server online)
    fun totals(ctx: Context): Pair<Int, Int> {
        val online = getAll(ctx).filter { it.online }
        return Pair(online.sumBy { it.players }, online.size)
    }

    private fun markResult(ctx: Context, ip: String, port: Int, config: ServerConfig) {
        val list = getAll(ctx)
        val server = list.firstOrNull { it.ip == ip && it.port == port } ?: return

        server.checked = true
        server.online = ServerConfig.IsStatusOk(config.Status)
        if (server.online) {
            if (config.Name.isNotEmpty()) server.name = config.Name
            server.players = config.OnlinePlayers
            server.maxPlayers = config.MaxPlayers
        } else {
            server.players = 0
        }
        save(ctx, list)
    }

    // Query ulang semua server tersimpan, lalu panggil onUpdate (di main thread) tiap ada hasil
    fun refreshAll(ctx: Context, onUpdate: () -> Unit) {
        val appCtx = ctx.applicationContext
        val timeout = (appCtx as LauncherApplication).userConfig.PingTimeout

        for (server in getAll(appCtx)) {
            val ip = server.ip
            val port = server.port

            ServerConfig.Resolve(ip, port, timeout, appCtx, object : ServerResolveCallback {
                override fun OnFinish(OutConfig: ServerConfig?) {
                    if (OutConfig != null) {
                        markResult(appCtx, ip, port, OutConfig)
                        onUpdate()
                    }
                }

                override fun OnPingFinish(OutConfig: ServerConfig?) {}
            })
        }
    }
}
