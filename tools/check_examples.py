"""Offline fixture and static safety checks. No Android SDK, network or ZIP output."""
import io
import json
from pathlib import Path
import re
import struct
import subprocess
import xml.etree.ElementTree as ET
import zipfile

ROOT = Path(__file__).resolve().parents[1]
MAIN = ROOT / "module/src/main"
SRC = MAIN / "java/cn/fuxi/mpkg"
EVENTS = {"down","up","click","long","left","right","upward","downward","cancel"}


def valid(data):
    if not 46 <= len(data) <= 48044 or len(data) % 2:
        return False
    rate = struct.unpack_from("<I", data, 24)[0]
    size = len(data) - 44
    return 8000 <= rate <= 48000 and size <= rate and data[:44] == struct.pack(
        "<4sI8sIHHIIHH4sI", b"RIFF", size+36, b"WAVEfmt ", 16, 1, 1,
        rate, rate*2, 2, 16, b"data", size)


def check(directory):
    payload = io.BytesIO()
    with zipfile.ZipFile(payload, "w") as z:
        for f in directory.rglob("*"):
            if f.is_file():
                z.write(f, f.relative_to(directory))
    with zipfile.ZipFile(payload) as z:
        assert z.testzip() is None and len(z.namelist()) <= 128
        assert payload.tell() <= 16*1024*1024 and len(z.read("wallpaper.json")) <= 8192
        m = json.loads(z.read("wallpaper.json"))
        assert m["api"] == 1 and 0 < len(m["name"]) <= 48
        assert m["layer"] in ["background", "surface", "overlay"]
        sounds = m.get("sounds", {})
        assert len(sounds) <= 6 and set(sounds) <= EVENTS
        for path in sounds.values():
            data = z.read(path)
            assert path.endswith(".wav") and valid(data)
            for offset in [0, 4, 8, 12, 16, 20, 22, 24, 28, 32, 34, 36, 40]:
                bad = bytearray(data)
                bad[offset] ^= 1
                assert not valid(bad)
            assert not valid(data[:40]) and not valid(data + bytes(48000))
        html = z.read("index.html").decode()
        scripts = re.findall(r"<script[^>]*>(.*?)</script>", html, re.S)
        scripts.extend(z.read(p).decode() for p in z.namelist() if p.endswith(".js"))
        for script in scripts:
            subprocess.run(["node","--check"], input=script, text=True, check=True)
        return m["layer"]


if __name__ == "__main__":
    packages = {d.name:check(d) for d in (ROOT/"examples").iterdir() if d.is_dir()}
    assert [packages[n] for n in ["mint","porcelain","droplet"]] == ["background","surface","overlay"]
    manifest = ET.parse(MAIN/"AndroidManifest.xml")
    category = "{http://schemas.android.com/apk/res/android}name"
    assert {e.attrib[category] for e in manifest.findall(".//activity/intent-filter/category")} >= {
        "android.intent.category.LAUNCHER", "de.robv.android.xposed.category.MODULE_SETTINGS"}
    source = (SRC/"WallLayer.java").read_text()
    for flag in ["setBlockNetworkLoads(true)", "setAllowContentAccess(false)", "setAllowFileAccess(false)",
                 "IME_FLAG_NO_PERSONALIZED_LEARNING", "TYPE_TEXT_VARIATION_WEB_PASSWORD",
                 "TYPE_TEXT_VARIATION_PASSWORD", "TYPE_TEXT_VARIATION_VISIBLE_PASSWORD",
                 "if(!preview)return false", "if(!coords)continue", "if(token!=generation"]:
        assert flag in source, flag
    assert "addJavascriptInterface" not in source
    print("OK", packages)
