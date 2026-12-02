package com.umnicode.samp_launcher.core.SAMP;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.umnicode.samp_launcher.MainActivity;
import com.umnicode.samp_launcher.R;
import com.umnicode.samp_launcher.core.SAMP.Enums.SAMPInstallerStatus;

// Menjaga proses tetap hidup selama unduhan/ekstrak berjalan
public class InstallService extends Service {
    private static final String CHANNEL_ID = "samp_install";
    private static final int NOTIFICATION_ID = 1001;
    private static final long WAKE_LOCK_TIMEOUT = 2 * 60 * 60 * 1000L; // 2 jam
    private static final long STOP_DELAY = 1500; // ms

    private static final Handler MainHandler = new Handler(Looper.getMainLooper());
    private static boolean Running = false;
    private static Runnable PendingStop = null;

    private PowerManager.WakeLock WakeLock = null;

    // Dipanggil oleh SAMPInstaller setiap status berubah
    public static synchronized void OnInstallerStatus(Context context, SAMPInstallerStatus Status){
        if (context == null) return;

        final Context App = context.getApplicationContext() != null ? context.getApplicationContext() : context;

        boolean Active = Status == SAMPInstallerStatus.DOWNLOADING ||
                         Status == SAMPInstallerStatus.EXTRACTING;

        if (Active){
            // Batalkan penghentian yang tertunda
            if (PendingStop != null){
                MainHandler.removeCallbacks(PendingStop);
                PendingStop = null;
            }

            if (!Running){
                try {
                    ContextCompat.startForegroundService(App, new Intent(App, InstallService.class));
                    Running = true;
                }catch (Exception e){
                    Log.e("InstallService", "Failed to start service - " + e.getMessage());
                }
            }
        }else if (Running && PendingStop == null){
            // Tunda sebentar supaya tidak berhenti sebelum startForeground() dipanggil
            PendingStop = new Runnable() {
                public void run() {
                    synchronized (InstallService.class){
                        PendingStop = null;
                        Running = false;
                        App.stopService(new Intent(App, InstallService.class));
                    }
                }
            };
            MainHandler.postDelayed(PendingStop, STOP_DELAY);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        CreateChannel();

        Intent Open = new Intent(this, MainActivity.class);
        Open.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent Pending = PendingIntent.getActivity(this, 0, Open, 0);

        Notification Notif = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle(getString(R.string.app_name))
                .setContentText("Mengunduh dan memasang data SAMP...")
                .setSmallIcon(android.R.drawable.stat_sys_download)
                .setContentIntent(Pending)
                .setOngoing(true)
                .setProgress(0, 0, true)
                .build();

        startForeground(NOTIFICATION_ID, Notif);

        if (WakeLock == null){
            PowerManager Power = (PowerManager) getSystemService(Context.POWER_SERVICE);
            if (Power != null){
                WakeLock = Power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "RyzeLauncher:Install");
                WakeLock.acquire(WAKE_LOCK_TIMEOUT);
            }
        }

        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        if (WakeLock != null && WakeLock.isHeld()) WakeLock.release();
        WakeLock = null;
        stopForeground(true);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void CreateChannel(){
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O){
            NotificationChannel Channel = new NotificationChannel(CHANNEL_ID, "Install SAMP", NotificationManager.IMPORTANCE_LOW);
            NotificationManager Manager = getSystemService(NotificationManager.class);
            if (Manager != null) Manager.createNotificationChannel(Channel);
        }
    }
}
