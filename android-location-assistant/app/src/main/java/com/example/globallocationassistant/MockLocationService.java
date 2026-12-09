package com.example.globallocationassistant;

import android.app.*;
import android.content.*;
import android.location.Location;
import android.location.LocationManager;
import android.location.LocationProvider;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;

public class MockLocationService extends Service {
    public static final String ACTION_START = "com.example.globallocationassistant.START";
    private LocationManager manager;
    private boolean gpsReady = false, networkReady = false;
    private double lat, lon;
    private String label = "所选城市";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable updater = new Runnable() {
        @Override public void run() {
            if (!gpsReady && !networkReady) return;
            pushLocation();
            handler.postDelayed(this, 2000);
        }
    };

    @Override public void onCreate() {
        super.onCreate();
        manager = (LocationManager) getSystemService(LOCATION_SERVICE);
    }

    @Override public int onStartCommand(Intent intent, int flags, int id) {
        if (intent == null || !ACTION_START.equals(intent.getAction())) return START_NOT_STICKY;
        lat = intent.getDoubleExtra("lat", 0);
        lon = intent.getDoubleExtra("lon", 0);
        label = intent.getStringExtra("label");
        createChannel();
        startForeground(7, notification("正在启动模拟定位：" + label));
        handler.removeCallbacks(updater);
        try {
            gpsReady = prepare(LocationManager.GPS_PROVIDER, true);
            networkReady = prepare(LocationManager.NETWORK_PROVIDER, false);
            if (!gpsReady && !networkReady) {
                throw new IllegalStateException("GPS 和网络模拟定位提供器均启动失败。请确认开发者选项已选择“全球定位助手”，并打开系统“位置信息”。");
            }
            pushLocation();
            handler.postDelayed(updater, 2000);
            updateNotification("模拟位置已持续发送：" + label);
        } catch (Exception e) {
            android.util.Log.e("LocationAssistant", "Mock location failed", e);
            updateNotification("模拟定位失败：" + e.getClass().getSimpleName() + "：" + e.getMessage());
            handler.removeCallbacks(updater);
            gpsReady = false;
            networkReady = false;
            stopSelf();
        }
        return START_STICKY;
    }

    private boolean prepare(String name, boolean gps) {
        try {
            try {
                manager.addTestProvider(name, false, false, false, false, true, true, true,
                    android.location.Criteria.POWER_LOW,
                    gps ? android.location.Criteria.ACCURACY_FINE : android.location.Criteria.ACCURACY_COARSE);
            } catch (IllegalArgumentException alreadyExists) {
                // Provider was registered by a previous service instance.
            }
            manager.setTestProviderEnabled(name, true);
            return true;
        } catch (Exception e) {
            android.util.Log.e("LocationAssistant", "Cannot activate " + name, e);
            return false;
        }
    }

    private void pushLocation() {
        if (gpsReady) pushOne(LocationManager.GPS_PROVIDER, 5f);
        if (networkReady) pushOne(LocationManager.NETWORK_PROVIDER, 25f);
    }

    private void pushOne(String provider, float accuracy) {
        try {
            Bundle extras = new Bundle();
            manager.setTestProviderStatus(provider, LocationProvider.AVAILABLE, extras, System.currentTimeMillis());
        } catch (Exception e) {
            android.util.Log.w("LocationAssistant", "Unable to set provider status " + provider, e);
        }
        Location location = new Location(provider);
        location.setLatitude(lat);
        location.setLongitude(lon);
        location.setAccuracy(accuracy);
        location.setAltitude(0);
        location.setBearing(0);
        location.setSpeed(0);
        location.setTime(System.currentTimeMillis());
        location.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());
        try {
            manager.setTestProviderLocation(provider, location);
        } catch (Exception e) {
            android.util.Log.e("LocationAssistant", "Unable to update " + provider, e);
        }
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel("mock_location", "模拟定位服务", NotificationManager.IMPORTANCE_LOW);
            getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
    }

    private Notification buildNotification(String message) {
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent pending = PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, "mock_location") : new Notification.Builder(this);
        return builder.setContentTitle("全球定位助手")
            .setContentText(message)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentIntent(pending)
            .setOngoing(true)
            .build();
    }

    private Notification notification(String message) { return buildNotification(message); }

    private void updateNotification(String message) {
        ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).notify(7, buildNotification(message));
    }

    @Override public void onDestroy() {
        handler.removeCallbacks(updater);
        try {
            if (gpsReady) {
                manager.setTestProviderEnabled(LocationManager.GPS_PROVIDER, false);
                manager.removeTestProvider(LocationManager.GPS_PROVIDER);
            }
            if (networkReady) {
                manager.setTestProviderEnabled(LocationManager.NETWORK_PROVIDER, false);
                manager.removeTestProvider(LocationManager.NETWORK_PROVIDER);
            }
        } catch (Exception e) {
            android.util.Log.w("LocationAssistant", "Provider cleanup failed", e);
        }
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
