package cn.fuxi.mpkg;
import android.content.*;
import android.view.*;
import android.widget.*;
import java.util.zip.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import org.json.*;

final class WallSettings {
    static String asset(String path)throws IOException{
        try(ZipFile apk=new ZipFile(SkyHook.apk);
            InputStream in=apk.getInputStream(apk.getEntry("assets/"+path))){
            return new String(WallPack.bytes(in,131072),StandardCharsets.UTF_8);
        }
    }
    static JSONObject meta(SharedPreferences p,String id){
        try{
            String s=p.getString("meta_"+id,"{}");
            return new JSONObject(s);
        }catch(Exception e){return new JSONObject();}
    }
    final JSONObject values=new JSONObject();
    final JSONObject meta;
    final WallLayer preview;
    final SharedPreferences prefs;
    final String id;
    WallSettings(LinearLayout box,WallLayer preview,String id){
        this.preview=preview;this.id=id;
        Context c=box.getContext();
        prefs=Home.prefs(c);meta=meta(prefs,id);
        JSONArray schema=meta.optJSONArray("options");
        if(schema==null)return;
        try{
            JSONObject saved=new JSONObject(prefs.getString("config_"+id,"{}"));
            for(int i=0;i<Math.min(18,schema.length());i++){
                JSONObject o=schema.getJSONObject(i);
                String key=o.getString("id"),label=o.getString("label");
                if(!key.matches("[a-zA-Z][a-zA-Z0-9_]{0,31}")||label.length()>32)continue;
                if(o.get("default") instanceof Boolean){
                    Switch sw=new Switch(c);sw.setText(label);
                    sw.setChecked(saved.optBoolean(key,o.getBoolean("default")));
                    values.put(key,sw.isChecked());
                    sw.setOnCheckedChangeListener((v,b)->change(key,b));box.addView(sw);
                }else{
                    double min=o.getDouble("min"),max=o.getDouble("max");
                    if(!Double.isFinite(min)||!Double.isFinite(max)||max<=min||min< -10000||max>10000)continue;
                    double value=Math.min(max,Math.max(min,saved.optDouble(key,o.getDouble("default"))));
                    values.put(key,value);
                    TextView title=new TextView(c);title.setText(label+"   "+value);box.addView(title);
                    SeekBar bar=new SeekBar(c);bar.setMax(100);bar.setProgress((int)Math.round(100*(value-min)/(max-min)));
                    bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
                        public void onProgressChanged(SeekBar b,int n,boolean user){
                            double x=Math.round((min+(max-min)*n/100)*1000)/1000.;
                            title.setText(label+"   "+x);
                            if(user)change(key,x);
                        }
                        public void onStartTrackingTouch(SeekBar b){}
                        public void onStopTrackingTouch(SeekBar b){}
                    });box.addView(bar,-1,(int)(36*c.getResources().getDisplayMetrics().density));
                }
            }
        }catch(Exception ignored){}
        preview.config=values.toString();
    }
    void change(String key,Object value){
        try{values.put(key,value);preview.config=values.toString();preview.emit("settings",preview.config);}catch(Exception ignored){}
    }
    void save(){
        prefs.edit().putString("config_"+id,values.toString()).apply();
    }
}
