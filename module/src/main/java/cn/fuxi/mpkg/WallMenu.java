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
            if(meta.optInt("api")!=1||name.isEmpty()||name.length()>48||name.matches("(?s).*\\p{Cntrl}.*"))
                throw new IOException("请检查 api 版本和名称");
            String layer=meta.optString("layer","background");
            if(!layer.equals("overlay")&&!layer.equals("background"))throw new IOException("未知图层");
            dir(a).mkdirs();
            try(FileOutputStream out=new FileOutputStream(target)){out.write(data);}
            Home.prefs(a).edit().putString("name_"+id,name).putString("meta_"+id,meta.toString()).apply();
            a.runOnUiThread(()->{if(!a.isDestroyed())preview(a,id);});
        }catch(Exception e){
            target.delete();
            a.runOnUiThread(()->Toast.makeText(a,"导入失败 · "+e.getMessage(),1).show());
        }
    }
    static void open(Context c){
        while(!(c instanceof Activity)&&c instanceof ContextWrapper)c=((ContextWrapper)c).getBaseContext();
        if(!(c instanceof Activity))return;
        Activity a=(Activity)c;
        SharedPreferences p=Home.prefs(a);
        String active=p.getString(ACTIVE,"");if(!file(a,active).isFile())active="";
        ArrayList<String> ids=new ArrayList<>();

        File[] list=dir(a).listFiles();
        if(list!=null){
            Arrays.sort(list,Comparator.comparingLong(File::lastModified).reversed());
            for(File f:list)if(f.getName().endsWith(".zip"))ids.add(f.getName().substring(0,f.getName().length()-4));
        }
        ArrayList<String> rows=new ArrayList<>();
        rows.add("＋  导入 ZIP 界面包");
        rows.add((active.isEmpty()?"✓  ":"")+"使用原外观设置");
        for(String id:ids)rows.add((id.equals(active)?"✓  ":"")+title(a,id));
        new AlertDialog.Builder(a).setTitle("北极狐 · 动效包").setItems(rows.toArray(new String[0]),(d,i)->{
            if(i==0){
                try{a.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),REQUEST);}
                catch(Exception e){Toast.makeText(a,"无法启动文件选择器",1).show();}
            }else if(i==1)p.edit().remove(ACTIVE).apply();
            else preview(a,ids.get(i-2));
        }).setNeutralButton("开发指南",(d,i)->Polar.guide(a)).setPositiveButton("试打",(d,i)->Polar.test(a)).setNegativeButton("关闭",null).show();
    }
    static void preview(Activity a,String id){
        SharedPreferences p=Home.prefs(a);
        String key="touch_"+id;
        int pad=(int)(16*a.getResources().getDisplayMetrics().density);
        LinearLayout box=new LinearLayout(a);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(pad,pad,pad,pad);
        ScrollView scroll=new ScrollView(a);scroll.addView(box);
        WallLayer layer=new WallLayer(a,id);
        box.addView(layer,-1,pad*11);
        Switch touch=new Switch(a);touch.setText("允许读取按键位置与节奏");touch.setChecked(p.getBoolean(key,false));
        box.addView(touch,-1,pad*3);
        TextView note=new TextView(a);
        note.setText("轻点上方试用。仅对可信包开启反馈，位置与时序可能暴露按键。标准密码框不发送事件。");
        box.addView(note);
        WallSettings settings=new WallSettings(box,layer,id);
        AlertDialog.Builder b=new AlertDialog.Builder(a).setTitle(title(a,id)).setView(scroll)
            .setPositiveButton("应用",(d,i)->{
                settings.save();
                p.edit().putBoolean(key,touch.isChecked()).putString(ACTIVE,id).apply();
                Toast.makeText(a,"已应用",0).show();
            }).setNegativeButton("返回",(d,i)->open(a));
        b.setNeutralButton("删除",(d,i)->new AlertDialog.Builder(a).setTitle("删除动效包？")
            .setPositiveButton("删除",(x,y)->{
                if(file(a,id).delete()){
                    SharedPreferences.Editor edit=p.edit().remove(key).remove("name_"+id).remove("meta_"+id).remove("config_"+id);
                    if(id.equals(p.getString(ACTIVE,"")))edit.remove(ACTIVE);
                    edit.apply();
                }
                open(a);
            }).setNegativeButton("取消",null).show());
        b.show();
    }
}
