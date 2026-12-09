package com.example.globallocationassistant;

import android.Manifest;
import android.app.Activity;
import android.app.AppOpsManager;
import android.os.Process;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.graphics.Typeface;
import android.widget.*;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends Activity {
    static class City {
        String country, englishCountry, region, name; double lat, lon;
        City(String c,String e,String r,String n,double a,double o){country=c;englishCountry=e;region=r;name=n;lat=a;lon=o;}
        public String toString(){return country+" · "+name+(region.isEmpty()?"":"（"+region+"）");}
        boolean matches(String q){String x=q.toLowerCase(Locale.ROOT);return country.toLowerCase(Locale.ROOT).contains(x)||englishCountry.toLowerCase(Locale.ROOT).contains(x)||name.toLowerCase(Locale.ROOT).contains(x)||region.toLowerCase(Locale.ROOT).contains(x);}
    }
    private final ArrayList<City> all=new ArrayList<>(), shown=new ArrayList<>();
    private ArrayAdapter<City> adapter; private City selected; private TextView status;

    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        loadCities();
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(24,28,24,24);root.setBackgroundColor(0xFFF5F7FA);
        TextView title=new TextView(this);title.setText("全球定位助手");title.setTextSize(26);title.setTypeface(null,Typeface.BOLD);title.setTextColor(0xFF172B4D);root.addView(title);
        TextView sub=new TextView(this);sub.setText("全球国家与主要城市 · 离线搜索选择");sub.setTextSize(14);sub.setTextColor(0xFF526277);sub.setPadding(0,8,0,12);root.addView(sub);
        EditText search=new EditText(this);search.setSingleLine(true);search.setHint("搜索国家 / 城市 / 地区，例如：美国、纽约、Mumbai");root.addView(search);
        TextView count=new TextView(this);count.setText("已收录 "+all.size()+" 个城市");count.setTextSize(12);count.setTextColor(0xFF64748B);root.addView(count);
        ListView list=new ListView(this);shown.addAll(all);adapter=new ArrayAdapter<City>(this,android.R.layout.simple_list_item_1,shown);list.setAdapter(adapter);root.addView(list,new LinearLayout.LayoutParams(-1,0,1));
        status=new TextView(this);status.setText("请选择国家和城市");status.setTextSize(14);status.setTextColor(0xFF334155);status.setPadding(0,10,0,10);root.addView(status);
        Button apply=new Button(this);apply.setText("设置为模拟位置");root.addView(apply);
        Button dev=new Button(this);dev.setText("打开开发者选项");root.addView(dev);
        Button wx=new Button(this);wx.setText("打开微信");root.addView(wx);setContentView(root);
        list.setOnItemClickListener((p,v,pos,id)->{selected=shown.get(pos);status.setText("已选择："+selected.country+" · "+selected.name+"\n坐标："+selected.lat+", "+selected.lon);});
        search.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int st,int c,int a){}
            public void onTextChanged(CharSequence s,int st,int before,int n){shown.clear();String q=s.toString().trim();for(City c:all)if(q.isEmpty()||c.matches(q))shown.add(c);adapter.notifyDataSetChanged();count.setText("显示 "+shown.size()+" / "+all.size()+" 个城市");}
            public void afterTextChanged(android.text.Editable e){}
        });
        apply.setOnClickListener(v->startMock());
        dev.setOnClickListener(v->{try{startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS));}catch(Exception e){startActivity(new Intent(Settings.ACTION_SETTINGS));}});
        wx.setOnClickListener(v->{Intent i=getPackageManager().getLaunchIntentForPackage("com.tencent.mm");if(i!=null)startActivity(i);else Toast.makeText(this,"未找到微信，请先安装微信",Toast.LENGTH_LONG).show();});
        if(Build.VERSION.SDK_INT>=23&&checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},10);
    }
    private void loadCities(){
        try(InputStream in=getAssets().open("cities.json");ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] buf=new byte[16384];int n;while((n=in.read(buf))>0)out.write(buf,0,n);
            JSONArray arr=new JSONArray(new String(out.toByteArray(),StandardCharsets.UTF_8));
            for(int i=0;i<arr.length();i++){JSONObject o=arr.getJSONObject(i);all.add(new City(o.optString("c"),o.optString("e"),o.optString("r"),o.optString("n"),o.getDouble("a"),o.getDouble("o")));}
        }catch(Exception e){Toast.makeText(this,"城市数据库读取失败："+e.getMessage(),Toast.LENGTH_LONG).show();}
    }
    private void startMock(){
        if(selected==null){Toast.makeText(this,"请先选择一个城市",Toast.LENGTH_SHORT).show();return;}
        if(Build.VERSION.SDK_INT>=23){
            AppOpsManager ops=(AppOpsManager)getSystemService(APP_OPS_SERVICE);
            int mode=ops.checkOpNoThrow(AppOpsManager.OPSTR_MOCK_LOCATION,Process.myUid(),getPackageName());
            if(mode!=AppOpsManager.MODE_ALLOWED){
                status.setText("模拟定位未获系统授权！\n必须在手机【开发者选项】里找到“选择模拟位置信息应用”，选“全球定位助手”。未授权前，微信仍会显示真实位置。");
                Toast.makeText(this,"系统尚未授权本应用模拟定位",Toast.LENGTH_LONG).show();
                return;
            }
        }
        Intent i=new Intent(this,MockLocationService.class);i.setAction(MockLocationService.ACTION_START);i.putExtra("lat",selected.lat);i.putExtra("lon",selected.lon);i.putExtra("label",selected.country+" · "+selected.name);
        try{if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);status.setText("已发送模拟位置："+selected.country+" · "+selected.name+"\n若未生效，请在开发者选项中将“选择模拟位置信息应用”设为“全球定位助手”。");}
        catch(Exception e){status.setText("启动失败："+e.getMessage()+"\n请先在开发者选项中选择本应用为模拟位置信息应用。");}
    }
}
