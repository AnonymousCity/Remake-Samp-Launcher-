package com.umnicode.samp_launcher.ui.home

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.NavHostFragment
import com.umnicode.samp_launcher.LauncherApplication
import com.umnicode.samp_launcher.R
import com.umnicode.samp_launcher.UserConfig
import com.umnicode.samp_launcher.core.ServerConfig
import com.umnicode.samp_launcher.core.ServerResolveCallback
import com.umnicode.samp_launcher.core.ServerView
import com.umnicode.samp_launcher.ui.widgets.playbutton.PlayButton

class HomeFragment : Fragment() {
    private lateinit var rootView: View

    override fun onCreateView(
            inflater: LayoutInflater,
            container: ViewGroup?,
            savedInstanceStatus: Bundle?
    ): View {
        val sharedPreferences: SharedPreferences? =
                this.context?.getSharedPreferences("HomeFragment", Context.MODE_PRIVATE)
        val preferencesEditor: SharedPreferences.Editor? = sharedPreferences?.edit()

        this.rootView = inflater.inflate(R.layout.fragment_home, container, false)

        // Nickname
        val nicknameText: TextView = this.rootView.findViewById(R.id.nickname)
        val launcherApplication: LauncherApplication = activity?.application as LauncherApplication
        nicknameText.text = launcherApplication.userConfig.Nickname

        // Input fields
        val ipEditText: EditText = this.rootView.findViewById(R.id.ip)
        val portEditText: EditText = this.rootView.findViewById(R.id.port)
        val passwordEditText: EditText = this.rootView.findViewById(R.id.password)
        portEditText.filters = Array(1) { PortFilter() }

        // Restore from preferences (key sama seperti sebelumnya)
        if (sharedPreferences != null) {
            ipEditText.setText(sharedPreferences.getString(R.id.ip.toString(), ""))
            portEditText.setText(sharedPreferences.getString(R.id.port.toString(), ""))
            passwordEditText.setText(sharedPreferences.getString(R.id.password.toString(), ""))
        }

        // Simpan isian ke preferences, tanpa ping otomatis tiap ketikan
        watchAndStore(ipEditText, R.id.ip.toString(), preferencesEditor)
        watchAndStore(portEditText, R.id.port.toString(), preferencesEditor)
        watchAndStore(passwordEditText, R.id.password.toString(), preferencesEditor)

        // Form tambah server
        val addForm: View = this.rootView.findViewById(R.id.add_form)
        val openAddBtn: Button = this.rootView.findViewById(R.id.open_add_btn)
        val saveBtn: Button = this.rootView.findViewById(R.id.add_server_btn)

        openAddBtn.setOnClickListener {
            addForm.visibility =
                    if (addForm.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }

        saveBtn.setOnClickListener {
            if (ipEditText.text.isNullOrBlank()) {
                Toast.makeText(context, "Isi IP server dulu", Toast.LENGTH_SHORT).show()
            } else {
                updateServerConfig()
                addForm.visibility = View.GONE
            }
        }

        // Settings: ikon gear di header dan tile Quick Menu
        val openSettings = View.OnClickListener {
            NavHostFragment.findNavController(this).navigate(R.id.navigation_settings)
        }
        this.rootView.findViewById<View>(R.id.btn_settings).setOnClickListener(openSettings)
        this.rootView.findViewById<View>(R.id.tile_settings).setOnClickListener(openSettings)

        // Play button
        val playButton: PlayButton = this.rootView.findViewById(R.id.play_btn) as PlayButton
        playButton.SetOnSAMPLaunchCallback {
            println("Launch SAMP")
        }

        // Muat server tersimpan saat aplikasi dibuka (hanya kalau ada IP)
        if (!ipEditText.text.isNullOrBlank()) {
            this.updateServerConfig()
        }
        return this.rootView
    }

    private fun watchAndStore(edit: EditText, key: String, editor: SharedPreferences.Editor?) {
        edit.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                editor?.putString(key, s.toString())
                editor?.apply()
            }

            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun updateStats(config: ServerConfig?) {
        val players: TextView = rootView.findViewById(R.id.stat_players)
        val servers: TextView = rootView.findViewById(R.id.stat_servers)

        if (config == null || ServerConfig.IsStatusNone(config.Status)) {
            players.text = "--"
            servers.text = "--"
        } else if (ServerConfig.IsStatusOk(config.Status)) {
            players.text = config.OnlinePlayers.toString()
            servers.text = "1"
        } else {
            players.text = "0"
            servers.text = "0"
        }
    }

    private fun updateServerConfig() {
        val ipEdit: EditText = this.rootView.findViewById(R.id.ip)
        val portEdit: EditText = this.rootView.findViewById(R.id.port)
        val userConfig: UserConfig = (activity?.application as LauncherApplication).userConfig

        val IP: String = ipEdit.text.toString()
        val port: Int = portEdit.text.toString().toIntOrNull() ?: 0

        ServerConfig.Resolve(IP, port, userConfig.PingTimeout, this.context, object : ServerResolveCallback {
            override fun OnFinish(OutConfig: ServerConfig?) {
                val serverView: ServerView = rootView.findViewById(R.id.server_view)
                serverView.SetServer(OutConfig)

                val playButton: PlayButton = rootView.findViewById(R.id.play_btn) as PlayButton
                playButton.SetServerConfig(OutConfig)

                updateStats(OutConfig)
            }

            override fun OnPingFinish(OutConfig: ServerConfig?) {
                val serverView: ServerView = rootView.findViewById(R.id.server_view)
                serverView.SetServer(OutConfig)

                updateStats(OutConfig)
            }
        })
    }
}