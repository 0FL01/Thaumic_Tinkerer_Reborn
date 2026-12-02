#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Regenerate item/block models, blockstates and copy textures for
Thaumic Tinkerer Reborn from the original 1.7.10 asset tree."""

import json
import os
import shutil
import struct
import zlib

ROOT = os.path.dirname(os.path.abspath(__file__))
SRC = os.path.join(ROOT, '..', '_refs', 'ThaumicTinkerer-1.7.10',
                   'src', 'main', 'resources', 'assets', 'ttinkerer', 'textures')
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'thaumictinkererreborn')
MODID = 'thaumictinkererreborn'

ITEMS_SRC = os.path.join(SRC, 'items')
BLOCKS_SRC = os.path.join(SRC, 'blocks')
MODELS_SRC = os.path.join(SRC, 'model')


def ensure(path):
    if not os.path.isdir(path):
        os.makedirs(path)


def copy(src, dst):
    if os.path.isfile(src):
        shutil.copyfile(src, dst)
        meta = src + '.mcmeta'
        if os.path.isfile(meta):
            shutil.copyfile(meta, dst + '.mcmeta')
        return True
    return False


def write_json(path, data):
    with open(path, 'w', encoding='utf-8') as handle:
        json.dump(data, handle, indent=2, ensure_ascii=False)
        handle.write('\n')


def solid_png(path, rgba):
    """Minimal 16x16 solid colour PNG, used when no source texture exists."""
    w = h = 16
    raw = b''
    for _ in range(h):
        raw += b'\x00' + bytes(rgba) * w

    def chunk(tag, data):
        payload = tag + data
        return (struct.pack('>I', len(data)) + payload
                + struct.pack('>I', zlib.crc32(payload) & 0xFFFFFFFF))

    ihdr = struct.pack('>IIBBBBB', w, h, 8, 6, 0, 0, 0)
    png = (b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', ihdr)
           + chunk(b'IDAT', zlib.compress(raw, 9)) + chunk(b'IEND', b''))
    with open(path, 'wb') as handle:
        handle.write(png)


# --------------------------------------------------------------------------
# item textures
# --------------------------------------------------------------------------
ITEM_TEX = {
    'dark_quartz': 'darkQuartzItem',
    'bright_nitor': 'brightNitor',
    'protoclay': 'protoclay',
    'placement_mirror': 'placementMirror',
    'spell_cloth': 'spellCloth',
    'sky_pearl': 'skyPearl',
    'gaseous_light_item': 'gaseousLightItem',
    'gaseous_shadow_item': 'gaseousShadowItem',
    'gas_remover': 'gasRemover',
    'connector': 'connector',
    'share_book': 'shareBook',
    'soul_mould': 'soulMould',
    'ichor_pouch': 'ichorPouch',
    'revealing_helm': 'revealingHelm',
    'ichorcloth_helm': 'ichorclothHelm',
    'ichorcloth_chest': 'ichorclothChest',
    'ichorcloth_legs': 'ichorclothLegs',
    'ichorcloth_boots': 'ichorclothBoots',
    'awakened_ichorcloth_helm': 'ichorclothHelmGem',
    'awakened_ichorcloth_chest': 'ichorclothChestGem',
    'awakened_ichorcloth_legs': 'ichorclothLegsGem',
    'awakened_ichorcloth_boots': 'ichorclothBootsGem',
    'blood_sword': 'bloodSword0',
    'ichor_sword': 'ichorSword',
    'ichor_pick': 'ichorPick',
    'ichor_axe': 'ichorAxe',
    'ichor_shovel': 'ichorShovel',
    'xp_talisman': 'xpTalisman0',
    'cleansing_talisman': 'cleansingTalisman0',
    'cat_amulet': 'catAmulet',
    'black_hole_ring': 'blockTalisman0',
    'focus_heal': 'focusHeal',
    'focus_ender_chest': 'focusEnderChest',
    'focus_flight': 'focusFlight',
    'focus_dislocation': 'focusDislocation',
    'focus_smelt': 'focusSmelt',
    'focus_telekinesis': 'focusTelekinesis',
    'focus_deflect': 'focusDeflect',
    'focus_shadowbeam': 'focusShadowbeam',
    'focus_xp_drain': 'focusXPDrain',
    'focus_recall': 'focusRecall',
}

# Items drawn as true held tools (diamond-sword style transforms, proper
# first/third-person display from the vanilla handheld parent) instead of
# flat generated sprites.
HANDHELD = {
    'blood_sword',
    'ichor_sword', 'ichor_pick', 'ichor_axe', 'ichor_shovel',
}

# Awakened tools switch their icon with the mode they are set to: only the gem
# colour changes, exactly like the original mod's "Gem0/1/2" textures.
MODE_TOOLS = {
    'awakened_ichor_sword': ['ichorSwordGem0', 'ichorSwordGem1', 'ichorSwordGem2'],
    'awakened_ichor_pick': ['ichorPickGem0', 'ichorPickGem1', 'ichorPickGem2'],
    'awakened_ichor_axe': ['ichorAxeGem0', 'ichorAxeGem1', 'ichorAxeGem2'],
    'awakened_ichor_shovel': ['ichorShovelGem0', 'ichorShovelGem1', 'ichorShovelGem2'],
}

SUBTYPED = {    'resource': ['netherShard', 'enderShard', 'ichor', 'ichorCloth',
                 'ichorium', 'ichorNugget', 'ichorCap', 'ichorclothRod'],
    'infused_grain': ['fruit_aer', 'fruit_ignis', 'fruit_terra', 'fruit_aqua'],
    'infused_seeds': ['seed_aer', 'seed_ignis', 'seed_terra', 'seed_aqua'],
    'infused_potion': ['potion_aer', 'potion_ignis', 'potion_terra', 'potion_aqua'],
}

# Extra ornament textures kept for the focus models.
ORNAMENTS = ['focusHealDepth', 'focusEnderChestDepth', 'focusFlightOrn',
             'focusDislocationOrn', 'focusSmeltOrn', 'focusTelekinesisOrn',
             'focusShadowbeamOrn', 'focusRecallDepth']


def gen_items():
    items_dir = os.path.join(ASSETS, 'textures', 'items')
    models_dir = os.path.join(ASSETS, 'models', 'item')
    ensure(items_dir)
    ensure(models_dir)

    copied = 0
    for name, tex in ITEM_TEX.items():
        model_name = 'dark_quartz_item' if name == 'dark_quartz' else name
        if copy(os.path.join(ITEMS_SRC, tex + '.png'),
                os.path.join(items_dir, model_name + '.png')):
            copied += 1
        else:
            solid_png(os.path.join(items_dir, name + '.png'), (160, 160, 170, 255))
        write_json(os.path.join(models_dir, model_name + '.json'), {
            'parent': 'minecraft:item/handheld' if name in HANDHELD else 'item/generated',
            'textures': {'layer0': MODID + ':items/' + model_name},
        })

    # The plain dark quartz item has its own file; drop the stale duplicate name.
    stale = os.path.join(models_dir, 'dark_quartz.json')
    if os.path.isfile(stale):
        os.remove(stale)

    for orn in ORNAMENTS:
        copy(os.path.join(ITEMS_SRC, orn + '.png'), os.path.join(items_dir, orn + '.png'))

    # Aspect-bearing items share one grayscale texture and are tinted in code.
    if not copy(os.path.join(ITEMS_SRC, 'aer.png'), os.path.join(items_dir, 'mob_aspect.png')):
        solid_png(os.path.join(items_dir, 'mob_aspect.png'), (200, 200, 200, 255))
    for meta in range(3):
        write_json(os.path.join(models_dir, 'mob_aspect_%d.json' % meta), {
            'parent': 'item/generated',
            'textures': {'layer0': MODID + ':items/mob_aspect'},
        })

    for name, texes in MODE_TOOLS.items():
        for mode, tex in enumerate(texes):
            target = os.path.join(items_dir, name + '_' + str(mode) + '.png')
            if not copy(os.path.join(ITEMS_SRC, tex + '.png'), target):
                solid_png(target, (160, 160, 170, 255))
            write_json(os.path.join(models_dir, name + '_' + str(mode) + '.json'), {
                'parent': 'minecraft:item/handheld',
                'textures': {'layer0': MODID + ':items/' + name + '_' + str(mode)},
            })

    for name, texes in SUBTYPED.items():
        for meta, tex in enumerate(texes):
            target = os.path.join(items_dir, name + '_' + str(meta) + '.png')
            if not copy(os.path.join(ITEMS_SRC, tex + '.png'), target):
                solid_png(target, (150, 150, 160, 255))
            write_json(os.path.join(models_dir, name + '_' + str(meta) + '.json'), {
                'parent': 'item/generated',
                'textures': {'layer0': MODID + ':items/' + name + '_' + str(meta)},
            })
    return copied


# --------------------------------------------------------------------------
# blocks
# --------------------------------------------------------------------------
# name -> (all-side texture, top texture or None)
BLOCK_TEX = {
    'dark_quartz_block': ('darkQuartz0', 'darkQuartz1'),
    'dark_quartz_chiseled': ('chiseledDarkQuartz0', None),
    'dark_quartz_pillar': ('pillarDarkQuartz0', 'pillarDarkQuartz1'),
    'transvector_interface': ('interface', None),
    'enchanter': ('enchanter0', None),
    'animation_tablet': ('animationTablet0', None),
    'repairer': ('repairer', None),
    'magnet': ('magnetN', None),
    'mob_magnet': ('mobMagnetN', None),
    'funnel': ('funnel0', None),
    'dislocator': ('dislocator0', None),
    'platform': ('platform', None),
    'spawner': ('spawner2', 'spawner1'),
    'warp_gate': ('warpGate0', None),
    'mobilizer': ('Levitational Locomotive0', None),
    'mobilizer_relay': ('Levitational Locomotive Relay0', None),
    'bedrock_portal': ('portal', None),
}

FACING_BLOCKS = [
    'dislocator', 'platform',
    'mobilizer', 'mobilizer_relay',
]

# Official 1.12.2 baked element models (Thaumic-Tinkerer/ThaumicTinkerer,
# namespace rewritten). name -> blockstate model ref (under models/block).
# Item icons use the blockstate "inventory" variant with a standard block
# display transform, exactly like the official repo; no ISTER involved.
OFFICIAL_ASSETS = os.path.join(ROOT, '..', '_refs', 'tt1122-assets')
BAKED_MODELS = {
    'magnet': 'magnet/magnet_base',
    'mob_magnet': 'magnet/mobmagnet_base',
    'repairer': 'repairer',
    'funnel': 'funnel',
}

# Blocks that keep the plain full cube with distinct top / side / bottom
# textures. name -> (side, top, bottom); None bottom means obsidian
# (the Soul Bore sits on obsidian, as in the 1.7.10 BlockSummon).
CUBE_FACED = {
    'spawner': ('spawner2', 'spawner1', None),
    'warp_gate': ('warpGate1', 'warpGate0', 'warpGate1'),
}

# Blocks ported from the official 1.12.2 ThaumicTinkerer bake-models: the JSON
# element geometry below mirrors models/block/*.json of Thaumic-Tinkerer/
# ThaumicTinkerer (osmotic_enchanter.json, animation_tablet.json, funnel.json).
# Their textures are composited from the 1.7.10 overlay + base textures so no
# face renders white (1.12 solid layer ignores alpha).
CUSTOM_GEOM_MODELS = ['enchanter', 'animation_tablet']

PLAIN_BLOCKS = [
    'dark_quartz_block', 'dark_quartz_chiseled', 'dark_quartz_pillar',
    'transvector_interface', 'bedrock_portal',
]

FIRE_BLOCKS = {
    'fire_aer': 'fireAir',
    'fire_ignis': 'fireFire',
    'fire_terra': 'fireEarth',
    'fire_aqua': 'fireWater',
    'fire_ordo': 'fireOrder',
    'fire_perditio': 'fireChaos',
}

CROPS = {
    'infused_crop_aer': 'crop_aer',
    'infused_crop_ignis': 'crop_ignis',
    'infused_crop_terra': 'crop_terra',
    'infused_crop_aqua': 'crop_aqua',
}

FACINGS = ['north', 'east', 'south', 'west']



# Every block that has an ItemBlock needs its own models/item entry: 1.12.2 does
# not derive an inventory model for block items, and without the file the icon
# renders as the purple/black missing model.
BLOCK_ITEMS = [
    'dark_quartz_block', 'dark_quartz_chiseled', 'dark_quartz_pillar',
    'dark_quartz_stairs', 'dark_quartz_slab', 'transvector_interface',
    'infused_soil',
    'enchanter', 'animation_tablet', 'funnel',
    'dislocator', 'platform', 'spawner', 'warp_gate',
    'mobilizer', 'mobilizer_relay',
]

FIRE_ITEMS = ['fire_aer', 'fire_ignis', 'fire_terra', 'fire_aqua',
              'fire_ordo', 'fire_perditio']

def gen_blocks():
    btex_dir = os.path.join(ASSETS, 'textures', 'blocks')
    bmodel_dir = os.path.join(ASSETS, 'models', 'block')
    state_dir = os.path.join(ASSETS, 'blockstates')
    for path in (btex_dir, bmodel_dir, state_dir):
        ensure(path)

    # --- plain cubes -------------------------------------------------------
    for name in PLAIN_BLOCKS:
        side, top = BLOCK_TEX[name]
        target = os.path.join(btex_dir, name + '.png')
        if not copy(os.path.join(BLOCKS_SRC, side + '.png'), target):
            solid_png(target, (90, 80, 110, 255))
        top_name = name + '_top'
        if top:
            copy(os.path.join(BLOCKS_SRC, top + '.png'),
                 os.path.join(btex_dir, top_name + '.png'))
        else:
            top_name = name
        if top:
            write_json(os.path.join(bmodel_dir, name + '.json'), {
                'parent': 'block/cube_bottom_top',
                'textures': {'bottom': MODID + ':blocks/' + name,
                             'top': MODID + ':blocks/' + top_name,
                             'side': MODID + ':blocks/' + name},
            })
        else:
            write_json(os.path.join(bmodel_dir, name + '.json'), {
                'parent': 'block/cube_all',
                'textures': {'all': MODID + ':blocks/' + name},
            })
        write_json(os.path.join(state_dir, name + '.json'), {
            'variants': {'normal': {'model': MODID + ':' + name},
                         'inventory': {'model': MODID + ':' + name}},
        })

    # --- plain full cubes with distinct faces (original face assignment) ----
    for name, (side, top, bottom) in CUBE_FACED.items():
        copy(os.path.join(BLOCKS_SRC, side + '.png'),
             os.path.join(btex_dir, name + '_side.png'))
        copy(os.path.join(BLOCKS_SRC, top + '.png'),
             os.path.join(btex_dir, name + '_top.png'))
        if bottom is None:
            write_json(os.path.join(bmodel_dir, name + '.json'), {
                'parent': 'block/cube_bottom_top',
                'textures': {'bottom': 'minecraft:blocks/obsidian',
                             'top': MODID + ':blocks/' + name + '_top',
                             'side': MODID + ':blocks/' + name + '_side'},
            })
        else:
            copy(os.path.join(BLOCKS_SRC, bottom + '.png'),
                 os.path.join(btex_dir, name + '_bottom.png'))
            write_json(os.path.join(bmodel_dir, name + '.json'), {
                'parent': 'block/cube_bottom_top',
                'textures': {'bottom': MODID + ':blocks/' + name + '_bottom',
                             'top': MODID + ':blocks/' + name + '_top',
                             'side': MODID + ':blocks/' + name + '_side'},
            })
        variants = {}
        for facing in FACINGS:
            variants['facing=' + facing] = {
                'model': MODID + ':' + name,
                'y': {'north': 0, 'east': 90, 'south': 180, 'west': 270}[facing],
            }
        variants['inventory'] = {'model': MODID + ':' + name}
        write_json(os.path.join(state_dir, name + '.json'), {'variants': variants})

    # --- official 1.12.2 bake-models (osmotic enchanter / tablet / funnel) ---
    # Geometry mirrors Thaumic-Tinkerer/ThaumicTinkerer models; textures are
    # composited from the 1.7.10 overlay + base art so every face is opaque
    # (the 1.12 solid layer ignores alpha and renders transparent pixels white).
    from PIL import Image

    def load16(path):
        return Image.open(path).convert('RGBA')

    def compose(base, overlay):
        out = base.copy()
        out.alpha_composite(overlay)
        return out

    def fill_holes(im):
        px = im.load()
        out = Image.new('RGBA', im.size, (0, 0, 0, 255))
        op = out.load()
        for y in range(im.size[1]):
            for x in range(im.size[0]):
                r, g, b, a = px[x, y]
                op[x, y] = ((r, g, b, 255) if a >= 255
                            else (int(r * 0.35), int(g * 0.35), int(b * 0.35), 255))
        return out

    compose(load16(os.path.join(BLOCKS_SRC, 'enchanter0.png')),
            load16(os.path.join(BLOCKS_SRC, 'enchanter2.png'))
            ).save(os.path.join(btex_dir, 'enchanter_side.png'))
    compose(load16(os.path.join(BLOCKS_SRC, 'animationTablet0.png')),
            load16(os.path.join(BLOCKS_SRC, 'animationTablet2.png'))
            ).save(os.path.join(btex_dir, 'animation_tablet_side.png'))
    # Funnel / magnet / repairer textures come straight from the official
    # 1.12.2 bake-model tree (copied below in the BAKED_MODELS section).

    client_extra = os.path.join(os.path.expanduser('~'), '.gradle', 'caches',
                                'forge_gradle', 'minecraft_repo', 'versions',
                                '1.12.2', 'client-extra.jar')
    if os.path.isfile(client_extra):
        import zipfile as _zip
        with _zip.ZipFile(client_extra) as zjar:
            obsidian = Image.open(zjar.open(
                'assets/minecraft/textures/blocks/obsidian.png')).convert('RGBA')
        compose(obsidian, load16(os.path.join(BLOCKS_SRC, 'spawner2.png'))
                ).save(os.path.join(btex_dir, 'spawner_side.png'))

    # Display transforms so the custom-geometry blocks show a proper vanilla
    # style isometric icon in the GUI (the funnel one is copied from the
    # official ThaumicTinkerer 1.12.2 models/item/funnel.json).
    standard_display = {
        'gui': {'rotation': [30, 225, 0], 'scale': [0.625, 0.625, 0.625]},
        'ground': {'translation': [0, 3, 0], 'scale': [0.25, 0.25, 0.25]},
        'fixed': {'rotation': [0, 180, 0], 'scale': [0.5, 0.5, 0.5]},
        'head': {'rotation': [0, 180, 0], 'scale': [0.4, 0.4, 0.4],
                 'translation': [0, 14.25, 0]},
        'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0],
                                  'scale': [0.375, 0.375, 0.375]},
        'thirdperson_lefthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0],
                                 'scale': [0.375, 0.375, 0.375]},
        'firstperson_righthand': {'rotation': [0, 45, 0], 'scale': [0.4, 0.4, 0.4]},
        'firstperson_lefthand': {'rotation': [0, 225, 0], 'scale': [0.4, 0.4, 0.4]},
    }

    def with_display(model, display):
        out = dict(model)
        out['display'] = display
        return out

    # Spawner (Necromancy Tablet): 1.7.10 BlockSummon is a 16x2x16 slab whose
    # bottom is plain obsidian -- NOT a full cube. The full-cube model written
    # by the CUBE_FACED pass above renders as a big dark block and a black
    # cube icon; replace it with the original slab shape + icon transform.
    spawner_model = {
        'textures': {
            'particle': MODID + ':blocks/spawner_top',
            'down': 'minecraft:blocks/obsidian',
            'up': MODID + ':blocks/spawner_top',
            'north': MODID + ':blocks/spawner_side',
            'south': MODID + ':blocks/spawner_side',
            'west': MODID + ':blocks/spawner_side',
            'east': MODID + ':blocks/spawner_side',
        },
        'elements': [{
            'from': [0, 0, 0], 'to': [16, 2, 16],
            'faces': {
                'down': {'texture': '#down', 'cullface': 'down'},
                'up': {'texture': '#up'},
                'north': {'texture': '#north', 'cullface': 'north'},
                'south': {'texture': '#south', 'cullface': 'south'},
                'west': {'texture': '#west', 'cullface': 'west'},
                'east': {'texture': '#east', 'cullface': 'east'},
            },
        }],
        'display': standard_display,
    }
    write_json(os.path.join(bmodel_dir, 'spawner.json'), spawner_model)

    enchanter_model = {
        'textures': {
            'particle': MODID + ':blocks/enchanter_side',
            'down': MODID + ':blocks/enchanter_bottom',
            'up': MODID + ':blocks/enchanter_top',
            'north': MODID + ':blocks/enchanter_side',
            'south': MODID + ':blocks/enchanter_side',
            'west': MODID + ':blocks/enchanter_side',
            'east': MODID + ':blocks/enchanter_side',
        },
        'elements': [{
            'from': [0, 0, 0], 'to': [16, 12, 16],
            'faces': {
                'down': {'texture': '#down', 'cullface': 'down'},
                'up': {'texture': '#up'},
                'north': {'texture': '#north', 'cullface': 'north'},
                'south': {'texture': '#south', 'cullface': 'south'},
                'west': {'texture': '#west', 'cullface': 'west'},
                'east': {'texture': '#east', 'cullface': 'east'},
            },
        }],
    }
    write_json(os.path.join(bmodel_dir, 'enchanter.json'),
               with_display(enchanter_model, standard_display))
    tablet_model = {
        'textures': {
            'particle': MODID + ':blocks/animation_tablet_top',
            'tablet_top': MODID + ':blocks/animation_tablet_top',
            'tablet_bottom': MODID + ':blocks/animation_tablet_bottom',
            'tablet_side': MODID + ':blocks/animation_tablet_side',
        },
        'elements': [{
            'from': [0, 0, 0], 'to': [16, 2, 16],
            'faces': {
                'down': {'texture': '#tablet_bottom', 'cullface': 'down'},
                'up': {'texture': '#tablet_top'},
                'north': {'texture': '#tablet_side', 'cullface': 'north'},
                'south': {'texture': '#tablet_side', 'cullface': 'south'},
                'west': {'texture': '#tablet_side', 'cullface': 'west'},
                'east': {'texture': '#tablet_side', 'cullface': 'east'},
            },
        }],
    }
    write_json(os.path.join(bmodel_dir, 'animation_tablet.json'),
               with_display(tablet_model, standard_display))
    for name in CUSTOM_GEOM_MODELS:
        variants = {}
        for facing in FACINGS:
            variants['facing=' + facing] = {
                'model': MODID + ':' + name,
                'y': {'north': 0, 'east': 90, 'south': 180, 'west': 270}[facing],
            }
        variants['inventory'] = {'model': MODID + ':' + name}
        write_json(os.path.join(state_dir, name + '.json'), {'variants': variants})

    # --- official baked element models (magnet family / repairer / funnel) ---
    # Files were converted once from Thaumic-Tinkerer/ThaumicTinkerer (namespace
    # rewritten, block display transform baked in) and live in _refs/tt1122-assets.
    for name, model_ref in BAKED_MODELS.items():
        tex_sub = os.path.join(OFFICIAL_ASSETS, 'textures', 'blocks', name)
        if os.path.isdir(tex_sub):
            for root, _dirs, files in os.walk(tex_sub):
                rel = os.path.relpath(root, tex_sub)
                out_root = os.path.join(btex_dir, name) if rel == '.' \
                    else os.path.join(btex_dir, name, rel)
                ensure(out_root)
                for fn in files:
                    shutil.copyfile(os.path.join(root, fn), os.path.join(out_root, fn))
        if name == 'repairer':
            copy(os.path.join(OFFICIAL_ASSETS, 'textures', 'blocks', 'repairer.png'),
                 os.path.join(btex_dir, 'repairer.png'))
        if name == 'magnet':
            src_model = os.path.join(OFFICIAL_ASSETS, 'models', 'block',
                                     'magnet', 'magnet_base.json')
        elif name == 'mob_magnet':
            src_model = os.path.join(OFFICIAL_ASSETS, 'models', 'block',
                                     'magnet', 'mobmagnet_base.json')
        else:
            src_model = os.path.join(OFFICIAL_ASSETS, 'models', 'block',
                                     name + '.json')
        # Copy to the exact path the blockstate references (model_ref may live
        # in a subdirectory), then inject a particle texture: the official
        # models omit one, so break particles render purple-black without it.
        dst_model = os.path.join(bmodel_dir, model_ref + '.json')
        ensure(os.path.dirname(dst_model))
        shutil.copyfile(src_model, dst_model)
        with open(dst_model, encoding='utf-8') as handle:
            model = json.load(handle)
        tex = model.setdefault('textures', {})
        if 'particle' not in tex and tex:
            tex['particle'] = next(iter(tex.values()))
        # The official funnel.json ships the item-style transform [90,-45,0]
        # with translation [0,1.5,5.75]; in-game that tips the bowl onto its
        # side and shoves it off-centre. The other devices use the plain
        # vanilla-style isometric icon transform, which the wiki art matches.
        if name == 'funnel':
            model['display'] = standard_display
        write_json(dst_model, model)
        variants = {}
        for facing in FACINGS:
            variants['facing=' + facing] = {
                'model': MODID + ':' + model_ref,
                'y': {'north': 0, 'east': 90, 'south': 180, 'west': 270}[facing],
            }
        variants['inventory'] = {'model': MODID + ':' + model_ref}
        write_json(os.path.join(state_dir, name + '.json'), {'variants': variants})

    for name in FACING_BLOCKS:
        side, top = BLOCK_TEX[name]
        target = os.path.join(btex_dir, name + '.png')
        if not copy(os.path.join(BLOCKS_SRC, side + '.png'), target) \
                and not copy(os.path.join(MODELS_SRC, side + '.png'), target):
            solid_png(target, (120, 120, 130, 255))
        top_name = name + '_top'
        if top:
            copy(os.path.join(BLOCKS_SRC, top + '.png'),
                 os.path.join(btex_dir, top_name + '.png'))
        else:
            top_name = name
        write_json(os.path.join(bmodel_dir, name + '.json'), {
            'parent': 'block/orientable',
            'textures': {'front': MODID + ':blocks/' + name,
                         'side': MODID + ':blocks/' + name,
                         'top': MODID + ':blocks/' + top_name},
        })
        variants = {}
        for facing in FACINGS:
            variants['facing=' + facing] = {
                'model': MODID + ':' + name,
                'y': {'north': 0, 'east': 90, 'south': 180, 'west': 270}[facing],
            }
        variants['inventory'] = {'model': MODID + ':' + name}
        write_json(os.path.join(state_dir, name + '.json'), {'variants': variants})

    # --- forcefield --------------------------------------------------------
    target = os.path.join(btex_dir, 'forcefield.png')
    solid_png(target, (170, 180, 255, 60))
    write_json(os.path.join(bmodel_dir, 'forcefield.json'), {
        'parent': 'block/cube_all',
        'textures': {'all': MODID + ':blocks/forcefield'},
    })
    ff_variants = {}
    for facing in FACINGS:
        ff_variants['facing=' + facing] = {'model': MODID + ':forcefield'}
    # Virtual item: /give needs an icon even though it is not in the tab.
    ff_variants['inventory'] = {'model': MODID + ':forcefield'}
    write_json(os.path.join(state_dir, 'forcefield.json'), {'variants': ff_variants})

    # --- dislocation guard film -------------------------------------------
    # A translucent yellow membrane wrapping a guarded block. Rendered on the
    # TRANSLUCENT layer by BlockGuard, so alpha is respected here.
    solid_png(os.path.join(btex_dir, 'guard_film.png'), (255, 224, 64, 88))
    write_json(os.path.join(bmodel_dir, 'guard.json'), {
        'parent': 'block/cube_all',
        'textures': {'all': MODID + ':blocks/guard_film'},
    })
    write_json(os.path.join(state_dir, 'guard.json'), {
        'variants': {'normal': {'model': MODID + ':guard'},
                     'inventory': {'model': MODID + ':guard'}},
    })

    # --- gases (invisible) -------------------------------------------------
    for name in ('gaseous_light', 'gaseous_shadow', 'nitor_gas'):
        write_json(os.path.join(bmodel_dir, name + '.json'), {
            'textures': {'particle': MODID + ':blocks/empty'},
        })
        variants = {}
        for level in range(5):
            variants['level=%d' % level] = {'model': MODID + ':' + name}
        # Block items (and the game's own error logging) expect this variant.
        variants['inventory'] = {'model': MODID + ':' + name}
        write_json(os.path.join(state_dir, name + '.json'), {'variants': variants})

    # --- dark quartz slab / stairs ----------------------------------------
    write_json(os.path.join(bmodel_dir, 'dark_quartz_slab.json'), {
        'parent': 'block/half_slab',
        'textures': {'bottom': MODID + ':blocks/dark_quartz_block',
                     'top': MODID + ':blocks/dark_quartz_block_top',
                     'side': MODID + ':blocks/dark_quartz_block'},
    })
    write_json(os.path.join(bmodel_dir, 'dark_quartz_double_slab.json'), {
        'parent': 'block/cube_all',
        'textures': {'all': MODID + ':blocks/dark_quartz_block'},
    })
    write_json(os.path.join(state_dir, 'dark_quartz_slab.json'), {
        'variants': {
            'half=bottom,variant=default': {'model': MODID + ':dark_quartz_slab'},
            'half=top,variant=default': {'model': MODID + ':dark_quartz_upper_slab'},
            'inventory': {'model': MODID + ':dark_quartz_slab'},
        },
    })
    write_json(os.path.join(bmodel_dir, 'dark_quartz_upper_slab.json'), {
        'parent': 'block/upper_slab',
        'textures': {'bottom': MODID + ':blocks/dark_quartz_block',
                     'top': MODID + ':blocks/dark_quartz_block_top',
                     'side': MODID + ':blocks/dark_quartz_block'},
    })
    write_json(os.path.join(state_dir, 'dark_quartz_double_slab.json'), {
        'variants': {
            'half=bottom,variant=default': {'model': MODID + ':dark_quartz_double_slab'},
            'half=top,variant=default': {'model': MODID + ':dark_quartz_double_slab'},
        },
    })
    write_json(os.path.join(bmodel_dir, 'dark_quartz_stairs.json'), {
        'parent': 'block/stairs',
        'textures': {'bottom': MODID + ':blocks/dark_quartz_block',
                     'top': MODID + ':blocks/dark_quartz_block_top',
                     'side': MODID + ':blocks/dark_quartz_block'},
    })
    stairs_variants = {}
    stairs_models = {'straight': 'dark_quartz_stairs',
                     'inner_right': 'dark_quartz_stairs_inner',
                     'inner_left': 'dark_quartz_stairs_inner',
                     'outer_right': 'dark_quartz_stairs_outer',
                     'outer_left': 'dark_quartz_stairs_outer'}
    for facing, base in (('east', 0), ('west', 180), ('south', 90), ('north', 270)):
        for half in ('bottom', 'top'):
            for shape, model in stairs_models.items():
                y = base
                if shape == 'inner_left':
                    y = (base + 90) % 360
                elif shape == 'outer_left':
                    y = (base + 270) % 360
                entry = {'model': MODID + ':' + model, 'uvlock': True}
                if half == 'top':
                    entry['x'] = 180
                if y:
                    entry['y'] = y
                stairs_variants['facing=%s,half=%s,shape=%s' % (facing, half, shape)] = entry
    stairs_variants['inventory'] = {'model': MODID + ':dark_quartz_stairs'}
    write_json(os.path.join(state_dir, 'dark_quartz_stairs.json'), {'variants': stairs_variants})
    for model in ('dark_quartz_stairs', 'dark_quartz_stairs_inner', 'dark_quartz_stairs_outer'):
        parent = {'dark_quartz_stairs': 'block/stairs',
                  'dark_quartz_stairs_inner': 'block/inner_stairs',
                  'dark_quartz_stairs_outer': 'block/outer_stairs'}[model]
        write_json(os.path.join(bmodel_dir, model + '.json'), {
            'parent': 'minecraft:' + parent,
            'textures': {'bottom': MODID + ':blocks/dark_quartz_block',
                         'top': MODID + ':blocks/dark_quartz_block_top',
                         'side': MODID + ':blocks/dark_quartz_block'},
        })

    # --- elemental fire ----------------------------------------------------
    for name, tex in FIRE_BLOCKS.items():
        for layer in (0, 1):
            copy(os.path.join(BLOCKS_SRC, tex + '_layer_%d.png' % layer),
                 os.path.join(btex_dir, name + '_layer_%d.png' % layer))
        # Fire must read as flame from every side, not as a flaming cube:
        # two crossed quads, the same shape vanilla uses for plants.
        write_json(os.path.join(bmodel_dir, name + '.json'), {
            'parent': 'block/cross',
            'textures': {'cross': MODID + ':blocks/' + name + '_layer_1'},
        })
        write_json(os.path.join(state_dir, name + '.json'), {
            'variants': {'normal': {'model': MODID + ':' + name},
                         'inventory': {'model': MODID + ':' + name}},
        })

    # --- crops + soil ------------------------------------------------------
    # The original renders four growth stages (幼芽/萌发/生长/成熟) off
    # crop_<aspect>_0..3.png; the 1.12.2 age 0..7 maps onto them exactly like
    # the 1.7.10 icon picker: stage = age>=7 ? 3 : min(age,5)>>1.
    for name, tex in CROPS.items():
        stages = []
        for stage in range(4):
            tex_name = '%s_%d' % (name, stage)
            copy(os.path.join(BLOCKS_SRC, '%s_%d.png' % (tex, stage)),
                 os.path.join(btex_dir, tex_name + '.png'))
            write_json(os.path.join(bmodel_dir, tex_name + '.json'), {
                'parent': 'block/cross',
                'textures': {'cross': MODID + ':blocks/' + tex_name},
            })
            stages.append(MODID + ':' + tex_name)
        variants = {}
        for age in range(8):
            stage = 3 if age >= 7 else min(age, 5) >> 1
            variants['age=%d' % age] = {'model': stages[stage]}
        variants['inventory'] = {'model': stages[3]}
        write_json(os.path.join(state_dir, name + '.json'), {'variants': variants})

    write_json(os.path.join(bmodel_dir, 'infused_soil.json'), {
        'parent': 'block/cube_bottom_top',
        'textures': {
            'bottom': 'minecraft:blocks/dirt',
            'top': MODID + ':blocks/infused_soil_top',
            'side': MODID + ':blocks/infused_soil',
        },
    })
    copy(os.path.join(BLOCKS_SRC, 'crop_aer_3.png'),
         os.path.join(btex_dir, 'infused_soil_top.png'))
    solid_png(os.path.join(btex_dir, 'infused_soil.png'), (120, 100, 70, 255))
    write_json(os.path.join(state_dir, 'infused_soil.json'), {
        'variants': {'normal': {'model': MODID + ':infused_soil'},
                     'inventory': {'model': MODID + ':infused_soil'}},
    })

    # --- misc textures kept for GUIs / wand parts -------------------------
    for tex, target in (('interface', 'interface'), ('portal', 'portal')):
        copy(os.path.join(BLOCKS_SRC, tex + '.png'),
             os.path.join(btex_dir, target + '.png'))

    ensure(os.path.join(ASSETS, 'textures', 'models', 'armor'))
    copy(os.path.join(MODELS_SRC, 'ichor1.png'),
         os.path.join(ASSETS, 'textures', 'models', 'armor', 'ichor_layer_1.png'))
    copy(os.path.join(MODELS_SRC, 'ichor2.png'),
         os.path.join(ASSETS, 'textures', 'models', 'armor', 'ichor_layer_2.png'))
    copy(os.path.join(MODELS_SRC, 'ichorGem1.png'),
         os.path.join(ASSETS, 'textures', 'models', 'armor', 'ichor_layer_1_awakened.png'))
    copy(os.path.join(MODELS_SRC, 'ichorGem2.png'),
         os.path.join(ASSETS, 'textures', 'models', 'armor', 'ichor_layer_2_awakened.png'))

    ensure(os.path.join(ASSETS, 'textures', 'gui'))
    copy(os.path.join(SRC, 'gui', 'potionEffects.png'),
         os.path.join(ASSETS, 'textures', 'gui', 'potion_icons.png'))
    copy(os.path.join(MODELS_SRC, 'capIchor.png'),
         os.path.join(ASSETS, 'textures', 'models', 'wand_cap_ichor.png'))
    copy(os.path.join(MODELS_SRC, 'rodIchorcloth.png'),
         os.path.join(ASSETS, 'textures', 'models', 'wand_rod_ichorcloth.png'))

    # --- inventory models for block items -----------------------------------
    item_model_dir = os.path.join(ASSETS, 'models', 'item')
    for name in BLOCK_ITEMS:
        write_json(os.path.join(item_model_dir, name + '.json'), {
            'parent': MODID + ':block/' + name,
        })
    # Fire is a cross model in the world; in the inventory a flat sprite reads
    # far better than a quad seen edge-on.
    for name in FIRE_ITEMS:
        write_json(os.path.join(item_model_dir, name + '.json'), {
            'parent': 'item/generated',
            'textures': {'layer0': MODID + ':blocks/' + name + '_layer_1'},
        })

    # ResourceLocation lowercases paths, so the target files must be lowercase.
    for name, target in (('enchanter', 'enchanter'),
                         ('animationTablet', 'animationtablet'),
                         ('aspectAnalyzer', 'aspectanalyzer'),
                         ('ichorPouch', 'ichorpouch'),
                         ('mobMagnet', 'mobmagnet'),
                         ('remotePlacer', 'remoteplacer'),
                         ('soulHearts', 'soulshearts'),
                         ('warpGate', 'warpgate')):
        copy(os.path.join(SRC, 'gui', name + '.png'),
             os.path.join(ASSETS, 'textures', 'gui', target + '.png'))


if __name__ == '__main__':
    items = gen_items()
    gen_blocks()
    # Machine faces are rebuilt after the copy pass so the near-black TESR
    # backdrops from 1.7.10 never come back. See gen_block_faces.py.
    import subprocess
    import sys
    subprocess.call([sys.executable,
                     os.path.join(os.path.dirname(os.path.abspath(__file__)),
                                  'gen_block_faces.py')])
    print('item textures copied:', items)
    print('done')
