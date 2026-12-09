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
 private LocationManager manager; private boolean gpsReady=false,networkReady=false;
 private double lat,lon; private String label="所选城市";
 @Override public void onCreate(){super.onCreate();manager=(LocationManager)getSystemService(LOCATION_SERVICE);}
 @Override public int onStartCommand(Intent intent,int flags,int id){
  if(intent==null)return START_NOT_STICKY;
  if(ACTION_START.equals(intent.getAction())){
   lat=intent.getDoubleExtra("lat",0);lon=intent.getDoubleExtra("lon",0);label=intent.getStringExtra("label");
   createChannel();startForeground(7,notification());
   try{
    gpsReady=prepare(LocationManager.GPS_PROVIDER,true);
    networkReady=prepare(LocationManager.NETWORK_PROVIDER,false);
    if(!gpsReady)throw new IllegalStateException("GPS模拟定位提供器启动失败");
    pushLocation();
   }catch(Exception e){android.util.Log.e("LocationAssistant","Mock location failed",e);stopForeground(true);stopSelf();}
  }
  return START_NOT_STICKY;
 }
 private boolean prepare(String name,boolean gps){
  try{
   try{manager.addTestProvider(name,false,false,false,false,true,true,true,android.location.Criteria.POWER_LOW,gps?android.location.Criteria.ACCURACY_FINE:android.location.Criteria.ACCURACY_COARSE);}
   catch(IllegalArgumentException exists){}
   manager.setTestProviderEnabled(name,true);return true;
  }catch(Exception e){android.util.Log.w("LocationAssistant","Cannot activate "+name,e);return false;}
 }
 private void pushLocation(){pushOne(LocationManager.GPS_PROVIDER,5f);if(networkReady)pushOne(LocationManager.NETWORK_PROVIDER,25f);}
 private void pushOne(String provider,float accuracy){
  Location l=new Location(provider);l.setLatitude(lat);l.setLongitude(lon);l.setAccuracy(accuracy);l.setAltitude(0);l.setBearing(0);l.setSpeed(0);
  l.setTime(System.currentTimeMillis());l.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());
  try{manager.setTestProviderLocation(provider,l);}catch(Exception e){android.util.Log.e("LocationAssistant","Unable to update "+provider,e);}
 }
 private void createChannel(){if(Build.VERSION.SDK_INT>=26){NotificationChannel c=new NotificationChannel("mock_location","模拟定位服务",NotificationManager.IMPORTANCE_LOW);getSystemService(NotificationManager.class).createNotificationChannel(c);}}
 private Notification notification(){
  Intent open=new Intent(this,MainActivity.class);PendingIntent pi=PendingIntent.getActivity(this,0,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,"mock_location"):new Notification.Builder(this);
  return b.setContentTitle("全球定位助手正在运行").setContentText("模拟位置："+label+" · "+lat+", "+lon).setSmallIcon(android.R.drawable.ic_menu_mylocation).setContentIntent(pi).setOngoing(true).build();
 }
 @Override public void onDestroy(){try{if(gpsReady){manager.setTestProviderEnabled(LocationManager.GPS_PROVIDER,false);manager.removeTestProvider(LocationManager.GPS_PROVIDER);}if(networkReady){manager.setTestProviderEnabled(LocationManager.NETWORK_PROVIDER,false);manager.removeTestProvider(LocationManager.NETWORK_PROVIDER);}}catch(Exception ignored){}super.onDestroy();}
 @Override public IBinder onBind(Intent intent){return null;}
}