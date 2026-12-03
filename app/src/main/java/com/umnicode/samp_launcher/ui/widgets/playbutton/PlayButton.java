package com.umnicode.samp_launcher.ui.widgets.playbutton;
import android.content.Context;
import android.content.res.Resources;
import android.util.AttributeSet;
import android.view.View;

import androidx.core.app.ActivityCompat;

import com.umnicode.samp_launcher.LauncherApplication;
import com.umnicode.samp_launcher.R;
import com.umnicode.samp_launcher.core.SAMP.Components.TaskStatus;
import com.umnicode.samp_launcher.core.SAMP.Enums.InstallStatus;
import com.umnicode.samp_launcher.core.SAMP.Enums.SAMPPackageStatus;
import com.umnicode.samp_launcher.core.SAMP.SAMPInstaller;
import com.umnicode.samp_launcher.core.SAMP.SAMPInstallerCallback;
import com.umnicode.samp_launcher.core.SAMP.Enums.SAMPInstallerStatus;
import com.umnicode.samp_launcher.core.ServerConfig;
import com.umnicode.samp_launcher.core.Utils;
import com.umnicode.samp_launcher.ui.servers.GameData; // BARU
import com.umnicode.samp_launcher.ui.widgets.SAMP_InstallerView;

public class PlayButton extends androidx.appcompat.widget.AppCompatButton {
    private static final int COLOR_TEXT = 0xFFFFFFFF;
    private static final String TEXT_DATA_AVAILABLE = "DATA AVAILABLE"; // BARU (ganti "PLAY" kalau mau)

    private PlayButtonAction Action;
    private ServerConfig Config;

    private SAMPLaunchCallback OnSAMPLaunch;
    private Context _Context;

    private SAMPInstallerCallback Callback;

    // BARU: true kalau game terpasang dan folder data ada isinya (dipasang manual / lewat installer)
    private boolean DataAvailable = false;

    public PlayButton(Context context) {
        super(context);
        Init(context);
    }
    public PlayButton(Context context, AttributeSet attrs) {
        super(context, attrs);
        Init(context);
    }
    public PlayButton(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        Init(context);
    }

    protected void onDetachedFromWindow(){
        super.onDetachedFromWindow();

        // Unregister callback from installer
        this.GetApplication().Installer.Callbacks.remove(this.Callback);
    }

    public void SetServerConfig(ServerConfig Config){
        this.Config = Config;
        Resources resources = this._Context.getResources();

        if (!this.isInEditMode()) {
            // Check for SAMP ( but do not update action, because we check for this in init() and installer listener )
            if (SAMPInstaller.IsInstalled(this._Context.getPackageManager(), resources) != SAMPPackageStatus.FOUND) {
                return;
            }

            // Check does server config is correct
            if (ServerConfig.IsStatusError(Config.Status)) {
                UpdateAction(PlayButtonAction.SHOW_SERVER_INCORRECT);
                return;
            }

            this.UpdateAction(PlayButtonAction.LAUNCH_SAMP);
        }else{
            this.setText("[In editor preview]"); // Set preview text for editor
        }
    }

    public PlayButtonAction GetAction(){
        return this.Action;
    }

    public void SetOnSAMPLaunchCallback(SAMPLaunchCallback Callback){
        this.OnSAMPLaunch = Callback;
    }

    // BARU: panggil dari HomeFragment.onResume() supaya tombol ikut berubah
    // setelah kamu memasang data lewat ZArchiver lalu kembali ke launcher.
    public void RefreshDataState(){
        if (this.isInEditMode()) return;

        // Jangan ganggu proses download / ekstrak / instal yang sedang berjalan
        if (this.GetApplication().Installer.GetStatus() != SAMPInstallerStatus.NONE) return;

        // Jangan timpa pesan "Server info incorrect"
        if (this.Action == PlayButtonAction.SHOW_SERVER_INCORRECT) return;

        this.DataAvailable = ComputeDataAvailable();
        this.UpdateActionByInstallerStatus(SAMPInstallerStatus.NONE, true);
    }

    private boolean ComputeDataAvailable(){
        try {
            return GameData.INSTANCE.isGameInstalled(this._Context)
                    && GameData.INSTANCE.hasData(this._Context);
        } catch (Exception e) {
            return false;
        }
    }

    private void Init(Context context){
        this._Context = context;
        this.SetServerConfig(new ServerConfig());

        // Bind on clicked
        this.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                if (Action == PlayButtonAction.INSTALL_SAMP){
                    SAMP_InstallerView.InstallThroughAlert(_Context);
                }else if (Action == PlayButtonAction.INSTALL_SAMP_APK) {
                    ((LauncherApplication) _Context.getApplicationContext()).Installer.OpenInstalledAPK();
                }else if (Action == PlayButtonAction.INSTALL_SAMP_CACHE){
                    ((LauncherApplication) _Context.getApplicationContext()).Installer.InstallOnlyCache(_Context);
                }else if (Action == PlayButtonAction.LAUNCH_SAMP){
                    OnSAMPLaunch.Launch();
                }
            }
        });

        // BARU: cek data sebelum menentukan tombol
        this.DataAvailable = ComputeDataAvailable();

        // Force update
        this.UpdateActionByInstallerStatus(this.GetApplication().Installer.GetStatus(), true);

        // Create callback
        this.Callback = new SAMPInstallerCallback() {
            public void OnStatusChanged(SAMPInstallerStatus Status) {
                UpdateActionByInstallerStatus(Status, false);
            }
            public void OnDownloadProgressChanged(TaskStatus Status) {
                if (Action == PlayButtonAction.SHOW_DOWNLOAD_STATUS) {
                    UpdateDownloadTaskStatus(Status);
                }
            }
            public void OnExtractProgressChanged(TaskStatus Status) {
                if (Action == PlayButtonAction.SHOW_EXTRACT_STATUS){
                    UpdateExtractTaskStatus(Status);
                }
            }

            public void OnInstallFinished(InstallStatus Status) {
                if (Status == InstallStatus.SUCCESSFUL){
                    DataAvailable = ComputeDataAvailable(); // BARU
                    UpdateAction(PlayButtonAction.LAUNCH_SAMP);
                }else{
                    UpdateAction(PlayButtonAction.INSTALL_SAMP);
                }
            }
        };

        // Bind to installer Status change
        ((LauncherApplication)this._Context.getApplicationContext()).Installer.Callbacks.add(this.Callback);
    }

    // Utils
    private LauncherApplication GetApplication(){
        return (LauncherApplication)this._Context.getApplicationContext();
    }

    private void UpdateDownloadTaskStatus(TaskStatus Status){
        this.setText(String.format(this._Context.getResources().getString(R.string.play_button_show_download_status), Status.File, Status.FilesNumber));
    }
    private void UpdateExtractTaskStatus(TaskStatus Status){
        this.setText(String.format(this._Context.getResources().getString(R.string.play_button_show_extract_status), Utils.BytesToMB(Status.Done), Utils.BytesToMB(Status.FullSize)));
    }

    private void UpdateActionByInstallerStatus(SAMPInstallerStatus Status, boolean ProceedNone){
        if (Status == SAMPInstallerStatus.DOWNLOADING){
            UpdateAction(PlayButtonAction.SHOW_DOWNLOAD_STATUS);
        }else if (Status == SAMPInstallerStatus.EXTRACTING){
            UpdateAction(PlayButtonAction.SHOW_EXTRACT_STATUS);
        }else if (Status == SAMPInstallerStatus.WAITING_FOR_APK_INSTALL){
            UpdateAction(PlayButtonAction.INSTALL_SAMP_APK);
        }else if (Status == SAMPInstallerStatus.PREPARING){
            // Ketuk tombol untuk membuka dialog installer (ada tombol Cancel)
            UpdateAction(PlayButtonAction.INSTALL_SAMP);
            this.setText("Preparing...");
        }else if (Status == SAMPInstallerStatus.NONE){
            if (ProceedNone){
                SAMPPackageStatus PkgStatus = SAMPInstaller.IsInstalled(this._Context.getPackageManager(), this._Context.getResources());

                // BARU: data ditemukan (dan game terpasang) -> tombol "DATA AVAILABLE"
                if (this.DataAvailable || PkgStatus == SAMPPackageStatus.FOUND){
                    UpdateAction(PlayButtonAction.LAUNCH_SAMP);
                }else if (PkgStatus == SAMPPackageStatus.CACHE_NOT_FOUND){
                    UpdateAction(PlayButtonAction.INSTALL_SAMP_CACHE);
                } else {
                    UpdateAction(PlayButtonAction.INSTALL_SAMP);
                }
            }
        }
    }

    private void UpdateAction(PlayButtonAction NewAction){
        Resources resources = this._Context.getResources();

        // Active actions
        if (NewAction == PlayButtonAction.INSTALL_SAMP){
            // Install SAMP cache
            this.setText(resources.getString(R.string.play_button_install_SAMP));
            this.setTextColor(COLOR_TEXT);

            this.setEnabled(true);
        }else if (NewAction == PlayButtonAction.INSTALL_SAMP_APK){
            // Install SAMP apk
            this.setText(resources.getString(R.string.play_button_install_SAMP_APK));
            this.setTextColor(COLOR_TEXT);

            this.setEnabled(true);
        }else if (NewAction == PlayButtonAction.INSTALL_SAMP_CACHE){
            // If everything is ok - we can launch game by clicking button
            this.setText(resources.getString(R.string.play_button_install_SAMP_CACHE));
            this.setTextColor(COLOR_TEXT);

            this.setEnabled(true);
        } else if (NewAction == PlayButtonAction.LAUNCH_SAMP){
            // If everything is ok - we can launch game by clicking button
            // BARU: kalau data ditemukan, teks jadi "DATA AVAILABLE"
            this.setText(this.DataAvailable
                    ? TEXT_DATA_AVAILABLE
                    : resources.getString(R.string.play_button_launch_SAMP));
            this.setTextColor(COLOR_TEXT);

            this.setEnabled(true);
        }

        // Passive actions
        else if (NewAction == PlayButtonAction.SHOW_SERVER_INCORRECT){
            this.setText(resources.getString(R.string.play_button_server_incorrect));
            this.setTextColor(COLOR_TEXT);

            this.setEnabled(false);
        }else if (NewAction == PlayButtonAction.SHOW_EXTRACT_STATUS){
            this.UpdateExtractTaskStatus(this.GetApplication().Installer.GetCurrentTaskStatus());
            this.setTextColor(COLOR_TEXT);

            this.setEnabled(false);
        } else if (NewAction == PlayButtonAction.SHOW_DOWNLOAD_STATUS){
            this.UpdateDownloadTaskStatus(this.GetApplication().Installer.GetCurrentTaskStatus());
            this.setTextColor(COLOR_TEXT);

            this.setEnabled(false);
        }

        // Tombol nonaktif dibuat sedikit pudar
        this.setAlpha(this.isEnabled() ? 1f : 0.7f);

        this.Action = NewAction;
    }
}
