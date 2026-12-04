#!/usr/bin/env python3
"""Every SAI Pen string side by side, English and each translation, as one
HTML page to read through (dist/strings-preview.html by default).

    python3 -I tools/strings-preview.py [out.html]

Languages are the values-XX folders next to values/; a string a language
does not have shows as missing (Android then shows the English). Filters:
search, one file, and "only missing". Nothing here is part of the APK.
"""
import html
import os
import re
import sys
import xml.etree.ElementTree as ET

HERE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(HERE, "src", "main", "res")
NAMES = {"ru": "Русский", "ja": "日本語", "zh-rCN": "简体中文", "zh-rTW": "繁體中文", "ko": "한국어"}
# Text that is the same in every language: a translation is not needed.
# Names, paths, key labels and links: left as they are in every language.
SAME_KEYS = {"saipen_keys_bring_back", "saipen_keys_group_add_undo", "saipen_keys_group_add_copy",
             "saipen_keys_group_add_tab", "saipen_credits", "saipen_credits_plain", "saipen_processors_ghz",
             "saipen_processors_percent", "saipen_in_sai_picture", "saipen_air_actions",
             "saipen_drawings_folder_sub", "saipen_brushes_folder_sub", "saipen_folder_root"}
SAME = re.compile(r"^[\s%\d$.,:·×⌨⤢↑↓+()\-–a-zA-Z]{0,3}$|^[^a-zA-Z]*$")


def entries(path):
    """name -> (kind, [texts]) in file order."""
    out = {}
    if not os.path.exists(path):
        return out
    for e in ET.parse(path).getroot():
        n = e.get("name")
        if not n:
            continue
        if e.tag == "string":
            out[n] = ("string", ["".join(e.itertext())])
        elif e.tag == "plurals":
            out[n] = ("plurals", [f'{i.get("quantity")}: ' + "".join(i.itertext()) for i in e])
        elif e.tag in ("string-array", "array"):
            out[n] = (e.tag, ["".join(i.itertext()) for i in e])
    return out


def show(texts):
    """Escaped, with placeholders and \\n made visible."""
    parts = []
    for t in texts:
        t = t.replace("\\'", "'").replace('\\"', '"').replace("\\u201c", "“").replace("\\u201d", "”")
        t = html.escape(t).replace("\\n", "<br>")
        t = re.sub(r"(%(\d+\$)?[-,]?\.?\d*[sdf])", r'<span class="ph">\1</span>', t)
        parts.append(t)
    return "<hr>".join(parts) if len(parts) > 1 else (parts[0] if parts else "")


def main():
    out_path = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, "dist", "strings-preview.html")
    langs = sorted(d[len("values-"):] for d in os.listdir(RES)
                   if d.startswith("values-") and any("strings" in f for f in os.listdir(os.path.join(RES, d))))
    files = sorted(f for f in os.listdir(os.path.join(RES, "values")) if "strings" in f)

    rows, counts = [], {l: [0, 0] for l in langs}
    for f in files:
        en = entries(os.path.join(RES, "values", f))
        tr = {l: entries(os.path.join(RES, f"values-{l}", f)) for l in langs}
        for n, (kind, texts) in en.items():
            if kind == "array":
                continue
            same = n in SAME_KEYS or all(SAME.match(t) for t in texts)
            cells = []
            missing_any = False
            for l in langs:
                if n in tr[l]:
                    cells.append(f'<td lang="{l}">{show(tr[l][n][1])}</td>')
                    counts[l][0] += 1
                elif same:
                    cells.append('<td class="same">as English</td>')
                    counts[l][0] += 1
                else:
                    cells.append('<td class="miss">missing</td>')
                    missing_any = True
                counts[l][1] += 1
            rows.append(
                f'<tr data-file="{f}" data-miss="{int(missing_any)}">'
                f'<td class="key">{html.escape(n)}<div class="file">{f.replace("saipen_", "").replace(".xml", "")}'
                f'{" · " + kind if kind != "string" else ""}</div></td>'
                f'<td lang="en">{show(texts)}</td>{"".join(cells)}</tr>')

    head = "".join(f"<th>{NAMES.get(l, l)}<div class=\"cnt\">{c[0]} / {c[1]}</div></th>"
                   for l, c in counts.items())
    opts = "".join(f'<option value="{f}">{f}</option>' for f in files)
    page = f"""<!DOCTYPE html>
<html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>SAI Pen strings</title>
<style>
:root {{ color-scheme: dark; --bg:#1b1e21; --surface:#2d3238; --text:#fafafa; --text2:#9e9e9e; --accent:#0288d1; --line:#ffffff1a; }}
* {{ box-sizing: border-box; }}
body {{ margin:0; background:var(--bg); color:var(--text); font:14px/1.45 system-ui,-apple-system,"Hiragino Sans","Noto Sans CJK JP",sans-serif; }}
header {{ position:sticky; top:0; z-index:2; background:var(--bg); padding:14px 20px 10px; border-bottom:1px solid var(--line); }}
h1 {{ font-size:20px; margin:0 0 10px; font-weight:600; }}
.bar {{ display:flex; gap:10px; flex-wrap:wrap; align-items:center; }}
input[type=search], select {{ background:var(--surface); color:var(--text); border:0; border-radius:10px; padding:9px 12px; font:inherit; }}
input[type=search] {{ flex:1; min-width:220px; }}
label {{ color:var(--text2); display:flex; gap:6px; align-items:center; }}
#shown {{ color:var(--text2); margin-left:auto; }}
table {{ border-collapse:collapse; width:100%; table-layout:fixed; }}
th {{ position:sticky; top:var(--head,96px); background:var(--surface); text-align:left; padding:8px 12px; font-weight:600; z-index:1; }}
th:first-child {{ width:220px; }}
.cnt {{ color:var(--text2); font-weight:400; font-size:12px; }}
td {{ vertical-align:top; padding:9px 12px; border-bottom:1px solid var(--line); overflow-wrap:anywhere; }}
td.key {{ font:12px ui-monospace,Menlo,monospace; color:var(--text2); }}
.file {{ font-size:11px; opacity:.7; margin-top:2px; }}
td.miss {{ color:#ff8a80; font-style:italic; }}
td.same {{ color:var(--text2); font-style:italic; opacity:.6; }}
.ph {{ color:#80d8ff; background:#0288d133; border-radius:4px; padding:0 3px; }}
hr {{ border:0; border-top:1px dashed var(--line); margin:6px 0; }}
tr:hover td {{ background:#ffffff08; }}
</style></head><body>
<header><h1>SAI Pen strings</h1>
<div class="bar"><input type="search" id="q" placeholder="Search any language or key…">
<select id="file"><option value="">All files</option>{opts}</select>
<label><input type="checkbox" id="miss"> only missing</label><span id="shown"></span></div></header>
<table><thead><tr><th>Key</th><th>English</th>{head}</tr></thead><tbody>
{"".join(rows)}
</tbody></table>
<script>
const q=document.getElementById('q'), file=document.getElementById('file'), miss=document.getElementById('miss'),
      shown=document.getElementById('shown'), rows=[...document.querySelectorAll('tbody tr')];
document.documentElement.style.setProperty('--head', document.querySelector('header').offsetHeight+'px');
function apply(){{ const s=q.value.toLowerCase(); let n=0;
  for(const r of rows){{ const ok=(!s||r.textContent.toLowerCase().includes(s))&&(!file.value||r.dataset.file===file.value)&&(!miss.checked||r.dataset.miss==='1');
    r.style.display=ok?'':'none'; if(ok)n++; }}
  shown.textContent=n+' of '+rows.length+' strings'; }}
[q,file,miss].forEach(e=>e.addEventListener('input',apply)); apply();
</script></body></html>"""
    os.makedirs(os.path.dirname(out_path), exist_ok=True)
    with open(out_path, "w", encoding="utf-8") as fh:
        fh.write(page)
    print(out_path)
    for l, c in counts.items():
        print(f"  {l}: {c[0]} of {c[1]}")


if __name__ == "__main__":
    main()
