from pathlib import Path
import math

ROOT = Path(__file__).resolve().parent
SVG = ROOT / "svg"
SVG.mkdir(exist_ok=True)

INK = "#151218"
HAIR = "url(#hair)"
HAIR_D = "#C9C3D6"
SKIN = "#F8E3DA"
SKIN_SH = "#EBCFC5"
COAT = "url(#coat)"
COAT2 = "#23222B"
RED = "#D1102E"
RED_D = "#8C0B20"
SILVER = "#D9D4E2"


def defs(bg1="#2A1620", bg2="#171017", bg3="#08070B"):
    return f'''
<defs>
  <radialGradient id="bg" cx="50%" cy="30%" r="85%">
    <stop offset="0%" stop-color="{bg1}"/>
    <stop offset="55%" stop-color="{bg2}"/>
    <stop offset="100%" stop-color="{bg3}"/>
  </radialGradient>
  <linearGradient id="hair" x1="0" y1="0" x2="0" y2="1">
    <stop offset="0%" stop-color="#FCFBFF"/>
    <stop offset="55%" stop-color="#EAE7F1"/>
    <stop offset="100%" stop-color="#C9C3D6"/>
  </linearGradient>
  <linearGradient id="iris" x1="0" y1="0" x2="0" y2="1">
    <stop offset="0%" stop-color="#FF4A68"/>
    <stop offset="50%" stop-color="#D6112E"/>
    <stop offset="100%" stop-color="#650819"/>
  </linearGradient>
  <linearGradient id="coat" x1="0" y1="0" x2="0" y2="1">
    <stop offset="0%" stop-color="#262530"/>
    <stop offset="100%" stop-color="#17161D"/>
  </linearGradient>
  <clipPath id="circleClip"><circle cx="128" cy="128" r="124"/></clipPath>
</defs>'''


def eye(cx, cy, mode="open", side="left", iris=True):
    """Anime eye. mode: open, half, closed_sleep, closed_smile, wink_closed"""
    if mode in ("closed_sleep", "wink_closed"):
        return f'<path d="M{cx-13} {cy-1} Q{cx} {cy-9} {cx+13} {cy-1}" fill="none" stroke="{INK}" stroke-width="4.6" stroke-linecap="round"/>'
    if mode == "closed_smile":
        return f'<path d="M{cx-13} {cy-2} Q{cx} {cy+9} {cx+13} {cy-2}" fill="none" stroke="{INK}" stroke-width="4.6" stroke-linecap="round"/>'
    # open or half
    out = []
    out.append(f'<ellipse cx="{cx}" cy="{cy}" rx="13.5" ry="14.5" fill="#FFFFFF" stroke="{INK}" stroke-width="3"/>')
    out.append(f'<ellipse cx="{cx}" cy="{cy+1.2}" rx="8.9" ry="11.6" fill="url(#iris)"/>')
    out.append(f'<ellipse cx="{cx}" cy="{cy+2.2}" rx="3.6" ry="7.3" fill="#2B0610"/>')
    out.append(f'<circle cx="{cx-3.2}" cy="{cy-4.2}" r="2.7" fill="#FFFFFF"/>')
    out.append(f'<circle cx="{cx+2.9}" cy="{cy+5}" r="1.5" fill="#FFFFFF" opacity=".78"/>')
    out.append(f'<path d="M{cx-15} {cy-4} Q{cx} {cy-14} {cx+15} {cy-4}" fill="none" stroke="{INK}" stroke-width="4.2" stroke-linecap="round"/>')
    if mode == "half":
        # lower the upper eyelid (skin-colored), keeping the lash line
        out.append(f'<path d="M{cx-15} {cy-18} L{cx+15} {cy-18} L{cx+14} {cy-4} Q{cx} {cy-9} {cx-14} {cy-4} Z" fill="{SKIN}"/>')
        out.append(f'<path d="M{cx-15} {cy-4} Q{cx} {cy-11} {cx+15} {cy-4}" fill="none" stroke="{INK}" stroke-width="4.2" stroke-linecap="round"/>')
    return "".join(out)


def face_features(expr):
    p = []
    # brows
    if expr == "angry":
        p.append(f'<path d="M92 84 L116 94" stroke="#2B252E" stroke-width="3.6" stroke-linecap="round"/>')
        p.append(f'<path d="M164 84 L140 94" stroke="#2B252E" stroke-width="3.6" stroke-linecap="round"/>')
    elif expr == "cry":
        p.append(f'<path d="M92 94 Q103 87 116 91" fill="none" stroke="#2B252E" stroke-width="3.4" stroke-linecap="round"/>')
        p.append(f'<path d="M164 94 Q153 87 140 91" fill="none" stroke="#2B252E" stroke-width="3.4" stroke-linecap="round"/>')
    elif expr == "sleepy":
        p.append(f'<path d="M93 93 Q104 89 116 92" fill="none" stroke="#2B252E" stroke-width="3.2" stroke-linecap="round"/>')
        p.append(f'<path d="M163 93 Q152 89 140 92" fill="none" stroke="#2B252E" stroke-width="3.2" stroke-linecap="round"/>')
    elif expr == "wink":
        p.append(f'<path d="M93 91 Q105 87 117 90" fill="none" stroke="#2B252E" stroke-width="3.2" stroke-linecap="round"/>')
        p.append(f'<path d="M139 91 Q151 88 163 92" fill="none" stroke="#2B252E" stroke-width="3.2" stroke-linecap="round"/>')
    else:
        p.append(f'<path d="M93 91 Q105 87 117 90" fill="none" stroke="#2B252E" stroke-width="3.2" stroke-linecap="round"/>')
        p.append(f'<path d="M139 91 Q151 87 163 91" fill="none" stroke="#2B252E" stroke-width="3.2" stroke-linecap="round"/>')

    # eyes
    if expr == "sleepy":
        p.append(eye(105, 113, "closed_sleep"))
        p.append(eye(151, 113, "closed_sleep"))
    elif expr == "wink":
        p.append(eye(105, 113, "open"))
        p.append(eye(151, 113, "closed_smile"))
    elif expr == "relaxed":
        p.append(eye(105, 113, "closed_smile"))
        p.append(eye(151, 113, "closed_smile"))
    elif expr == "focused":
        p.append(eye(105, 113, "open"))
        p.append(eye(151, 113, "open"))
        p.append(f'<path d="M91 93 Q104 90 117 96" fill="none" stroke="#2B252E" stroke-width="3.4" stroke-linecap="round"/>')
        p.append(f'<path d="M165 93 Q152 90 139 96" fill="none" stroke="#2B252E" stroke-width="3.4" stroke-linecap="round"/>')
        p.append(f'<path d="M84 88 Q98 86 110 92" fill="none" stroke="{INK}" stroke-width="3.4" stroke-linecap="round"/>')
        p.append(f'<path d="M172 88 Q158 86 146 92" fill="none" stroke="{INK}" stroke-width="3.4" stroke-linecap="round"/>')
    elif expr == "smug":
        p.append(eye(105, 113, "half"))
        p.append(eye(151, 113, "half"))
    elif expr == "cry":
        p.append(eye(105, 113, "open"))
        p.append(eye(151, 113, "open"))
        # tears
        p.append('<path d="M96 121 Q91 140 95 151 Q99 141 100 123 Z" fill="#BCE7FF" opacity=".92" stroke="#78BFE8" stroke-width="1.4"/>')
        p.append('<path d="M160 121 Q165 140 161 151 Q157 141 156 123 Z" fill="#BCE7FF" opacity=".92" stroke="#78BFE8" stroke-width="1.4"/>')
        p.append('<circle cx="94" cy="154" r="2.6" fill="#BCE7FF" stroke="#78BFE8" stroke-width="1.1"/>')
        p.append('<circle cx="162" cy="154" r="2.6" fill="#BCE7FF" stroke="#78BFE8" stroke-width="1.1"/>')
        # extra shine
        p.append('<circle cx="99" cy="110" r="2.2" fill="#FFFFFF"/>')
        p.append('<circle cx="157" cy="110" r="2.2" fill="#FFFFFF"/>')
    elif expr == "angry":
        p.append(eye(105, 113, "open"))
        p.append(eye(151, 113, "open"))
        p.append(f'<path d="M83 91 Q96 92 105 98" fill="none" stroke="{INK}" stroke-width="3.8" stroke-linecap="round"/>')
        p.append(f'<path d="M173 91 Q160 92 151 98" fill="none" stroke="{INK}" stroke-width="3.8" stroke-linecap="round"/>')
        p.append('<path d="M177 72 L166 68 L170 59 Z" fill="#FF445F"/>')
    else:
        p.append(eye(105, 113, "open"))
        p.append(eye(151, 113, "open"))

    # nose
    p.append(f'<path d="M125 130 Q128 132 131 130" fill="none" stroke="#B77F78" stroke-width="2" stroke-linecap="round"/>')

    # mouth
    if expr == "sleepy":
        p.append('<ellipse cx="128" cy="141" rx="4.4" ry="5.2" fill="#3A1520" stroke="#201016" stroke-width="1.4"/>')
    elif expr == "smug":
        p.append(f'<path d="M117 139 Q128 147 140 136" fill="none" stroke="{INK}" stroke-width="3.4" stroke-linecap="round"/>')
        p.append('<path d="M137 136 L133 141" fill="none" stroke="#FFFFFF" stroke-width="1.5" stroke-linecap="round"/>')
    elif expr == "cry":
        p.append(f'<path d="M116 141 Q121 135 127 140 Q133 145 140 139" fill="none" stroke="{INK}" stroke-width="3.2" stroke-linecap="round"/>')
    elif expr == "angry":
        p.append(f'<path d="M118 142 Q128 135 139 142" fill="none" stroke="{INK}" stroke-width="3.4" stroke-linecap="round"/>')
        p.append('<path d="M136 139 L140 145 L132 143 Z" fill="#FFFFFF" stroke="#201016" stroke-width="1"/>')
    elif expr == "focused":
        p.append(f'<path d="M119 140 Q128 138 137 140" fill="none" stroke="{INK}" stroke-width="3.2" stroke-linecap="round"/>')
    elif expr in ("wink", "happy", "relaxed"):
        p.append(f'<path d="M116 137 Q128 147 141 136" fill="none" stroke="{INK}" stroke-width="3.4" stroke-linecap="round"/>')
    else:
        p.append(f'<path d="M120 140 Q128 142 136 140" fill="none" stroke="{INK}" stroke-width="3.2" stroke-linecap="round"/>')

    # blush
    p.append('<ellipse cx="93" cy="133" rx="9" ry="4" fill="#F09CA9" opacity=".45"/>')
    p.append('<ellipse cx="163" cy="133" rx="9" ry="4" fill="#F09CA9" opacity=".45"/>')
    return "".join(p)


def character(expr="smug", extra_after="", extra_before="", head_tilt=0):
    # extra shapes are inserted after the character for props.
    g = []
    g.append(f'''
<g id="backhair">
  <path d="M128 31 C89 31 61 59 61 101 C61 130 69 154 82 173 L76 205 C93 197 103 185 109 168 C117 174 139 174 147 168 C153 185 163 197 180 205 L174 173 C187 154 195 130 195 101 C195 59 167 31 128 31 Z" fill="{HAIR}" stroke="{INK}" stroke-width="4" stroke-linejoin="round"/>
  <path d="M94 82 C78 110 76 148 84 176" fill="none" stroke="#FFFFFF" stroke-width="3" opacity=".35" stroke-linecap="round"/>
  <path d="M162 82 C178 110 180 148 172 176" fill="none" stroke="#B7AFC7" stroke-width="3" opacity=".35" stroke-linecap="round"/>
</g>
<g id="ears">
  <path d="M72 67 C67 47 62 27 60 9 C77 15 99 28 118 53 Z" fill="{HAIR}" stroke="{INK}" stroke-width="4" stroke-linejoin="round"/>
  <path d="M184 67 C189 47 194 27 196 9 C179 15 157 28 138 53 Z" fill="{HAIR}" stroke="{INK}" stroke-width="4" stroke-linejoin="round"/>
  <path d="M77 55 C74 43 72 32 71 23 C83 28 96 37 106 50 Z" fill="#C48E9B" stroke="{INK}" stroke-width="2"/>
  <path d="M179 55 C182 43 184 32 185 23 C173 28 160 37 150 50 Z" fill="#C48E9B" stroke="{INK}" stroke-width="2"/>
  <path d="M61 11 L55 3 L67 7 Z" fill="#201C22"/>
  <path d="M195 11 L201 3 L189 7 Z" fill="#201C22"/>
</g>

<g id="coat">
  <path d="M66 258 C68 216 92 190 128 190 C164 190 188 216 190 258 Z" fill="{COAT}" stroke="{INK}" stroke-width="4" stroke-linejoin="round"/>
  <path d="M103 178 C109 193 147 193 153 178 L164 207 C145 220 111 220 92 207 Z" fill="{COAT2}" stroke="{INK}" stroke-width="3.5"/>
  <path d="M121 192 L128 207 L135 192 Z" fill="{RED}" stroke="{INK}" stroke-width="2"/>
  <path d="M104 190 L128 208 L113 216 Z" fill="#ECE8F2" stroke="{INK}" stroke-width="1.8"/>
  <path d="M152 190 L128 208 L143 216 Z" fill="#ECE8F2" stroke="{INK}" stroke-width="1.8"/>
  <path d="M68 243 C92 224 165 224 188 243" fill="none" stroke="#08070B" stroke-width="5" opacity=".55"/>
  <path d="M74 237 L106 203 L112 211 L80 246 Z" fill="{RED_D}" opacity=".8"/>
  <rect x="151" y="219" width="10" height="12" rx="2" transform="rotate(-29 156 225)" fill="{SILVER}" stroke="{INK}" stroke-width="1.6"/>
</g>

<g id="neck">
  <path d="M111 146 L145 146 L145 191 C138 201 118 201 111 191 Z" fill="{SKIN}" stroke="{INK}" stroke-width="3.5"/>
  <path d="M112 181 Q128 195 144 181 L144 191 C130 199 126 199 112 191 Z" fill="#E7CCC2"/>
</g>

<g id="face">
  <path d="M81 100 C81 66 101 45 128 45 C155 45 175 66 175 100 C175 130 157 151 128 154 C99 151 81 130 81 100 Z" fill="{SKIN}" stroke="{INK}" stroke-width="4"/>
</g>
<g id="face-features">{face_features(expr)}</g>

<g id="hairfront">
  <path d="M81 108 C79 70 100 44 128 43 C156 44 177 70 175 108 C170 89 159 77 149 81 C145 67 135 61 126 78 C119 64 108 64 99 82 C93 76 86 87 81 108 Z" fill="{HAIR}" stroke="{INK}" stroke-width="4" stroke-linejoin="round"/>
  <path d="M95 74 C97 92 93 106 85 119 C86 100 90 86 95 74 Z" fill="{HAIR}" stroke="{INK}" stroke-width="3.4" stroke-linejoin="round"/>
  <path d="M116 59 C120 81 118 98 109 112 C111 94 112 76 116 59 Z" fill="{HAIR}" stroke="{INK}" stroke-width="3.4" stroke-linejoin="round"/>
  <path d="M137 61 C147 78 151 94 149 110 C144 92 140 78 137 61 Z" fill="{HAIR}" stroke="{INK}" stroke-width="3.4" stroke-linejoin="round"/>
  <path d="M157 79 C161 94 162 108 160 122 C156 106 153 92 157 79 Z" fill="{HAIR}" stroke="{INK}" stroke-width="3.4" stroke-linejoin="round"/>
  <path d="M101 52 C113 46 144 46 158 57" fill="none" stroke="#FFFFFF" stroke-width="3" opacity=".5" stroke-linecap="round"/>
</g>
<g id="sidelocks">
  <path d="M80 100 C65 123 64 156 76 188 C76 164 80 140 90 120 Z" fill="{HAIR}" stroke="{INK}" stroke-width="4" stroke-linejoin="round"/>
  <path d="M176 100 C191 123 192 156 180 188 C180 164 176 140 166 120 Z" fill="{HAIR}" stroke="{INK}" stroke-width="4" stroke-linejoin="round"/>
  <path d="M92 118 C88 140 88 160 94 176 C94 152 96 134 100 122 Z" fill="{HAIR}" stroke="{INK}" stroke-width="3.2" stroke-linejoin="round"/>
  <path d="M164 118 C168 140 168 160 162 176 C162 152 160 134 156 122 Z" fill="{HAIR}" stroke="{INK}" stroke-width="3.2" stroke-linejoin="round"/>
  <path d="M69 147 C67 160 69 172 74 184" fill="none" stroke="#FFFFFF" stroke-width="2.4" opacity=".4" stroke-linecap="round"/>
  <path d="M187 147 C189 160 187 172 182 184" fill="none" stroke="#B7AFC7" stroke-width="2.4" opacity=".4" stroke-linecap="round"/>
</g>
<g id="clips">
  <rect x="150" y="55" width="9.5" height="27" rx="2" transform="rotate(20 155 68)" fill="#121116" stroke="#000000" stroke-width="1.4"/>
  <rect x="160" y="62" width="9.5" height="27" rx="2" transform="rotate(20 165 75)" fill="#121116" stroke="#000000" stroke-width="1.4"/>
  <path d="M152 60 L154 78" stroke="#3A3740" stroke-width="1.2" transform="rotate(20 155 68)"/>
</g>
''')
    return extra_before + "".join(g) + extra_after


def avatar(expr, bg1, bg2, bg3, accent, extras="", tilt=0):
    inner = []
    inner.append(f'<rect width="256" height="256" fill="url(#bg)"/>')
    inner.append(f'<polygon points="148,-20 276,-20 276,130 198,64" fill="{accent}" opacity=".48"/>')
    inner.append(f'<polygon points="-20,180 70,256 -20,256" fill="{accent}" opacity=".25"/>')
    # subtle diagonal hatch lines
    for i in range(0, 6):
        x = 160 + i * 18
        inner.append(f'<path d="M{x} -10 L{x+70} 70" stroke="#FFFFFF" stroke-width="1" opacity=".07"/>')
    if extras:
        inner.append(extras)
    inner.append(f'<g transform="translate(128 128) scale(0.90) translate(-128 -128)">')
    if tilt:
        inner.append(f'<g transform="rotate({tilt} 128 150)">')
    inner.append(character(expr))
    if tilt:
        inner.append('</g>')
    inner.append('</g>')
    return f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 256 256">
{defs(bg1,bg2,bg3)}
<clipPath id="outer"><circle cx="128" cy="128" r="124"/></clipPath>
<g clip-path="url(#outer)">
{"".join(inner)}
</g>
<circle cx="128" cy="128" r="123" fill="none" stroke="{INK}" stroke-width="7"/>
<circle cx="128" cy="128" r="118" fill="none" stroke="{accent}" stroke-width="4"/>
<circle cx="128" cy="128" r="112" fill="none" stroke="#F3F1EC" stroke-width="1.5" opacity=".28"/>
</svg>'''


avatars = {
    "ava_lap1": avatar("smug", "#35151F", "#150E14", "#070609", "#D1102E", '<path d="M166 28 L188 28 L176 50 L197 50" fill="none" stroke="#F3F1EC" stroke-width="3" opacity=".35"/>'),
    "ava_lap2": avatar("sleepy", "#182535", "#10131E", "#07080C", "#5D86C7", '<text x="188" y="56" font-family="Arial, sans-serif" font-weight="bold" font-size="24" fill="#FFFFFF" opacity=".85">Z</text><text x="204" y="40" font-family="Arial, sans-serif" font-weight="bold" font-size="15" fill="#FFFFFF" opacity=".65">z</text><text x="174" y="44" font-family="Arial, sans-serif" font-weight="bold" font-size="14" fill="#FFFFFF" opacity=".55">z</text>', tilt=-4),
    "ava_lap3": avatar("angry", "#3A1017", "#160A0D", "#070506", "#F02445", '<path d="M180 38 L200 58 M200 38 L180 58" stroke="#FF3A58" stroke-width="4" stroke-linecap="round"/>'),
    "ava_lap4": avatar("cry", "#1F1A36", "#111020", "#07070D", "#8F7BE8", '<path d="M188 48 C194 40 202 44 200 52 C198 60 188 66 182 70 C182 60 184 54 188 48 Z" fill="#D7F1FF" opacity=".8"/>'),
    "ava_lap5": avatar("wink", "#302118", "#18110E", "#080706", "#E0A43C", '<path d="M188 62 C188 50 204 48 204 62 C204 50 220 50 220 64 C220 78 204 88 204 88 C204 88 188 78 188 62 Z" fill="#FF4A68" opacity=".9"/>'),
}

for name, svg in avatars.items():
    (SVG / f"{name}.svg").write_text(svg, encoding="utf-8")

print("wrote", len(avatars), "avatar svgs")


# ---------------------------------------------------------------- action stickers

def arm(d, hx, hy, sleeve="#1E1D27", w=20, hr=11):
    s = f'<path d="{d}" fill="none" stroke="{INK}" stroke-width="{w+8}" stroke-linecap="round"/>'
    s += f'<path d="{d}" fill="none" stroke="{sleeve}" stroke-width="{w}" stroke-linecap="round"/>'
    s += f'<path d="{d}" fill="none" stroke="#34323E" stroke-width="2.2" stroke-linecap="round" opacity=".55"/>'
    s += f'<circle cx="{hx}" cy="{hy}" r="{hr}" fill="{SKIN}" stroke="{INK}" stroke-width="3.4"/>'
    s += f'<path d="M{hx-4} {hy+5} Q{hx} {hy+9} {hx+5} {hy+5}" fill="none" stroke="#D4A99F" stroke-width="1.6" stroke-linecap="round"/>'
    return s


def heart(cx, cy, s, color="#FF4A68", rot=0, opacity=1):
    return (f'<g transform="translate({cx} {cy}) rotate({rot}) scale({s})" opacity="{opacity}">'
            f'<path d="M0 6 C-3 -2 -13 -4 -13 4 C-13 11 0 18 0 23 C0 18 13 11 13 4 C13 -4 3 -2 0 6 Z" '
            f'fill="{color}" stroke="{INK}" stroke-width="2"/></g>')


def note(x, y, s=1, color="#FFFFFF", rot=-8, stroke=None):
    st = '' if not stroke else f' stroke="{stroke}" stroke-width="4" paint-order="stroke"'
    return (f'<g transform="translate({x} {y}) rotate({rot}) scale({s})">'
            f'<ellipse cx="0" cy="15" rx="6.4" ry="4.4" fill="{color}"{st}/>'
            f'<path d="M5 15 L5 -8 L21 -13 L21 7" fill="none" stroke="{color}" stroke-width="3.4" stroke-linejoin="round"{st}/>'
            f'<ellipse cx="16" cy="8" rx="5.5" ry="3.6" fill="{color}"{st}/></g>')


def txt(x, y, value, size=24, fill="#FFFFFF", stroke=INK, sw=3, anchor="middle", rot=0, family="Arial, sans-serif"):
    return (f'<text x="{x}" y="{y}" text-anchor="{anchor}" font-family="{family}" font-weight="bold" '
            f'font-size="{size}" fill="{fill}" stroke="{stroke}" stroke-width="{sw}" paint-order="stroke" '
            f'transform="rotate({rot} {x} {y})">{value}</text>')


def headset(mic=False, accent=RED):
    s = f'<path d="M58 100 C52 55 82 20 128 18 C174 20 204 55 198 100" fill="none" stroke="{INK}" stroke-width="15" stroke-linecap="round"/>'
    s += f'<path d="M58 100 C52 55 82 20 128 18 C174 20 204 55 198 100" fill="none" stroke="#2B2A36" stroke-width="9" stroke-linecap="round"/>'
    s += f'<rect x="43" y="88" width="30" height="48" rx="11" fill="#24232E" stroke="{INK}" stroke-width="4"/>'
    s += f'<rect x="183" y="88" width="30" height="48" rx="11" fill="#24232E" stroke="{INK}" stroke-width="4"/>'
    s += f'<rect x="50" y="98" width="16" height="28" rx="6" fill="{accent}"/>'
    s += f'<rect x="190" y="98" width="16" height="28" rx="6" fill="{accent}"/>'
    s += '<path d="M57 97 L49 95 M199 97 L207 95" stroke="#F3F1EC" stroke-width="2" opacity=".5"/>'
    if mic:
        s += f'<path d="M196 132 C192 150 172 156 156 153" fill="none" stroke="{INK}" stroke-width="6" stroke-linecap="round"/>'
        s += f'<rect x="146" y="147" width="20" height="11" rx="5" fill="#2B2A36" stroke="{INK}" stroke-width="2"/>'
    return s


def phone(cx, cy, angle=13):
    return (f'<g transform="rotate({angle} {cx} {cy})">'
            f'<rect x="{cx-17}" y="{cy-27}" width="34" height="54" rx="7" fill="#0D0C13" stroke="{INK}" stroke-width="4"/>'
            f'<rect x="{cx-13}" y="{cy-22}" width="26" height="42" rx="3" fill="#30263D"/>'
            f'<rect x="{cx-13}" y="{cy-22}" width="26" height="16" rx="3" fill="#D1102E" opacity=".75"/>'
            f'<path d="M{cx-8} {cy+8} L{cx+9} {cy-7}" stroke="#FFFFFF" stroke-width="2" opacity=".55"/>'
            f'<circle cx="{cx}" cy="{cy+24}" r="1.6" fill="#6A6575"/>'
            + note(cx-1, cy-11, 0.55, "#FFFFFF", -12) +
            f'</g>')


def gun():
    s = f'<g transform="rotate(-13 128 205)">'
    s += f'<polygon points="46,212 82,197 91,217 58,238" fill="#2A2933" stroke="{INK}" stroke-width="3.4" stroke-linejoin="round"/>'
    s += f'<polygon points="82,195 148,180 155,203 91,219" fill="#3A3946" stroke="{INK}" stroke-width="3.4" stroke-linejoin="round"/>'
    s += f'<polygon points="148,180 206,165 210,177 155,203" fill="#25242D" stroke="{INK}" stroke-width="3.4" stroke-linejoin="round"/>'
    s += f'<polygon points="114,207 132,201 141,229 125,237" fill="#1D1C24" stroke="{INK}" stroke-width="3.4" stroke-linejoin="round"/>'
    s += f'<rect x="158" y="170" width="42" height="7" rx="3" fill="#B70D26" transform="rotate(-13 179 173)"/>'
    s += f'<circle cx="195" cy="168" r="4.5" fill="{RED}" stroke="{INK}" stroke-width="2"/>'
    s += f'<path d="M86 193 L130 183" stroke="#F3F1EC" stroke-width="2.2" opacity=".3" stroke-linecap="round"/>'
    s += '</g>'
    return s


def crosshair(x, y, r=14, color=RED):
    s = f'<g stroke="{color}" stroke-width="3" fill="none">'
    s += f'<circle cx="{x}" cy="{y}" r="{r}"/>'
    s += f'<path d="M{x-r-5} {y} H{x+r+5} M{x} {y-r-5} V{y+r+5}"/>'
    s += '</g>'
    return s


def controller():
    s = f'<path d="M74 218 C65 214 58 224 62 236 C66 249 80 253 92 243 L100 235 C112 244 144 244 156 235 L164 243 C176 253 190 249 194 236 C198 224 191 214 182 218 L170 204 C156 194 100 194 86 204 Z" fill="#24232E" stroke="{INK}" stroke-width="4" stroke-linejoin="round"/>'
    s += f'<path d="M86 204 C100 194 156 194 170 204" fill="none" stroke="#F3F1EC" stroke-width="2" opacity=".25"/>'
    s += f'<rect x="83" y="218" width="28" height="10" rx="3" fill="#131218"/>'
    s += f'<rect x="92" y="209" width="10" height="28" rx="3" fill="#131218"/>'
    s += f'<circle cx="166" cy="224" r="5" fill="{RED}" stroke="{INK}" stroke-width="1.6"/>'
    s += f'<circle cx="178" cy="215" r="5" fill="#E3A43C" stroke="{INK}" stroke-width="1.6"/>'
    s += f'<circle cx="154" cy="213" r="5" fill="#5D86C7" stroke="{INK}" stroke-width="1.6"/>'
    s += f'<circle cx="120" cy="229" r="7" fill="#1A1921" stroke="{INK}" stroke-width="2"/>'
    return s


def bowl():
    s = f'<path d="M64 218 C68 246 90 256 128 256 C166 256 188 246 192 218 Z" fill="#ECEAF2" stroke="{INK}" stroke-width="4" stroke-linejoin="round"/>'
    s += f'<ellipse cx="128" cy="218" rx="64" ry="15" fill="#F8E5C4" stroke="{INK}" stroke-width="4"/>'
    s += f'<path d="M74 218 C96 206 108 228 128 214 C148 202 160 228 182 218" fill="none" stroke="#E9B24B" stroke-width="4" stroke-linecap="round"/>'
    s += f'<path d="M84 224 C104 214 114 232 128 222 C146 210 156 232 174 224" fill="none" stroke="#F2C35F" stroke-width="3.4" stroke-linecap="round"/>'
    s += f'<path d="M66 231 H190" stroke="{RED}" stroke-width="6" stroke-linecap="round"/>'
    s += f'<path d="M116 200 C112 188 120 182 118 172 M128 197 C124 184 132 178 130 166 M140 200 C136 188 144 182 142 172" fill="none" stroke="#F3F1EC" stroke-width="2.6" stroke-linecap="round" opacity=".5"/>'
    return s


def toilet():
    s = f'<rect x="90" y="178" width="76" height="48" rx="10" fill="#E7E4EE" stroke="{INK}" stroke-width="4"/>'
    s += f'<rect x="102" y="186" width="18" height="8" rx="3" fill="#C9C4D4"/>'
    s += f'<circle cx="149" cy="191" r="5" fill="{RED}" stroke="{INK}" stroke-width="1.5"/>'
    s += f'<path d="M84 224 C86 246 102 256 128 256 C154 256 170 246 172 224 Z" fill="#F5F2F8" stroke="{INK}" stroke-width="4" stroke-linejoin="round"/>'
    s += f'<ellipse cx="128" cy="224" rx="46" ry="11" fill="#FFFFFF" stroke="{INK}" stroke-width="4"/>'
    s += f'<ellipse cx="128" cy="224" rx="31" ry="6" fill="#DDD8E6"/>'
    s += f'<circle cx="205" cy="222" r="17" fill="#F3F1EC" stroke="{INK}" stroke-width="4"/>'
    s += f'<circle cx="205" cy="222" r="6" fill="#B9B2C4" stroke="{INK}" stroke-width="2"/>'
    s += f'<path d="M205 239 L205 250" stroke="#F3F1EC" stroke-width="4" stroke-linecap="round"/>'
    s += f'<path d="M82 208 C76 202 71 206 68 210 C62 221 68 236 80 242" fill="none" stroke="{INK}" stroke-width="4" stroke-linecap="round"/>'
    return s


def book():
    s = f'<path d="M38 214 C64 202 98 204 128 218 C158 204 192 202 218 214 L218 250 C190 240 158 242 128 254 C98 242 66 240 38 250 Z" fill="#EDEAF3" stroke="{INK}" stroke-width="4" stroke-linejoin="round"/>'
    s += f'<path d="M128 218 L128 254" stroke="{INK}" stroke-width="3"/>'
    s += f'<path d="M52 221 C74 214 102 216 122 227 M52 232 C74 225 102 227 122 238" fill="none" stroke="#B7B1C5" stroke-width="2.2" stroke-linecap="round"/>'
    s += f'<path d="M134 227 C154 216 182 214 204 221 M134 238 C154 227 182 225 204 232" fill="none" stroke="#B7B1C5" stroke-width="2.2" stroke-linecap="round"/>'
    s += f'<path d="M38 214 C66 204 98 206 128 220 L128 230 C98 216 66 214 38 224 Z" fill="{RED_D}" stroke="{INK}" stroke-width="2"/>'
    s += f'<path d="M218 214 C190 204 158 206 128 220 L128 230 C158 216 190 214 218 224 Z" fill="{RED_D}" stroke="{INK}" stroke-width="2"/>'
    return s


def pillow_blanket():
    s = f'<rect x="24" y="166" width="208" height="86" rx="34" fill="#E9E5F0" stroke="{INK}" stroke-width="4"/>'
    s += f'<path d="M44 193 C82 207 174 207 212 193" fill="none" stroke="#C9C2D5" stroke-width="3" stroke-linecap="round"/>'
    s += f'<path d="M42 224 C88 210 168 210 214 224 L208 254 L48 254 Z" fill="#6E0D20" stroke="{INK}" stroke-width="4" stroke-linejoin="round"/>'
    s += f'<path d="M70 230 C104 224 152 224 186 230" fill="none" stroke="#B5122D" stroke-width="4" stroke-linecap="round"/>'
    return s


def shower_extras():
    s = f'<path d="M8 22 C46 26 70 44 76 66" fill="none" stroke="{INK}" stroke-width="9" stroke-linecap="round"/>'
    s += f'<path d="M8 22 C46 26 70 44 76 66" fill="none" stroke="#8F8A9B" stroke-width="5" stroke-linecap="round"/>'
    s += f'<ellipse cx="76" cy="66" rx="30" ry="12" fill="#B8B1C4" stroke="{INK}" stroke-width="4"/>'
    s += f'<circle cx="64" cy="69" r="2.6" fill="#565162"/><circle cx="76" cy="71" r="2.6" fill="#565162"/><circle cx="88" cy="69" r="2.6" fill="#565162"/>'
    s += f'<g stroke="#A6DCFF" stroke-width="3.4" stroke-linecap="round" opacity=".85">'
    for (x1, y1, x2, y2) in [(62, 78, 54, 190), (70, 80, 64, 196), (78, 81, 76, 198), (86, 80, 92, 190)]:
        s += f'<path d="M{x1} {y1} L{x2} {y2}" stroke-dasharray="6 10"/>'
    s += '</g>'
    for (x, y, r) in [(38, 120, 10), (186, 104, 8), (205, 148, 13), (30, 175, 8), (172, 186, 6), (210, 194, 9)]:
        s += f'<circle cx="{x}" cy="{y}" r="{r}" fill="#D7EEFF" opacity=".35" stroke="#BFE4FF" stroke-width="2"/>'
        s += f'<circle cx="{x-r/3}" cy="{y-r/3}" r="{r/4}" fill="#FFFFFF" opacity=".7"/>'
    s += f'<path d="M80 204 Q128 224 176 204 L184 254 L72 254 Z" fill="#F0EEF5" stroke="{INK}" stroke-width="4" stroke-linejoin="round"/>'
    s += f'<path d="M84 214 Q128 232 172 214" fill="none" stroke="#C9C2D5" stroke-width="2.4"/>'
    return s


def beanbag():
    s = f'<path d="M8 258 C0 224 26 190 77 179 C131 167 199 184 230 216 C250 238 249 254 246 258 Z" fill="#3A1721" stroke="{INK}" stroke-width="4" stroke-linejoin="round"/>'
    s += f'<path d="M34 245 C70 223 172 219 229 243" fill="none" stroke="#7B2540" stroke-width="3.5" stroke-linecap="round"/>'
    s += f'<path d="M59 219 C88 202 104 198 128 194 C152 200 174 209 193 223" fill="none" stroke="#B54862" stroke-width="2" opacity=".5"/>'
    return s


def mug(x, y):
    s = f'<g transform="translate({x} {y})">'
    s += f'<path d="M-17 -16 H13 V10 C13 20 -13 20 -13 10 Z" fill="#E0A43C" stroke="{INK}" stroke-width="4" stroke-linejoin="round"/>'
    s += f'<path d="M13 -8 C29 -9 29 8 13 7" fill="none" stroke="{INK}" stroke-width="4"/>'
    s += f'<path d="M-17 -3 H13" stroke="#F3D7A0" stroke-width="3" opacity=".7"/>'
    s += f'<path d="M-6 -25 C-10 -34 -2 -36 -4 -44 M4 -25 C0 -34 8 -36 6 -44" fill="none" stroke="#F3F1EC" stroke-width="2.4" opacity=".5" stroke-linecap="round"/>'
    s += '</g>'
    return s


def action_svg(name, expr, extras="", before="", caption=None):
    cap = caption or ""
    body = character(expr, extra_after=extras, extra_before=before)
    return f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 256 256">
{defs("#2A1620", "#171017", "#08070B")}
{body}
{cap}
</svg>'''


actions = {}

# 1. TikTok
actions["act_tiktok"] = action_svg(
    "tiktok", "smug",
    before=f'<circle cx="128" cy="134" r="112" fill="{RED}" opacity=".06"/>',
    extras=(arm("M164 214 C187 201 202 176 200 151", 200, 144)
            + phone(203, 127) + note(166, 84, 1.05, "#FF4A68", 8, INK) + note(218, 182, .8, "#F3F1EC", 16, INK))
)

# 2. CS2
actions["act_cs2"] = action_svg(
    "cs2", "focused",
    before=f'<circle cx="128" cy="136" r="112" fill="{RED}" opacity=".07"/>',
    extras=(headset(True) + arm("M74 218 C89 211 103 207 112 207", 114, 207)
            + arm("M176 216 C164 206 154 199 144 194", 145, 193)
            + gun() + f'<circle cx="113" cy="208" r="10" fill="{SKIN}" stroke="{INK}" stroke-width="3.4"/>'
            + f'<circle cx="167" cy="191" r="9.5" fill="{SKIN}" stroke="{INK}" stroke-width="3.4"/>'
            + crosshair(54, 58, 15) + txt(214, 238, "CS2", 23, "#F3F1EC", INK, 4, "middle", -11))
)

# 3. Music
actions["act_music"] = action_svg(
    "music", "relaxed",
    before=f'<circle cx="128" cy="132" r="111" fill="{RED}" opacity=".06"/>',
    extras=headset(False) + note(50, 148, 1.0, "#F3F1EC", -18, INK) + note(205, 132, .95, "#FF4A68", 16, INK) + note(192, 196, .72, "#F3F1EC", 8, INK)
)

# 4. Sleep
actions["act_sleep"] = action_svg(
    "sleep", "sleepy",
    before=f'<circle cx="128" cy="132" r="111" fill="#20304A" opacity=".10"/>',
    extras=pillow_blanket() + txt(194, 82, "Z", 30, "#FFFFFF", INK, 3, "middle", 10) + txt(216, 58, "z", 22, "#FFFFFF", INK, 2.5, "middle", 12) + txt(174, 58, "z", 18, "#FFFFFF", INK, 2, "middle", 4)
)

# 5. Think of you
actions["act_think"] = action_svg(
    "think", "happy",
    before=f'<circle cx="128" cy="132" r="111" fill="{RED}" opacity=".06"/>',
    extras=(arm("M170 216 C185 190 166 166 151 153", 149, 149)
            + f'<ellipse cx="202" cy="62" rx="36" ry="27" fill="#F3F1EC" stroke="{INK}" stroke-width="4"/>'
            + f'<circle cx="172" cy="97" r="7" fill="#F3F1EC" stroke="{INK}" stroke-width="3"/><circle cx="160" cy="111" r="4.2" fill="#F3F1EC" stroke="{INK}" stroke-width="2.4"/>'
            + heart(202, 55, 1.25, "#FF3A58", -6)
            + f'<circle cx="149" cy="149" r="10" fill="{SKIN}" stroke="{INK}" stroke-width="3.4"/>')
)

# 6. Cry
actions["act_cry"] = action_svg(
    "cry", "cry",
    before=f'<circle cx="128" cy="132" r="111" fill="#4D57A8" opacity=".10"/>',
    extras=(f'<path d="M82 158 C70 178 72 210 78 232 C92 214 94 184 96 166 Z" fill="#BCE7FF" opacity=".6" stroke="#78BFE8" stroke-width="2"/>'
            + f'<path d="M174 158 C186 178 184 210 178 232 C164 214 162 184 160 166 Z" fill="#BCE7FF" opacity=".6" stroke="#78BFE8" stroke-width="2"/>'
            + f'<circle cx="92" cy="240" r="6" fill="#BCE7FF" stroke="#78BFE8" stroke-width="2"/><circle cx="168" cy="240" r="6" fill="#BCE7FF" stroke="#78BFE8" stroke-width="2"/>')
)

# 7. Poop
actions["act_poop"] = action_svg(
    "poop", "angry",
    before=f'<circle cx="128" cy="136" r="111" fill="#6D3E2A" opacity=".10"/>',
    extras=toilet() + txt(207, 186, "...", 22, "#F3F1EC", INK, 3, "middle", 0) + f'<path d="M216 94 C220 103 220 110 216 116 C211 110 211 103 216 94 Z" fill="#BCE7FF" stroke="#78BFE8" stroke-width="1.5"/>'
)

# 8. Smoke
actions["act_smoke"] = action_svg(
    "smoke", "smug",
    before=f'<circle cx="128" cy="132" r="111" fill="#7A7A8A" opacity=".08"/>',
    extras=(arm("M170 216 C181 190 166 168 157 155", 155, 150)
            + f'<rect x="136" y="136" width="38" height="6.5" rx="3.2" transform="rotate(-10 155 139)" fill="#F3F1EC" stroke="{INK}" stroke-width="2"/>'
            + f'<circle cx="174" cy="130" r="3.6" fill="#FF5B2E"/><circle cx="174" cy="130" r="6" fill="#FF5B2E" opacity=".25"/>'
            + f'<path d="M180 124 C168 110 192 100 180 84 C172 73 184 62 180 50" fill="none" stroke="#DAD6E4" stroke-width="4" stroke-linecap="round" opacity=".55"/>'
            + f'<path d="M190 128 C180 116 200 108 192 94" fill="none" stroke="#DAD6E4" stroke-width="3" stroke-linecap="round" opacity=".35"/>')
)

# 9. Eat
actions["act_eat"] = action_svg(
    "eat", "happy",
    before=f'<circle cx="128" cy="132" r="111" fill="#B36B32" opacity=".08"/>',
    extras=(bowl() + arm("M176 216 C177 205 164 197 151 192", 149, 191)
            + f'<path d="M151 190 L98 168 M156 188 L104 176" stroke="#E0A43C" stroke-width="4" stroke-linecap="round"/>'
            + f'<path d="M104 176 L96 170 M98 168 L92 164" stroke="#4E3324" stroke-width="4" stroke-linecap="round"/>'
            + f'<path d="M142 196 C146 189 152 188 155 190" fill="none" stroke="{INK}" stroke-width="2.4" stroke-linecap="round"/>')
)

# 10. Game
actions["act_game"] = action_svg(
    "game", "focused",
    before=f'<circle cx="128" cy="132" r="111" fill="#5D3A8E" opacity=".10"/>',
    extras=(arm("M84 214 C88 206 96 203 104 206", 104, 210)
            + arm("M172 214 C168 206 160 203 152 206", 152, 210)
            + controller()
            + f'<circle cx="104" cy="211" r="9" fill="{SKIN}" stroke="{INK}" stroke-width="3.2"/><circle cx="152" cy="211" r="9" fill="{SKIN}" stroke="{INK}" stroke-width="3.2"/>'
            + txt(52, 68, "P1", 18, "#F3F1EC", INK, 3, "middle", -8))
)

# 11. Study
actions["act_study"] = action_svg(
    "study", "focused",
    before=f'<circle cx="128" cy="132" r="111" fill="#2E5E99" opacity=".10"/>',
    extras=(book() + arm("M174 212 C166 196 144 189 124 190", 124, 191)
            + f'<path d="M124 190 L158 146" stroke="#E0A43C" stroke-width="7" stroke-linecap="round"/>'
            + f'<path d="M158 146 L170 131" stroke="#F3F1EC" stroke-width="5" stroke-linecap="round"/>'
            + f'<path d="M158 146 L164 138" stroke="{INK}" stroke-width="1.6"/>'
            + f'<circle cx="123" cy="191" r="9" fill="{SKIN}" stroke="{INK}" stroke-width="3.2"/>')
)

# 12. Walk
actions["act_walk"] = action_svg(
    "walk", "happy",
    before=f'<circle cx="128" cy="132" r="111" fill="#3E7B5B" opacity=".10"/>',
    extras=(f'<path d="M62 188 C52 210 54 236 68 252 C76 230 76 208 74 190 Z" fill="#8C0B20" stroke="{INK}" stroke-width="4"/>'
            + f'<path d="M56 96 C66 130 64 168 60 196" fill="none" stroke="#E0A43C" stroke-width="4" stroke-linecap="round"/>'
            + f'<path d="M162 188 C152 210 154 236 168 252 C176 230 176 208 174 190 Z" fill="#8C0B20" stroke="{INK}" stroke-width="4"/>'
            + f'<g transform="rotate(-24 66 196)"><path d="M42 178 L98 164 L104 184 L48 200 Z" fill="#3A2A1A" stroke="{INK}" stroke-width="4" stroke-linejoin="round"/><path d="M42 178 L66 172 L70 190 L48 198 Z" fill="#5A4129" stroke="{INK}" stroke-width="2"/></g>'
            + f'<ellipse cx="86" cy="205" rx="14" ry="7" fill="#F3F1EC" opacity=".5" transform="rotate(-15 86 205)"/><ellipse cx="110" cy="222" rx="14" ry="7" fill="#F3F1EC" opacity=".35" transform="rotate(-15 110 222)"/>'
            + f'<path d="M48 58 C40 72 40 86 44 98 M46 72 L36 68 M46 82 L36 82 M222 110 C229 124 227 138 224 150 M224 124 L233 120 M224 134 L233 134" fill="none" stroke="#F3F1EC" stroke-width="3" stroke-linecap="round" opacity=".55"/>')
)

# 13. Shower
actions["act_shower"] = action_svg(
    "shower", "relaxed",
    before=f'<circle cx="128" cy="132" r="111" fill="#3A6C8B" opacity=".10"/>',
    extras=shower_extras()
)

# 14. Chill
actions["act_chill"] = action_svg(
    "chill", "smug",
    before=beanbag() + f'<circle cx="128" cy="132" r="111" fill="#8E5B2E" opacity=".05"/>',
    extras=(arm("M168 216 C182 202 170 186 157 177", 155, 178)
            + mug(190, 226)
            + f'<circle cx="155" cy="178" r="10" fill="{SKIN}" stroke="{INK}" stroke-width="3.4"/>'
            + note(44, 118, .8, "#FF4A68", -15, INK) + note(210, 88, .7, "#F3F1EC", 12, INK))
)

# 15. Busy
actions["act_busy"] = action_svg(
    "busy", "angry",
    before=f'<circle cx="128" cy="132" r="111" fill="#5B3A3A" opacity=".08"/>',
    extras=(f'<path d="M110 190 C132 198 154 204 178 214" fill="none" stroke="{INK}" stroke-width="27" stroke-linecap="round"/>'
            + f'<path d="M110 190 C132 198 154 204 178 214" fill="none" stroke="#1E1D27" stroke-width="19" stroke-linecap="round"/>'
            + f'<path d="M146 194 C124 202 100 206 78 210" fill="none" stroke="{INK}" stroke-width="27" stroke-linecap="round"/>'
            + f'<path d="M146 194 C124 202 100 206 78 210" fill="none" stroke="#1E1D27" stroke-width="19" stroke-linecap="round"/>'
            + f'<circle cx="177" cy="213" r="10" fill="{SKIN}" stroke="{INK}" stroke-width="3.2"/>'
            + f'<circle cx="79" cy="210" r="10" fill="{SKIN}" stroke="{INK}" stroke-width="3.2"/>'
            + f'<g transform="rotate(12 192 66)"><rect x="174" y="48" width="38" height="38" rx="9" fill="#E5E1EC" stroke="{INK}" stroke-width="4"/><path d="M193 55 V69 L183 59 L203 59 L193 69" stroke="{INK}" stroke-width="3" fill="none" stroke-linejoin="round"/></g>'
            + f'<path d="M214 100 C220 112 219 122 212 130 C205 121 206 110 214 100 Z" fill="#BCE7FF" stroke="#78BFE8" stroke-width="1.6"/>')
)

# 16. Custom status (generic "my status" sticker)
actions["act_custom"] = action_svg(
    "custom", "happy",
    before=f'<circle cx="128" cy="132" r="111" fill="{RED}" opacity=".06"/>',
    extras=(
        f'<rect x="80" y="196" width="96" height="52" rx="10" fill="#F5F2F8" stroke="{INK}" stroke-width="4"/>'
        + f'<path d="M94 212 H154 M94 224 H140 M94 236 H124" stroke="#BEB6CA" stroke-width="3.2" stroke-linecap="round"/>'
        + f'<circle cx="164" cy="227" r="10" fill="{RED}" stroke="{INK}" stroke-width="2"/>'
        + f'<path d="M159 227 H169 M164 222 V232" stroke="#FFFFFF" stroke-width="3" stroke-linecap="round"/>'
        + f'<path d="M143 181 L174 165 L180 176 L149 193 Z" fill="#D9A441" stroke="{INK}" stroke-width="2.6" stroke-linejoin="round"/>'
        + f'<path d="M143 181 L149 193 L136 188 Z" fill="#F3F1EC" stroke="{INK}" stroke-width="2.2"/>'
        + arm("M70 223 C76 219 79 216 82 214", 83, 215, hr=9, w=17)
        + arm("M186 221 C184 214 181 208 179 204", 177, 202, hr=9, w=17)
        + f'<path d="M44 154 L38 170 M46 158 L54 164" stroke="#F3F1EC" stroke-width="3" stroke-linecap="round" opacity=".5"/>'
    )
)

for name, svg in actions.items():
    (SVG / f"{name}.svg").write_text(svg, encoding="utf-8")
print("wrote", len(actions), "action svgs")


def placeholder(inner, accent="#D1102E", ring="#D1102E"):
    return f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 256 256">
{defs("#211722", "#120E16", "#070609")}
<clipPath id="outer"><circle cx="128" cy="128" r="124"/></clipPath>
<g clip-path="url(#outer)">
  <rect width="256" height="256" fill="url(#bg)"/>
  <polygon points="148,-20 276,-20 276,130 198,64" fill="{accent}" opacity=".30"/>
  {inner}
</g>
<circle cx="128" cy="128" r="123" fill="none" stroke="{INK}" stroke-width="7"/>
<circle cx="128" cy="128" r="118" fill="none" stroke="{ring}" stroke-width="4"/>
<circle cx="128" cy="128" r="112" fill="none" stroke="#F3F1EC" stroke-width="1.5" opacity=".22"/>
</svg>'''


svg_empty = placeholder('''
  <text x="128" y="171" text-anchor="middle" font-family="Georgia, serif" font-weight="bold" font-size="150" fill="#F3F1EC" stroke="#151218" stroke-width="4" paint-order="stroke">?</text>
  <path d="M96 213 Q128 229 160 213" fill="none" stroke="#D1102E" stroke-width="4" stroke-linecap="round"/>
''')
svg_custom = placeholder('''
  <circle cx="128" cy="128" r="77" fill="none" stroke="#F3F1EC" stroke-width="3" opacity=".25" stroke-dasharray="10 10"/>
  <rect x="86" y="105" width="84" height="62" rx="14" fill="none" stroke="#F3F1EC" stroke-width="6"/>
  <circle cx="128" cy="136" r="21" fill="none" stroke="#F3F1EC" stroke-width="6"/>
  <rect x="112" y="92" width="32" height="18" rx="6" fill="#211722" stroke="#F3F1EC" stroke-width="5"/>
  <circle cx="128" cy="136" r="8" fill="#D1102E"/>
  <path d="M128 42 V72 M113 57 H143" stroke="#D1102E" stroke-width="8" stroke-linecap="round"/>
''', accent="#D1102E", ring="#D1102E")
(SVG / "ava_empty.svg").write_text(svg_empty, encoding="utf-8")
(SVG / "ava_custom.svg").write_text(svg_custom, encoding="utf-8")
print("wrote placeholders")
