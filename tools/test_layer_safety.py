"""Run production Java parsers with an in-memory preference stub. No DNS or HTTP."""
from pathlib import Path
from tempfile import TemporaryDirectory
import subprocess
import zipfile

root=Path(__file__).resolve().parents[1]
src=root/'module/src/main/java/cn/fuxi/mpkg'
broker=(src/'PaletteBroker.java').read_text()
wall=(src/'WallPack.java').read_text()
main=r'''
class Check {
 static void check(boolean value){ if(!value)throw new AssertionError(); }
 static void response(String header,String body,boolean ok)throws Exception{
    try{
        String result=PaletteBroker.read(new ByteArrayInputStream((header+"\r\n\r\n"+body).getBytes(StandardCharsets.US_ASCII)));
        check(ok&&result.equals(body));
    }catch(IOException e){check(!ok);}
 }
 public static void main(String[] args)throws Exception{
    for(String host:new String[]{"localhost","192.168.0.1","test.local","test.lan","a.b/","a.b:443","x@y.org","a.test\r\nHost: example.com"})
        check(!PaletteBroker.valid(host));
    check(PaletteBroker.valid("themes.example.org"));
    for(String ip:new String[]{"127.0.0.1","10.0.0.1","192.168.0.1","100.64.0.1","169.254.169.254","203.0.113.1","::1"})
        check(!PaletteBroker.external(InetAddress.getByName(ip)));
    Map<String,String> map=new HashMap<>();
    SharedPreferences p=map::getOrDefault;
    map.put("host/x","themes.example.org");
    check(!PaletteBroker.granted(p,"x","themes.example.org","a"));
    map.put("net/x","a");
    check(PaletteBroker.granted(p,"x","themes.example.org","a"));
    check(!PaletteBroker.granted(p,"y","themes.example.org","a"));
    map.remove("net/x");check(!PaletteBroker.granted(p,"x","themes.example.org","a"));
    map.put("net/x","b");check(!PaletteBroker.granted(p,"x","themes.example.org","a"));
    String h="HTTP/1.1 200 OK\r\nContent-Type: text/plain\r\nContent-Length: 7";
    response(h,"#123ABC",true);response(h,"#zzzABC",false);
    for(String bad:new String[]{h.replace("200","302"),h.replace("plain","html"),h+"\r\nLocation: /",h+"\r\nContent-Length: 7",h.replace(": 7",": 9000")})
        response(bad,"#123ABC",false);
    for(String path:args){
        boolean valid=new File(path).getName().startsWith("ok");
        try{
            WallPack pack=new WallPack(new FileInputStream(path));
            pack.verifyDirectory(new File(path));
            check(valid);
        }catch(IOException e){check(!valid);}
    }
 }
}
interface SharedPreferences {String getString(String k,String fallback);}
'''
with TemporaryDirectory() as folder:
    d=Path(folder)
    script=d/'Check.java'
    script.write_text('import java.io.*;import java.net.*;import java.nio.charset.StandardCharsets;import java.util.*;import java.util.zip.*;import javax.net.ssl.*;\n'+main+broker[broker.index('final class PaletteBroker'):]+wall[wall.index('final class WallPack'):])
    for sample in (root/'examples').iterdir():
        if not sample.is_dir():continue
        for version in (1,2):
            with zipfile.ZipFile(d/f'ok{sample.name}{version}.zip','w',zipfile.ZIP_DEFLATED) as z:
                for f in sample.rglob('*'):
                    if not f.is_file():continue
                    payload=f.read_bytes()
                    if f.name=='wallpaper.json':
                        import json
                        payload=json.dumps(dict(json.loads(payload),api=version)).encode()
                    z.writestr(str(f.relative_to(sample)),payload)
    with zipfile.ZipFile(d/'bad.zip','w') as z:
        for key in ['index.html','wallpaper.json','../escape.js']:z.writestr(key,b'{}')
    (d/'truncated.zip').write_bytes(next(d.glob('ok*.zip')).read_bytes()[:-22])
    subprocess.run(['java',script,*d.glob('*.zip')],check=True)
    print('OK offline grants, address policy, responses and',len(list(d.glob('*.zip'))),'ZIP fixtures')
