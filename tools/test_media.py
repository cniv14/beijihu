"""Offline API 2 media fixtures. No browser, Android, ZIP on disk, or network."""
import hashlib
import io
import json
import re
import sys
import unittest
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / 'module/src/main/java/cn/fuxi/mpkg'
FIX = ROOT / 'docs/examples/mist'
FX = Path(sys.argv.pop(1)).resolve() if len(sys.argv)>1 else ROOT.parent / 'fuxi'
sys.path.insert(0,str(FX / 'tools/fuxi'))
import pack


def archive(files):
    out = io.BytesIO()
    with ZipFile(out,'w',ZIP_DEFLATED) as z:
        for name, data in files.items():
            z.writestr(name,data)
    return out.getvalue()


def unpack(data):
    with ZipFile(io.BytesIO(data)) as z:
        assert z.testzip() is None
        return {n:z.read(n) for n in z.namelist()}


class Media(unittest.TestCase):
    def setUp(self):
        self.files=pack.read_files(FIX)
        self.doc=pack.validate(self.files)
        self.media=self.doc['media']
        self.java=(SRC/'ThemeMedia.java').read_text()
        self.hashes=re.findall(r'"([a-f0-9]{64})"',self.java)
        self.assertEqual(12,len(self.hashes))

    def test_identical(self):
        self.assertEqual(self.files,pack.read_files(FX/'docs/packs/examples/mist'))
        self.assertEqual(self.java.split('\n',1)[1],(pack.SOURCE/'ThemeMedia.java').read_text().split('\n',1)[1])
        for i,role in enumerate(['base','surface','overlay']):
            html=self.files[self.media[role]]
            self.assertEqual(hashlib.sha256(html).hexdigest(),self.hashes[i])
            self.assertNotIn(b'<script',html)
        for flag in ['setJavaScriptEnabled(false)','setBlockNetworkLoads(true)','setAllowContentAccess(false)',
                     'setAllowFileAccess(false)','mask&approved','RINGER_MODE_NORMAL','pool.release()']:
            self.assertIn(flag,self.java)
        for flag in ['addJavascriptInterface','evaluateJavascript','EditorInfo','getClipboard']:
            self.assertNotIn(flag,self.java)

    def test_two_way(self):
        before=unpack(archive(self.files))
        for title in ('polar-123456789abc','mix-12345678-123'):
            current=pack.validate(before)
            current['id']=title
            current['media'].update(volume=19,opacity=78)
            before=unpack(archive(dict(before,**{'pack.json':json.dumps(current).encode()})))
            self.assertEqual(pack.validate(before),current)
            for key,blob in self.files.items():
                if key!='pack.json':
                    self.assertEqual(before[key],blob)
            self.assertNotIn('mask',current['media'])

    def test_preserve_without_execution(self):
        key=self.media['overlay']
        self.files[key]=b'<script>throw Error()</script>'
        self.assertNotIn(hashlib.sha256(self.files[key]).hexdigest(),self.hashes)
        self.assertEqual(pack.validate(unpack(archive(self.files))),self.doc)
        self.assertIn('if(!reviewed)continue;',self.java)
        self.assertIn('p.getInt("media/"+id,0)&t.media.approved',(SRC/'SharedTheme.java').read_text())
        full=(SRC/'FullTheme.java').read_text()
        self.assertIn('source.renameTo(archive)',full)
        self.assertIn('crc.getValue()==e.getCrc()',full)
        self.assertNotIn('WebView(',full)

    def test_full_source_separate_from_projection(self):
        # Synthetic inactive assets; no decoding of video or evaluation of scripts.
        m=dict(self.doc, pages={"full":{"rows":[]}}, background={"type":"video","src":"quiet.mp4"},
               keyHtml={"src":"page.html"})
        source=archive(dict(self.files,**{"pack.json":json.dumps(m).encode(),
            "quiet.mp4":b"placeholder","page.html":b"<script>throw Error()</script>"}))
        original=hashlib.sha256(source).digest()
        reduced=unpack(source)
        doc=json.loads(reduced["pack.json"])
        for key in ("pages","background","keyHtml"):
            doc.pop(key)
        for key in ("quiet.mp4","page.html"):
            reduced.pop(key)
        doc["defaultTheme"]="杏茶"
        reduced["pack.json"]=json.dumps(doc).encode()
        self.assertEqual(pack.validate(reduced)["defaultTheme"],"杏茶")
        self.assertEqual(original,hashlib.sha256(source).digest())
        self.assertNotIn("quiet.mp4",reduced)
        self.assertEqual(unpack(source)["page.html"],b"<script>throw Error()</script>")
        ui=(SRC/"SettingsActivity.java").read_text()
        self.assertIn("FullTheme.original(this,id)",ui)
        self.assertIn("code==ORIGINAL",ui)
        self.assertNotIn("FullTheme.original",(SRC/"AppearanceProvider.java").read_text())

    def test_collection(self):
        def luminance(s):
            rgb=[int(s[i:i+2],16)/255 for i in (1,3,5)]
            return sum(w*(v/12.92 if v<=.04045 else ((v+.055)/1.055)**2.4) for v,w in zip(rgb,[.2126,.7152,.0722]))
        for i,name in enumerate(["astra","lacquer","boreal"],1):
            file=ROOT/"docs/collection"/(name+".zip")
            self.assertEqual(file.read_bytes(),(FX/"docs/packs/collection"/file.name).read_bytes())
            data=unpack(file.read_bytes())
            self.assertEqual(data,pack.read_files(ROOT/"docs/examples"/name))
            self.assertEqual(data,pack.read_files(FX/"docs/packs/examples"/name))
            m=pack.validate(data)
            self.assertLessEqual(len(data["sky.jpg"]),160*1024)
            for role,j in zip(("base","surface","overlay"),range(3)):
                html=data[m["media"][role]]
                self.assertEqual(hashlib.sha256(html).hexdigest(),self.hashes[i*3+j])
                for bad in (b"<script",b"url(",b"@import",b"http:",b"https:"):
                    self.assertNotIn(bad,html.lower())
            for fg,bg in [("ink","face"),("pressedInk","pressed")]:
                a,b=sorted(luminance(m["keys"][k]) for k in (fg,bg))
                self.assertGreaterEqual((b+.05)/(a+.05),4.5)
            self.assertEqual(m["controls"][0]["default"],0)

    def test_invalid(self):
        for field,value in [('volume',101),('opacity',-1),('version',2),('mask',1),
                            ('surface',self.media['base']),('stamp','../mist.png')]:
            invalid=dict(self.doc,media=dict(self.media,**{field:value}))
            with self.assertRaises(ValueError):
                pack.validate(dict(self.files,**{'pack.json':json.dumps(invalid).encode()}))
        for field in ['tap','stamp']:
            path=self.media[field]
            with self.assertRaises(ValueError):
                pack.validate(dict(self.files,**{path:self.files[path][:-1]}))

if __name__=='__main__':
    unittest.main()
