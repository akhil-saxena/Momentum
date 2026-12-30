"""Turns store-listing/privacy-policy.md into the page that is hosted on Firebase.

    python3 tools/build_privacy_page.py

Writes web/privacy-policy.html and copies the app's font beside it, so the page loads nothing from
anyone else. Publish it with:  firebase deploy --only hosting --project momentum-488506
"""
import html
import re
import shutil
from pathlib import Path

REPO = Path(__file__).resolve().parent.parent
SOURCE = REPO / "store-listing/privacy-policy.md"
WEB = REPO / "web"
FONT = "plus_jakarta_sans.ttf"

STYLE = """
  @font-face { font-family: 'Plus Jakarta Sans'; src: url('/%s') format('truetype'); font-weight: 200 800; font-display: swap; }
  :root { color-scheme: light dark; --page: #EEF2E4; --card: #FFFEF8; --ink: #172E42; --muted: #52646F; --leaf: #1F5A37; --line: #DBE3D0; }
  @media (prefers-color-scheme: dark) {
    :root { --page: #0E1B24; --card: #172A36; --ink: #EAF2EC; --muted: #A9BAC0; --leaf: #8FD881; --line: #26404F; }
  }
  * { margin: 0; padding: 0; box-sizing: border-box; }
  body { font-family: 'Plus Jakarta Sans', -apple-system, 'Segoe UI', sans-serif; background: var(--page); color: var(--ink); line-height: 1.65; padding: 40px 16px 64px; }
  main { max-width: 720px; margin: 0 auto; background: var(--card); border-radius: 28px; padding: 40px clamp(20px, 6vw, 48px) 48px; }
  .app { font-weight: 700; color: var(--leaf); margin-bottom: 4px; }
  h1 { font-weight: 800; font-size: 32px; line-height: 1.2; letter-spacing: -0.5px; }
  .updated { font-size: 14px; color: var(--muted); margin-top: 8px; padding-bottom: 24px; border-bottom: 1px solid var(--line); }
  h2 { font-weight: 700; font-size: 19px; line-height: 1.3; margin: 32px 0 10px; }
  p { margin-bottom: 14px; }
  ul { margin: 0 0 14px 22px; }
  li { margin-bottom: 6px; }
  li::marker { color: var(--leaf); }
  a { color: var(--leaf); overflow-wrap: anywhere; }
""" % FONT


def inline(text):
    text = html.escape(text, quote=False)
    text = re.sub(r"\*\*(.+?)\*\*", r"<strong>\1</strong>", text)
    text = re.sub(r"\[(.+?)\]\((https://[^)]+)\)", r'<a href="\2">\1</a>', text)
    return re.sub(r"(?<![\w/])([\w.+-]+@[\w-]+\.[\w.]*\w)", r'<a href="mailto:\1">\1</a>', text)


def build():
    title, app, updated, *lines = [l for l in SOURCE.read_text().splitlines() if l.strip()]
    body, in_list = [], False
    for line in lines:
        item = line.startswith("- ")
        if item != in_list:
            body.append("<ul>" if item else "</ul>")
            in_list = item
        if item:
            body.append(f"  <li>{inline(line[2:])}</li>")
        elif line.startswith("## "):
            body.append(f"\n<h2>{inline(line[3:])}</h2>")
        else:
            body.append(f"<p>{inline(line)}</p>")
    if in_list:
        body.append("</ul>")
    page = f"""<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Privacy Policy: Momentum</title>
<style>{STYLE}</style>
</head>
<body>
<main>
<p class="app">{html.escape(app.strip('*'))}</p>
<h1>{html.escape(title.lstrip('# '))}</h1>
<p class="updated">{html.escape(updated)}</p>
{chr(10).join(body)}
</main>
</body>
</html>
"""
    WEB.mkdir(exist_ok=True)
    (WEB / "privacy-policy.html").write_text(page)
    shutil.copyfile(REPO / "app/src/main/res/font" / FONT, WEB / FONT)


if __name__ == "__main__":
    build()
    print("wrote web/privacy-policy.html")
