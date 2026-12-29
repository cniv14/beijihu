"""In-memory protocol model. Optional second checkout enables the real Fuxi validator."""
from pathlib import Path
import io
import json
import sys
import zipfile

ROOT = Path(__file__).resolve().parents[1]
SAMPLE = ROOT / "docs/examples/polar-bay/pack.json"
SRC = ROOT / "module/src/main/java/cn/fuxi/mpkg"


def encode(doc):
    output = io.BytesIO()
    with zipfile.ZipFile(output, "w", zipfile.ZIP_DEFLATED) as dest:
        dest.writestr("pack.json", json.dumps(doc, ensure_ascii=False).encode())
    return output.getvalue()


def read(raw):
    with zipfile.ZipFile(io.BytesIO(raw)) as z:
        assert z.namelist() == ["pack.json"] and z.testzip() is None
        doc = json.loads(z.read("pack.json"))
    assert doc["api"] == 2 and doc["defaultTheme"] in [p["name"] for p in doc["themes"]]
    assert not set(doc) - {"api","id","version","themes","defaultTheme","keys","controls","effect"}
    for p in doc["themes"]:
        assert len(p["day"]) == len(p.get("night",p["day"])) == 9
    for o in doc["controls"]:
        if o["type"] == "slider":
            assert o["min"] <= o["default"] <= o["max"]
            assert not (o["default"]-o["min"]) % o["step"]
    return doc


def check():
    original = json.loads(SAMPLE.read_text())
    changed = read(encode(original))
    changed["defaultTheme"] = "杏茶"
    changed["id"] = "polar-123456789abc"
    next(o for o in changed["controls"] if o["id"]=="duration")["default"] = 525
    returned = read(encode(changed))
    assert returned == changed and returned["themes"] == original["themes"]
    for fields in ({"api":3},{"defaultTheme":"missing"},{"feedback":True},{"keyHtml":{"src":"evil.html"}}):
        try:
            read(encode(dict(original, **fields)))
        except AssertionError:
            continue
        raise AssertionError(fields)
    if len(sys.argv)>1:
        fuxi = Path(sys.argv[1]).resolve()
        assert SAMPLE.read_bytes() == (fuxi/"docs/packs/examples/polar-bay/pack.json").read_bytes()
        sys.path.insert(0,str(fuxi/"tools/fuxi"))
        import pack
        for doc in (original,returned):
            with zipfile.ZipFile(io.BytesIO(encode(doc))) as z:
                assert pack.validate({"pack.json":z.read("pack.json")}) == doc
    source=(SRC/"SharedTheme.java").read_text()
    for token in ["getCrc()", "check(!obj.has(k))", "tmp.renameTo", "check(depth<=8)", "ZipEntry(\"pack.json\")"]:
        assert token in source
    for part in ["SharedTheme","PortableView"]:
        src=(SRC/(part+".java")).read_text()
        assert all(t not in src for t in ["WebView","InputConnection","ClipboardManager","evaluateJavascript"])
    print("OK portable model, settings, permissions, malformed cases and native boundary")


if __name__=="__main__":
    check()
