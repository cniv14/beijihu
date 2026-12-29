"""Offline Chromium check for the exact packaged HTML and Android readiness expression."""
import ast, re, zipfile, shutil
from pathlib import Path
from playwright.sync_api import sync_playwright

src = Path("module/src/main/java/cn/fuxi/mpkg/PolarPanel.java").read_text()
def constant(name):
    block = src.split("String "+name+"=",1)[1].split('";',1)[0]+'"'
    return ''.join(ast.literal_eval(s) for s in re.findall(r'"[^"]*"',block))

boxes = [[i%8,i//8,1,1] for i in range(24)]
expr = constant("CHECK")+f"PolarUI.layout(8,3,{boxes},false)"+constant("END")
with sync_playwright() as pw:
    browser = pw.chromium.launch(executable_path=shutil.which("chromium"))
    for name in ["irisdeck","tidepanel","glacier"]:
        with zipfile.ZipFile(f"docs/collection/{name}.zip") as z:
            html = z.read(next(n for n in z.namelist() if n.startswith("panel"))).decode()
        page = browser.new_page(viewport={"width":320,"height":180},offline=True)
        page.set_content("<html></html>")
        assert page.evaluate(expr) == "missing"
        page.set_content(html)
        assert page.evaluate(expr) is True
        assert page.locator("main i").count()==24
        assert len(page.screenshot())>2000
        page.close()
        page = browser.new_page(viewport={"width":320,"height":180},offline=True)
        page.set_content(html.replace("inset:0;","").replace("inset:4% 5%;",""))
        assert page.evaluate(expr) == "size"
        page.evaluate("CSS.supports=()=>false")
        assert page.evaluate(expr) is True
        page.close()
        print(name,"OK")
    browser.close()
