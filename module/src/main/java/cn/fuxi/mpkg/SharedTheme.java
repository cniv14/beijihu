package cn.fuxi.mpkg;

import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.Bundle;
import android.util.JsonReader;
import android.util.JsonToken;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;
import org.json.*;

// The only format crossing into the IME is a small, validated visual snapshot.
final class SharedTheme {
    static final int IMAGE=160*1024, LIMIT=376*1024;
    final JSONObject doc;
    final ThemeMedia media;
    final String name;
    final JSONArray palettes,controls;
    final byte[] image;
    final String imageName;
    static void check(boolean ok)throws IOException{
        if(!ok)throw new IOException("主题超出通用范围，请在伏羲选择「导出通用主题」");
    }
    static Object json(JsonReader r,int depth)throws Exception{
        check(depth<=8);
        switch(r.peek()){
            case BEGIN_OBJECT:
                JSONObject obj=new JSONObject();r.beginObject();
                while(r.hasNext()){
                    String k=r.nextName();check(!obj.has(k));obj.put(k,json(r,depth+1));
                }
                r.endObject();return obj;
            case BEGIN_ARRAY:
                JSONArray a=new JSONArray();r.beginArray();
                while(r.hasNext())a.put(json(r,depth+1));
                r.endArray();return a;
            case STRING:return r.nextString();
            case NUMBER:
                String raw=r.nextString();
                try{return Integer.valueOf(raw);}
                catch(NumberFormatException e){
                    double value=Double.parseDouble(raw);check(Double.isFinite(value));return value;
                }
            case BOOLEAN:return r.nextBoolean();
            default:throw new IOException("清单数据无效");
        }
    }
    static void only(JSONObject obj,String... allowed)throws IOException{
        for(Iterator<String> it=obj.keys();it.hasNext();)check(Arrays.asList(allowed).contains(it.next()));
    }
    static int rgb(String s)throws IOException{
        check(s.matches("#[0-9a-fA-F]{6}"));return Color.parseColor(s);
    }
    static int number(JSONObject o,String field,int min,int max)throws Exception{
        Object v=o.get(field);check(v instanceof Integer&&(Integer)v>=min&&(Integer)v<=max);
        return (Integer)v;
    }
    SharedTheme(JSONObject m,byte[] data,Map<String,byte[]> assets)throws Exception{
        media=m.has("media")?new ThemeMedia(m.getJSONObject("media"),assets):null;
        check(media!=null||assets.isEmpty());
        doc=m;image=data;
        number(m,"api",2,2);
        check(m.getString("id").matches("[a-z][a-z0-9_-]{0,39}"));
        name=m.getString("id")+"-"+number(m,"version",1,999999999);
        for(Iterator<String> it=m.keys();it.hasNext();)
            check(Arrays.asList("api","id","version","themes","defaultTheme","keys","controls","effect","background","media").contains(it.next()));
        palettes=m.getJSONArray("themes");
        check(palettes.length()>0&&palettes.length()<=16);
        Set<String> names=new HashSet<>();
        for(int i=0;i<palettes.length();i++){
            JSONObject p=palettes.getJSONObject(i);
            only(p,"name","day","night");
            String title=p.getString("name");
            check(title.matches("[一-鿿A-Za-z0-9_-]{1,24}")&&names.add(title));
            for(String field:new String[]{"day","night"}){
                if(field.equals("night")&&!p.has(field))continue;
                JSONArray colors=p.getJSONArray(field);check(colors.length()==9);
                for(int j=0;j<9;j++)rgb(colors.getString(j));
            }
        }
        check(!m.has("defaultTheme")||names.contains(m.getString("defaultTheme")));
        if(m.has("keys")){
            JSONObject k=m.getJSONObject("keys");
            for(String field:new String[]{"face","pressed","ink"})rgb(k.getString(field));
            if(k.has("pressedInk"))rgb(k.getString("pressedInk"));
            number(k,"radius",0,24);
            only(k,"face","pressed","ink","pressedInk","radius");
        }
        if(m.has("background")){
            JSONObject bg=m.getJSONObject("background");imageName=bg.getString("src");
            check("image".equals(bg.getString("type"))&&bg.length()==2&&data!=null);
            BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;
            BitmapFactory.decodeByteArray(data,0,data.length,o);
            check(o.outWidth>0&&o.outWidth<=1600&&o.outHeight>0&&o.outHeight<=1600&&
                (imageName.endsWith(".png")?"image/png":"image/jpeg").equals(o.outMimeType));
        }else{imageName=null;check(data==null);}
        check(!m.has("effect")||Arrays.asList("wave","rise").contains(m.getString("effect")));
        controls=m.has("controls")?m.getJSONArray("controls"):new JSONArray();
        check(controls.length()<=16&&(!m.has("controls")||controls.length()>0));
        Set<String> ids=new HashSet<>(),switches=new HashSet<>();
        for(int i=0;i<controls.length();i++){
            JSONObject o=controls.getJSONObject(i);
            String id=o.getString("id"),type=o.getString("type");
            only(o,"id","type","label","default","help","visibleIf","choices","min","max","step");
            check(o.getString("label").length()>0&&o.optString("help").length()<=100);
            check("slider".equals(type)||(!o.has("min")&&!o.has("max")&&!o.has("step")));
            check(!o.has("choices")||"enum".equals(type)||"color".equals(type));
            check(id.matches("[a-z][a-z0-9_]{0,23}")&&ids.add(id)&&o.getString("label").length()<=32);
            check(!o.has("visibleIf")||switches.contains(o.getString("visibleIf")));
            int low=0,high=1,step=1;
            if("slider".equals(type)){
                low=number(o,"min",0,9999);high=number(o,"max",low+1,10000);
                step=number(o,"step",1,high-low);check((high-low)%step==0);
            }else if("switch".equals(type))switches.add(id);
            else{
                check("enum".equals(type)||"color".equals(type));
                JSONArray list=o.getJSONArray("choices");high=list.length()-1;check(high>=1&&high<=15);
                for(int j=0;j<=high;j++){
                    check(list.getString(j).length()>0&&list.getString(j).length()<=24);
                    if("color".equals(type))rgb(list.getString(j));
                }
            }
            check((number(o,"default",low,high)-low)%step==0);
            if(id.equals("tint"))check(type.equals("color"));
            if(id.equals("enabled"))check(type.equals("switch"));
            if(id.equals("duration"))check(type.equals("slider")&&low>=100&&high<=900);
            if(id.equals("motion"))check(type.equals("enum")&&high==1);
        }
    }
    static SharedTheme read(File file)throws Exception{
        check(file.length()<=LIMIT);
        try(DataInputStream probe=new DataInputStream(new FileInputStream(file))){
            check(probe.readInt()==0x504b0304);
        }
        try(ZipFile zip=new ZipFile(file)){
            check(zip.size()>=1&&zip.size()<=7);
            byte[] manifest=null;Map<String,byte[]> files=new HashMap<>();
            for(Enumeration<? extends ZipEntry> it=zip.entries();it.hasMoreElements();){
                ZipEntry e=it.nextElement();String key=e.getName();
                boolean main=key.equals("pack.json");
                check(main?manifest==null:!files.containsKey(key)&&key.matches("[a-z0-9][a-z0-9_-]{0,47}\\.(png|jpg|html|wav)"));
                int limit=key.endsWith(".png")||key.endsWith(".jpg")?IMAGE:32768;
                check(e.getSize()>0&&e.getSize()<=limit);
                byte[] bytes;
                try(InputStream in=zip.getInputStream(e)){bytes=WallPack.bytes(in,limit);}
                CRC32 crc=new CRC32();crc.update(bytes);
                check(bytes.length==e.getSize()&&crc.getValue()==e.getCrc());
                if(main)manifest=bytes;else files.put(key,bytes);
            }
            check(manifest!=null);
            String text=new String(manifest,StandardCharsets.UTF_8);
            check(Arrays.equals(manifest,text.getBytes(StandardCharsets.UTF_8)));
            try(JsonReader reader=new JsonReader(new StringReader(text))){
                JSONObject doc=(JSONObject)json(reader,0);
                byte[] image=null;
                if(doc.has("background")){
                    String name=doc.getJSONObject("background").getString("src");
                    check(name.endsWith(".jpg")||name.endsWith(".png"));
                    image=files.remove(name);
                }
                SharedTheme theme=new SharedTheme(doc,image,files);
                check(reader.peek()==JsonToken.END_DOCUMENT);
                return theme;
            }
        }
    }
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("portable",0);}
    static File root(Context c){return new File(c.getNoBackupFilesDir(),"portable");}
    static File file(Context c,String id)throws IOException{
        check(id.matches("[0-9a-f-]{36}"));return new File(root(c),id+".zip");
    }
    static String create(Context c)throws Exception{
        File base=root(c);base.mkdirs();
        String[] list=base.list((d,n)->n.endsWith(".zip"));check(list!=null&&list.length<32);
        String id=UUID.randomUUID().toString();
        JSONObject m=new JSONObject().put("api",2).put("version",1).put("id","polar-"+id.substring(0,8));
        JSONArray day=new JSONArray(),night=new JSONArray();
        for(String s:"#D6ECE4 #F6FFF9 #18332C #446A5D #19806A #C7EEE2 #487567 #C0DEDB #A0D7C5".split(" "))day.put(s);
        for(String s:"#132C2D #284549 #EFFCF7 #97C6B3 #6CD6B0 #264B47 #6BBEA0 #284448 #386360".split(" "))night.put(s);
        m.put("themes",new JSONArray().put(new JSONObject().put("name","自定义").put("day",day).put("night",night)));
        m.put("effect","wave").put("controls",new JSONArray().put(new JSONObject()
            .put("type","switch").put("id","enabled").put("label","触键光波").put("default",0)));
        SharedTheme t=new SharedTheme(m,null,Collections.emptyMap());
        t.save(c,id);
        prefs(c).edit().putString(id,t.name).apply();
        return id;
    }
    static String install(Context c,Uri uri)throws Exception{
        check("content".equals(uri.getScheme()));
        File base=root(c);base.mkdirs();
        String[] list=base.list((d,n)->n.endsWith(".zip"));check(list!=null&&list.length<32);
        File tmp=File.createTempFile("theme",".part",base);
        try{
            try(InputStream in=c.getContentResolver().openInputStream(uri);FileOutputStream out=new FileOutputStream(tmp)){
                FullTheme.copy(in,out,34L*FullTheme.MB,null);
            }
            String id=UUID.randomUUID().toString();
            SharedTheme theme;
            try{theme=read(tmp);}
            catch(Exception unsupported){FullTheme.retain(c,tmp,id);return id;}
            check(tmp.renameTo(file(c,id)));
            prefs(c).edit().putString(id,theme.name).apply();
            return id;
        }finally{tmp.delete();}
    }
    JSONObject palette()throws Exception{
        for(int i=0;i<palettes.length();i++){
            JSONObject p=palettes.getJSONObject(i);
            if(p.getString("name").equals(doc.optString("defaultTheme")))return p;
        }
        return palettes.getJSONObject(0);
    }
    void write(OutputStream out)throws Exception{
        byte[] manifest=doc.toString().getBytes(StandardCharsets.UTF_8);
        check(manifest.length<=32768);
        try(ZipOutputStream zip=new ZipOutputStream(out)){
            zip.putNextEntry(new ZipEntry("pack.json"));zip.write(manifest);zip.closeEntry();
            if(media!=null)for(Map.Entry<String,byte[]> entry:media.files.entrySet()){
                zip.putNextEntry(new ZipEntry(entry.getKey()));zip.write(entry.getValue());zip.closeEntry();
            }
            if(image!=null){zip.putNextEntry(new ZipEntry(imageName));zip.write(image);zip.closeEntry();}
        }
    }
    void save(Context c,String id)throws Exception{
        File tmp=File.createTempFile("edit",".part",root(c));
        try{
            try(FileOutputStream out=new FileOutputStream(tmp)){write(out);}
            read(tmp);check(tmp.renameTo(file(c,id)));
        }finally{tmp.delete();}
    }
    private static final List<String> ZONES=Arrays.asList("polar_bar","polar_candidates","polar_grid","polar_popup");
    static int region(JSONObject o){
        JSONArray a=o.optJSONArray("choices");
        if(!"enum".equals(o.optString("type"))||o.has("visibleIf")||a==null||a.length()!=4)return -1;
        return ZONES.indexOf(o.optString("id"));
    }
    int regionDefaults(){
        int flags=0;
        for(int i=0;i<controls.length();i++){
            JSONObject option=controls.optJSONObject(i);
            int zone=region(option);
            if(zone>=0)flags|=option.optInt("default")<<(zone*2);
        }
        return flags;
    }
    static boolean authorized(SharedPreferences p,String id,ThemeMedia media){
        return media!=null&&media.panel()&&(p.getInt("media/"+id,0)&media.approved&1)!=0&&
            p.getBoolean("panel/"+id,false)&&PolarPanel.fingerprint(media.bytes(0)).equals(p.getString("digest/"+id,""));
    }
    static boolean currentPanel(Context c,String id){
        try{
            SharedPreferences p=prefs(c);
            return !id.isEmpty()&&p.getBoolean("panel/"+id,false)&&authorized(p,id,read(file(c,id)).media);
        }catch(Exception ignored){return false;}
    }
    static Bundle snapshot(Context c){
        Bundle out=new Bundle();
        try{
            SharedPreferences p=prefs(c);
            String id=p.getString("active","");
            if(id.isEmpty())return out;
            SharedTheme t=read(file(c,id));
            boolean online=!p.getString("net/"+id,"").isEmpty();
            String color=p.getString("color/"+id,"");
            if(online&&color.matches("#[a-fA-F0-9]{6}")){
                JSONObject pal=t.palette();
                pal.getJSONArray("day").put(4,color);
                if(pal.has("night"))pal.getJSONArray("night").put(4,color);
            }
            out.putBoolean("panelBeat",!online&&authorized(p,id,t.media)&&p.getBoolean("panelBeat/"+id,false));
            out.putString("visual",t.doc.toString());out.putByteArray("image",t.image);
            if(t.media!=null){
                int mask=p.getInt("media/"+id,0)&t.media.approved;
                if(t.media.panel()&&!authorized(p,id,t.media))mask&=~1;
                out.putInt("mask",mask);
                for(int i=0;i<5;i++)if((mask&(1<<i))!=0)out.putByteArray(ThemeMedia.SLOTS[i],t.media.bytes(i));
                // Never transfer unapproved or disabled files to the host.
                JSONObject spec=t.media.spec;
                for(int i=0;i<5;i++)if((mask&(1<<i))==0)spec.remove(ThemeMedia.SLOTS[i]);
                if(mask==0)t.doc.remove("media");
                out.putString("visual",t.doc.toString());
            }
            out.putInt("regions",p.getInt("regions/"+id,t.regionDefaults())&255);
            out.putBoolean("feedback",p.getBoolean("feedback/"+id,false));
        }catch(Exception ignored){out.clear();}
        return out;
    }
}
