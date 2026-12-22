# Makes the Progress mockups: python3 design/mockups/progress/source/make.py design/mockups/progress
# Then the PNGs: node design/mockups/progress/source/snap.cjs design/mockups/progress (needs: cd design/tools && npm install && npx playwright install chromium)
# Dark versions: THEME=dark python3 design/mockups/progress/source/make.py design/mockups/progress
import os
import random
import sys
from datetime import date, timedelta

OUT = sys.argv[1]  # folder
NIGHT = os.environ.get("THEME") == "dark"
# Colours that follow the theme (tokens.json color and color.night), then the ones that never change.
INK = "#FFFFFF" if NIGHT else "#21211F"
SURF = "#2A2927" if NIGHT else "#FFFFFF"
BG = "#1C1C1A" if NIGHT else "#F2F1EE"
LINE = "#3D3C39" if NIGHT else "#E0E0DE"
FAINT = "#3D3C39" if NIGHT else "#F0EFEC"
FUTURE = "#3D3C39" if NIGHT else "#ECEBE7"
DARK = "#5A5954" if NIGHT else "#43423F"
OR, PALE, MID, DEEP = "#FC5200", "#FDC3A6", "#FDA97F", "#C9502B"
WHITE, FIXED_INK = "#FFFFFF", "#21211F"  # white on orange, green and red; dark numbers on the light shades
GREEN, RED = "#22A35A", "#B42318"
MEDAL_FILL, MEDAL_BORDER = "#FFF4D6", "#E8B12C"
W = 326  # content width inside a card: 390 - 2*12 page padding - 2*20 card padding

# ---------- icons ----------
def arrow(up, size=18):
    color = GREEN if up else RED
    path = "M12 18V6M7 11l5-5 5 5" if up else "M12 6v12M7 13l5 5 5-5"
    return (f'<svg width="{size}" height="{size}" viewBox="0 0 24 24" aria-hidden="true" style="flex-shrink:0">'
            f'<circle cx="12" cy="12" r="12" fill="{color}"/><path d="{path}" fill="none" stroke="{WHITE}" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"/></svg>')


SUN = f'<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="{INK}" stroke-width="2" stroke-linecap="round" aria-hidden="true"><circle cx="12" cy="12" r="4"/><path d="M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4"/></svg>'
MOON = f'<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="{INK}" stroke-width="2" stroke-linejoin="round" aria-hidden="true"><path d="M20 14.5A8 8 0 0 1 9.5 4a8 8 0 1 0 10.5 10.5z"/></svg>'
FLAME = lambda s=20: f'<svg width="{s}" height="{int(s*1.23)}" viewBox="0 0 52 64" aria-hidden="true"><path d="M26 3C34 15 41 23 41 34c0 10-7 16-15 16s-15-6-15-16C11 23 18 15 26 3z" fill="{OR}"/><path d="M5 51c4 7 12 10 21 10s17-3 21-10z" fill="{DARK}"/></svg>'
TICK = f'<svg width="18" height="18" viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="12" r="12" fill="{GREEN}"/><path d="M7 12.5l3.2 3.2L17 9" fill="none" stroke="{WHITE}" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"/></svg>'
ICONS = {
    "cal": '<path d="M4 7h16v13H4zM4 11h16M8 4v4M16 4v4"/>',
    "moon": '<path d="M20 14.5A8 8 0 0 1 9.5 4a8 8 0 1 0 10.5 10.5z"/>',
    "up": '<path d="M4 17l6-6 4 4 6-7M15 8h5v5"/>',
    "pause": '<path d="M9 5v14M15 5v14"/>',
    "clock": '<circle cx="12" cy="12" r="8"/><path d="M12 8v4l3 2"/>',
}


def icon_disc(name):
    return (f'<span style="width:36px;height:36px;border-radius:18px;background:{BG};display:flex;align-items:center;justify-content:center;flex-shrink:0">'
            f'<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="{INK}" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">{ICONS[name]}</svg></span>')


def badge(text, size=40):
    fs = 13 if len(text) > 2 else 15
    return (f'<span style="width:{size}px;height:{size}px;border-radius:50%;background:{MEDAL_FILL};border:2px solid {MEDAL_BORDER};box-sizing:border-box;'
            f'display:flex;align-items:center;justify-content:center;font-size:{fs}px;font-weight:700;flex-shrink:0">{text}</span>')


# ---------- layout ----------
def card(inner, pad="20px"):
    return f'<div style="background:{SURF};border-radius:4px;padding:{pad};flex-shrink:0">{inner}</div>'


def title(text, right=""):
    r = f'<span style="font-size:13px">{right}</span>' if right else ""
    return f'<div style="display:flex;justify-content:space-between;align-items:baseline;gap:8px"><span style="font-size:17px;font-weight:600">{text}</span>{r}</div>'


def delta(up, text, size=13):
    return f'<div style="display:flex;align-items:center;gap:6px;font-size:{size}px;font-weight:600">{arrow(up, 16 if size < 15 else 18)}{text}</div>'


def hl():
    return f'<div style="height:1px;background:{LINE}"></div>'


def header(selected):
    segs = "".join(
        f'<span style="flex:1;display:flex;align-items:center;justify-content:center;font-size:14px;font-weight:600;border-radius:3px;'
        f'{"background:"+INK+";color:"+SURF if s == selected else ""}">{s}</span>' for s in ["All time", "Week", "Month", "Year"])
    return (f'<div style="background:{SURF};flex-shrink:0;padding:14px 16px 12px">'
            f'<div style="font-size:17px;font-weight:600">Progress</div>'
            f'<div style="display:flex;height:36px;margin-top:12px;padding:2px;border:1px solid {LINE};border-radius:4px;box-sizing:border-box">{segs}</div></div>')


def scrolled_header(selected):
    segs = "".join(
        f'<span style="flex:1;display:flex;align-items:center;justify-content:center;font-size:14px;font-weight:600;border-radius:3px;'
        f'{"background:"+INK+";color:"+SURF if s == selected else ""}">{s}</span>' for s in ["All time", "Week", "Month", "Year"])
    return (f'<div style="background:{SURF};flex-shrink:0;padding:10px 16px;border-bottom:1px solid {LINE}">'
            f'<div style="display:flex;height:36px;padding:2px;border:1px solid {LINE};border-radius:4px;box-sizing:border-box">{segs}</div></div>')


def nav():
    a = 'display:flex;flex-direction:column;align-items:center;justify-content:center;gap:3px;font-size:11px;min-height:44px'
    home = '<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linejoin="round" aria-hidden="true"><path d="M12 3l9 8h-3v9h-5v-6h-2v6H6v-9H3z"/></svg>'
    prog = '<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" aria-hidden="true"><path d="M5 20V10M12 20V4M19 20v-7"/></svg>'
    return (f'<nav style="flex-shrink:0;background:{SURF};border-top:1px solid {LINE};display:grid;grid-template-columns:repeat(3,minmax(0,1fr));align-items:center;padding:6px 8px 20px">'
            f'<span style="{a}">{home}Home</span>'
            f'<span style="{a};font-weight:600;color:{OR}"><span style="width:52px;height:52px;border-radius:26px;background:{OR};display:flex;align-items:center;justify-content:center"><svg width="20" height="20" viewBox="0 0 24 24" fill="#fff" aria-hidden="true"><path d="M7 4l13 8-13 8z"/></svg></span>Sit</span>'
            f'<span style="{a};font-weight:600">{prog}Progress</span></nav>')


def screen(cap, head, body):
    return (f'<figure class="screen"><figcaption>{cap}</figcaption><div class="frame">'
            f'<div style="width:390px;box-sizing:border-box;background:{BG};color:{INK};font-family:Inter,system-ui,sans-serif;display:flex;flex-direction:column">'
            f'{head}<div style="padding:12px;display:flex;flex-direction:column;gap:12px">{body}</div>{nav()}</div></div></figure>')


def hm(minutes):
    h, m = divmod(round(minutes), 60)
    return f"{h}h {m}m" if h and m else (f"{h}h" if h else f"{m}m")


# ---------- charts ----------
def bars_svg(vals, vmax, h=120, gap=6, colors=None, avg=None, avg_label=None, labels=None, trend=None, ends=None):
    n = len(vals)
    bw = (W - gap * (n - 1)) / n
    out = []
    for i, v in enumerate(vals):
        bh = v / vmax * h
        fill = colors[i] if colors else (OR if i == n - 1 else PALE)
        out.append(f'<rect x="{i*(bw+gap):.1f}" y="{h-bh:.1f}" width="{bw:.1f}" height="{bh:.1f}" fill="{fill}"/>')
    out.append(f'<rect x="0" y="{h}" width="{W}" height="1" fill="{LINE}"/>')
    if trend:
        pts = " ".join(f"{i*(bw+gap)+bw/2:.1f},{h - t/vmax*h:.1f}" for i, t in enumerate(trend))
        out.append(f'<polyline points="{pts}" fill="none" stroke="{OR}" stroke-width="3" stroke-linejoin="round" stroke-linecap="round"/>')
        if ends:
            for i, text, anchor in ((0, ends[0], "start"), (len(trend) - 1, ends[1], "end")):
                x, y = i*(bw+gap)+bw/2, h - trend[i]/vmax*h
                out.append(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="4.5" fill="{OR}" stroke="{SURF}" stroke-width="1.5"/>')
                out.append(f'<text x="{0 if anchor == "start" else W}" y="{y-10:.1f}" text-anchor="{anchor}" font-size="13" font-weight="700" fill="{INK}" stroke="{SURF}" stroke-width="4" paint-order="stroke">{text}</text>')
    if avg is not None:
        y = h - avg / vmax * h
        out.append(f'<line x1="0" x2="{W}" y1="{y:.1f}" y2="{y:.1f}" stroke="{INK}" stroke-width="1.5" stroke-dasharray="4 3"/>')

    extra = 0
    if labels:
        extra = 18
        for i, t in labels.items():
            x = i*(bw+gap)+bw/2
            anchor = "start" if i == 0 else "middle"
            out.append(f'<text x="{0 if i == 0 else x:.1f}" y="{h+15}" text-anchor="{anchor}" font-size="12" fill="{INK}">{t}</text>')
    key = avg_key(avg_label) if avg_label else ""
    return f'<svg width="{W}" height="{h+1+extra}" viewBox="0 0 {W} {h+1+extra}" style="display:block;font-family:Inter,sans-serif" aria-hidden="true">{"".join(out)}</svg>{key}'


def avg_key(text):
    return (f'<div style="display:flex;align-items:center;gap:8px;margin-top:10px;font-size:13px;font-weight:600">'
            f'<span style="width:20px;border-top:2px dashed {INK}"></span>{text}</div>')


def level(minutes):
    if minutes <= 0:
        return FAINT
    if minutes < 45:
        return PALE
    if minutes < 75:
        return MID
    if minutes < 120:
        return OR
    return DEEP


def legend():
    cells = "".join(f'<span style="width:12px;height:12px;border-radius:2px;background:{c}"></span>' for c in [FAINT, PALE, MID, OR, DEEP])
    return f'<div style="display:flex;align-items:center;gap:4px;font-size:12px;justify-content:flex-end">Less{cells}More</div>'


# ---------- sample data: December 2026, today is the 22nd ----------
M, E = "M", "E"
DEC = {
    1: [(M, 60)], 2: [(M, 55), (E, 50)], 3: [(M, 55)], 5: [(E, 45)], 6: [(M, 50)], 7: [(M, 55)],
    9: [(M, 60), (E, 50)], 10: [(M, 60)], 11: [(E, 45)], 12: [(M, 55)], 14: [(M, 50)], 15: [(M, 60), (E, 55)],
    16: [(E, 40)], 18: [(M, 55)], 19: [(M, 120)], 21: [(M, 50)], 22: [(M, 60), (E, 50)],
}
dec_min = sum(m for d in DEC.values() for _, m in d)
dec_sit = sum(len(d) for d in DEC.values())
dec_days = len(DEC)
NOV_MIN, NOV_SIT, NOV_DAYS = 1080, 18, 15
nov_avg = NOV_MIN / NOV_SIT
dec_avg = dec_min / dec_sit


def month_hero():
    pct = round((dec_min - NOV_MIN) / NOV_MIN * 100)

    def stat(label, value, d):
        return f'<div><div style="font-size:12px">{label}</div><div style="font-size:24px;margin-top:4px">{value}</div><div style="margin-top:8px">{d}</div></div>'
    return card(
        f'<div style="font-size:13px;font-weight:600">Time this month</div>'
        f'<div style="font-size:40px;font-weight:600;line-height:1.1;margin-top:6px;white-space:nowrap">{hm(dec_min)}</div>'
        f'<div style="margin-top:10px">{delta(True, f"{pct}% more than last month", 14)}</div>'
        f'<div style="margin:20px 0 16px">{hl()}</div>'
        f'<div style="display:grid;grid-template-columns:repeat(3,minmax(0,1fr))">'
        f'{stat("Sessions", dec_sit, delta(True, f"{dec_sit-NOV_SIT} more"))}'
        f'{stat("Days", dec_days, delta(True, f"{dec_days-NOV_DAYS} more"))}'
        f'{stat("Average", hm(dec_avg), delta(False, f"{round(nov_avg-dec_avg)}m shorter"))}</div>')


WEEKS12 = [3.4, 4.1, 2.9, 4.6, 3.9, 3.5, 4.4, 4.0, 5.3, 5.4, 6.3, 2.7]


def trend_card():
    avg = sum(WEEKS12[:-1]) / 11
    labels = {0: "Oct", 4: "Nov", 8: "Dec"}
    return card(title("Hours per week", chg(4.35, 5.67)) +
                f'<div style="margin-top:18px">{bars_svg(WEEKS12, 7, h=120, avg=avg, avg_label="Average " + hm(avg*60), labels=labels)}</div>')


def month_calendar():
    first = date(2026, 12, 1)
    start = first - timedelta(days=first.weekday())
    cells = []
    for i in range(35):
        d = start + timedelta(days=i)
        if d.month != 12:
            cells.append('<span></span>')
            continue
        mins = sum(m for _, m in DEC.get(d.day, []))
        future = d.day > 22
        bg = SURF if future else level(mins)
        border = ""
        ring = f"box-shadow:0 0 0 2px {SURF},0 0 0 4px {INK};" if d.day == 22 else ""
        color = WHITE if bg == DEEP else (INK if bg in (FAINT, SURF) else FIXED_INK)
        cells.append(f'<span style="height:36px;border-radius:4px;background:{bg};{border}{ring}box-sizing:border-box;font-size:12px;font-weight:600;color:{color};padding:9px 0 0 0;text-align:center">{d.day}</span>')
    head = "".join(f'<span style="text-align:center;font-size:12px">{x}</span>' for x in "MTWTFSS")
    return card(title("Time each day") +
                f'<div style="display:grid;grid-template-columns:repeat(7,minmax(0,1fr));gap:6px;margin-top:16px">{head}{"".join(cells)}</div>'
                f'<div style="margin-top:12px">{legend()}</div>')


def morning_evening(data, ndays, today=None):
    """data: day of month -> list of (slot, minutes). Days after today are drawn dashed."""
    ndays = today or ndays                       # stop at today
    cols = f"24px repeat({ndays},minmax(0,1fr))"
    def row(icon, slot):
        dots = "".join(
            f'<span style="width:9px;height:9px;border-radius:50%;justify-self:center;box-sizing:border-box;'
            f'{"background:"+OR if any(s_ == slot for s_, _ in data.get(d, [])) else ("border:1.5px dashed "+LINE if today and d > today else "border:1.5px solid "+LINE)}"></span>'
            for d in range(1, ndays + 1))
        return f'<div style="display:grid;grid-template-columns:{cols};align-items:center;height:28px">{icon}{dots}</div>'
    days_lbl = "".join(f'<span style="text-align:center">{d if d in (1, 8, 15, 22, 29) else ""}</span>' for d in range(1, ndays + 1))
    return card(title("Morning and evening") +
                f'<div style="margin-top:12px">{row(SUN, M)}{row(MOON, E)}'
                f'<div style="display:grid;grid-template-columns:{cols};font-size:12px;margin-top:2px"><span></span>{days_lbl}</div></div>')


SPLIT = [(0.5, 3.0, 0.4), (0.6, 2.8, 0.5), (0.4, 3.4, 0.5), (0.5, 3.1, 0.6), (0.6, 3.5, 0.6), (0.5, 3.6, 0.7), (0.6, 3.8, 0.6), (0.6, 3.3, 0.7)]


def practice_split():
    h, gap, vmax = 96, 8, 5.4
    n = len(SPLIT)
    bw = (W - gap * (n - 1)) / n
    rects = []
    for i, (a, v, m) in enumerate(SPLIT):
        y = h
        for val, c in ((a, PALE), (v, OR), (m, DARK)):
            bh = val / vmax * h
            y -= bh
            rects.append(f'<rect x="{i*(bw+gap):.1f}" y="{y:.1f}" width="{bw:.1f}" height="{bh:.1f}" fill="{c}"/>')
            y -= 1.5
    rects.append(f'<rect x="0" y="{h}" width="{W}" height="1" fill="{LINE}"/>')
    lab = {0: "Nov", 4: "Dec"}
    for i, t in lab.items():
        rects.append(f'<text x="{i*(bw+gap)+bw/2:.1f}" y="{h+15}" text-anchor="middle" font-size="12" fill="{INK}">{t}</text>')
    svg = f'<svg width="{W}" height="{h+19}" style="display:block;font-family:Inter,sans-serif" aria-hidden="true">{"".join(rects)}</svg>'

    def share(color, name, pct, d=""):
        return (f'<div><div style="display:flex;align-items:center;gap:6px;font-size:12px"><span style="width:10px;height:10px;border-radius:2px;background:{color}"></span>{name}</div>'
                f'<div style="display:flex;align-items:center;gap:6px;margin-top:2px"><span style="font-size:24px">{pct}</span>{d}</div></div>')
    return card(title("Time per practice", "Hours per week") +
                f'<div style="display:grid;grid-template-columns:repeat(3,minmax(0,1fr));margin-top:12px">'
                f'{share(PALE, "Anapana", "12%")}{share(OR, "Vipassana", "72%", arrow(True, 16))}{share(DARK, "Metta", "16%")}</div>'
                f'<div style="margin-top:18px">{svg}</div>')


def lengths(minutes):
    edges = [("Under 30m", 0, 30), ("30m to 45m", 30, 45), ("45m to 1h", 45, 60), ("1h to 2h", 60, 120), ("2h or more", 120, 10**6)]
    buckets = [(n, sum(1 for m in minutes if lo <= m < hi)) for n, lo, hi in edges]
    buckets = [(n, c) for n, c in buckets if c]
    top = max(c for _, c in buckets)
    rows = "".join(
        f'<div style="display:grid;grid-template-columns:96px 1fr 28px;align-items:center;gap:10px;height:34px;font-size:14px">'
        f'<span>{n}</span><span style="height:14px;width:{c/top*100}%;background:{OR if c == top else PALE};border-radius:2px"></span>'
        f'<span style="text-align:right;font-weight:600">{c}</span></div>' for n, c in buckets)
    return card(title("Session length") + f'<div style="margin-top:10px">{rows}</div>')


# ---------- year ----------
Y25 = [8, 18, 28, 38, 50, 62, 74, 86, 98, 110, 124, 140]
Y26 = [14, 30, 44, 58, 72, 88, 104, 120, 136, 154, 170, 181]


def year_hero():
    def stat(label, value, d):
        return f'<div><div style="font-size:12px">{label}</div><div style="font-size:24px;margin-top:4px">{value}</div><div style="margin-top:8px">{d}</div></div>'
    return card(
        f'<div style="font-size:13px;font-weight:600">Time this year</div>'
        f'<div style="font-size:40px;font-weight:600;line-height:1.1;margin-top:4px">181h</div>'
        f'<div style="margin-top:10px">{delta(True, "29% more than last year", 14)}</div>'
        f'<div style="margin:20px 0 16px">{hl()}</div>'
        f'<div style="display:grid;grid-template-columns:repeat(3,minmax(0,1fr))">'
        f'{stat("Sessions", 214, delta(True, "38 more"))}{stat("Days", 203, delta(True, "35 more"))}{stat("Average", "51m", delta(True, "3m longer"))}</div>')


def cumulative():
    h, left, right = 130, 0, W - 46
    vmax = 200
    xs = [left + i * (right - left) / 11 for i in range(12)]
    def pts(vals):
        return " ".join(f"{xs[i]:.1f},{h - v/vmax*h:.1f}" for i, v in enumerate(vals))
    out = []
    for g in (50, 100, 150):
        y = h - g / vmax * h
        out.append(f'<line x1="0" x2="{right}" y1="{y}" y2="{y}" stroke="{FAINT}" stroke-width="1"/>')
        out.append(f'<text x="2" y="{y-4}" font-size="11" fill="{INK}">{g}h</text>')
    out.append(f'<rect x="0" y="{h}" width="{right}" height="1" fill="{LINE}"/>')
    out.append(f'<polyline points="{pts(Y25)}" fill="none" stroke="{INK}" stroke-width="2.5" stroke-dasharray="5 4" stroke-linejoin="round"/>')
    out.append(f'<polyline points="{pts(Y26)}" fill="none" stroke="{OR}" stroke-width="3.5" stroke-linejoin="round" stroke-linecap="round"/>')
    y26 = h - Y26[-1] / vmax * h
    y25 = h - Y25[-1] / vmax * h
    out.append(f'<circle cx="{right}" cy="{y26:.1f}" r="5" fill="{OR}"/>')
    out.append(f'<text x="{right+8}" y="{y26+4:.1f}" font-size="13" font-weight="700" fill="{INK}">181h</text>')
    out.append(f'<text x="{right+8}" y="{y25+4:.1f}" font-size="13" font-weight="600" fill="{INK}">140h</text>')
    for i, m in enumerate("JFMAMJJASOND"):
        out.append(f'<text x="{xs[i]:.1f}" y="{h+16}" text-anchor="middle" font-size="12" fill="{INK}">{m}</text>')
    svg = f'<svg width="{W}" height="{h+20}" style="display:block;font-family:Inter,sans-serif;overflow:visible" aria-hidden="true">{"".join(out)}</svg>'
    key = (f'<div style="display:flex;gap:16px;font-size:13px;font-weight:600;margin-top:8px">'
           f'<span style="display:flex;align-items:center;gap:6px"><span style="width:18px;height:4px;background:{OR};border-radius:2px"></span>This year</span>'
           f'<span style="display:flex;align-items:center;gap:6px"><span style="width:18px;height:0;border-top:3px dashed {INK}"></span>Last year</span></div>')
    return card(title("Total time over the year") + key + f'<div style="margin-top:18px">{svg}</div>')


def year_months():
    vals = [Y26[0]] + [Y26[i] - Y26[i - 1] for i in range(1, 12)]
    avg = sum(vals[:-1]) / 11
    return card(title("Hours per month") + f'<div style="margin-top:18px">{bars_svg(vals, 22, h=100, avg=avg, avg_label="Average " + str(round(avg)) + "h", labels={i: m for i, m in enumerate("JFMAMJJASOND")})}</div>')


def year_heatmap():
    rnd = random.Random(7)
    start = date(2025, 12, 29)
    cols, cell = 52, W / 52
    size = cell - 1.4
    out = []
    lastmonth = None
    sat = 0
    for c in range(cols):
        for r in range(7):
            d = start + timedelta(days=c * 7 + r)
            if d.year != 2026:
                continue
            if d > date(2026, 12, 22):
                col = SURF
                out.append(f'<rect x="{c*cell:.2f}" y="{r*cell:.2f}" width="{size:.2f}" height="{size:.2f}" rx="1" fill="{SURF}" stroke="{LINE}" stroke-width="0.8"/>')
                continue
            p = 0.40 + 0.25 * (c / cols)
            mins = 0 if rnd.random() > p else rnd.choice([40, 55, 60, 65, 90, 110, 130])
            sat += mins > 0
            out.append(f'<rect x="{c*cell:.2f}" y="{r*cell:.2f}" width="{size:.2f}" height="{size:.2f}" rx="1" fill="{level(mins)}"/>')
        d0 = start + timedelta(days=c * 7)
        mo = (d0 + timedelta(days=6)).month
        if mo != lastmonth and (d0 + timedelta(days=6)).year == 2026:
            out.append(f'<text x="{c*cell:.2f}" y="{7*cell+13:.1f}" font-size="11" fill="{INK}">{"JFMAMJJASOND"[mo-1]}</text>')
            lastmonth = mo
    svg = f'<svg width="{W}" height="{7*cell+16:.0f}" style="display:block;font-family:Inter,sans-serif" aria-hidden="true">{"".join(out)}</svg>'
    return card(title("Time each day") + f'<div style="margin-top:18px">{svg}</div><div style="margin-top:10px">{legend()}</div>')


# ---------- all time ----------
def alltime_hero():
    def stat(label, value):
        return f'<div><div style="font-size:12px">{label}</div><div style="font-size:24px;margin-top:2px">{value}</div></div>'
    return card(
        f'<div style="font-size:13px;font-weight:600">Total time</div>'
        f'<div style="font-size:40px;font-weight:600;line-height:1.1;margin-top:6px">321h</div>'
        f'<div style="margin:20px 0 16px">{hl()}</div>'
        f'<div style="display:grid;grid-template-columns:repeat(2,minmax(0,1fr));row-gap:16px">{stat("Sessions", 390)}{stat("Days", 361)}{stat("Average", "49m")}</div>')


def alltime_months():
    y25 = [Y25[0]] + [Y25[i] - Y25[i - 1] for i in range(1, 12)]
    y26 = [Y26[0]] + [Y26[i] - Y26[i - 1] for i in range(1, 12)]
    vals = y25 + y26
    return card(title("Hours per month", chg(vals[0], vals[-1])) +
                f'<div style="margin-top:28px">{bars_svg(vals, 22, h=100, gap=4, labels={0: "2025", 12: "2026"}, trend=vals, ends=(f"{vals[0]}h", f"{vals[-1]}h"))}</div>')


def avg_length():
    vals = [34, 36, 38, 37, 40, 41, 43, 42, 44, 45, 46, 45, 47, 48, 49, 48, 50, 50, 51, 52, 51, 53, 52, 52]
    return card(title("Average session length", chg(34, 52)) +
                f'<div style="margin-top:28px">{bars_svg(vals, 70, h=100, gap=4, labels={0: "2025", 12: "2026"}, trend=vals, ends=("34m", "52m"))}</div>')


def streak_history():
    streaks = [(0, 9), (10, 19), (30, 29), (60, 44)]  # (start week, length); last runs to now
    total = 104
    segs = "".join(f'<rect x="{s/total*W:.1f}" y="6" width="{l/total*W - 2:.1f}" height="16" rx="3" fill="{OR if i == 3 else PALE}"/>' for i, (s, l) in enumerate(streaks))
    labels = "".join(f'<text x="{(s + l/2)/total*W:.1f}" y="40" text-anchor="middle" font-size="12" font-weight="600" fill="{INK}">{l}</text>' for s, l in streaks)
    svg = (f'<svg width="{W}" height="46" style="display:block;font-family:Inter,sans-serif" aria-hidden="true">'
           f'<rect x="0" y="13" width="{W}" height="2" fill="{FAINT}"/>{segs}{labels}</svg>')
    return card(f'<div style="display:flex;align-items:center;gap:10px">{FLAME(22)}<span style="font-size:17px;font-weight:600">44 week streak</span>'
                f'<span aria-label="Open the streak calendar" style="margin-left:auto;width:44px;height:44px;margin-right:-12px;display:flex;align-items:center;justify-content:center">'
                f'<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="{INK}" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M9 6l6 6-6 6"/></svg></span></div>'
                f'<div style="font-size:13px;margin-top:18px">Each streak, in weeks</div><div style="margin-top:8px">{svg}</div>')


# ---------- milestones ----------
def next_milestones():
    rows = [
        ("", "2 years of practice", 352, 365, "13 days to go"),
        ("", "52 week streak", 44, 52, "8 more weeks"),
        ("", "500 hours", 321, 500, "About 11 months at your pace"),
        ("", "400 sittings", 390, 400, "About 2 weeks at your pace"),
        ("", "10 hours of Metta", 8.3, 10, "About 3 weeks at your pace"),
    ]
    out = []
    for i, (b, name, have, need, note) in enumerate(rows):
        pct = have / need * 100
        out.append(
            f'<div style="padding:16px 0;{"" if i == 0 else "border-top:1px solid "+LINE}"><div><div style="display:flex;justify-content:space-between;font-size:15px;font-weight:600"><span>{name}</span><span style="font-size:13px">{round(pct)}%</span></div>'
            f'<div style="height:8px;background:{FAINT};border-radius:4px;margin-top:8px;overflow:hidden"><div style="width:{pct:.0f}%;height:8px;background:{OR}"></div></div>'
            f'<div style="font-size:13px;margin-top:6px">{note}</div></div></div>')
    return card(title("Next milestones") + f'<div style="margin-top:4px">{"".join(out)}</div>', pad="20px 20px 8px")


def reached():
    rows = [("First sitting", "Jan 4, 2025"), ("First hour-long sitting", "Jan 19, 2025"), ("10 hours", "Feb 6, 2025"),
            ("100 hours", "Oct 6, 2025"), ("1 year of practice", "Jan 4, 2026"), ("First 2-hour sitting", "Jul 12, 2026"), ("300 hours", "Nov 12, 2026")]
    n = len(rows)
    items = "".join(
        f'<div style="display:grid;grid-template-columns:24px 1fr auto;align-items:center;height:44px;position:relative">'
        f'<span style="width:12px;height:12px;border-radius:50%;background:{OR if i == n-1 else "#fff"};border:2.5px solid {OR};box-sizing:border-box;justify-self:center;position:relative;z-index:1"></span>'
        f'<span style="font-size:15px;font-weight:600;padding-left:8px">{t}</span><span style="font-size:13px">{d}</span></div>'
        for i, (t, d) in enumerate(reversed(rows)) if True)
    return card(title("Milestones reached") +
                f'<div style="position:relative;margin-top:10px"><span style="position:absolute;left:11px;top:18px;bottom:18px;width:2px;background:{PALE}"></span>{items}</div>')


# ---------- bests and patterns ----------
def bests():
    rows = [("Longest sitting", "2h 10m", "Jul 12, 2026"), ("Longest Vipassana", "1h 45m", "Oct 2, 2026"),
            ("Most hours in a month", "26h", "October 2026"), ("Most days in a month", "29 of 31", "October 2026"),
            ("Most sittings in a week", "11", "Week of Oct 5, 2026")]
    out = "".join(
        f'<div style="display:flex;justify-content:space-between;align-items:center;padding:14px 0;{"" if i == 0 else "border-top:1px solid "+LINE}">'
        f'<div><div style="font-size:15px;font-weight:600">{n}</div><div style="font-size:13px;margin-top:2px">{d}</div></div>'
        f'<span style="font-size:17px;font-weight:600">{v}</span></div>' for i, (n, v, d) in enumerate(rows))
    return card(title("Your bests") + f'<div style="margin-top:4px">{out}</div>', pad="20px 20px 8px")


def patterns():
    rows = [("cal", "You sit most on Mondays, least on Fridays"),
            ("moon", "Evening sittings are 12 minutes shorter than morning ones"),
            ("up", "Since June you sit on 2 more days each week"),
            ("clock", "You start within 20 minutes of 6:10 AM on most mornings"),
            ("pause", "Your longest break this year was 10 days, in February")]
    out = "".join(
        f'<div style="display:flex;align-items:center;gap:12px;padding:12px 0;{"" if i == 0 else "border-top:1px solid "+LINE}">'
        f'{icon_disc(ic)}<span style="font-size:15px;font-weight:500;line-height:1.35">{t}</span></div>' for i, (ic, t) in enumerate(rows))
    return card(title("Your patterns") + f'<div style="margin-top:6px">{out}</div>', pad="20px 20px 8px")



# ---------- week: Monday Dec 21 to Sunday Dec 27, today is Tuesday Dec 22 ----------
WEEK = [[(M, 50)], [(M, 60), (E, 50)], [], [], [], [], []]
TODAY = 1


def week_hero():
    mins = sum(m for d in WEEK for _, m in d)
    sits = sum(len(d) for d in WEEK)
    last = [DEC.get(d, []) for d in range(14, 21)]
    l_mins = sum(m for d in last for _, m in d)
    l_sits = sum(len(d) for d in last)
    l_days = sum(1 for d in last if d)

    def stat(label, value, d):
        return f'<div><div style="font-size:12px">{label}</div><div style="font-size:24px;margin-top:4px">{value}</div><div style="margin-top:8px">{d}</div></div>'
    every = f'<div style="display:flex;align-items:center;gap:6px;font-size:13px;font-weight:600">{TICK}Every day</div>'
    return card(
        f'<div style="font-size:13px;font-weight:600">Time this week</div>'
        f'<div style="font-size:40px;font-weight:600;line-height:1.1;margin-top:6px">{hm(mins)}</div>'
        f'<div style="margin-top:10px">{delta(mins >= l_mins, f"{hm(abs(l_mins - mins))} less than last week", 14)}</div>'
        f'<div style="margin:20px 0 16px">{hl()}</div>'
        f'<div style="display:grid;grid-template-columns:repeat(3,minmax(0,1fr))">'
        f'{stat("Sessions", sits, delta(False, f"{l_sits - sits} fewer"))}{stat("Days", "2", delta(False, f"{l_days - 2} fewer"))}{stat("Average", hm(mins/sits), delta(False, f"{round(l_mins/l_sits - mins/sits)}m shorter"))}</div>')


def week_days():
    h, gap, vmax, usual = 120, 10, 130, 37
    bw = (W - gap * 6) / 7
    out = []
    for i, d in enumerate(WEEK):
        x = i * (bw + gap)
        m = sum(v for _, v in d)
        if i > TODAY:
            out.append(f'<rect x="{x:.1f}" y="{h-8}" width="{bw:.1f}" height="8" rx="2" fill="#fff" stroke="{LINE}" stroke-dasharray="3 2"/>')
        elif m:
            bh = m / vmax * h
            out.append(f'<rect x="{x:.1f}" y="{h-bh:.1f}" width="{bw:.1f}" height="{bh:.1f}" fill="{OR if i == TODAY else PALE}"/>')
            out.append(f'<text x="{x+bw/2:.1f}" y="{h-bh-6:.1f}" text-anchor="middle" font-size="12" font-weight="600" fill="{INK}">{hm(m)}</text>')
        weight = "700" if i == TODAY else "400"
        out.append(f'<text x="{x+bw/2:.1f}" y="{h+18}" text-anchor="middle" font-size="12" font-weight="{weight}" fill="{INK}">{"MTWTFSS"[i]}</text>')
    out.append(f'<rect x="0" y="{h}" width="{W}" height="1" fill="{LINE}"/>')
    y = h - usual / vmax * h
    out.append(f'<line x1="0" x2="{W}" y1="{y:.1f}" y2="{y:.1f}" stroke="{INK}" stroke-width="1.5" stroke-dasharray="4 3"/>')
    out.append(f'<text x="{W}" y="{y-6:.1f}" text-anchor="end" font-size="12" font-weight="600" fill="{INK}" stroke="{SURF}" stroke-width="4" paint-order="stroke">Average {usual}m</text>')
    svg = f'<svg width="{W}" height="{h+24}" style="display:block;font-family:Inter,sans-serif;overflow:visible" aria-hidden="true">{"".join(out)}</svg>'
    return card(title("Time each day") + f'<div style="margin-top:28px">{svg}</div>')


def week_streak():
    dots = "".join(
        f'<div style="display:flex;flex-direction:column;align-items:center;gap:8px"><span style="font-size:12px;font-weight:{"700" if i == TODAY else "400"}">{"MTWTFSS"[i]}</span>'
        f'<span style="width:28px;height:28px;border-radius:50%;box-sizing:border-box;'
        f'{"background:"+OR if WEEK[i] else ("border:1.5px dashed "+LINE if i > TODAY else "background:"+FAINT)}"></span></div>' for i in range(7))
    return card(f'<div style="display:flex;align-items:center;gap:10px">{FLAME(22)}<span style="font-size:17px;font-weight:600">44 week streak</span>'
                f'<span style="margin-left:auto;display:flex;align-items:center;gap:6px;font-size:13px;font-weight:600">{TICK}This week counts</span></div>'
                f'<div style="display:grid;grid-template-columns:repeat(7,minmax(0,1fr));margin-top:18px">{dots}</div>')


def week_morning_evening():
    def row(icon, slot):
        cells = "".join(
            f'<span style="justify-self:center;width:16px;height:16px;border-radius:50%;box-sizing:border-box;'
            f'{"background:"+OR if any(s == slot for s, _ in WEEK[i]) else ("border:1.5px dashed "+LINE if i > TODAY else "border:1.5px solid "+LINE)}"></span>' for i in range(7))
        return f'<div style="display:grid;grid-template-columns:28px repeat(7,minmax(0,1fr));align-items:center;height:32px">{icon}{cells}</div>'
    head = "".join(f'<span style="text-align:center;font-size:12px;font-weight:{"700" if i == TODAY else "400"}">{"MTWTFSS"[i]}</span>' for i in range(7))
    return card(title("Morning and evening") +
                f'<div style="margin-top:16px"><div style="display:grid;grid-template-columns:28px repeat(7,minmax(0,1fr))"><span></span>{head}</div>{row(SUN, M)}{row(MOON, E)}</div>')


def week_practice(parts=((PALE, "Anapana", 10), (OR, "Vipassana", 120), (DARK, "Metta", 30))):
    bar = "".join(f'<span style="flex:{v};background:{c}"></span>' for c, _, v in parts)
    rows = "".join(
        f'<div style="display:flex;align-items:center;gap:12px;min-height:44px;{"" if i == 0 else "border-top:1px solid "+LINE}">'
        f'<span style="width:12px;height:12px;border-radius:2px;background:{c}"></span><span style="flex-grow:1;font-size:15px;font-weight:600">{n}</span>'
        f'<span style="font-size:15px;font-weight:600">{hm(v)}</span></div>' for i, (c, n, v) in enumerate(parts))
    return card(title("Time per practice") + f'<div style="display:flex;gap:2px;height:12px;border-radius:4px;overflow:hidden;margin-top:18px">{bar}</div><div style="margin-top:8px">{rows}</div>', pad="20px 20px 8px")


def chg(old, new, small=False):
    pct = round(abs(new - old) / old * 100)
    size = 13 if small else 15
    return (f'<span style="display:inline-flex;align-items:center;gap:5px;font-size:{size}px;font-weight:600;white-space:nowrap">'
            f'{arrow(new >= old, 16 if small else 18)}{pct}%</span>')


def chevron(path, label):
    return (f'<span aria-label="{label}" style="width:32px;height:32px;border:1px solid {LINE};border-radius:4px;box-sizing:border-box;display:flex;align-items:center;justify-content:center">'
            f'<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="{INK}" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="{path}"/></svg></span>')


def heading(label, back=False, forward=False):
    if not back:
        return f'<div style="font-size:13px;font-weight:600">{label}</div>'
    fwd = chevron("M9 6l6 6-6 6", "Next") if forward else ""
    return (f'<div style="display:flex;align-items:center;gap:10px">{chevron("M15 6l-6 6 6 6", "Previous")}'
            f'<span style="font-size:13px;font-weight:600">{label}</span>{fwd}</div>')


def period_bar(label, forward=False):
    nxt = chevron("M9 6l6 6-6 6", "Next") if forward else '<span style="width:32px"></span>'
    return (f'<div style="display:flex;align-items:center;justify-content:space-between;flex-shrink:0">'
            f'{chevron("M15 6l-6 6 6 6", "Previous")}<span style="font-size:15px;font-weight:600">{label}</span>{nxt}</div>')


def totals(label, value, change, stats, back=False, forward=False):
    period = period_bar(label, forward) if back else ""
    label = "Total time"
    cells = "".join(
        f'<div><div style="font-size:12px">{name}</div>'
        f'<div style="display:flex;align-items:center;gap:8px;margin-top:4px"><span style="font-size:24px">{v}</span>{chg(o, n, True)}</div></div>'
        for name, v, o, n in stats)
    return period + card(
        f'{heading(label)}'
        f'<div style="display:flex;align-items:center;gap:12px;margin-top:8px"><span style="font-size:40px;font-weight:600;line-height:1.1;white-space:nowrap">{value}</span>{change}</div>'
        f'<div style="margin:20px 0 16px">{hl()}</div>'
        f'<div style="display:grid;grid-template-columns:repeat(2,minmax(0,1fr));row-gap:16px">{cells}</div>')


def week_hero():
    mins = sum(m for d in WEEK for _, m in d)
    sits = sum(len(d) for d in WEEK)
    days = sum(1 for d in WEEK if d)
    last = [DEC.get(d, []) for d in range(14, 21)]
    l_mins = sum(m for d in last for _, m in d)
    l_sits = sum(len(d) for d in last)
    l_days = sum(1 for d in last if d)
    return totals("December 21 to 27", hm(mins), chg(l_mins, mins),
                  [("Sessions", sits, l_sits, sits), ("Days", days, l_days, days), ("Average", hm(mins / sits), l_mins / l_sits, mins / sits)], back=True)


def month_hero():
    return totals("December", hm(dec_min), chg(NOV_MIN, dec_min),
                  [("Sessions", dec_sit, NOV_SIT, dec_sit), ("Days", dec_days, NOV_DAYS, dec_days), ("Average", hm(dec_avg), nov_avg, dec_avg)], back=True)


def year_hero():
    return totals("2026", "181h", chg(140, 181),
                  [("Sessions", 214, 176, 214), ("Days", 203, 168, 203), ("Average", "51m", 48, 51)], back=True)


def home_streak_card():
    """Copied from the Home streak card (design/mockups/v1/07-streak-and-progress.html, F7Home)."""
    days = [("M", "sat", 21), ("T", "today", 26), ("W", "future", 6), ("T", "future", 6), ("F", "future", 6), ("S", "future", 6), ("S", "future", 6)]
    cells = ""
    for letter, kind, size in days:
        dot = (f'<div style="width:{size}px;height:{size}px;box-sizing:border-box;border-radius:50%;background:#FC5200"></div>' if kind != "future"
               else '<div style="width:6px;height:6px;box-sizing:border-box;border-radius:50%;background:#ECEBE7"></div>')
        cells += (f'<div style="display:flex;flex-direction:column;align-items:center;gap:6px">'
                  f'<div style="width:30px;height:30px;display:flex;align-items:center;justify-content:center">{dot}</div>'
                  f'<span style="font-size:12px;color:#21211F;font-weight:{700 if kind == "today" else 400}">{letter}</span></div>')
    return ('<div style="padding:16px;background:#FFFFFF;border-radius:4px;display:flex;flex-direction:column;gap:16px;color:#21211F;flex-shrink:0">'
            '<div style="display:flex;align-items:center;gap:14px">'
            '<svg width="44" height="54" viewBox="0 0 52 64" role="img" aria-label="44 week streak">'
            '<path d="M26 3C34 15 41 23 41 34c0 10-7 16-15 16s-15-6-15-16C11 23 18 15 26 3z" fill="#FC5200"></path>'
            '<path d="M5 51c4 7 12 10 21 10s17-3 21-10z" fill="#43423F"></path>'
            '<text x="26" y="41" text-anchor="middle" font-size="18" font-weight="700" fill="#FFFFFF" font-family="Inter, sans-serif">44</text></svg>'
            '<div style="flex-grow:1"><div style="font-size:17px;font-weight:600">44 week streak</div></div>'
            '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="#21211F" stroke-width="2" stroke-linecap="round" aria-hidden="true"><path d="M9 6l6 6-6 6"></path></svg></div>'
            f'<div style="display:grid;grid-template-columns:repeat(7,minmax(0,1fr))">{cells}</div></div>')


NOV_S = {1: [(M, 60)], 3: [(M, 55)], 4: [(E, 70)], 6: [(M, 60)], 7: [(M, 65)], 9: [(M, 60), (E, 50)], 10: [(M, 60)],
         12: [(E, 55)], 14: [(M, 60)], 16: [(M, 70)], 18: [(E, 65)], 20: [(M, 65), (E, 55)], 23: [(M, 55)], 25: [(M, 60)],
         27: [(M, 60), (E, 55)]}
NOV = {d: sum(m for _, m in v) for d, v in NOV_S.items()}


def last_month_hero():
    oct_min, oct_sit, oct_days = 1560, 28, 29
    return totals("November", hm(NOV_MIN), chg(oct_min, NOV_MIN),
                  [("Sessions", NOV_SIT, oct_sit, NOV_SIT), ("Days", NOV_DAYS, oct_days, NOV_DAYS), ("Average", hm(nov_avg), oct_min / oct_sit, nov_avg)],
                  back=True, forward=True)


def last_month_calendar():
    first = date(2026, 11, 1)
    start = first - timedelta(days=first.weekday())
    cells = []
    for i in range(42):
        d = start + timedelta(days=i)
        if d.month != 11:
            cells.append('<span></span>')
            continue
        bg = level(NOV.get(d.day, 0))
        color = WHITE if bg == DEEP else (INK if bg in (FAINT, SURF) else FIXED_INK)
        cells.append(f'<span style="height:36px;border-radius:4px;background:{bg};box-sizing:border-box;font-size:12px;font-weight:600;color:{color};padding:9px 0 0 0;text-align:center">{d.day}</span>')
    head = "".join(f'<span style="text-align:center;font-size:12px">{x}</span>' for x in "MTWTFSS")
    return card(title("Time each day") +
                f'<div style="display:grid;grid-template-columns:repeat(7,minmax(0,1fr));gap:6px;margin-top:16px">{head}{"".join(cells)}</div>'
                f'<div style="margin-top:12px">{legend()}</div>')


def week_page(label, days, today, prev, forward, parts, extra=""):
    """days: 7 lists of (slot, minutes), Monday first. today: index of today, or None for a past week."""
    mins = sum(m for d in days for _, m in d)
    sits = sum(len(d) for d in days)
    nd = sum(1 for d in days if d)
    p_mins, p_sits, p_days = prev
    hero = totals(label, hm(mins), chg(p_mins, mins),
                  [("Sessions", sits, p_sits, sits), ("Days", nd, p_days, nd), ("Average", hm(mins / sits), p_mins / p_sits, mins / sits)],
                  back=True, forward=forward)
    # time each day
    h, gap, vmax, usual = 120, 8, 130, 37
    tag_w = 56                                   # room on the right for the average tag
    bars_w = W - tag_w - 8
    bw = (bars_w - gap * 6) / 7
    out = []
    for i, d in enumerate(days):
        x = i * (bw + gap)
        m = sum(v for _, v in d)
        if m and not (today is not None and i > today):
            bh = m / vmax * h
            out.append(f'<rect x="{x:.1f}" y="{h-bh:.1f}" width="{bw:.1f}" height="{bh:.1f}" fill="{OR if i == today else PALE}"/>')
            out.append(f'<text x="{x+bw/2:.1f}" y="{h-bh-6:.1f}" text-anchor="middle" font-size="12" font-weight="600" fill="{INK}">{hm(m)}</text>')
        out.append(f'<text x="{x+bw/2:.1f}" y="{h+18}" text-anchor="middle" font-size="12" font-weight="{700 if i == today else 400}" fill="{INK}">{"MTWTFSS"[i]}</text>')
    out.append(f'<rect x="0" y="{h}" width="{bars_w:.1f}" height="1" fill="{LINE}"/>')
    y = h - usual / vmax * h
    tx = W - tag_w
    out.append(f'<line x1="0" x2="{tx}" y1="{y:.1f}" y2="{y:.1f}" stroke="{INK}" stroke-width="1.5" stroke-dasharray="4 3"/>')
    out.append(f'<text x="{tx + tag_w/2}" y="{y-16:.1f}" text-anchor="middle" font-size="11" font-weight="600" fill="{INK}">Average</text>')
    out.append(f'<rect x="{tx}" y="{y-11:.1f}" width="{tag_w}" height="22" rx="4" fill="{INK}"/>')
    out.append(f'<text x="{tx + tag_w/2}" y="{y+4.5:.1f}" text-anchor="middle" font-size="13" font-weight="700" fill="{SURF}">{usual}m</text>')
    each_day = card(title("Time each day") + f'<div style="margin-top:28px"><svg width="{W}" height="{h+24}" style="display:block;font-family:Inter,sans-serif;overflow:visible" aria-hidden="true">{"".join(out)}</svg></div>')
    # morning and evening
    def row(icon, slot):
        cells = "".join(
            f'<span style="justify-self:center;width:16px;height:16px;border-radius:50%;box-sizing:border-box;'
            f'{"background:"+OR if any(s_ == slot for s_, _ in days[i]) else ("" if today is not None and i > today else "border:1.5px solid "+LINE)}"></span>' for i in range(7))
        return f'<div style="display:grid;grid-template-columns:28px repeat(7,minmax(0,1fr));align-items:center;height:32px">{icon}{cells}</div>'
    head = "".join(f'<span style="text-align:center;font-size:12px;font-weight:{700 if i == today else 400}">{"MTWTFSS"[i]}</span>' for i in range(7))
    both = sum(1 for d in days if {s_ for s_, _ in d} == {M, E})
    me = card(title("Morning and evening") +
              f'<div style="margin-top:16px"><div style="display:grid;grid-template-columns:28px repeat(7,minmax(0,1fr))"><span></span>{head}</div>{row(SUN, M)}{row(MOON, E)}</div>')
    return hero + each_day + extra + me + week_practice(parts)


THIS_WEEK = WEEK
CROSS_WEEK = [[]] + [DEC.get(d, []) for d in range(1, 7)]   # Mon Nov 30 to Sun Dec 6


MONTH_PARTS = ((PALE, "Anapana", 140), (OR, "Vipassana", 850), (DARK, "Metta", 190))

def recent_chart(name, vals, labels, fmt, current_last=True):
    """Bars for the last few periods, with the average as a dark tag on a dashed line (same look as Time each day)."""
    h, gap = 110, 6
    tag_w = 56 if len(vals) > 4 else 0          # a few bars show their own values: no average line
    bars_w = W - tag_w - (8 if tag_w else 0)
    n = len(vals)
    bw = (bars_w - gap * (n - 1)) / n
    vmax = max(vals) * 1.15
    avg = sum(vals[:-1]) / (n - 1) if current_last else sum(vals) / n
    out = []
    for i, v in enumerate(vals):
        x = i * (bw + gap)
        bh = v / vmax * h
        out.append(f'<rect x="{x:.1f}" y="{h-bh:.1f}" width="{bw:.1f}" height="{bh:.1f}" fill="{OR if i == n - 1 else PALE}"/>')
        if i in labels:
            out.append(f'<text x="{x+bw/2:.1f}" y="{h+18}" text-anchor="middle" font-size="12" fill="{INK}">{labels[i]}</text>')
        if n <= 4:
            out.append(f'<text x="{x+bw/2:.1f}" y="{h-bh-6:.1f}" text-anchor="middle" font-size="12" font-weight="600" fill="{INK}">{fmt(v)}</text>')
    out.append(f'<rect x="0" y="{h}" width="{bars_w:.1f}" height="1" fill="{LINE}"/>')
    if not tag_w:
        svg = f'<svg width="{W}" height="{h+24}" style="display:block;font-family:Inter,sans-serif;overflow:visible" aria-hidden="true">{"".join(out)}</svg>'
        return card(title(name) + f'<div style="margin-top:28px">{svg}</div>')
    y = h - avg / vmax * h
    tx = W - tag_w
    out.append(f'<line x1="0" x2="{tx}" y1="{y:.1f}" y2="{y:.1f}" stroke="{INK}" stroke-width="1.5" stroke-dasharray="4 3"/>')
    out.append(f'<text x="{tx + tag_w/2}" y="{y-16:.1f}" text-anchor="middle" font-size="11" font-weight="600" fill="{INK}">Average</text>')
    out.append(f'<rect x="{tx}" y="{y-11:.1f}" width="{tag_w}" height="22" rx="4" fill="{INK}"/>')
    out.append(f'<text x="{tx + tag_w/2}" y="{y+4.5:.1f}" text-anchor="middle" font-size="13" font-weight="700" fill="{SURF}">{fmt(avg)}</text>')
    svg = f'<svg width="{W}" height="{h+24}" style="display:block;font-family:Inter,sans-serif;overflow:visible" aria-hidden="true">{"".join(out)}</svg>'
    return card(title(name) + f'<div style="margin-top:28px">{svg}</div>')


def hours(v):
    return f"{round(v)}h" if v >= 10 else hm(v * 60)


_m26 = [Y26[0]] + [Y26[i] - Y26[i - 1] for i in range(1, 12)]
LAST_12_WEEKS = recent_chart("Hours per week", WEEKS12, {0: "Oct", 4: "Nov", 8: "Dec"}, hours)
LAST_12_MONTHS = recent_chart("Hours per month", _m26, {0: "Jan", 5: "Jun", 11: "Dec"}, hours)
EACH_YEAR = recent_chart("Hours per year", [140, 181], {0: "2025", 1: "2026"}, hours, current_last=False)



# ---------- final mockups: 390 x 844 screens, one file per flow ----------
def nav():
    """Copied from the current bottom bar (design/mockups/streak-banner/01-streak-banner.html), Progress selected."""
    return (f'<nav style="flex-shrink:0;background:{SURF};border-top:1px solid {LINE};display:grid;grid-template-columns:repeat(3,minmax(0,1fr));align-items:center;padding:6px 8px 20px">'
            f'<span style="display:flex;flex-direction:column;align-items:center;gap:3px;font-size:11px;min-height:44px;justify-content:center"><svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="{INK}" stroke-width="2" stroke-linejoin="round"><path d="M12 3l9 8h-3v9h-5v-6h-2v6H6v-9H3z"/></svg>Home</span>'
            '<span style="display:flex;justify-content:center"><span style="width:64px;height:64px;border-radius:32px;background:#FC5200;color:#FFFFFF;display:flex;align-items:center;justify-content:center;font-size:17px;font-weight:700">Sit</span></span>'
            f'<span style="display:flex;flex-direction:column;align-items:center;gap:3px;font-size:11px;font-weight:600;min-height:44px;justify-content:center"><svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="{INK}" stroke-width="2.5" stroke-linecap="round"><path d="M5 20V10M12 20V4M19 20v-7"/></svg>Progress</span>'
            '</nav>')


def phone(sid, cap, tab, body, scroll=0):
    """One 390 x 844 screen. scroll: pixels scrolled down, or "end" for the bottom of the page."""
    if scroll == "end":
        inner = f'<div style="flex:1 1 0;min-height:0;overflow:hidden;display:flex;flex-direction:column;justify-content:flex-end"><div style="padding:12px;display:flex;flex-direction:column;gap:12px">{body}</div></div>'
    else:
        inner = f'<div style="flex:1 1 0;min-height:0;overflow:hidden"><div style="padding:12px;display:flex;flex-direction:column;gap:12px;margin-top:-{scroll}px">{body}</div></div>'
    return (f'<figure class="screen" id="{sid}"><figcaption>{cap}</figcaption><div class="frame">'
            f'<div style="width:390px;height:844px;box-sizing:border-box;background:{BG};color:{INK};font-family:Inter,system-ui,sans-serif;display:flex;flex-direction:column;overflow:hidden">'
            f'{header(tab)}{inner}{nav()}</div></div></figure>')


def alltime_totals(total, sessions, days, avg):
    def stat(label, value):
        return f'<div><div style="font-size:12px">{label}</div><div style="font-size:24px;margin-top:4px">{value}</div></div>'
    return card(
        f'<div style="font-size:13px;font-weight:600">Total time</div>'
        f'<div style="font-size:40px;font-weight:600;line-height:1.1;margin-top:6px">{total}</div>'
        f'<div style="margin:20px 0 16px">{hl()}</div>'
        f'<div style="display:grid;grid-template-columns:repeat(2,minmax(0,1fr));row-gap:16px">{stat("Sessions", sessions)}{stat("Days", days)}{stat("Average", avg)}</div>')


def streak_card(weeks, days):
    """The Home streak card without the days-this-week line (PR #95). days: 7 sizes, 0 for a future day, None for a day with no session."""
    cells = ""
    for i, size in enumerate(days):
        letter = "MTWTFSS"[i]
        if size:
            dot = f'<div style="width:{size}px;height:{size}px;border-radius:50%;background:#FC5200"></div>'
        else:
            dot = f'<div style="width:6px;height:6px;border-radius:50%;background:{FUTURE}"></div>'
        cells += (f'<div style="display:flex;flex-direction:column;align-items:center;gap:6px">'
                  f'<div style="width:30px;height:30px;display:flex;align-items:center;justify-content:center">{dot}</div>'
                  f'<span style="font-size:12px;font-weight:{700 if i == 1 else 400}">{letter}</span></div>')
    fs = 18 if weeks < 100 else 14
    return (f'<div style="padding:16px;background:{SURF};border-radius:4px;display:flex;flex-direction:column;gap:16px;flex-shrink:0">'
            '<div style="display:flex;align-items:center;gap:14px">'
            '<svg width="44" height="54" viewBox="0 0 52 64" role="img" aria-label="streak"><path d="M26 3C34 15 41 23 41 34c0 10-7 16-15 16s-15-6-15-16C11 23 18 15 26 3z" fill="#FC5200"/><path d="M5 51c4 7 12 10 21 10s17-3 21-10z" fill="#43423F"/>'
            f'<text x="26" y="41" text-anchor="middle" font-size="{fs}" font-weight="700" fill="#FFFFFF" font-family="Inter, sans-serif">{weeks}</text></svg>'
            f'<div style="flex-grow:1;font-size:17px;font-weight:600">{weeks} week streak</div>'
            f'<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="{INK}" stroke-width="2" stroke-linecap="round" aria-label="Open the streak calendar"><path d="M9 6l6 6-6 6"/></svg></div>'
            f'<div style="display:grid;grid-template-columns:repeat(7,minmax(0,1fr))">{cells}</div></div>')


# ---- pages (the same cards Aman approved in progress-ideas) ----
ALL = alltime_totals("321h", 390, 361, "49m") + streak_card(44, [21, 26, 0, 0, 0, 0, 0]) + alltime_months() + avg_length()
WEEK_PARTS = ((PALE, "Anapana", 10), (OR, "Vipassana", 120), (DARK, "Metta", 30))
WEEK_NOW = week_page("Dec 21 - 27", THIS_WEEK, 1, (380, 6, 5), False, WEEK_PARTS, extra=LAST_12_WEEKS)
WEEK_PAST = week_page("Nov 30 - Dec 6", CROSS_WEEK, None, (230, 4, 3), True, ((PALE, "Anapana", 35), (OR, "Vipassana", 230), (DARK, "Metta", 50)),
                      extra=recent_chart("Hours per week", WEEKS12[:9] + [3.8, 4.9, 5.3], {0: "Sep", 4: "Oct", 9: "Nov"}, hours))
MONTH_NOW = (month_hero() + month_calendar() + LAST_12_MONTHS + morning_evening(DEC, 31, 22) + week_practice(MONTH_PARTS)
             + lengths([m for v in DEC.values() for _, m in v]))
MONTH_PAST = (last_month_hero() + last_month_calendar() + recent_chart("Hours per month", [12] + _m26[:11], {0: "Dec", 6: "Jun", 11: "Nov"}, hours)
              + morning_evening(NOV_S, 30) + week_practice(((PALE, "Anapana", 130), (OR, "Vipassana", 780), (DARK, "Metta", 170)))
              + lengths([m for v in NOV_S.values() for _, m in v]))
YEAR_NOW = year_hero() + EACH_YEAR + cumulative() + year_heatmap()


# ---- new states ----
def first_week():
    """A person whose first ever session was this Monday at 6:10 AM, 50 minutes."""
    hero = period_bar("Dec 21 - 27").replace(chevron("M15 6l-6 6 6 6", "Previous"), '<span style="width:32px"></span>')
    def stat(label, value):
        return f'<div><div style="font-size:12px">{label}</div><div style="font-size:24px;margin-top:4px">{value}</div></div>'
    totals_card = card(
        f'<div style="font-size:13px;font-weight:600">Total time</div>'
        f'<div style="font-size:40px;font-weight:600;line-height:1.1;margin-top:8px">50m</div>'
        f'<div style="margin:20px 0 16px">{hl()}</div>'
        f'<div style="display:grid;grid-template-columns:repeat(2,minmax(0,1fr));row-gap:16px">{stat("Sessions", 1)}{stat("Days", 1)}{stat("Average", "50m")}</div>')
    h, gap = 120, 8
    bw = (W - gap * 6) / 7
    out = [f'<rect x="0" y="{h-50/130*h:.1f}" width="{bw:.1f}" height="{50/130*h:.1f}" fill="{PALE}"/>',
           f'<text x="{bw/2:.1f}" y="{h-50/130*h-6:.1f}" text-anchor="middle" font-size="12" font-weight="600" fill="{INK}">50m</text>',
           f'<rect x="0" y="{h}" width="{W}" height="1" fill="{LINE}"/>']
    for i in range(7):
        out.append(f'<text x="{i*(bw+gap)+bw/2:.1f}" y="{h+18}" text-anchor="middle" font-size="12" font-weight="{700 if i == 1 else 400}" fill="{INK}">{"MTWTFSS"[i]}</text>')
    each_day = card(title("Time each day") + f'<div style="margin-top:28px"><svg width="{W}" height="{h+24}" style="display:block;font-family:Inter,sans-serif;overflow:visible" aria-hidden="true">{"".join(out)}</svg></div>')
    me_days = [[(M, 50)], [], [], [], [], [], []]
    def row(icon, slot):
        cells = "".join(
            f'<span style="justify-self:center;width:16px;height:16px;border-radius:50%;box-sizing:border-box;'
            f'{"background:"+OR if any(s_ == slot for s_, _ in me_days[i]) else ("" if i > 1 else "border:1.5px solid "+LINE)}"></span>' for i in range(7))
        return f'<div style="display:grid;grid-template-columns:28px repeat(7,minmax(0,1fr));align-items:center;height:32px">{icon}{cells}</div>'
    head = "".join(f'<span style="text-align:center;font-size:12px;font-weight:{700 if i == 1 else 400}">{"MTWTFSS"[i]}</span>' for i in range(7))
    me = card(title("Morning and evening") + f'<div style="margin-top:16px"><div style="display:grid;grid-template-columns:28px repeat(7,minmax(0,1fr))"><span></span>{head}</div>{row(SUN, M)}{row(MOON, E)}</div>')
    return hero + totals_card + each_day + me + week_practice(((PALE, "Anapana", 10), (OR, "Vipassana", 30), (DARK, "Metta", 10)))


EMPTY = alltime_totals("0m", 0, 0, "0m")
_big = [22, 25, 27, 26, 30, 31, 33, 32, 34, 35, 36, 34, 35, 37, 36, 38, 37, 39, 38, 40, 39, 41, 40, 42,
        41, 40, 42, 43, 41, 44, 43, 45, 44, 46, 45, 28]   # Jan 2024 to Dec 2026, 1,250 hours
BIG_MONTHS = card(title("Hours per month", chg(_big[0], _big[-1])) +
                  f'<div style="margin-top:28px">{bars_svg(_big, 52, h=100, gap=2, labels={0: "2024", 12: "2025", 24: "2026"}, trend=_big, ends=(f"{_big[0]}h", f"{_big[-1]}h"))}</div>')
BIG = alltime_totals("1,250h", "2,140", "1,480", "1h 12m") + streak_card(156, [28, 30, 0, 0, 0, 0, 0]) + BIG_MONTHS

FLOWS = [
    ("01", "All time", "all-time", [
        ("AllTop", "After tapping Progress: All time opens first", "All time", ALL, 0),
        ("AllEnd", "After scrolling down", "All time", ALL, "end"),
    ]),
    ("02", "Week", "week", [
        ("WeekTop", "After tapping Week", "Week", WEEK_NOW, 0),
        ("WeekEnd", "After scrolling down", "Week", WEEK_NOW, "end"),
        ("WeekPast", "After tapping the back arrow 3 times: a week across two months", "Week", WEEK_PAST, 0),
    ]),
    ("03", "Month", "month", [
        ("MonthTop", "After tapping Month", "Month", MONTH_NOW, 0),
        ("MonthMid", "After scrolling down", "Month", MONTH_NOW, 560),
        ("MonthEnd", "At the bottom", "Month", MONTH_NOW, "end"),
        ("MonthPast", "After tapping the back arrow: last month", "Month", MONTH_PAST, 0),
    ]),
    ("04", "Year", "year", [
        ("YearTop", "After tapping Year", "Year", YEAR_NOW, 0),
        ("YearEnd", "After scrolling down", "Year", YEAR_NOW, "end"),
    ]),
    ("05", "New person", "new-person", [
        ("Empty", "No sessions yet", "All time", EMPTY, 0),
        ("FirstWeek", "After the first session, on Week", "Week", first_week(), 0),
    ]),
    ("06", "Big numbers", "big-numbers", [
        ("AllBig", "Three years of practice", "All time", BIG, 0),
    ]),
]

STYLE = """<style>
@font-face{font-family:Inter;font-style:normal;font-weight:100 900;font-display:block;src:url(../../system/assets/fonts/inter-latin-wght-normal.woff2) format('woff2')}
:root{color-scheme:light}
body{margin:0;background:#E9E8E4;font-family:Inter,system-ui,sans-serif;color:#21211F}
header.flow{padding:24px 32px 8px}
header.flow h1{font-size:22px;margin:0 0 4px}
header.flow p{margin:0;font-size:14px}
header.flow a{color:#C2410C}
.row{display:flex;gap:48px;padding:24px 32px 48px;overflow-x:auto;align-items:flex-start}
figure.screen{margin:0;flex:0 0 auto}
figure.screen figcaption{font-size:13px;font-weight:600;margin:0 0 10px;max-width:390px}
figure.screen .frame{width:390px;height:844px;overflow:hidden;border-radius:4px;box-shadow:0 1px 0 #D6D5D0,0 8px 24px rgba(0,0,0,.08);background:#fff;position:relative}
</style>"""

import os
os.makedirs(OUT, exist_ok=True)
SUFFIX = "-dark" if NIGHT else ""
for n, name, slug, screens in FLOWS:
    name = f"{name}, dark" if NIGHT else name
    figs = "".join(phone(sid + ("Dark" if NIGHT else ""), cap, tab, body, sc) for sid, cap, tab, body, sc in screens)
    page = (f'<!doctype html><html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1"><title>{int(n)} · {name}</title>{STYLE}</head><body>'
            f'<header class="flow"><h1>{int(n)} · {name}</h1><p>{len(screens)} screen{"s" if len(screens) > 1 else ""}, left to right.</p><p><a href="index.html">All flows</a></p></header>'
            f'<div class="row">{figs}</div></body></html>')
    open(f"{OUT}/{n}-{slug}{SUFFIX}.html", "w").write(page)
print("written", [f"{n}-{slug}" for n, _, slug, _ in FLOWS])
