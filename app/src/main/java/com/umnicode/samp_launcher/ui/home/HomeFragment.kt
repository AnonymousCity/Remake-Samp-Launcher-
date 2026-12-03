package com.umnicode.samp_launcher.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.NavHostFragment
import com.umnicode.samp_launcher.LauncherApplication
import com.umnicode.samp_launcher.R
import com.umnicode.samp_launcher.ui.servers.GameLauncher
import com.umnicode.samp_launcher.ui.servers.ServerStore
import com.umnicode.samp_launcher.ui.settings.AppSettings // BARU
import com.umnicode.samp_launcher.ui.widgets.playbutton.PlayButton

class HomeFragment : Fragment() {
    private var rootView: View? = null

    override fun onCreateView(
            inflater: LayoutInflater,
            container: ViewGroup?,
            savedInstanceStatus: Bundle?
    ): View {
        val root = inflater.inflate(R.layout.fragment_home, container, false)
        this.rootView = root

        // Nickname
        showNickname() // BARU (menggantikan 3 baris nickname lama)

        // Navigasi: gear di header, tile Settings, tile Servers
        val openSettings = View.OnClickListener {
            NavHostFragment.findNavController(this).navigate(R.id.navigation_settings)
        }
        root.findViewById<View>(R.id.btn_settings).setOnClickListener(openSettings)
        root.findViewById<View>(R.id.tile_settings).setOnClickListener(openSettings)
        root.findViewById<View>(R.id.tile_servers).setOnClickListener {
            NavHostFragment.findNavController(this).navigate(R.id.navigation_servers)
        }

        // Play button: install / luncurkan game dengan server terpilih
        val playButton: PlayButton = root.findViewById(R.id.play_btn) as PlayButton
        playButton.SetOnSAMPLaunchCallback {
            launchSelectedServer()
        }

        // Statistik dari server tersimpan (langsung tampil, lalu disegarkan)
        showStats()
        refreshStats()
        return root
    }

    // BARU: nama ikut berubah setelah kembali dari Settings
    override fun onResume() {
        super.onResume()
        showNickname()
       (rootView?.findViewById<View>(R.id.play_btn) as? PlayButton)?.RefreshDataState()

    }

    override fun onDestroyView() {
        super.onDestroyView()
        this.rootView = null
    }

    // BARU: nama dari Settings baru, kalau kosong pakai nama lama
    private fun showNickname() {
        val root = rootView ?: return
        val ctx = context ?: return
        val nicknameText: TextView = root.findViewById(R.id.nickname)
        val saved = AppSettings.getNickname(ctx)
        val old = (activity?.application as? LauncherApplication)?.userConfig?.Nickname ?: ""
        val shown = if (saved.isNotBlank()) saved else old
        nicknameText.text = if (shown.isBlank()) "- Nickname -" else shown
    }

    private fun launchSelectedServer() {
        val act = activity ?: return

        // BARU: wajib isi nama IC / karakter sebelum Play
        val nick = AppSettings.getNickname(act).ifBlank {
            (act.application as LauncherApplication).userConfig.Nickname ?: ""
        }
        if (!AppSettings.isValidNickname(nick)) {
            Toast.makeText(act, "Isi nama IC / karakter dulu di Settings", Toast.LENGTH_LONG).show()
            NavHostFragment.findNavController(this).navigate(R.id.navigation_settings)
            return
        }

        val server = ServerStore.getSelected(act)

        if (server == null) {
            Toast.makeText(act, "Pilih server dulu", Toast.LENGTH_SHORT).show()
            NavHostFragment.findNavController(this).navigate(R.id.navigation_servers)
            return
        }

        GameLauncher.launch(act, server)
    }

    private fun showStats() {
        val root = rootView ?: return
        val ctx = context ?: return

        val players: TextView = root.findViewById(R.id.stat_players)
        val servers: TextView = root.findViewById(R.id.stat_servers)

        if (ServerStore.getAll(ctx).isEmpty()) {
            players.text = "--"
            servers.text = "--"
        } else {
            val totals = ServerStore.totals(ctx)
            players.text = totals.first.toString()
            servers.text = totals.second.toString()
        }
    }

    private fun refreshStats() {
        val ctx = context ?: return
        ServerStore.refreshAll(ctx) {
            if (isAdded) showStats()
        }
    }
}