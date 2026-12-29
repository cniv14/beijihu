"""Static contract and exhaustive configuration model; no Android process."""
import hashlib,json,sys,zipfile
from pathlib import Path
root=Path(__file__).resolve().parents[1]
java=root/'module/src/main/java/cn/fuxi/mpkg'
with zipfile.ZipFile(root/'docs/collection/glacier.zip') as z:
    assert z.testzip() is None and sorted(z.namelist())==['pack.json','panel2.html']
    for name in z.namelist():assert z.read(name)==(root/'docs/examples/glacier'/name).read_bytes()
    m=json.loads(z.read('pack.json'))
    html=z.read('panel2.html')
assert hashlib.sha256(html.split(b'// AUTHOR\n')[0]+b'// AUTHOR\n').hexdigest() in (java/'PolarPanel.java').read_text()
assert [o['id'] for o in m['controls']]==['polar_bar','polar_candidates','polar_grid','polar_popup']
assert all(o['type']=='enum' and len(o['choices'])==4 for o in m['controls'])
for flags in range(256):
    for zone in range(4):
        shift=zone*2
        new=flags
        for i in range(4):
            new=(new&~(3<<shift))|((((new>>shift)+1)&3)<<shift)
            assert not ((flags^new)&~(3<<shift))
        assert new==flags
source=(java/'Regions947.java').read_text()
for token in ['setBackground','setOnTouch','getText(','setOnClick','evaluateJavascript','getCandidates(','addJavascriptInterface']:
    assert token not in source
assert 'getShowingCandidateList' in source and 'WallLayer.safe' in source
assert 'SharedTheme.currentPanel' in (java/'AppearanceProvider.java').read_text()
if len(sys.argv)>1:
    dump=Path(sys.argv[1]).read_text()
    for token in ['Ldj0;->u Le31;', 'Ldj0;->y Lfd1;', 'Ldj0;->I0 Lup;', 'Lup;->n Lio0;',
                  'Lfd1;->k Landroid/widget/FrameLayout;', 'getShowingCandidateList ()Z']:
        assert token in dump,token
print('OK Glacier, region state machine, view boundary')
