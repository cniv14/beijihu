package cn.fuxi.mpkg;

import android.content.SharedPreferences;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.*;

/** Settings only. Never called by the keyboard, theme code or the provider. */
final class PaletteBroker {
    static final String PATH="/.well-known/fuxi-color.txt";
    static boolean valid(String host){
        return host.length()<=253 && host.matches("(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z]{2,63}")
            && !host.matches(".*\\.(?:local|internal|lan|home|arpa|localhost|onion)") && !host.contains("xn--");
    }
    static boolean external(InetAddress ip){
        if(!(ip instanceof Inet4Address))return false;
        byte[] bytes=ip.getAddress();
        int a=bytes[0]&255,b=bytes[1]&255,d=bytes[2]&255;
        return a!=0&&a!=10&&a!=127&&a<224&&!(a==100&&b>=64&&b<=127)&&
            !(a==169&&b==254)&&!(a==172&&b>=16&&b<=31)&&
            !(a==192&&(b==0||b==168||b==88&&d==99))&&
            !(a==198&&(b==18||b==19||b==51&&d==100))&&!(a==203&&b==0&&d==113);
    }
    private static void check(boolean ok)throws IOException{if(!ok)throw new IOException();}
    static String fetch(SharedPreferences prefs,String id,String host,String grant)throws IOException{
        check(valid(host)&&granted(prefs,id,host,grant));
        InetAddress chosen=null;
        for(InetAddress address:InetAddress.getAllByName(host)){
            if(!(address instanceof Inet4Address))continue;
            check(external(address)&&NetworkInterface.getByInetAddress(address)==null);
            chosen=address;
        }
        check(chosen!=null&&granted(prefs,id,host,grant));
        try(Socket raw=new Socket(Proxy.NO_PROXY)){
            raw.connect(new InetSocketAddress(chosen,443),4000);
            raw.setSoTimeout(4000);
            SSLSocketFactory factory=(SSLSocketFactory)SSLSocketFactory.getDefault();
            try(SSLSocket s=(SSLSocket)factory.createSocket(raw,host,443,true)){
                SSLParameters params=s.getSSLParameters();
                params.setEndpointIdentificationAlgorithm("HTTPS");
                s.setSSLParameters(params);s.setSoTimeout(4000);s.startHandshake();
                check(granted(prefs,id,host,grant));
                String request="GET "+PATH+" HTTP/1.1\r\nHost: "+host+"\r\nAccept: text/plain\r\nConnection: close\r\n\r\n";
                s.getOutputStream().write(request.getBytes(StandardCharsets.US_ASCII));
                return read(new BufferedInputStream(s.getInputStream()));
            }
        }
    }
    static boolean granted(SharedPreferences p,String id,String host,String grant){
        return !grant.isEmpty()&&grant.equals(p.getString("net/"+id,""))&&host.equals(p.getString("host/"+id,""));
    }
    static String read(InputStream in)throws IOException{
        long stop=System.nanoTime()+5000000000L;
        StringBuilder h=new StringBuilder();
        while(h.length()<4096){
            int v=in.read();check(v>=0&&v<128&&System.nanoTime()<stop);
            h.append((char)v);
            if(v==10&&h.length()>=4&&h.substring(h.length()-4).equals("\r\n\r\n"))break;
        }
        check(h.toString().endsWith("\r\n\r\n"));
        String[] lines=h.toString().toLowerCase(java.util.Locale.ROOT).split("\r\n");
        check(lines[0].matches("http/1[.]1 200( [ -~]*)?"));
        boolean mime=false,length=false;
        for(int i=1;i<lines.length;i++){
            String line=lines[i];
            check(line.matches("[a-z0-9-]+:[ -~]*"));
            if(line.startsWith("content-type:")){check(!mime&&line.matches("content-type: *text/plain(; *charset=utf-8)?"));mime=true;}
            if(line.startsWith("content-length:")){check(!length&&line.matches("content-length: *7"));length=true;}
            check(!line.startsWith("transfer-encoding:")&&!line.startsWith("content-encoding:")&&!line.startsWith("location:"));
        }
        check(mime&&length);
        byte[] data=new byte[7];new DataInputStream(in).readFully(data);
        String color=new String(data,StandardCharsets.US_ASCII);
        check(color.matches("#[a-fA-F0-9]{6}"));return color;
    }
}
