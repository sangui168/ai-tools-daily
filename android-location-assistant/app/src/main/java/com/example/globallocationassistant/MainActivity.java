package com.example.globallocationassistant;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.*;
import android.graphics.Typeface;
import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends Activity {
    static class City {
        String name; double lat, lon;
        City(String n,double a,double o){name=n;lat=a;lon=o;}
        public String toString(){return name+"  ("+String.format(Locale.US,"%.4f, %.4f",lat,lon)+")";}
    }
    private final ArrayList<City> all = new ArrayList<>(), shown = new ArrayList<>();
    private ArrayAdapter<City> adapter; private City selected; private TextView status;
    @Override public void onCreate(Bundle b) {
        super.onCreate(b); seedCities();
        LinearLayout root=new LinearLayout(this); root.setOrientation(1); root.setPadding(24,28,24,24); root.setBackgroundColor(0xFFF5F7FA);
        TextView title=new TextView(this); title.setText("全球定位助手"); title.setTextSize(26); title.setTypeface(null,Typeface.BOLD); title.setTextColor(0xFF172B4D); root.addView(title);
        TextView sub=new TextView(this); sub.setText("选择城市 → 开启模拟定位 → 返回微信测试附近的人"); sub.setTextSize(14); sub.setTextColor(0xFF526277); sub.setPadding(0,8,0,18); root.addView(sub);
        EditText search=new EditText(this); search.setSingleLine(true); search.setHint("搜索国家或城市"); root.addView(search);
        ListView list=new ListView(this); shown.addAll(all); adapter=new ArrayAdapter<City>(this,android.R.layout.simple_list_item_1,shown); list.setAdapter(adapter); root.addView(list,new LinearLayout.LayoutParams(-1,0,1));
        status=new TextView(this); status.setText("尚未选择城市"); status.setTextSize(14); status.setTextColor(0xFF334155); status.setPadding(0,12,0,12); root.addView(status);
        Button apply=new Button(this); apply.setText("设置为模拟位置"); root.addView(apply);
        Button dev=new Button(this); dev.setText("打开开发者选项"); root.addView(dev);
        Button wx=new Button(this); wx.setText("打开微信"); root.addView(wx); setContentView(root);
        list.setOnItemClickListener((p,v,pos,id)->{selected=shown.get(pos);status.setText("已选择："+selected.name+"\n"+selected.lat+", "+selected.lon);});
        search.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int st,int c,int a){}
            public void onTextChanged(CharSequence s,int st,int before,int count){shown.clear();for(City c:all)if(c.name.toLowerCase(Locale.ROOT).contains(s.toString().toLowerCase(Locale.ROOT)))shown.add(c);adapter.notifyDataSetChanged();}
            public void afterTextChanged(android.text.Editable e){}
        });
        apply.setOnClickListener(v->startMock());
        dev.setOnClickListener(v->{try{startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS));}catch(Exception e){startActivity(new Intent(Settings.ACTION_SETTINGS));}});
        wx.setOnClickListener(v->{Intent i=getPackageManager().getLaunchIntentForPackage("com.tencent.mm");if(i!=null)startActivity(i);else Toast.makeText(this,"未找到微信，请先安装微信",Toast.LENGTH_LONG).show();});
        if(Build.VERSION.SDK_INT>=23 && checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED) requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},10);
    }
    private void startMock(){
        if(selected==null){Toast.makeText(this,"请先选择一个城市",Toast.LENGTH_SHORT).show();return;}
        Intent i=new Intent(this,MockLocationService.class); i.setAction(MockLocationService.ACTION_START);i.putExtra("lat",selected.lat);i.putExtra("lon",selected.lon);i.putExtra("label",selected.name);
        try{if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);status.setText("已发送模拟位置："+selected.name+"\n请在开发者选项中将“选择模拟位置信息应用”设为“全球定位助手”。");}
        catch(Exception e){status.setText("启动失败："+e.getMessage()+"\n请先在开发者选项中选择本应用为模拟位置信息应用。");}
    }
    private void seedCities(){
        all.add(new City("美国 · 纽约",40.7128,-74.0060));all.add(new City("美国 · 洛杉矶",34.0522,-118.2437));all.add(new City("美国 · 旧金山",37.7749,-122.4194));all.add(new City("美国 · 芝加哥",41.8781,-87.6298));
        all.add(new City("印度 · 孟买",19.0760,72.8777));all.add(new City("印度 · 新德里",28.6139,77.2090));all.add(new City("英国 · 伦敦",51.5072,-0.1276));all.add(new City("法国 · 巴黎",48.8566,2.3522));
        all.add(new City("日本 · 东京",35.6762,139.6503));all.add(new City("韩国 · 首尔",37.5665,126.9780));all.add(new City("新加坡 · 新加坡",1.3521,103.8198));all.add(new City("泰国 · 曼谷",13.7563,100.5018));
        all.add(new City("阿联酋 · 迪拜",25.2048,55.2708));all.add(new City("澳大利亚 · 悉尼",-33.8688,151.2093));all.add(new City("加拿大 · 多伦多",43.6532,-79.3832));all.add(new City("巴西 · 圣保罗",-23.5505,-46.6333));
        all.add(new City("德国 · 柏林",52.5200,13.4050));all.add(new City("意大利 · 罗马",41.9028,12.4964));all.add(new City("中国 · 上海",31.2304,121.4737));all.add(new City("中国 · 北京",39.9042,116.4074));
    }
}
