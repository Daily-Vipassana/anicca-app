# Writes design/mockups/iphone-widget/01-iphone-widget.html. Day circles and fire copied from home-widget/01-home-widget.html.
import sys
OUT = sys.argv[1]
T = {
 'Light': dict(home='#F2F1EE', surface='#FFFFFF', ink='#21211F', accentText='#C2410C', future='#ECEBE7', missed='#E0E0DE', fireOff='#C8C7C2', icon='#E0E0DE', lampBase='#43423F'),
 'Dark':  dict(home='#14161C', surface='#2A2927', ink='#FFFFFF', accentText='#FF7A45', future='#3D3C39', missed='#3D3C39', fireOff='#55544F', icon='#3D3C39', lampBase='#5A5954'),
}
LETTERS = 'MTWTFSS'
DATES = range(21, 28)
TICK = '<svg width="18" height="18" viewBox="0 0 24 24"><path d="M5 12.5l4.5 4.5L19 7.5" fill="none" stroke="#FFFFFF" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"/></svg>'

def day(kind, date, letter, c):
    outer = '#FC5200' if kind == 'doneToday' else 'transparent'
    if kind in ('done', 'doneToday'):
        inner = f'<span style="width:29px;height:29px;border-radius:50%;background:#FC5200;display:flex;align-items:center;justify-content:center">{TICK}</span>'
    elif kind == 'missed':
        inner = f'<span style="width:29px;height:29px;border-radius:50%;background:{c["missed"]}"></span>'
    else:
        ring = '#FC5200' if kind == 'today' else c['future']
        inner = f'<span style="width:25px;height:25px;border-radius:50%;border:2px solid {ring};display:flex;align-items:center;justify-content:center;font-size:12px;color:{c["ink"]}">{date}</span>'
    bold = 700 if kind in ('today', 'doneToday') else 400
    return (f'<div style="flex:1;display:flex;flex-direction:column;align-items:center">'
            f'<span style="display:flex;align-items:center;justify-content:center;width:40px;height:40px;border-radius:50%;box-sizing:border-box;border:2px solid {outer}">{inner}</span>'
            f'<div style="font-size:13px;margin-top:3px;font-weight:{bold}">{letter}</div></div>')

def fire(weeks, c, w=44, col=60):
    lit = weeks > 0
    size = 14 if weeks >= 100 else 19
    word = 'Week' if weeks == 1 else 'Weeks'
    return (f'<div style="display:flex;flex-direction:column;align-items:center;width:{col}px;flex-shrink:0">'
            f'<svg width="{w}" height="{round(w*48/40)}" viewBox="0 0 40 48"><path d="M21 1C28 9 37 16 37 31a17 17 0 0 1-34 0c0-8 4-13 8-17 0 5 2 8 5 8 0-8 0-14 5-21z" fill="{"#FC5200" if lit else c["fireOff"]}"/>'
            f'<text x="20" y="39" text-anchor="middle" font-size="{size}" font-weight="700" fill="#21211F" font-family="Inter, sans-serif">{weeks}</text></svg>'
            f'<div style="font-size:15px;font-weight:700;color:{c["accentText"] if lit else c["ink"]};margin-top:1px">{word}</div></div>')

LAMP = '<svg style="position:absolute;top:10px;right:12px" width="11" height="14" viewBox="0 0 52 64"><path d="M26 3C34 15 41 23 41 34c0 10-7 16-15 16s-15-6-15-16C11 23 18 15 26 3z" fill="#FC5200"/><path d="M5 51c4 7 12 10 21 10s17-3 21-10z" fill="{}"/></svg>'

def widget(weeks, days, c):
    # one row, the same as Android, with the lamp logo in the top-right corner
    cells = ''.join(day(k, d, l, c) for k, d, l in zip(days, DATES, LETTERS))
    box = f'position:relative;width:338px;height:158px;border-radius:22px;background:{c["surface"]};color:{c["ink"]};box-sizing:border-box;padding:16px;display:flex;align-items:center;gap:4px'
    return f'<div style="{box}">{LAMP.format(c["lampBase"])}{fire(weeks, c, 36, 52)}<div style="display:flex;flex:1;zoom:0.88">{cells}</div></div>'

def home(inner, c):
    icons = ''.join(f'<span style="width:62px;height:62px;border-radius:14px;background:{c["icon"]}"></span>' for _ in range(12))
    dock = ''.join(f'<span style="width:62px;height:62px;border-radius:14px;background:{c["icon"]}"></span>' for _ in range(4))
    return (f'<div class="frame" style="position:relative;width:390px;height:844px;background:{c["home"]};color:{c["ink"]};font-family:Inter,system-ui,sans-serif">'
            f'<div style="position:absolute;top:16px;left:40px;font-size:17px;font-weight:600">9:41</div>'
            f'<div style="position:absolute;top:70px;left:26px">{inner}<div style="text-align:center;font-size:12px;margin-top:6px">Anicca</div></div>'
            f'<div style="position:absolute;top:276px;left:26px;width:338px;display:grid;grid-template-columns:repeat(4,62px);justify-content:space-between;row-gap:34px">{icons}</div>'
            f'<div style="position:absolute;bottom:34px;left:26px;width:338px;display:flex;justify-content:space-between">{dock}</div></div>')

STATES = [
 ('WNormal', 'Monday and Tuesday done, today is Tuesday', 6, ['done', 'doneToday'] + ['future'] * 5),
 ('WTodayLeft', 'Monday done, nothing yet today (Tuesday)', 6, ['done', 'today'] + ['future'] * 5),
 ('WNoStreak', 'No streak yet (new person), or signed out', 0, ['missed', 'today'] + ['future'] * 5),
 ('WBig', 'Two years in a row', 104, ['done', 'doneToday'] + ['future'] * 5),
]

head = ('<!doctype html><html lang="en"><head><meta charset="utf-8"><title>iPhone home screen widget</title><style>'
        '@font-face{font-family:Inter;src:url(../../system/assets/fonts/inter-latin-wght-normal.woff2)}'
        'body{margin:24px;font-family:Inter,sans-serif;background:#fff}.row{display:flex;flex-wrap:wrap;gap:32px;align-items:flex-start;margin-bottom:40px}'
        'figure{margin:0;width:390px}figcaption{font-size:14px;font-weight:600;margin-bottom:8px;min-height:40px}</style></head><body>')
html = [head, '<h1 style="font-size:20px">1 · iPhone home screen widget (medium, 4 wide, 2 tall)</h1>']
for mode, c in T.items():
    html.append(f'<h2 style="font-size:18px">{mode}</h2><div class="row">')
    for id_, cap, weeks, days in STATES:
        html.append(f'<figure class="screen" id="{id_}{mode}"><figcaption>{cap}</figcaption>{home(widget(weeks, days, c), c)}</figure>')
    html.append('</div>')
html.append('</body></html>')
open(OUT, 'w').write(''.join(html))
