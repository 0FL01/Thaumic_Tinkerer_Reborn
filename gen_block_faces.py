# -*- coding: utf-8 -*-
"""Rebuild cube-face textures for the block devices.

Why: Thaumic Tinkerer 1.7.10 drew every machine with a TileEntitySpecialRenderer
and used the block texture only as a near-black backdrop (enchanter0.png is
mostly (8,8,12)).  This port has no TESR, so those blocks render as flat black
cubes -- indistinguishable from "missing texture".  A few sheets (magnet,
spawner, repairer) are 64x64 TESR parts with 45-76% transparency, which makes
the cube look half invisible.

This script takes the most readable frame of each original texture, crops the
drawn area, composites it onto a dark machine base, normalises the brightness
and forces full opacity, so every block reads as a real machine face.
"""

from __future__ import print_function

import os

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
REFS = os.path.join(HERE, '..', '_refs', 'ThaumicTinkerer-1.7.10',
                    'src', 'main', 'resources', 'assets', 'ttinkerer', 'textures')
SRC_BLOCKS = os.path.join(REFS, 'blocks')
SRC_MODEL = os.path.join(REFS, 'model')
OUT = os.path.join(HERE, 'src', 'main', 'resources', 'assets',
                   'thaumictinkererreborn', 'textures', 'blocks')

BASE = (28, 27, 33)          # dark thaumic stone the machines sit on
DEFAULT_TARGET = 118         # mean luminance we aim for

# target name -> (candidate source files, target luminance)
FACES = {
    'animation_tablet':   (['animationTablet0', 'animationTablet1'], 115),
    'dislocator':         (['dislocator0', 'dislocator1'], 120),
    'enchanter':          (['enchanter0', 'enchanter1'], 120),
    'funnel':             (['funnel0', 'funnel1'], 115),
    'mobilizer':          (['Levitational Locomotive0', 'Levitational Locomotive1'], 120),
    'mobilizer_relay':    (['Levitational Locomotive Relay0',
                            'Levitational Locomotive Relay1'], 120),
    'platform':           (['platform'], 110),
    'spawner':            (['spawner1'], 120),
    'warp_gate':          (['warpGate0', 'warpGate1'], 120),
    # transvector_interface keeps its original 16x192 animated strip texture
    # (copied by gen_assets.py together with its .mcmeta); repainting it here
    # as a single dim frame would destroy the animation and the original look.
    'dark_quartz_block':  (['darkQuartz0'], 78),
    'dark_quartz_block_top': (['darkQuartz2', 'darkQuartz0'], 72),
    'dark_quartz_chiseled': (['chiseledDarkQuartz0'], 58),
    'dark_quartz_chiseled_top': (['chiseledDarkQuartz1', 'chiseledDarkQuartz0'], 72),
    'dark_quartz_pillar': (['pillarDarkQuartz0'], 58),
    'dark_quartz_pillar_top': (['pillarDarkQuartz1', 'pillarDarkQuartz0'], 72),
    # soil is generated procedurally below; crops are plants, not dirt
    'bedrock_portal':     (['portal'], 110),
}

# These live next to the TESR models, not in blocks/
MODEL_SHEET = {
    'magnet': ['magnetN', 'magnetS'],
    'mob_magnet': ['mobMagnetN', 'mobMagnetS'],
    'repairer': ['repairer'],
}


def find(name):
    for base in (SRC_BLOCKS, SRC_MODEL):
        path = os.path.join(base, name + '.png')
        if os.path.isfile(path):
            return path
    return None


def drawn_box(im):
    """Bounding box of pixels with meaningful alpha."""
    alpha = im.split()[3]
    mask = alpha.point(lambda a: 255 if a > 32 else 0)
    box = mask.getbbox()
    return box or (0, 0, im.width, im.height)


def frame_zero(im):
    """Animated strips are 16x192; only the first frame is a usable face."""
    if im.height > im.width and im.width == 16:
        return im.crop((0, 0, 16, 16))
    return im


def load_best(names):
    best = None
    best_score = -1e9
    for name in names:
        path = find(name)
        if path is None:
            continue
        im = Image.open(path).convert('RGBA')
        im = frame_zero(im)
        pixels = list(im.getdata())
        total = len(pixels)
        opaque = [p for p in pixels if p[3] > 32] or pixels
        lum = sum(0.299 * p[0] + 0.587 * p[1] + 0.114 * p[2] for p in opaque) / len(opaque)
        var = sum((0.299 * p[0] + 0.587 * p[1] + 0.114 * p[2] - lum) ** 2
                  for p in opaque) / len(opaque)
        sat = sum(max(p[:3]) - min(p[:3]) for p in opaque) / len(opaque)
        coverage = len(opaque) / float(total)
        # rich, drawn, non-empty frames win
        score = (var ** 0.5) * 2.0 + sat * 0.6 + coverage * 40.0
        if score > best_score:
            best_score = score
            best = im
    return best


def build_face(im, target_lum):
    if im is None:
        return None
    im = frame_zero(im).convert('RGBA')
    box = drawn_box(im)
    body = im.crop(box)
    # square it off so a wide part is not stretched
    side = max(body.width, body.height)
    square = Image.new('RGBA', (side, side), (0, 0, 0, 0))
    square.paste(body, ((side - body.width) // 2, (side - body.height) // 2))
    if side != 16:
        square = square.resize((16, 16), Image.LANCZOS)

    # composite on the machine base, then normalise the brightness
    out = Image.new('RGBA', (16, 16), BASE + (255,))
    out.alpha_composite(square)

    pixels = list(out.getdata())
    lum = sum(0.299 * p[0] + 0.587 * p[1] + 0.114 * p[2] for p in pixels) / len(pixels)
    gain = 1.0 if lum < 1e-3 else max(1.0, min(6.0, target_lum / lum))
    if gain > 1.0:
        shifted = []
        for r, g, b, a in pixels:
            shifted.append((min(255, int(r * gain)), min(255, int(g * gain)),
                            min(255, int(b * gain)), 255))
        out.putdata(shifted)
    else:
        out.putdata([(r, g, b, 255) for r, g, b, _ in pixels])

    # 1px border so neighbouring blocks stay readable
    px = out.load()
    for i in range(16):
        for x, y in ((i, 0), (i, 15), (0, i), (15, i)):
            r, g, b, _ = px[x, y]
            px[x, y] = (min(255, int(r * 0.62)), min(255, int(g * 0.62)),
                        min(255, int(b * 0.62)), 255)
    return out


def dirt_face(with_glow):
    """Imbued farmland: tilled dirt, plus a faint prismatic sheen on top."""
    import random
    rnd = random.Random(0x7A17 if with_glow else 0x5011)
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 255))
    px = im.load()
    for y in range(16):
        for x in range(16):
            base = 96 if y % 4 == 0 else 118        # furrow rows
            n = rnd.randint(-16, 14)
            r = max(0, min(255, base + n + 22))
            g = max(0, min(255, int(base * 0.72) + n + 8))
            b = max(0, min(255, int(base * 0.48) + n))
            if with_glow and rnd.random() < 0.10:
                r, g, b = r + 40, g + 70, b + 40      # imbued speckles
            px[x, y] = (r, g, b, 255)
    if with_glow:
        for x in range(16):
            r, g, b, _ = px[x, 0]
            px[x, 0] = (min(255, r + 26), min(255, g + 34), min(255, b + 26))
    for i in range(16):
        for x, y in ((i, 15), (0, i), (15, i)):
            r, g, b, _ = px[x, y]
            px[x, y] = (int(r * 0.7), int(g * 0.7), int(b * 0.7), 255)
    return im


def main():
    if not os.path.isdir(OUT):
        raise SystemExit('output dir missing: ' + OUT)
    written = 0
    for name, (candidates, target) in sorted(FACES.items()):
        face = build_face(load_best(candidates), target)
        if face is None:
            print('  skip %-28s (no source)' % name)
            continue
        face.save(os.path.join(OUT, name + '.png'))
        written += 1
        print('  face %-28s <- %s' % (name, candidates[0]))

    dirt = dirt_face(False)
    if dirt is not None:
        dirt.save(os.path.join(OUT, 'infused_soil.png'))
        dirt_face(True).save(os.path.join(OUT, 'infused_soil_top.png'))
        written += 2
        print('  face %-28s <- procedural dirt' % 'infused_soil')

    for name, candidates in sorted(MODEL_SHEET.items()):
        face = build_face(load_best(candidates), DEFAULT_TARGET)
        if face is None:
            print('  skip %-28s (no source)' % name)
            continue
        face.save(os.path.join(OUT, name + '.png'))
        written += 1
        print('  face %-28s <- model/%s' % (name, candidates[0]))

    print('\n%d cube faces written to %s' % (written, OUT))


if __name__ == '__main__':
    main()
