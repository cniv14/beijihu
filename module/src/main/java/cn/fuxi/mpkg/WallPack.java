package cn.fuxi.mpkg;

import java.io.*;
import java.util.*;
import java.util.zip.*;
import java.nio.charset.StandardCharsets;

final class WallPack {
    static final int LIMIT=16*1024*1024;
    final Map<String,byte[]> files=new HashMap<>();
    static String mime(String path){
        int dot=path.lastIndexOf('.');
        if(dot<0)return null;
        switch(path.substring(dot+1)){
            case "wav":return "audio/wav";
            case "moc3":return "application/octet-stream";
            case "html":return "text/html";
            case "css":return "text/css";
            case "js":case "mjs":return "application/javascript";
            case "png":return "image/png";
            case "jpg":case "jpeg":return "image/jpeg";
            case "webp":return "image/webp";
            case "gif":return "image/gif";
            case "svg":return "image/svg+xml";
            case "woff":return "font/woff";
            case "woff2":return "font/woff2";
            case "json":return "application/json";
            default:return null;
        }
    }
    static byte[] bytes(InputStream in,int max)throws IOException{
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        byte[] buf=new byte[8192];
        for(int n;(n=in.read(buf))!=-1;){
            if(n>max-out.size())throw new IOException("资源超过大小限制");
            out.write(buf,0,n);
        }
        return out.toByteArray();
    }
    WallPack(InputStream input)throws IOException{
        try(ZipInputStream zip=new ZipInputStream(new BufferedInputStream(input))){
            int left=LIMIT,count=0;
            for(ZipEntry e;(e=zip.getNextEntry())!=null;){
                String path=e.getName();
                if(++count>128||path.length()>180||!path.matches("(?:[a-zA-Z0-9_-][a-zA-Z0-9_.-]*/)*[a-zA-Z0-9_-][a-zA-Z0-9_.-]*/?"))
                    throw new IOException("路径不合法或超过 128 项");
                if(e.isDirectory()){bytes(zip,0);continue;}
                if(mime(path)==null||files.containsKey(path))throw new IOException("不支持或重复的文件 "+path);
                int max=path.equals("wallpaper.json")?8192:path.endsWith(".html")?524288:LIMIT;
                byte[] b=bytes(zip,Math.min(max,left));
                files.put(path,b);left-=b.length;
            }
        }
        for(String k:new String[]{"index.html","wallpaper.json"})
            if(!files.containsKey(k)||files.get(k).length==0)throw new IOException("根目录缺少 "+k);
    }
    void verifyDirectory(File archive)throws IOException{
        Set<String> seen=new HashSet<>();
        try(ZipFile z=new ZipFile(archive)){
            if(z.size()>128)throw new IOException("压缩包目录过大");
            for(Enumeration<? extends ZipEntry> it=z.entries();it.hasMoreElements();){
                ZipEntry e=it.nextElement();
                if(e.isDirectory())continue;
                byte[] local=files.get(e.getName());
                if(local==null||!seen.add(e.getName())||local.length!=e.getSize())throw new IOException("目录与资源不一致");
                CRC32 crc=new CRC32();crc.update(local);
                if(crc.getValue()!=e.getCrc())throw new IOException("资源校验失败");
            }
        }
        if(!seen.equals(files.keySet()))throw new IOException("资源目录缺失");
    }
    String text(String path){return new String(files.get(path),StandardCharsets.UTF_8);}
}
