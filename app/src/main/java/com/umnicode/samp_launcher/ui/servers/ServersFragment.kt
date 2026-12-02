package com.umnicode.samp_launcher.ui.servers

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.umnicode.samp_launcher.R
import com.umnicode.samp_launcher.core.SAMP.Enums.SAMPPackageStatus
import com.umnicode.samp_launcher.core.SAMP.SAMPInstaller
import com.umnicode.samp_launcher.core.ServerConfig
import com.umnicode.samp_launcher.ui.home.PortFilter
import com.umnicode.samp_launcher.ui.widgets.SAMP_InstallerView

class ServersFragment : Fragment() {
    private var rootView: View? = null

    override fun onCreateView(
            inflater: LayoutInflater,
            container: ViewGroup?,
            savedInstanceStatus: Bundle?
    ): View? {
        val root = inflater.inflate(R.layout.fragment_servers, container, false)
        this.rootView = root

        root.findViewById<Button>(R.id.servers_add_btn).setOnClickListener {
            showAddDialog()
        }

        // Tampilkan data tersimpan dulu, lalu segarkan statusnya
        renderList()
        refreshStatuses()
        return root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        this.rootView = null
    }

    private fun refreshStatuses() {
        val ctx = context ?: return
        ServerStore.refreshAll(ctx) {
            if (isAdded) renderList()
        }
    }

    private fun renderList() {
        val root = rootView ?: return
        val ctx = context ?: return

        val list = ServerStore.getAll(ctx)
        val listContainer: LinearLayout = root.findViewById(R.id.servers_list)
        val empty: TextView = root.findViewById(R.id.servers_empty)

        listContainer.removeAllViews()
        empty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE

        for (server in list) {
            val item = LayoutInflater.from(ctx).inflate(R.layout.item_server, listContainer, false)
            bindItem(item, server)
            listContainer.addView(item)
        }
    }

    private fun bindItem(item: View, server: SavedServer) {
        val dot: TextView = item.findViewById(R.id.item_status_dot)
        val name: TextView = item.findViewById(R.id.item_name)
        val address: TextView = item.findViewById(R.id.item_address)
        val players: TextView = item.findViewById(R.id.item_players)
        val delete: TextView = item.findViewById(R.id.item_delete)

        val addressText = "${server.ip}:${server.port}"
        name.text = if (server.name.isEmpty()) addressText else server.name
        address.text = addressText

        if (!server.checked) {
            dot.setTextColor(0xFF8F80B5.toInt())
            players.text = "Memeriksa..."
        } else if (server.online) {
            dot.setTextColor(0xFF4ADE80.toInt())
            players.text = "${server.players}/${server.maxPlayers} players online"
        } else {
            dot.setTextColor(0xFFFF6B6B.toInt())
            players.text = "Offline"
        }

        item.setOnClickListener { showServerDialog(server) }
        delete.setOnClickListener { confirmDelete(server) }
    }

    // Klik server: Play atau Cancel
    private fun showServerDialog(server: SavedServer) {
        val act = activity ?: return

        val addressText = "${server.ip}:${server.port}"
        val status = if (!server.checked) {
            "Memeriksa..."
        } else if (server.online) {
            "${server.players}/${server.maxPlayers} players online"
        } else {
            "Offline"
        }

        AlertDialog.Builder(act)
                .setTitle(if (server.name.isEmpty()) addressText else server.name)
                .setMessage(addressText + "\n" + status)
                .setPositiveButton("Play") { _, _ -> playServer(server) }
                .setNegativeButton("Cancel", null)
                .show()
    }

    private fun playServer(server: SavedServer) {
        val act = activity ?: return
        ServerStore.setSelected(act, server.ip, server.port)

        if (SAMPInstaller.IsInstalled(act.packageManager, act.resources) != SAMPPackageStatus.FOUND) {
            Toast.makeText(act, "Install SAMP dulu", Toast.LENGTH_SHORT).show()
            SAMP_InstallerView.InstallThroughAlert(act)
            return
        }

        GameLauncher.launch(act, server)
    }

    private fun confirmDelete(server: SavedServer) {
        val act = activity ?: return

        AlertDialog.Builder(act)
                .setTitle("Hapus server?")
                .setMessage("${server.ip}:${server.port}")
                .setPositiveButton("Hapus") { _, _ ->
                    ServerStore.remove(act, server)
                    renderList()
                }
                .setNegativeButton("Batal", null)
                .show()
    }

    private fun showAddDialog() {
        val act = activity ?: return

        val form = LayoutInflater.from(act).inflate(R.layout.dialog_add_server, null)
        val ipEdit: EditText = form.findViewById(R.id.ip)
        val portEdit: EditText = form.findViewById(R.id.port)
        val passwordEdit: EditText = form.findViewById(R.id.password)
        portEdit.filters = Array(1) { PortFilter() }

        val dialog = AlertDialog.Builder(act)
                .setTitle("Add server")
                .setView(form)
                .setPositiveButton("Add", null)
                .setNegativeButton("Cancel", null)
                .create()

        // Listener dipasang setelah dialog tampil supaya tidak menutup otomatis saat input salah
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val ip = ipEdit.text.toString().trim()
                val portValue = portEdit.text.toString().toIntOrNull() ?: 7777
                val port = if (portValue in 1..65535) portValue else 7777

                if (!ServerConfig.IsIPCorrect(ip)) {
                    Toast.makeText(act, "IP tidak valid (contoh: 123.45.67.89)", Toast.LENGTH_SHORT).show()
                } else {
                    ServerStore.add(act, SavedServer(ip, port, passwordEdit.text.toString()))
                    dialog.dismiss()
                    renderList()
                    refreshStatuses()
                }
            }
        }

        dialog.show()
    }
}