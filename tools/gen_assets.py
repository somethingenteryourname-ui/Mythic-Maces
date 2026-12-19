"""Writes the item models, recipes, tags, lang file and the Mace Buff enchantment. Run: python3 tools/gen_assets.py"""
import json
import os

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources')
A = os.path.join(ROOT, 'assets', 'mythicmaces')
D = os.path.join(ROOT, 'data')
NS = 'mythicmaces'


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(obj, f, indent=2)
        f.write('\n')


# id, name, tier, recipe pattern, recipe key (M = the mace in the middle)
SPECIAL = [
    ('frostbite_mace', 'Frostbite Mace', ['ABA', 'BMB', 'ABA'], {'A': 'minecraft:blue_ice', 'B': 'minecraft:packed_ice'}),
    ('inferno_mace', 'Inferno Mace', ['ABA', 'BMB', 'ABA'], {'A': 'minecraft:blaze_rod', 'B': 'minecraft:magma_block'}),
    ('thunder_mace', 'Thunder Mace', ['ABA', 'BMB', 'ABA'], {'A': 'minecraft:lightning_rod', 'B': 'minecraft:copper_block'}),
    ('tempest_mace', 'Tempest Mace', ['ABA', 'BMB', 'ABA'], {'A': 'minecraft:breeze_rod', 'B': 'minecraft:phantom_membrane'}),
    ('void_mace', 'Void Mace', ['ABA', 'BMB', 'ABA'], {'A': 'minecraft:ender_eye', 'B': 'minecraft:crying_obsidian'}),
    ('venom_mace', 'Venom Mace', ['ABA', 'BMB', 'ABA'], {'A': 'minecraft:pufferfish', 'B': 'minecraft:fermented_spider_eye'}),
    ('earthshaker_mace', 'Earthshaker Mace', ['ABA', 'BMB', 'ABA'], {'A': 'minecraft:iron_block', 'B': 'minecraft:mossy_cobblestone'}),
    ('gravity_mace', 'Gravity Mace', ['ABA', 'BMB', 'ABA'], {'A': 'minecraft:shulker_shell', 'B': 'minecraft:obsidian'}),
    ('tidal_mace', 'Tidal Mace', ['ABA', 'BMB', 'ABA'], {'A': 'minecraft:nautilus_shell', 'B': 'minecraft:prismarine'}),
    ('echo_mace', 'Echo Mace', ['ABA', 'BMB', 'ABA'], {'A': 'minecraft:echo_shard', 'B': 'minecraft:sculk'}),
    ('crystal_mace', 'Crystal Mace', ['ABA', 'BMB', 'ABA'], {'A': 'minecraft:amethyst_block', 'B': 'minecraft:amethyst_shard'}),
    ('springslime_mace', 'Springslime Mace', ['ABA', 'BMB', 'ABA'], {'A': 'minecraft:slime_block', 'B': 'minecraft:slime_ball'}),
    ('wither_mace', 'Wither Mace', ['SKS', 'BMB', 'SBS'], {'K': 'minecraft:wither_skeleton_skull', 'S': 'minecraft:soul_sand', 'B': 'minecraft:coal_block'}),
    ('solar_mace', 'Solar Mace', ['ABA', 'BMB', 'ABA'], {'A': 'minecraft:gold_block', 'B': 'minecraft:glowstone'}),
    ('bloodlust_mace', 'Bloodlust Mace', ['ABA', 'BMB', 'ABA'], {'A': 'minecraft:redstone_block', 'B': 'minecraft:nether_wart_block'}),
]

# overpowered maces fuse two special maces (A and B) with very expensive materials
MYTHIC = [
    ('starfall_mace', 'Starfall Mace', ['NSN', 'AXB', 'NXN'],
     {'N': 'minecraft:netherite_ingot', 'S': 'minecraft:nether_star', 'A': 'mythicmaces:inferno_mace', 'B': 'mythicmaces:earthshaker_mace', 'X': 'minecraft:ancient_debris'}),
    ('thunderlord_mace', 'Thunderlord Mace', ['NSN', 'AXB', 'NXN'],
     {'N': 'minecraft:netherite_ingot', 'S': 'minecraft:nether_star', 'A': 'mythicmaces:thunder_mace', 'B': 'mythicmaces:tempest_mace', 'X': 'minecraft:trident'}),
    ('singularity_mace', 'Singularity Mace', ['NSN', 'AXB', 'NXN'],
     {'N': 'minecraft:netherite_ingot', 'S': 'minecraft:nether_star', 'A': 'mythicmaces:void_mace', 'B': 'mythicmaces:gravity_mace', 'X': 'minecraft:end_crystal'}),
    ('dragonheart_mace', 'Dragonheart Mace', ['NDN', 'ASB', 'NRN'],
     {'N': 'minecraft:netherite_ingot', 'D': 'minecraft:dragon_head', 'S': 'minecraft:nether_star', 'A': 'mythicmaces:bloodlust_mace', 'B': 'mythicmaces:venom_mace', 'R': 'minecraft:dragon_breath'}),
    ('prismatic_mace', 'Prismatic Mace', ['SCS', 'FBO', 'NTN'],
     {'S': 'minecraft:nether_star', 'C': 'mythicmaces:crystal_mace', 'F': 'mythicmaces:frostbite_mace', 'B': 'minecraft:beacon', 'O': 'mythicmaces:solar_mace', 'T': 'mythicmaces:tidal_mace', 'N': 'minecraft:netherite_ingot'}),
]

FX = ['slash', 'crack', 'ring', 'flare', 'orb', 'rune', 'vortex', 'beam']


def mace_model(mythic):
    if mythic:
        tp = {'rotation': [0, -90, 55], 'translation': [0, 5.6, 1.1], 'scale': [1.3, 1.3, 1.3]}
        tpl = {'rotation': [0, 90, -55], 'translation': [0, 5.6, 1.1], 'scale': [1.3, 1.3, 1.3]}
        fp = {'rotation': [0, -90, 25], 'translation': [0.4, 3.6, 1.0], 'scale': [1.0, 1.0, 1.0]}
        fpl = {'rotation': [0, 90, -25], 'translation': [0.4, 3.6, 1.0], 'scale': [1.0, 1.0, 1.0]}
    else:
        tp = {'rotation': [0, -90, 55], 'translation': [0, 4.4, 1.0], 'scale': [1.08, 1.08, 1.08]}
        tpl = {'rotation': [0, 90, -55], 'translation': [0, 4.4, 1.0], 'scale': [1.08, 1.08, 1.08]}
        fp = {'rotation': [0, -90, 25], 'translation': [0, 3.2, 0.8], 'scale': [0.92, 0.92, 0.92]}
        fpl = {'rotation': [0, 90, -25], 'translation': [0, 3.2, 0.8], 'scale': [0.92, 0.92, 0.92]}
    gui = {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]}
    return {'thirdperson_righthand': tp, 'thirdperson_lefthand': tpl,
            'firstperson_righthand': fp, 'firstperson_lefthand': fpl, 'gui': gui}


def flat_fx(name, tinted_core=False):
    """A flat horizontal sprite: tinted glow plus a white (or tinted) core."""
    core_face = {'texture': '#core'}
    if tinted_core:
        core_face['tintindex'] = 0
    return {
        'textures': {'glow': f'{NS}:item/fx_{name}_glow', 'core': f'{NS}:item/fx_{name}_core', 'particle': f'{NS}:item/fx_{name}_glow'},
        'elements': [
            {'from': [0, 8.0, 0], 'to': [16, 8.0, 16], 'shade': False, 'faces': {
                'up': {'uv': [0, 0, 16, 16], 'texture': '#glow', 'tintindex': 0},
                'down': {'uv': [0, 16, 16, 0], 'texture': '#glow', 'tintindex': 0}}},
            {'from': [0, 7.96, 0], 'to': [16, 8.04, 16], 'shade': False, 'faces': {
                'up': dict(uv=[0, 0, 16, 16], **core_face),
                'down': dict(uv=[0, 16, 16, 0], **core_face)}}]}


def billboard_fx(name):
    """A camera-facing sprite (vertical plane), one tinted layer (so it can also be black)."""
    return {
        'textures': {'orb': f'{NS}:item/fx_{name}', 'particle': f'{NS}:item/fx_{name}'},
        'elements': [
            {'from': [0, 0, 8.0], 'to': [16, 16, 8.0], 'shade': False, 'faces': {
                'north': {'uv': [16, 0, 0, 16], 'texture': '#orb', 'tintindex': 0},
                'south': {'uv': [0, 0, 16, 16], 'texture': '#orb', 'tintindex': 0}}}]}


def beam_fx():
    """Two crossed vertical planes: a column of light visible from every side."""
    def plane(frm, to, faces):
        return {'from': frm, 'to': to, 'shade': False, 'faces': faces}
    g = {'texture': '#glow', 'tintindex': 0}
    c = {'texture': '#core'}
    return {
        'textures': {'glow': f'{NS}:item/fx_beam_glow', 'core': f'{NS}:item/fx_beam_core', 'particle': f'{NS}:item/fx_beam_glow'},
        'elements': [
            plane([0, 0, 8.0], [16, 16, 8.0], {'north': dict(uv=[16, 0, 0, 16], **g), 'south': dict(uv=[0, 0, 16, 16], **g)}),
            plane([8.0, 0, 0], [8.0, 16, 16], {'east': dict(uv=[16, 0, 0, 16], **g), 'west': dict(uv=[0, 0, 16, 16], **g)}),
            plane([4, 0, 7.98], [12, 16, 8.02], {'north': dict(uv=[12, 0, 4, 16], **c), 'south': dict(uv=[4, 0, 12, 16], **c)}),
            plane([7.98, 0, 4], [8.02, 16, 12], {'east': dict(uv=[12, 0, 4, 16], **c), 'west': dict(uv=[4, 0, 12, 16], **c)}),
        ]}


def main():
    lang = {}
    all_maces = [(i, n, False) for i, n, _, _ in SPECIAL] + [(i, n, True) for i, n, _, _ in MYTHIC]
    for mid, name, mythic in all_maces:
        write(os.path.join(A, 'items', mid + '.json'), {'model': {'type': 'minecraft:model', 'model': f'{NS}:item/{mid}'}})
        write(os.path.join(A, 'models', 'item', mid + '.json'), {
            'parent': 'minecraft:item/handheld_mace',
            'textures': {'layer0': f'{NS}:item/{mid}'},
            'display': mace_model(mythic)})
        lang[f'item.{NS}.{mid}'] = name

    write(os.path.join(A, 'items', 'mace_buff.json'), {'model': {'type': 'minecraft:model', 'model': f'{NS}:item/mace_buff'}})
    write(os.path.join(A, 'models', 'item', 'mace_buff.json'), {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{NS}:item/mace_buff'}})
    lang[f'item.{NS}.mace_buff'] = 'Mace Buff'

    # hidden effect items (their models carry the effect textures shown by display entities)
    for fx in FX:
        tint = {'type': 'minecraft:custom_model_data', 'index': 0, 'default': 16777215}
        write(os.path.join(A, 'items', f'fx_{fx}.json'), {'model': {'type': 'minecraft:model', 'model': f'{NS}:item/fx_{fx}', 'tints': [tint]}})
        lang[f'item.{NS}.fx_{fx}'] = f'Mace Effect ({fx})'
    write(os.path.join(A, 'models', 'item', 'fx_orb.json'), billboard_fx('orb'))
    write(os.path.join(A, 'models', 'item', 'fx_rune.json'), flat_fx('rune'))
    write(os.path.join(A, 'models', 'item', 'fx_vortex.json'), flat_fx('vortex', tinted_core=True))
    write(os.path.join(A, 'models', 'item', 'fx_beam.json'), beam_fx())

    lang[f'enchantment.{NS}.mace_buff'] = 'Mace Buff'
    lang[f'itemGroup.{NS}.main'] = 'Mythic Maces'
    write(os.path.join(A, 'lang', 'en_us.json'), lang)

    # recipes
    for mid, name, pattern, key in SPECIAL:
        k = dict(key)
        k['M'] = 'minecraft:mace'
        write(os.path.join(D, NS, 'recipe', mid + '.json'), {
            'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'key': k, 'pattern': pattern,
            'result': {'count': 1, 'id': f'{NS}:{mid}'}})
    for mid, name, pattern, key in MYTHIC:
        write(os.path.join(D, NS, 'recipe', mid + '.json'), {
            'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'key': key, 'pattern': pattern,
            'result': {'count': 1, 'id': f'{NS}:{mid}'}})
    write(os.path.join(D, NS, 'recipe', 'mace_buff.json'), {
        'type': 'minecraft:crafting_shaped', 'category': 'equipment',
        'key': {'R': 'minecraft:breeze_rod', 'D': 'minecraft:diamond', 'C': 'minecraft:netherite_scrap'},
        'pattern': ['RDR', 'DCD', 'RDR'], 'result': {'count': 1, 'id': f'{NS}:mace_buff'}})

    # the special maces are real maces to the enchanting system: Density, Breach, Wind Burst, Smite,
    # Fire Aspect, Unbreaking, Mending... and the Mace Buff
    ids = [f'{NS}:{m}' for m, _, _ in all_maces]
    for tag in ['mace', 'weapon', 'fire_aspect', 'durability']:
        write(os.path.join(D, 'minecraft', 'tags', 'item', 'enchantable', tag + '.json'), {'replace': False, 'values': ids})

    write(os.path.join(D, NS, 'enchantment', 'mace_buff.json'), {
        'anvil_cost': 8,
        'description': {'translate': f'enchantment.{NS}.mace_buff'},
        'effects': {
            'minecraft:smash_damage_per_fallen_block': [{'effect': {'type': 'minecraft:add', 'value': {
                'type': 'minecraft:linear', 'base': 0.4, 'per_level_above_first': 0.4}}}],
            'minecraft:damage': [{'effect': {'type': 'minecraft:add', 'value': {
                'type': 'minecraft:linear', 'base': 1.0, 'per_level_above_first': 1.0}}}]},
        'max_cost': {'base': 60, 'per_level_above_first': 10},
        'max_level': 5,
        'min_cost': {'base': 25, 'per_level_above_first': 10},
        'slots': ['mainhand'],
        'supported_items': '#minecraft:enchantable/mace',
        'weight': 1})
    print('wrote', len(all_maces), 'maces')


if __name__ == '__main__':
    main()
