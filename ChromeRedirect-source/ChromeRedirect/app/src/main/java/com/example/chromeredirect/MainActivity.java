package com.example.chromeredirect;
import android.app.*; import android.os.*; import android.content.*; import android.provider.Settings; import android.widget.*; import android.net.Uri; import org.json.*;
public class MainActivity extends Activity {
 static String host(String s){ try { Uri u=Uri.parse(s.contains("://")?s:"https://"+s); String h=u.getHost(); return h==null?"":h.toLowerCase(java.util.Locale.ROOT); }catch(Exception e){return "";} }
 static JSONObject rules(Context c){try{return new JSONObject(c.getSharedPreferences("rules",0).getString("data","{}"));}catch(Exception e){return new JSONObject();}}
 void save(JSONObject j){getSharedPreferences("rules",0).edit().putString("data",j.toString()).apply();}
 @Override public void onCreate(Bundle b){super.onCreate(b); draw();}
 void draw(){ ScrollView scroll=new ScrollView(this); LinearLayout l=new LinearLayout(this); l.setOrientation(1); l.setPadding(40,80,40,40); scroll.addView(l); setContentView(scroll);
 TextView title=new TextView(this); title.setText("Chrome Redirect"); title.setTextSize(28); l.addView(title);
 Switch sw=new Switch(this); sw.setText("Yönlendirme etkin"); sw.setChecked(getSharedPreferences("rules",0).getBoolean("enabled",true)); l.addView(sw); sw.setOnCheckedChangeListener((v,c)->getSharedPreferences("rules",0).edit().putBoolean("enabled",c).apply());
 Button perm=new Button(this); perm.setText("Erişilebilirlik iznini aç"); l.addView(perm); perm.setOnClickListener(v->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
 EditText src=new EditText(this); src.setHint("Kaynak: example.com"); src.setSingleLine(); l.addView(src); EditText dst=new EditText(this); dst.setHint("Hedef: https://example.org"); dst.setSingleLine(); l.addView(dst);
 Button add=new Button(this); add.setText("Kural ekle"); l.addView(add); add.setOnClickListener(v->{String h=host(src.getText().toString().trim()); String d=dst.getText().toString().trim(); if(!d.contains("://"))d="https://"+d; String dh=host(d); if(h.isEmpty()||dh.isEmpty()||!d.startsWith("https://")||dh.equals(h)||dh.endsWith("."+h)){Toast.makeText(this,"Geçerli ve farklı HTTPS adresleri girin",0).show();return;} try{JSONObject j=rules(this); j.put(h,d); save(j);draw();}catch(Exception e){}});
 JSONObject j=rules(this); java.util.Iterator<String> it=j.keys(); while(it.hasNext()){String k=it.next(); Button row=new Button(this); row.setText(k+" → "+j.optString(k)+" (Sil)"); l.addView(row); row.setOnClickListener(v->new AlertDialog.Builder(this).setMessage("Kural silinsin mi?").setPositiveButton("Sil",(a,b)->{JSONObject r=rules(this);r.remove(k);save(r);draw();}).setNegativeButton("İptal",null).show());}
 }
}
