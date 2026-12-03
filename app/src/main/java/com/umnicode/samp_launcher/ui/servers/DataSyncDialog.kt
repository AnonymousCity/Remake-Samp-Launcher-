package com.umnicode.samp_launcher.ui.servers

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import com.umnicode.samp_launcher.R
import java.util.concurrent.atomic.AtomicBoolean

object DataSyncDialog {
    private val main = Handler(Looper.getMainLooper())

    private fun mb(b: Long) = String.format("%.1f MB", b / 1048576.0)

    /** Cek file yang kurang di background; kalau ada, tampilkan dialog unduhan. */
    fun checkAndPrompt(act: Activity, onDone: () -> Unit) {
        if (act.getString(R.string.data_manifest_url).isBlank()) return
        if (!GameData.isGameInstalled(act)) return

        Thread {
            val plan = try {
                DataSync.computePlan(act, DataSync.fetchManifest(act))
            } catch (e: Exception) { null }

            if (plan != null && plan.missing.isNotEmpty()) {
                main.post { if (!act.isFinishing) show(act, plan, onDone) }
            }
        }.start()
    }

    private fun show(act: Activity, plan: DataSync.Plan, onDone: () -> Unit) {
        val v = LayoutInflater.from(act).inflate(R.layout.dialog_data_sync, null)
        val dialog = AlertDialog.Builder(act).setView(v).setCancelable(false).create()
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val status: TextView = v.findViewById(R.id.sync_status)
        val file: TextView = v.findViewById(R.id.sync_file)
        val percent: TextView = v.findViewById(R.id.sync_percent)
        val bar: ProgressBar = v.findViewById(R.id.sync_bar)
        val btnMain: Button = v.findViewById(R.id.sync_btn_main)
        val btnCancel: Button = v.findViewById(R.id.sync_btn_cancel)

        val cancel = AtomicBoolean(false)
        var finished = false
        bar.max = 1000

        status.text = "${plan.missing.size} file belum lengkap (${mb(plan.totalBytes)})"
        if (GameData.isFallbackDir(act, plan.root)) {
            file.text = "Disimpan di ${plan.root.path}. Pindahkan ke folder data game setelah selesai."
        } else {
            file.text = ""
        }
        btnMain.text = "DOWNLOAD"

        fun start() {
            cancel.set(false)
            btnMain.isEnabled = false
            btnMain.alpha = 0.6f
            status.text = "Mengunduh..."
            Thread {
                val ok = try {
                    DataSync.download(plan, cancel) { done, total, name ->
                        main.post {
                            val p = if (total > 0) (done * 1000 / total).toInt() else 0
                            bar.progress = p
                            percent.text = "${p / 10}%  •  ${mb(done)} / ${mb(total)}"
                            file.text = name
                        }
                    }
                } catch (e: Exception) { false }

                main.post {
                    if (cancel.get()) return@post
                    btnMain.isEnabled = true
                    btnMain.alpha = 1f
                    if (ok) {
                        finished = true
                        bar.progress = 1000
                        percent.text = "100%"
                        status.text = "Data lengkap!"
                        btnMain.text = "OK"
                    } else {
                        status.text = "Gagal mengunduh. Cek koneksi lalu coba lagi."
                        btnMain.text = "RETRY"
                    }
                }
            }.start()
        }

        btnMain.setOnClickListener {
            if (finished) { dialog.dismiss(); onDone() } else start()
        }
        btnCancel.setOnClickListener {
            cancel.set(true)
            dialog.dismiss()
        }
        dialog.show()
    }
}
