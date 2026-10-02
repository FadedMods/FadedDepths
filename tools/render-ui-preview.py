"""Render captured draw calls from the real Lua panel as an SVG review artifact."""
from pathlib import Path
import html
import subprocess
import json

root = Path(__file__).resolve().parents[1]
translations=json.loads((root/"42/media/lua/shared/Translate/EN/UI.json").read_text(encoding="utf-8"))
lua_table="local t={"+",".join("["+json.dumps(k,ensure_ascii=False)+"]="+json.dumps(v,ensure_ascii=False) for k,v in translations.items())+"}; function getTextOrNull(key) return t[key] end"
runner=root/"runtime/ui-preview-runner.lua"
runner.parent.mkdir(exist_ok=True)
runner.write_text(lua_table+'\ndofile("tests/lua-client-smoke.lua")\n',encoding="utf-8")
result = subprocess.run(["lua", str(runner)], cwd=root, capture_output=True, text=True)
if result.returncode: raise RuntimeError(result.stderr)
shapes = []
for line in result.stdout.splitlines():
    p = line.split("|")
    if p[0] != "DRAW":
        continue
    def color(values):
        return "rgb(" + ",".join(str(round(float(v)*255)) for v in values) + ")"
    if p[1] in ("rect", "border"):
        _, kind, x, y, w, h, a, r, g, b = p
        attr = f'fill="{color((r,g,b))}"' if kind == "rect" else f'fill="none" stroke="{color((r,g,b))}"'
        shapes.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" opacity="{a}" {attr}/>')
    else:
        _, _, x, y, r, g, b, a, font = p[:9]
        size = {"small": 12, "medium": 17, "large": 22}[font]
        text = "|".join(p[9:])
        shapes.append(f'<text x="{x}" y="{float(y)+size}" fill="{color((r,g,b))}" font-size="{size}" font-family="Segoe UI,sans-serif">{html.escape(text)}</text>')
out = root / "docs/UNDERGROUND_UI_PREVIEW.svg"
out.write_text('<svg xmlns="http://www.w3.org/2000/svg" width="680" height="514" viewBox="0 0 680 514">' + "\n".join(shapes) + '</svg>', encoding="utf-8")
print(result.stdout.splitlines()[-1])
print(out)
