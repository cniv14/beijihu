package cn.fuxi.mpkg;

import android.content.Context;
import android.util.JsonReader;
import android.util.JsonToken;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;
import org.json.*;
import static cn.fuxi.mpkg.SharedTheme.check;

/** An optional full-source archive never enters the IME, renderer or WebView. */
final class FullTheme {
    static final int MB=1024*1024;
    static File original(Context c,String id)throws IOException{
        return new File(SharedTheme.file(c,id).getParentFile(),id+".original");
    }
    static long copy(InputStream in,OutputStream out,long limit,CRC32 crc)throws IOException{
        long n=0;
        byte[] buf=new byte[8192];
        for(int len;(len=in.read(buf))!=-1;){
            n+=len;check(n<=limit);
            if(crc!=null)crc.update(buf,0,len);
            if(out!=null)out.write(buf,0,len);
        }
        return n;
    }
    static void retain(Context c,File source,String id)throws Exception{
        try(DataInputStream in=new DataInputStream(new FileInputStream(source))){
            check(in.readInt()==0x504b0304);
        }
        Map<String,byte[]> assets=new HashMap<>();
        Set<String> names=new HashSet<>();
        long remaining=32L*MB;
        try(ZipFile zip=new ZipFile(source)){
            check(zip.size()>0&&zip.size()<=12);
            for(Enumeration<? extends ZipEntry> it=zip.entries();it.hasMoreElements();){
                ZipEntry e=it.nextElement();
                String n=e.getName();
                check(names.add(n)&&n.matches("[a-z0-9][a-z0-9_-]{0,47}\\.(json|png|jpg|mp4|html|css|js|wav)"));
                long limit=n.endsWith(".mp4")?32L*MB:n.endsWith(".png")||n.endsWith(".jpg")?6L*MB:32768L;
                check(e.getSize()>0&&e.getSize()<=Math.min(limit,remaining));
                remaining-=e.getSize();
                boolean visual=n.equals("pack.json")||n.endsWith(".png")||n.endsWith(".jpg")||n.endsWith(".html")||n.endsWith(".wav");
                ByteArrayOutputStream out=visual&&e.getSize()<=SharedTheme.IMAGE?new ByteArrayOutputStream():null;
                CRC32 crc=new CRC32();
                try(InputStream in=zip.getInputStream(e)){
                    check(copy(in,out,e.getSize(),crc)==e.getSize()&&crc.getValue()==e.getCrc());
                }
                if(out!=null)assets.put(n,out.toByteArray());
            }
        }
        byte[] bytes=assets.remove("pack.json");check(bytes!=null);
        JSONObject doc;
        String text=new String(bytes,StandardCharsets.UTF_8);
        check(Arrays.equals(bytes,text.getBytes(StandardCharsets.UTF_8)));
        try(JsonReader reader=new JsonReader(new StringReader(text))){
            doc=(JSONObject)SharedTheme.json(reader,0);
            check(reader.peek()==JsonToken.END_DOCUMENT);
        }
        SharedTheme.only(doc,"api","id","version","themes","defaultTheme","controls","keys","media","background",
            "effect","layout","pages","pattern","keyHtml","appearance","wheel");
        boolean reduced=false;
        for(String field:new String[]{"layout","pages","pattern","keyHtml","appearance","wheel"})
            if(doc.remove(field)!=null)reduced=true;
        JSONObject keys=doc.optJSONObject("keys");
        if(keys!=null)for(String field:new String[]{"marks","icons","styles"})
            if(keys.remove(field)!=null)reduced=true;
        byte[] image=null;
        JSONObject bg=doc.optJSONObject("background");
        if(bg!=null){
            String path=bg.optString("src");
            if("image".equals(bg.optString("type"))&&assets.containsKey(path)&&
               (path.endsWith(".png")||path.endsWith(".jpg"))){
                image=assets.remove(path);
                if(bg.remove("feedback")!=null)reduced=true;
                android.graphics.BitmapFactory.Options opts=new android.graphics.BitmapFactory.Options();
                opts.inJustDecodeBounds=true;
                android.graphics.BitmapFactory.decodeByteArray(image,0,image.length,opts);
                if(opts.outWidth>1600||opts.outHeight>1600)image=null;
            }
            if(image==null){doc.remove("background");reduced=true;}
        }
        check(reduced&&doc.has("themes"));
        Map<String,byte[]> media=new HashMap<>();
        JSONObject spec=doc.optJSONObject("media");
        if(spec!=null)for(String role:ThemeMedia.SLOTS)if(spec.has(role)){
            String path=spec.getString(role);media.put(path,assets.get(path));
        }
        SharedTheme theme=new SharedTheme(doc,image,media);
        File archive=original(c,id);
        check(!archive.exists()&&source.renameTo(archive));
        try{theme.save(c,id);}
        catch(Exception e){archive.delete();throw e;}
        android.content.SharedPreferences.Editor editor=SharedTheme.prefs(c).edit().putString(id,theme.name+" · 已保留原包");
        if(bg!=null&&"html".equals(bg.optString("type"))&&"color".equals(bg.optString("assetKind","color"))&&
           PaletteBroker.PATH.equals(bg.optString("assetPath",PaletteBroker.PATH))&&PaletteBroker.valid(bg.optString("paletteHost")))
            editor.putString("host/"+id,bg.optString("paletteHost"));
        editor.apply();
    }
}
