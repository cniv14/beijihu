package cn.fuxi.mpkg;

import android.app.*;
import android.content.*;
import android.view.*;
import android.widget.*;
import android.net.Uri;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.zip.*;
import org.json.JSONObject;
import de.robv.android.xposed.*;

final class WallMenu {
    static final ExecutorService io=Executors.newSingleThreadExecutor();
    static final int REQUEST=0x5F21;
    static final String ACTIVE="wall_active";
    static File dir(Context c){return new File(c.getFilesDir(),"polar-walls");}
    static File file(Context c,String id){return new File(dir(c),id+".zip");}
    static String title(Context c,String id){

        return Home.prefs(c).getString("name_"+id,"未命名");
    }
    static WallPack load(Context c,String id)throws Exception{
        return new WallPack(new FileInputStream(file(c,id)));
    }
    static void install(ClassLoader cl)throws Exception{
        Class<?> main=cl.loadClass("com.fxliang.foxy.ui.MainActivity");
        for(String name:new String[]{"onCreate","onNewIntent"}){
            XposedBridge.hookMethod(Polar.method(main,name,name.equals("onCreate")?android.os.Bundle.class:Intent.class),new XC_MethodHook(){
                protected void afterHookedMethod(MethodHookParam m){
                    Activity a=(Activity)m.thisObject;
                    try{
                        Intent intent=m.args[0] instanceof Intent?(Intent)m.args[0]:a.getIntent();
                        if(intent==null||!Intent.ACTION_MAIN.equals(intent.getAction()))return;
                        String page=intent.getStringExtra(SettingsActivity.OPEN);
                        if(!"all".equals(page)&&!Arrays.asList(Slots.NAMES).contains(page))return;
                        intent.removeExtra(SettingsActivity.OPEN);
                        a.getWindow().getDecorView().post(()->{
                            if(!a.isFinishing()&&!a.isDestroyed()&&WallLayer.compatible(a))open(a,Arrays.asList(Slots.NAMES).indexOf(page));
                        });
                    }catch(RuntimeException ignored){}
                }
            });
        }
        XposedBridge.hookMethod(Polar.method(cl.loadClass("jb"),"onActivityResult",int.class,int.class,Intent.class),new XC_MethodHook(){
            protected void beforeHookedMethod(MethodHookParam m){
                if((int)m.args[0]!=REQUEST)return;
                m.setResult(null);
                Activity a=(Activity)m.thisObject;
                Intent result=(Intent)m.args[2];
                if((int)m.args[1]==Activity.RESULT_OK&&result!=null&&result.getData()!=null){
                    Uri uri=result.getData();
                    if("content".equals(uri.getScheme()))io.execute(()->importZip(a,uri));
                }else open(a);
            }
        });
    }
    static void importZip(Activity a,Uri uri){
        String id=UUID.randomUUID().toString();
        File target=file(a,id);
        try{
            byte[] data;
            try(InputStream in=a.getContentResolver().openInputStream(uri)){data=WallPack.bytes(in,WallPack.LIMIT);}
            WallPack pack=new WallPack(new ByteArrayInputStream(data));
            JSONObject meta=new JSONObject(pack.text("wallpaper.json"));
            String name=meta.optString("name","").trim();
            if((!Integer.valueOf(1).equals(meta.opt("api"))&&!Integer.valueOf(2).equals(meta.opt("api")))||name.isEmpty()||name.length()>48||name.matches("(?s).*\\p{Cntrl}.*"))
                throw new IOException("请检查 api 版本和名称");
            LocalSounds.validate(pack,meta);
            if(Slots.index(meta)<0)throw new IOException("未知图层");
            dir(a).mkdirs();
            File tmp=File.createTempFile("layer",".part",dir(a));
            try{
                try(FileOutputStream out=new FileOutputStream(tmp)){out.write(data);}
                pack.verifyDirectory(tmp);
                if(target.exists()||!tmp.renameTo(target))throw new IOException("无法写入动效包");
            }finally{tmp.delete();}
            Home.prefs(a).edit().putString("name_"+id,name).putString("meta_"+id,meta.toString()).apply();
            a.runOnUiThread(()->{
                if(a.isDestroyed()||a.isFinishing())return;
                new AlertDialog.Builder(a).setTitle("已导入 · "+name)
                    .setMessage("API "+meta.optInt("api")+" · 预览会运行包内离线脚本，可能耗电或卡顿。位置与节奏可能暴露按键，默认关闭。仅打开可信包。")
                    .setPositiveButton("预览",(d,i)->preview(a,id)).setNegativeButton("暂不打开",null).show();
            });
        }catch(Exception e){
            target.delete();
            a.runOnUiThread(()->Toast.makeText(a,"导入失败 · "+e.getMessage(),Toast.LENGTH_LONG).show());
        }
    }
    static void open(Context c){open(c,-1);}
    static void open(Context c,int slot){
        while(!(c instanceof Activity)&&c instanceof ContextWrapper)c=((ContextWrapper)c).getBaseContext();
        if(!(c instanceof Activity))return;
        if(!WallLayer.compatible(c)){Toast.makeText(c,"仅支持 "+SettingsActivity.VERSION,Toast.LENGTH_LONG).show();return;}
        Activity a=(Activity)c;
        SharedPreferences p=Home.prefs(a);

        ArrayList<String> ids=new ArrayList<>();

        File[] list=dir(a).listFiles();
        if(list!=null){
            Arrays.sort(list,Comparator.comparingLong(File::lastModified).reversed());
            for(File f:list)if(f.getName().endsWith(".zip"))ids.add(f.getName().substring(0,f.getName().length()-4));
        }
        ArrayList<String> rows=new ArrayList<>();
        rows.add("导入分层动效包");
        rows.add(slot<0?"停用全部分层动效":"停用"+Slots.LABELS[slot]);
        if(slot<0)for(int j=0;j<3;j++){
            String selected=Slots.active(p,j);
            rows.add(Slots.LABELS[j]+"  ·  "+(selected.isEmpty()?"未启用":title(a,selected))+"  ›");
        }
        if(slot<0)ids.clear(); // Show installed packages only under their own layer.
        else ids.removeIf(id->Slots.index(WallSettings.meta(p,id))!=slot);
        if(slot<0)rows.add("主题、药丸与原生恢复");
        int offset=rows.size();
        for(String id:ids){
            int j=Slots.index(WallSettings.meta(p,id));
            rows.add(j<0?"不兼容":(id.equals(Slots.active(p,j))?"✓  ":"")+Slots.LABELS[j]+" · "+title(a,id));
        }
        new AlertDialog.Builder(a).setTitle(slot<0?"分层动效":"北极狐 · "+Slots.LABELS[slot]).setItems(rows.toArray(new String[0]),(d,i)->{
            if(i==0){
                try{a.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),REQUEST);}
                catch(Exception e){Toast.makeText(a,"无法启动文件选择器",Toast.LENGTH_LONG).show();}
            }else if(i==1){
                Slots.clear(p,slot);
                Toast.makeText(a,"已停用 · 下次打开键盘生效",Toast.LENGTH_SHORT).show();
            }
            else if(slot<0&&i==offset-1){
                try{a.startActivity(new Intent().setClassName(SkyHook.MODULE,"cn.fuxi.mpkg.SettingsActivity"));}
                catch(RuntimeException e){Toast.makeText(a,"请从桌面打开北极狐",Toast.LENGTH_LONG).show();}
            }
            else if(i<offset)open(a,i-2);
            else preview(a,ids.get(i-offset));
        }).setNeutralButton("开发指南",(d,i)->Polar.guide(a)).setPositiveButton("试打",(d,i)->Polar.test(a)).setNegativeButton(slot<0?"关闭":"返回",(dialog,index)->{if(slot>=0)open(a);}).show();
    }
    static SeekBar slider(LinearLayout box,String name,int value){
        TextView label=new TextView(box.getContext());
        SeekBar bar=new SeekBar(box.getContext());
        bar.setContentDescription(name);
        bar.setMax(100);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar b,int n,boolean user){label.setText(name+" · "+n+"%");}
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){}
        });
        label.setText(name+" · "+value+"%");
        bar.setProgress(value);
        box.addView(label);box.addView(bar);
        return bar;
    }
    static void preview(Activity a,String id){
        SharedPreferences p=Home.prefs(a);
        JSONObject meta=WallSettings.meta(p,id);
        int slot=Slots.index(meta);
        if(slot<0){Toast.makeText(a,"不支持的图层",Toast.LENGTH_LONG).show();return;}
        String key="touch_"+id;
        int pad=(int)(16*a.getResources().getDisplayMetrics().density);
        LinearLayout box=new LinearLayout(a);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(pad,pad,pad,pad);
        ScrollView scroll=new ScrollView(a);scroll.addView(box);
        WallLayer layer=new WallLayer(a,id);
        box.addView(layer,-1,pad*11);
        SeekBar opacity=slider(box,"视觉不透明度",p.getInt("alpha_"+id,100));
        Switch beat=new Switch(a);
        beat.setText("允许手势和节奏反馈（无位置）");
        beat.setChecked(p.getBoolean("beat_"+id,false));box.addView(beat);
        Switch touch=new Switch(a);touch.setText("允许位置和节奏（键面含无文字布局）");touch.setChecked(p.getBoolean(key,false));
        box.addView(touch,-1,pad*3);
        Switch audio=new Switch(a);
        audio.setText("启用本地按键音效");
        audio.setChecked(p.getBoolean("audio_"+id,false));
        SeekBar volume=null;
        if(meta.has("sounds")){
            box.addView(audio);
            volume=slider(box,"音效音量",p.getInt("volume_"+id,35));
        }
        final SeekBar gain=volume;
        TextView note=new TextView(a);
        note.setText("轻点上方试用。仅对可信包开启反馈，位置与时序可能暴露按键。标准密码框不发送事件。");
        box.addView(note);
        WallSettings settings=new WallSettings(box,layer,id);
        AlertDialog.Builder b=new AlertDialog.Builder(a).setTitle(Slots.LABELS[slot]+" · "+title(a,id)).setView(scroll)
            .setPositiveButton("应用",(d,i)->{
                settings.save();
                p.edit().putBoolean(key,touch.isChecked()).putBoolean("beat_"+id,beat.isChecked())
                    .putBoolean("audio_"+id,gain!=null&&audio.isChecked())
                    .putInt("volume_"+id,gain==null?0:gain.getProgress()).putInt("alpha_"+id,opacity.getProgress())
                    .putString(Slots.key(slot),id).apply();
                Toast.makeText(a,"已应用",Toast.LENGTH_SHORT).show();
            }).setNegativeButton("返回",(d,i)->open(a));
        b.setNeutralButton("删除",(d,i)->new AlertDialog.Builder(a).setTitle("删除动效包？")
            .setPositiveButton("删除",(x,y)->{
                if(file(a,id).delete()){
                    SharedPreferences.Editor edit=p.edit().remove(key).remove("name_"+id).remove("meta_"+id).remove("config_"+id);
                    if(id.equals(Slots.active(p,slot)))edit.putString(Slots.key(slot),"");
                    for(String prefix:new String[]{"beat_","audio_","volume_","alpha_"})edit.remove(prefix+id);
                    if(id.equals(p.getString(ACTIVE,"")))edit.remove(ACTIVE);
                    edit.apply();
                }
                open(a);
            }).setNegativeButton("取消",null).show());
        b.show();
    }
}
