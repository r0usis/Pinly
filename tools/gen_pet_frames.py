#!/usr/bin/env python3
"""Gera os frames VectorDrawable do bichinho virtual e os layouts ViewFlipper.

Fonte da arte: bichinho-virtual/design/PetFigure.dc.html (base 120x120).
Cores: lidas de app/src/main/java/com/example/widgetsapp/ui/Tokens.kt (Tk).

Uso:  python3 tools/gen_pet_frames.py [--svg DIR] [--only gato_feliz]
Saída: app/src/main/res/drawable/pet_{especie}_{humor}_{n}.xml
       app/src/main/res/drawable/pet_{especie}_gone.xml
       app/src/main/res/layout/pet_flipper_{especie}_{humor}.xml
"""
import math, os, re, sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, 'app/src/main/res')
TOKENS = os.path.join(ROOT, 'app/src/main/java/com/example/widgetsapp/ui/Tokens.kt')

# A arte vaza um pouco da base 120 (rabo, peixe nadando ±14): o viewport tem
# margem PAD dos dois lados. O Glance dimensiona a imagem como pet * VIEW / 120.
PAD = 10
VIEW = 120 + 2 * PAD

FRAMES = {'gato': 6, 'cachorro': 6, 'peixe': 8}
INTERVAL = {'feliz': 400, 'normal': 550, 'triste': 750}
MOODS = ['feliz', 'normal', 'triste']
FILE_KIND = {'gato': 'cat', 'cachorro': 'dog', 'peixe': 'fish'}
FILE_MOOD = {'feliz': 'happy', 'normal': 'normal', 'triste': 'sad'}


def tokens():
    src = open(TOKENS).read()
    t = {}
    for name, val in re.findall(r'const val (\w+) = 0x([0-9A-Fa-f]{8})L', src):
        t[name] = '#' + val[2:].upper()
    return t


TK = tokens()
INK = TK['INK']
WHITE = '#FFFFFF'
COL = {
    'gato': dict(body=TK['PET_CAT_BODY'], dark=TK['PET_CAT_DARK'], light=TK['PET_CAT_LIGHT'], inner=TK['PET_CAT_INNER']),
    'cachorro': dict(body=TK['PET_DOG_BODY'], dark=TK['PET_DOG_DARK'], light=TK['PET_DOG_LIGHT'], spot=TK['PET_DOG_SPOT']),
    'peixe': dict(body=TK['PET_FISH_BODY'], dark=TK['PET_FISH_DARK'], light=TK['PET_FISH_LIGHT']),
}


# ---------------------------------------------------------------- geometria
def f(v):
    s = ('%.2f' % v).rstrip('0').rstrip('.')
    return '0' if s in ('-0', '') else s


def rrect(x, y, w, h, rad):
    """Retângulo com border-radius CSS. rad = (tl, tr, br, bl) com pares (rx, ry)."""
    (tlx, tly), (trx, try_), (brx, bry), (blx, bly) = rad
    k = 1.0
    for s, L in ((tlx + trx, w), (blx + brx, w), (tly + bly, h), (try_ + bry, h)):
        if s > L > 0:
            k = min(k, L / s)
    tlx, tly, trx, try_, brx, bry, blx, bly = [v * k for v in (tlx, tly, trx, try_, brx, bry, blx, bly)]
    p = ['M%s,%s' % (f(x + tlx), f(y))]
    p.append('L%s,%s' % (f(x + w - trx), f(y)))
    if trx and try_: p.append('A%s,%s 0 0 1 %s,%s' % (f(trx), f(try_), f(x + w), f(y + try_)))
    p.append('L%s,%s' % (f(x + w), f(y + h - bry)))
    if brx and bry: p.append('A%s,%s 0 0 1 %s,%s' % (f(brx), f(bry), f(x + w - brx), f(y + h)))
    p.append('L%s,%s' % (f(x + blx), f(y + h)))
    if blx and bly: p.append('A%s,%s 0 0 1 %s,%s' % (f(blx), f(bly), f(x), f(y + h - bly)))
    p.append('L%s,%s' % (f(x), f(y + tly)))
    if tlx and tly: p.append('A%s,%s 0 0 1 %s,%s' % (f(tlx), f(tly), f(x + tlx), f(y)))
    p.append('Z')
    return ''.join(p)


def css_radius(spec, w, h):
    """'50% 50% 44% 44% / 56% 56% 44% 44%' ou número -> 4 pares (rx, ry)."""
    if isinstance(spec, (int, float)):
        return [(spec, spec)] * 4

    def one(tok, L):
        return float(tok[:-1]) / 100 * L if tok.endswith('%') else float(tok.replace('px', ''))

    def four(lst):
        lst = lst.split()
        if len(lst) == 1: lst *= 4
        elif len(lst) == 2: lst = [lst[0], lst[1], lst[0], lst[1]]
        elif len(lst) == 3: lst = [lst[0], lst[1], lst[2], lst[1]]
        return lst
    parts = spec.split('/')
    hs = four(parts[0])
    vs = four(parts[1]) if len(parts) > 1 else hs
    return [(one(hs[i], w), one(vs[i], h)) for i in range(4)]


def box(x, y, w, h, radius=0):
    return rrect(x, y, w, h, css_radius(radius, w, h))


def ellipse(x, y, w, h):
    rx, ry = w / 2, h / 2
    cx, cy = x + rx, y + ry
    return 'M%s,%s A%s,%s 0 1 1 %s,%s A%s,%s 0 1 1 %s,%s Z' % (
        f(cx - rx), f(cy), f(rx), f(ry), f(cx + rx), f(cy), f(rx), f(ry), f(cx - rx), f(cy))


def polygon(x, y, w, h, pts):
    return 'M' + ' L'.join('%s,%s' % (f(x + px * w), f(y + py * h)) for px, py in pts) + ' Z'


def arc(cx, cy, r, a0, a1):
    """Arco de a0 a a1 graus (y para baixo, 0 = direita, sentido horário)."""
    p0 = (cx + r * math.cos(math.radians(a0)), cy + r * math.sin(math.radians(a0)))
    p1 = (cx + r * math.cos(math.radians(a1)), cy + r * math.sin(math.radians(a1)))
    large = 1 if abs(a1 - a0) > 180 else 0
    sweep = 1 if a1 > a0 else 0
    return 'M%s,%s A%s,%s 0 %d %d %s,%s' % (f(p0[0]), f(p0[1]), f(r), f(r), large, sweep, f(p1[0]), f(p1[1]))


# ---------------------------------------------------------------- árvore
class Path:
    def __init__(self, d, fill=None, alpha=1.0, stroke=None, sw=0, stroke_alpha=1.0):
        self.d, self.fill, self.alpha, self.stroke, self.sw, self.stroke_alpha = d, fill, alpha, stroke, sw, stroke_alpha


class Group:
    def __init__(self, kids, px=0, py=0, rot=0, sx=1, sy=1, tx=0, ty=0):
        self.kids = [k for k in kids if k is not None]
        self.px, self.py, self.rot, self.sx, self.sy, self.tx, self.ty = px, py, rot, sx, sy, tx, ty


def rot_box(x, y, w, h, radius, deg, fill, ox=0.5, oy=0.5, alpha=1.0):
    """Forma com transform-origin em fração da própria caixa."""
    return Group([Path(box(x, y, w, h, radius), fill, alpha)], px=x + ox * w, py=y + oy * h, rot=deg)


# ---------------------------------------------------------------- partes
def eyes(mood, y, xs, blink):
    out = []
    for i, x in enumerate(xs):
        if mood == 'feliz':
            # borda superior de 3px num círculo de 12: um "^" arredondado
            out.append(Path(arc(x, y + 2, 4.5, -140, -40), stroke=INK, sw=3))
            continue
        eye = [Path(ellipse(x - 4.5, y - 5, 9, 10), INK),
               Path(ellipse(x - 2.5, y - 3, 3, 3), WHITE)]
        out.append(Group(eye, px=x, py=y, sy=0.12 if blink else 1))
        if mood == 'triste':
            out.append(rot_box(x - 6, y - 11, 12, 2.5, 2, -18 if i == 0 else 18, INK))
    return out


def mouth(mood, x, y):
    if mood == 'triste':
        # borda superior de 2,5px, raio 5 -> boca pra baixo
        return Path(arc(x, y + 2 + 5, 5 - 1.25, -150, -30), stroke=INK, sw=2.5)
    w = 12 if mood == 'feliz' else 8
    r = w / 2
    return Path(arc(x, y + (w / 2 + 1) - r, r - 1.25, 30, 150), stroke=INK, sw=2.5)


def cheeks(y, a, b):
    return [Path(ellipse(a, y, 11, 6), TK['PET_CHEEK'], 0.4), Path(ellipse(b, y, 11, 6), TK['PET_CHEEK'], 0.4)]


def cat(mood, c, a):
    return [
        rot_box(80, 78, 34, 11, 6, a['tail'], c['dark'], ox=0, oy=0.5),
        rot_box(27, 25, 26, 26, 5, 45, c['body']),
        rot_box(67, 25, 26, 26, 5, 45, c['body']),
        rot_box(34, 32, 12, 12, 3, 45, c['inner']),
        rot_box(74, 32, 12, 12, 3, 45, c['inner']),
        Path(box(18, 34, 84, 76, '50% 50% 44% 44% / 56% 56% 44% 44%'), c['body']),
        Path(box(53.5, 37, 4, 11, 2), c['dark']),
        Path(box(62.5, 37, 4, 11, 2), c['dark']),
        Path(ellipse(38, 76, 44, 30), c['light']),
        *eyes(mood, 60, [44, 76], a['blink']),
        *cheeks(68, 29, 80),
        Path(box(57, 66, 6, 4.5, '50% 50% 60% 60%'), TK['ACCENT']),
        mouth(mood, 60, 70.5),
        Path(ellipse(33, 103, 17, 9), c['light']),
        Path(ellipse(70, 103, 17, 9), c['light']),
    ]


def dog(mood, c, a):
    ear = '50% 50% 50% 50% / 40% 40% 60% 60%'
    return [
        rot_box(86, 72, 24, 10, 6, a['tail'], c['body'], ox=0, oy=0.5),
        Path(box(18, 34, 84, 76, '48% 48% 44% 44% / 52% 52% 48% 48%'), c['body']),
        Path(ellipse(64, 38, 24, 19), c['spot']),
        rot_box(10, 38, 22, 40, ear, a['earL'], c['dark'], ox=0.5, oy=0.1),
        rot_box(88, 38, 22, 40, ear, a['earR'], c['dark'], ox=0.5, oy=0.1),
        Path(ellipse(39, 64, 42, 30), c['light']),
        *eyes(mood, 56, [42, 78], a['blink']),
        *cheeks(70, 26, 83),
        Path(box(53, 64, 14, 9, '50% 50% 45% 45%'), INK),
        mouth(mood, 60, 75),
        Path(box(56.5, 80, 7, 8, '0 0 4px 4px'), TK['PET_TONGUE']) if mood == 'feliz' else None,
        Path(ellipse(33, 103, 17, 9), c['light']),
        Path(ellipse(70, 103, 17, 9), c['light']),
    ]


def fish(mood, c, a):
    if mood == 'feliz':
        eye = Path(arc(36.5, 58.5, 5, -140, -40), stroke=INK, sw=3)
    else:
        dx, dy = (4, 6) if mood == 'triste' else (3, 4)
        eye = Group([Path(ellipse(28, 48, 15, 15), WHITE),
                     Group([Path(ellipse(28 + dx, 48 + dy, 8, 8), INK)],
                           px=28 + dx + 4, py=48 + dy + 4, sy=0.12 if a['blink'] else 1)])
    return [
        Group([Path(polygon(82, 42, 30, 40, [(0, .5), (1, 0), (.82, .5), (1, 1)]), c['dark'])],
              px=82, py=62, rot=a['fin']),
        Path(polygon(44, 29, 30, 18, [(0, 1), (.35, 0), (1, 1)]), c['dark']),
        Path(box(20, 38, 68, 48, '52% 46% 46% 52% / 50% 50% 50% 50%'), c['body']),
        Path(box(62, 43, 4, 38, 2), c['light'], 0.85),
        Path(box(71, 46, 4, 32, 2), c['light'], 0.85),
        Group([Path(ellipse(52, 66, 16, 10), c['dark'], 0.75)], px=52, py=71, rot=a['fin2']),
        eye,
        rot_box(29, 42, 13, 2.5, 2, -18, INK) if mood == 'triste' else None,
        Path(ellipse(31, 67, 10, 6), TK['PET_FISH_CHEEK'], 0.35),
        Path(ellipse(20, 63, 5, 5), stroke=INK, sw=2) if mood == 'triste'
        else Path(arc(23.5, 63.5, 3.5 - 1.25, 30, 150), stroke=INK, sw=2.5),
    ]


# ---------------------------------------------------------------- animação
def ease(t):
    """Keyframes 0%/100% = a, 50% = b com ease-in-out: 0 -> 1 -> 0."""
    return (1 - math.cos(2 * math.pi * t)) / 2


def lerp(a, b, k):
    return a + (b - a) * k


def frame(kind, mood, i, n):
    t = i / n
    if kind == 'peixe':
        blink = mood != 'feliz' and i == 3
        fin = lerp(-10, 10, ease(t * 2 % 1))
        a = dict(blink=blink, fin=fin, fin2=lerp(-10, 10, ease((t * 2 + .25) % 1)))
        parts = fish(mood, COL[kind], a)
        # nada de +14 a -14 e vira nas pontas
        x = 14 * math.cos(2 * math.pi * t)
        sx = 1 if i < n // 2 else -1
        bob = ease(t * 2 % 1)
        inner = Group(parts, px=60, py=60, rot=-3 * bob, ty=-4 * bob)
        body = Group([inner], px=60, py=60, sx=sx, tx=x)
        bubbles = []
        for k, (bx, s) in enumerate([(12, 6), (20, 4), (8, 5)]):
            p = (t + k / 3) % 1
            op = p / .15 * .9 if p < .15 else .9 * (1 - (p - .15) / .85)
            sc = lerp(.6, 1, p)
            if op <= .02: continue
            bubbles.append(Group([Path(ellipse(bx, 46, s, s), WHITE, .7 * op, stroke='#2F5E9E', sw=1.5, stroke_alpha=.45 * op)],
                                 px=bx + s / 2, py=46 + s / 2, sx=sc, sy=sc, ty=-46 * p))
        return bubbles + [body]
    e = ease(t)
    if kind == 'gato':
        a = dict(tail=lerp(-14, 16, e))
    else:
        if mood == 'triste':
            tail = lerp(-14, 16, e)
        else:  # abana rápido: 3 vezes por ciclo
            tail = -24 if i % 2 == 0 else 18
        a = dict(tail=tail, earL=lerp(16, 7, e), earR=lerp(-16, -7, e))
    a['blink'] = mood != 'feliz' and i == n - 2
    parts = cat(mood, COL[kind], a) if kind == 'gato' else dog(mood, COL[kind], a)
    breathe = Group(parts, px=60, py=120, sx=lerp(1, 1.025, e), sy=lerp(1, 1.055, e))
    sway = Group([breathe], px=60, py=120, rot=lerp(-1.6, 1.6, ease((t + .25) % 1)))
    return [sway]


def still(kind):
    a = dict(blink=False, tail=0, earL=16, earR=-16, fin=0, fin2=0)
    return {'gato': cat, 'cachorro': dog, 'peixe': fish}[kind]('normal', COL[kind], a)


# ---------------------------------------------------------------- saída
def gray(hexc):
    r, g, b = int(hexc[1:3], 16), int(hexc[3:5], 16), int(hexc[5:7], 16)
    v = round(0.2126 * r + 0.7152 * g + 0.0722 * b)
    return '#%02X%02X%02X' % (v, v, v)


def walk(node, out, ind, xml, conv):
    sp = '    ' * ind
    if isinstance(node, Group):
        if xml:
            attrs = []
            if node.rot: attrs.append('android:rotation="%s"' % f(node.rot))
            if node.sx != 1: attrs.append('android:scaleX="%s"' % ('%.4f' % node.sx).rstrip('0').rstrip('.'))
            if node.sy != 1: attrs.append('android:scaleY="%s"' % ('%.4f' % node.sy).rstrip('0').rstrip('.'))
            if attrs and (node.px or node.py):
                attrs = ['android:pivotX="%s"' % f(node.px), 'android:pivotY="%s"' % f(node.py)] + attrs
            if node.tx: attrs.append('android:translateX="%s"' % f(node.tx))
            if node.ty: attrs.append('android:translateY="%s"' % f(node.ty))
            out.append(sp + '<group%s>' % (''.join(' ' + a for a in attrs)))
        else:
            out.append(sp + '<g transform="translate(%s %s) rotate(%s) scale(%s %s) translate(%s %s)">' % (
                node.px + node.tx, node.py + node.ty, node.rot, node.sx, node.sy, -node.px, -node.py))
        for k in node.kids:
            walk(k, out, ind + 1, xml, conv)
        out.append(sp + ('</group>' if xml else '</g>'))
        return
    if xml:
        a = ['android:pathData="%s"' % node.d]
        if node.fill:
            a.append('android:fillColor="%s"' % conv(node.fill))
            if node.alpha < 1: a.append('android:fillAlpha="%s"' % f(node.alpha))
        if node.stroke:
            a += ['android:strokeColor="%s"' % conv(node.stroke), 'android:strokeWidth="%s"' % f(node.sw),
                  'android:strokeLineCap="round"']
            if node.stroke_alpha < 1: a.append('android:strokeAlpha="%s"' % f(node.stroke_alpha))
        out.append(sp + '<path ' + ('\n' + sp + '    ').join(a) + ' />')
    else:
        st = 'fill:%s;fill-opacity:%s;' % (conv(node.fill), node.alpha) if node.fill else 'fill:none;'
        if node.stroke:
            st += 'stroke:%s;stroke-width:%s;stroke-linecap:round;stroke-opacity:%s' % (conv(node.stroke), node.sw, node.stroke_alpha)
        out.append(sp + '<path d="%s" style="%s"/>' % (node.d, st))


def vector(nodes, alpha=1.0, conv=lambda c: c):
    out = ['<?xml version="1.0" encoding="utf-8"?>',
           '<!-- Gerado por tools/gen_pet_frames.py. Não edite à mão. -->',
           '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
           '    android:width="%ddp" android:height="%ddp"' % (VIEW, VIEW),
           '    android:viewportWidth="%d" android:viewportHeight="%d"%s>' % (
               VIEW, VIEW, '' if alpha == 1 else '\n    android:alpha="%s"' % f(alpha))]
    walk(Group(nodes, tx=PAD, ty=PAD), out, 1, True, conv)
    out.append('</vector>')
    return '\n'.join(out) + '\n'


def svg(nodes, alpha=1.0, conv=lambda c: c):
    out = ['<svg xmlns="http://www.w3.org/2000/svg" width="%d" height="%d" viewBox="0 0 %d %d" opacity="%s">' % (
        VIEW * 2, VIEW * 2, VIEW, VIEW, alpha)]
    walk(Group(nodes, tx=PAD, ty=PAD), out, 1, False, conv)
    out.append('</svg>')
    return '\n'.join(out)


def flipper(kind, mood, n):
    names = ['pet_%s_%s_%d' % (FILE_KIND[kind], FILE_MOOD[mood], i) for i in range(n)]
    kids = '\n'.join(
        '    <ImageView\n        android:id="@+id/pet_f%d"\n        android:layout_width="match_parent"\n'
        '        android:layout_height="match_parent"\n        android:scaleType="fitCenter"\n'
        '        android:importantForAccessibility="no"\n        android:src="@drawable/%s" />' % (i, nm)
        for i, nm in enumerate(names))
    return ('<?xml version="1.0" encoding="utf-8"?>\n'
            '<!-- Gerado por tools/gen_pet_frames.py. Não edite à mão. -->\n'
            '<ViewFlipper xmlns:android="http://schemas.android.com/apk/res/android"\n'
            '    android:id="@+id/pet_flipper"\n'
            '    android:layout_width="match_parent"\n'
            '    android:layout_height="match_parent"\n'
            '    android:autoStart="true"\n'
            '    android:flipInterval="%d"\n'
            '    android:inAnimation="@anim/pet_fade_in"\n'
            '    android:outAnimation="@anim/pet_fade_out">\n%s\n</ViewFlipper>\n') % (INTERVAL[mood], kids)


def write(path, text):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as fh:
        fh.write(text)


def main():
    args = sys.argv[1:]
    svg_dir = args[args.index('--svg') + 1] if '--svg' in args else None
    only = args[args.index('--only') + 1] if '--only' in args else None
    count = 0
    for kind in FRAMES:
        for mood in MOODS:
            if only and only != '%s_%s' % (kind, mood):
                continue
            n = FRAMES[kind]
            for i in range(n):
                nodes = frame(kind, mood, i, n)
                name = 'pet_%s_%s_%d' % (FILE_KIND[kind], FILE_MOOD[mood], i)
                write(os.path.join(RES, 'drawable', name + '.xml'), vector(nodes))
                if svg_dir: write(os.path.join(svg_dir, name + '.svg'), svg(nodes))
                count += 1
            write(os.path.join(RES, 'layout', 'pet_flipper_%s_%s.xml' % (FILE_KIND[kind], FILE_MOOD[mood])),
                  flipper(kind, mood, n))
        if not only:
            name = 'pet_%s_gone' % FILE_KIND[kind]
            write(os.path.join(RES, 'drawable', name + '.xml'), vector(still(kind), .2, gray))
            if svg_dir: write(os.path.join(svg_dir, name + '.svg'), svg(still(kind), .2, gray))
            count += 1
    print('%d drawables' % count)


if __name__ == '__main__':
    main()
