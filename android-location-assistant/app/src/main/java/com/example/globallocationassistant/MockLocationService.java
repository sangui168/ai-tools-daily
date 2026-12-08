package com.example.globallocationassistant;

import android.app.*;
import android.content.*;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;
import android.os.IBinder;
import android.os.SystemClock;

public class MockLocationService extends Service {
    public static final String ACTION_START="com.example.globallocationassistant.START";
    private LocationManager manager; private boolean providerReady=false; private double lat,lon; private String label="所选城市";
    @Override public void onCreate(){super.onCreate();manager=(LocationManager)getSystemService(LOCATION_SERVICE);}
    @Override public int onStartCommand(Intent intent,int flags,int id){
        if(intent==null)return START_NOT_STICKY;
        if(ACTION_START.equals(intent.getAction())){
            lat=intent.getDoubleExtra("lat",0);lon=intent.getDoubleExtra("lon",0);label=intent.getStringExtra("label");
            createChannel();startForeground(7,notification());
            try{
                try{manager.addTestProvider(LocationManager.GPS_PROVIDER,false,false,false,false,true,true,true, android.location.Criteria.POWER_LOW, android.location.Criteria.ACCURACY_FINE);}
                catch(IllegalArgumentException alreadyExists){}
                manager.setTestProviderEnabled(LocationManager.GPS_PROVIDER,true);providerReady=true;pushLocation();
            }catch(SecurityException|IllegalArgumentException e){stopForeground(true);stopSelf();android.util.Log.e("LocationAssistant","Mock provider rejected; select this app in Developer options.",e);}
        }
        return START_STICKY;
    }
    private void pushLocation(){
        if(!providerReady)return;
        Location l=new Location(LocationManager.GPS_PROVIDER);l.setLatitude(lat);l.setLongitude(lon);l.setAccuracy(5f);l.setAltitude(0);l.setBearing(0);l.setSpeed(0);
        l.setTime(System.currentTimeMillis());l.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());
        try{manager.setTestProviderLocation(LocationManager.GPS_PROVIDER,l);}catch(Exception e){android.util.Log.e("LocationAssistant","Unable to update mock location",e);}
    }
    private void createChannel(){if(Build.VERSION.SDK_INT>=26){NotificationChannel c=new NotificationChannel("mock_location","模拟定位服务",NotificationManager.IMPORTANCE_LOW);getSystemService(NotificationManager.class).createNotificationChannel(c);}}
    private Notification notification(){
        Intent open=new Intent(this,MainActivity.class);PendingIntent pi=PendingIntent.getActivity(this,0,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,"mock_location"):new Notification.Builder(this);
        return b.setContentTitle("全球定位助手正在运行").setContentText("模拟位置："+label+" · "+lat+", "+lon).setSmallIcon(android.R.drawable.ic_menu_mylocation).setContentIntent(pi).setOngoing(true).build();
    }
    @Override public void onDestroy(){try{if(providerReady){manager.setTestProviderEnabled(LocationManager.GPS_PROVIDER,false);manager.removeTestProvider(LocationManager.GPS_PROVIDER);}}catch(Exception ignored){}super.onDestroy();}
    @Override public IBinder onBind(Intent intent){return null;}
}
