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
        html=html.replace("<script>",constant("LEGACY")+"<script>",1)
        if name=="irisdeck":
            html=html.replace("// AUTHOR\n",'// AUTHOR\nPolar.on("beat",()=>PolarUI.action("deck","#275482"));\n')
        page.set_content(html)
        assert page.evaluate("Polar.api===1 && Object.isFrozen(Polar.settings)")
        assert page.evaluate("""()=>{let n=0;let off=Polar.on('theme',()=>n++);__polar('theme',{});off();__polar('theme',{});return n}""")==1
        if name=="irisdeck":
            assert page.evaluate("""()=>{__polar('beat',{});return document.querySelector('main').style.background.includes('39, 84, 130')}""")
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
