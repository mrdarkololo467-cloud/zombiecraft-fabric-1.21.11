#!/usr/bin/env python3
"""Builds the second wave of ruins (structure NBT plus worldgen JSON). Run from the repository root."""
import gzip, io, json, math, random, struct

DATA = 'src/main/resources/data/zombiecraftj'
DATA_VERSION = 4671
M = 'zombiecraftj:'


# ---- a very small NBT writer
def _name(b, s):
    raw = s.encode()
    b.write(struct.pack('>H', len(raw)) + raw)


def _tag(v):
    return 3 if isinstance(v, int) else 8 if isinstance(v, str) else 10 if isinstance(v, dict) else 9


def _payload(b, v):
    if isinstance(v, int):
        b.write(struct.pack('>i', v))
    elif isinstance(v, str):
        _name(b, v)
    elif isinstance(v, dict):
        for k, item in v.items():
            b.write(bytes([_tag(item)]))
            _name(b, k)
            _payload(b, item)
        b.write(b'\0')
    else:
        b.write(bytes([_tag(v[0]) if v else 0]) + struct.pack('>i', len(v)))
        for item in v:
            _payload(b, item)


class Build:
    def __init__(self, seed):
        self.cells = {}
        self.r = random.Random(seed)

    def set(self, x, y, z, block, loot=None, **props):
        if ':' not in block:
            block = 'minecraft:' + block
        self.cells[(int(x), int(y), int(z))] = (block, tuple(sorted((k, str(v)) for k, v in props.items())), loot)

    def fill(self, x1, y1, z1, x2, y2, z2, block, **props):
        for x in range(x1, x2 + 1):
            for y in range(y1, y2 + 1):
                for z in range(z1, z2 + 1):
                    self.set(x, y, z, block, **props)

    def mix(self, x1, y1, z1, x2, y2, z2, blocks, gaps=0.0):
        """A worn surface: random blocks from a list, some of them missing."""
        for x in range(x1, x2 + 1):
            for y in range(y1, y2 + 1):
                for z in range(z1, z2 + 1):
                    self.set(x, y, z, 'air' if self.r.random() < gaps else self.r.choice(blocks))

    def room(self, x1, z1, x2, z2, h, wall, floor, roof=None, gaps=0.08, glass='glass_pane', y=0):
        self.mix(x1, y, z1, x2, y, z2, floor)
        self.fill(x1, y + 1, z1, x2, y + h, z2, 'air')
        for x in range(x1, x2 + 1):
            for z in range(z1, z2 + 1):
                if x not in (x1, x2) and z not in (z1, z2):
                    continue
                corner = x in (x1, x2) and z in (z1, z2)
                for yy in range(y + 1, y + h + 1):
                    if not corner and yy == y + 2 and (x + z) % 3 == 0:
                        if glass:
                            self.set(x, yy, z, glass)
                    elif corner or self.r.random() > gaps * (yy - y) / h * 2:
                        self.set(x, yy, z, self.r.choice(wall))
        if roof:
            self.mix(x1, y + h + 1, z1, x2, y + h + 1, z2, roof, gaps * 1.5)
        mid = (x1 + x2) // 2
        for yy in (y + 1, y + 2):
            self.set(mid, yy, z1, 'air')

    def chest(self, x, y, z, table, facing='north'):
        self.set(x, y, z, 'chest', loot=M + 'chests/' + table, facing=facing, type='single', waterlogged='false')

    def column(self, x, z, y1, y2, block, **props):
        self.fill(x, y1, z, x, y2, z, block, **props)

    def ring(self, cx, y, cz, radius, block, width=0.6, gaps=0.0):
        for x in range(cx - radius - 1, cx + radius + 2):
            for z in range(cz - radius - 1, cz + radius + 2):
                if abs(math.hypot(x - cx, z - cz) - radius) <= width and self.r.random() >= gaps:
                    self.set(x, y, z, block)

    def disc(self, cx, y, cz, radius, block):
        for x in range(cx - radius, cx + radius + 1):
            for z in range(cz - radius, cz + radius + 1):
                if math.hypot(x - cx, z - cz) <= radius + 0.3:
                    self.set(x, y, z, block)

    def lantern(self, x, y, z, soul=False):
        self.set(x, y, z, 'soul_lantern' if soul else 'lantern', hanging='false', waterlogged='false')

    def save(self, name):
        xs, ys, zs = zip(*self.cells)
        low = (min(xs), min(ys), min(zs))
        size = [max(xs) - low[0] + 1, max(ys) - low[1] + 1, max(zs) - low[2] + 1]
        palette, states, blocks = [], {}, []
        for pos, (block, props, loot) in sorted(self.cells.items(), key=lambda c: (c[0][1], c[0][2], c[0][0])):
            key = (block, props)
            if key not in states:
                states[key] = len(palette)
                entry = {'Name': block}
                if props:
                    entry['Properties'] = dict(props)
                palette.append(entry)
            cell = {'pos': [pos[i] - low[i] for i in range(3)], 'state': states[key]}
            if loot:
                cell['nbt'] = {'id': 'minecraft:chest', 'LootTable': loot}
            blocks.append(cell)
        b = io.BytesIO()
        b.write(b'\x0a')
        _name(b, '')
        _payload(b, {'DataVersion': DATA_VERSION, 'size': size, 'palette': palette, 'blocks': blocks, 'entities': []})
        with open(f'{DATA}/structure/{name}.nbt', 'wb') as out:
            out.write(gzip.compress(b.getvalue(), mtime=0))
        return size


# ---- palettes
BRICK = ['bricks', 'bricks', 'bricks', 'granite', 'cracked_stone_bricks']
STONE = ['stone_bricks', 'stone_bricks', 'cracked_stone_bricks', 'mossy_stone_bricks', 'cobblestone']
CONCRETE = ['light_gray_concrete', 'light_gray_concrete', 'gray_concrete', 'andesite']
WOOD = ['spruce_planks', 'spruce_planks', 'oak_planks', 'stripped_spruce_log']
DARK = ['dark_oak_planks', 'dark_oak_planks', 'spruce_planks']
SAND = ['sandstone', 'sandstone', 'cut_sandstone', 'smooth_sandstone']
BLACK = ['deepslate_bricks', 'deepslate_bricks', 'cracked_deepslate_bricks', 'polished_blackstone_bricks']
WHITE = ['white_concrete', 'white_concrete', 'white_terracotta', 'calcite']
GROUND = ['coarse_dirt', 'gravel', 'dirt_path', 'coarse_dirt']
ROAD = ['gray_concrete', 'gray_concrete', 'black_concrete', 'gravel']
METAL = ['iron_block', 'light_gray_concrete', 'stone', 'polished_andesite']


# ---- builders: every one makes a different shape
def house(b, w, d, h, wall, table, storeys=1):
    for s in range(storeys):
        b.room(0, 0, w, d, h, wall, DARK, None, 0.1, y=s * (h + 1))
    top = storeys * (h + 1)
    for i in range(w // 2 + 1):
        b.mix(i, top + i, 0, i, top + i, d, DARK, 0.12)
        b.mix(w - i, top + i, 0, w - i, top + i, d, DARK, 0.12)
    for s in range(storeys):
        y = s * (h + 1)
        b.chest(1, y + 1, d - 1, table)
        b.set(w - 1, y + 1, d - 1, 'crafting_table')
        b.set(w - 1, y + 1, 1, 'cobweb')
    if storeys > 1:
        for y in range(1, top - h):
            b.set(w - 1, y, d // 2, 'ladder', facing='west', waterlogged='false')


def shop(b, w, d, sign, shelf, table):
    b.room(0, 0, w, d, 4, CONCRETE, ['smooth_stone', 'andesite'], CONCRETE, 0.07)
    b.mix(0, 5, 0, w, 5, 0, [sign])
    for x in range(2, w - 1, 3):
        for z in range(3, d - 2):
            if b.r.random() < 0.8:
                b.set(x, 1, z, shelf)
                if b.r.random() < 0.4:
                    b.set(x, 2, z, shelf)
    b.chest(1, 1, d - 1, table)
    b.chest(w - 1, 1, d - 1, table)
    b.mix(0, 0, -3, w, 0, -1, ROAD)


def tower_block(b, w, floors, wall, table):
    for s in range(floors):
        y = s * 5
        b.room(0, 0, w, w, 4, wall, ['smooth_stone', 'andesite'], None, 0.05 + s * 0.06, y=y)
        b.fill(w - 1, y + 1, w - 1, w - 1, y + 5, w - 1, 'ladder', facing='west', waterlogged='false')
        b.column(w, w - 1, y + 1, y + 5, 'stone_bricks')
        if s % 2 == 0:
            b.chest(1, y + 1, w - 1, table)
    b.mix(0, floors * 5, 0, w - 2, floors * 5, w - 2, wall, 0.35)


def pyramid(b, half, blocks, table):
    for i in range(half):
        b.mix(-half + i, i, -half + i, half - i, i, half - i, blocks, 0.02)
    b.fill(-3, 1, -3, 3, 3, 3, 'air')
    for z in range(-half, -2):
        b.fill(-1, 1, z, 1, 2, z, 'air')
    b.chest(0, 1, 3, table)
    b.chest(-3, 1, 0, table, 'east')
    b.lantern(3, 1, 3, True)


def ziggurat(b, half, blocks, table):
    for level in range(4):
        h = half - level * 2
        b.mix(-h, level * 2, -h, h, level * 2 + 1, h, blocks, 0.03)
    for y in range(8):
        b.fill(-1, y, -half - 1 + y, 1, y, -half - 1 + y, blocks[0])
    b.chest(0, 8, 1, table)
    for x in (-2, 2):
        b.column(x, -2, 8, 10, 'polished_blackstone_brick_wall')
        b.lantern(x, 11, -2, True)


def dome(b, r, shell, table, windows='glass'):
    b.disc(0, 0, 0, r, 'smooth_stone')
    for x in range(-r, r + 1):
        for y in range(1, r + 1):
            for z in range(-r, r + 1):
                d = math.sqrt(x * x + y * y + z * z)
                if d <= r - 0.6:
                    b.set(x, y, z, 'air')
                elif d <= r + 0.4 and b.r.random() > 0.12:
                    b.set(x, y, z, windows if (x + y + z) % 5 == 0 else shell)
    b.fill(-1, 1, -r, 1, 2, -r + 1, 'air')
    b.chest(0, 1, r - 2, table)
    b.chest(r - 2, 1, 0, table, 'west')
    b.set(-r + 2, 1, 0, 'cauldron')


def pagoda(b, tiers, wall, roof, table):
    y = 0
    for t in range(tiers):
        s = tiers + 2 - t
        b.room(-s, -s, s, s, 3, wall, DARK, None, 0.04, None, y=y)
        b.mix(-s - 2, y + 4, -s - 2, s + 2, y + 4, s + 2, [roof], 0.06)
        b.chest(-s + 1, y + 1, s - 1, table)
        y += 4
    b.column(0, 0, y + 1, y + 3, 'gold_block' if tiers > 2 else 'copper_block')


def lighthouse(b, height, a, c, table):
    for y in range(height):
        colour = a if (y // 3) % 2 == 0 else c
        b.ring(0, y, 0, 3, colour, 0.7)
        b.set(0, y, 2, 'ladder', facing='north', waterlogged='false')
        b.set(0, y, 3, colour)
    b.disc(0, 0, 0, 2, 'stone')
    for y in (1, 2):
        b.set(0, y, -3, 'air')
    b.disc(0, height, 0, 4, 'smooth_stone')
    b.set(0, height, 2, 'air')
    b.ring(0, height + 1, 0, 4, 'iron_bars', 0.5)
    b.set(0, height + 1, 0, 'sea_lantern')
    b.chest(1, height + 1, 0, table)
    b.chest(1, 1, 0, table)


def windmill(b, height, body, table):
    for y in range(height):
        s = 3 if y < height // 2 else 2
        b.room(-s, -s, s, s, 0, [body], ['spruce_planks'], None, 0.0, None, y=y)
        for x in range(-s, s + 1):
            for z in range(-s, s + 1):
                if abs(x) == s or abs(z) == s:
                    b.set(x, y, z, body)
    for y in (1, 2):
        b.set(0, y, -3, 'air')
    for i in range(1, 8):
        for dx, dy in ((1, 1), (-1, -1), (1, -1), (-1, 1)):
            if height - 2 + dy * i >= 1:
                b.set(dx * i, height - 2 + dy * i, -4, 'spruce_planks' if i % 2 else 'white_wool')
    b.set(0, height - 2, -4, 'stripped_oak_log')
    b.set(0, height - 2, -3, 'stripped_oak_log')
    b.chest(1, 1, 1, table)
    b.set(-1, 1, 1, 'hay_block')


def ship(b, length, hull, table):
    for z in range(length):
        half = max(1, round(4 * math.sin(math.pi * (z + 1) / (length + 1))))
        lean = z // 9
        b.mix(-half, 0 + lean, z, half, 0 + lean, z, hull, 0.05)
        for y in (1, 2, 3):
            b.set(-half, y + lean, z, b.r.choice(hull))
            if b.r.random() > 0.3 or y == 1:
                b.set(half, y + lean, z, b.r.choice(hull))
            b.fill(-half + 1, y + lean, z, half - 1, y + lean, z, 'air')
    for m in (length // 3, 2 * length // 3):
        b.column(0, m, 1, 11, 'stripped_spruce_log')
        b.mix(-4, 7, m, 4, 10, m, ['white_wool', 'light_gray_wool'], 0.35)
        b.column(0, m, 7, 10, 'stripped_spruce_log')
    b.chest(0, 1, 2, table)
    b.chest(1, 1 + (length - 4) // 9, length - 4, table)


def plane(b, length, body, table):
    for z in range(length):
        for x in range(-2, 3):
            for y in range(0, 5):
                d = math.hypot(x, y - 2)
                if 1.6 < d <= 2.4 and b.r.random() > (0.5 if z > length - 5 else 0.07):
                    b.set(x, y, z, 'glass' if x != 0 and y == 2 and z % 3 == 0 else body)
                elif d <= 1.6:
                    b.set(x, y, z, 'air')
    for i in range(3, 10):
        for s in (-1, 1):
            if s < 0 or i < 6:
                b.fill(s * i, 1, length // 2 - 2, s * i, 1, length // 2 + 1 - i // 4, body)
    b.fill(0, 5, length - 3, 0, 7, length - 1, 'red_concrete')
    for z in range(3, length - 5, 3):
        b.set(-1, 1, z, 'dark_oak_stairs', facing='south', half='bottom', shape='straight', waterlogged='false')
    b.chest(1, 1, 3, table)
    b.chest(1, 1, length - 6, table)
    b.mix(-4, 0, -3, 4, 0, -1, ['netherrack', 'gravel', 'coarse_dirt', 'magma_block'], 0.4)


def train(b, cars, colour, table):
    for c in range(cars):
        z = c * 10
        b.fill(-1, 0, z, -1, 0, z + 9, 'rail', shape='north_south', waterlogged='false')
        b.fill(1, 0, z, 1, 0, z + 9, 'rail', shape='north_south', waterlogged='false')
        b.fill(-2, 0, z, -2, 0, z + 9, 'gravel')
        b.fill(0, 0, z, 0, 0, z + 9, 'gravel')
        b.fill(2, 0, z, 2, 0, z + 9, 'gravel')
        b.room(-2, z + 1, 2, z + 8, 3, [colour], ['smooth_stone'], ['light_gray_concrete'], 0.06, y=1)
        b.fill(0, 2, z + 8, 0, 3, z + 8, 'air')
        b.chest(-1, 2, z + 7, table)


def tents(b, count, wool, table):
    b.disc(0, 0, 0, 9, 'coarse_dirt')
    b.set(0, 1, 0, 'campfire', facing='north', lit='false', signal_fire='false', waterlogged='false')
    for i in range(count):
        a = i * 2 * math.pi / count
        cx, cz = round(6 * math.cos(a)), round(6 * math.sin(a))
        colour = b.r.choice(wool)
        for dz in range(-1, 2):
            b.set(cx - 1, 1, cz + dz, colour)
            b.set(cx + 1, 1, cz + dz, colour)
            b.set(cx, 2, cz + dz, colour)
        b.set(cx, 1, cz + 1, colour)
        if i % 2 == 0:
            b.chest(cx, 1, cz, table)


def fort(b, half, wall, table):
    b.mix(-half, 0, -half, half, 0, half, GROUND)
    for x in range(-half, half + 1):
        for z in (-half, half):
            for px, pz in ((x, z), (z, x)):
                b.column(px, pz, 1, 3, b.r.choice(wall))
                if (px + pz) % 2 == 0:
                    b.set(px, 4, pz, wall[0])
    for sx in (-half, half):
        for sz in (-half, half):
            b.mix(sx - 1, 1, sz - 1, sx + 1, 6, sz + 1, wall, 0.04)
            b.lantern(sx, 7, sz)
    b.fill(-1, 1, -half, 1, 3, -half, 'air')
    b.room(-3, 2, 3, half - 2, 4, wall, DARK, wall, 0.05)
    b.chest(-2, 1, half - 3, table)
    b.chest(2, 1, half - 3, table)


def statue(b, stone, eye, table):
    b.mix(-4, 0, -4, 4, 1, 4, [stone, 'cobblestone'])
    b.fill(-2, 2, -1, -1, 6, 0, stone)
    b.fill(1, 2, -1, 2, 6, 0, stone)
    b.fill(-2, 7, -1, 2, 12, 0, stone)
    b.fill(-4, 8, -1, -3, 11, 0, stone)
    b.fill(3, 10, -1, 6, 11, 0, stone)
    b.fill(-2, 13, -2, 2, 16, 1, stone)
    b.set(-1, 15, -2, eye)
    b.set(1, 15, -2, eye)
    b.chest(0, 2, -3, table)


def mine(b, depth, table):
    b.disc(0, 0, 0, 4, 'coarse_dirt')
    for i in range(depth):
        b.fill(-1, 1, i, 1, 3, i, 'air')
        b.mix(-1, 0, i, 1, 0, i, ['gravel', 'stone', 'cobblestone'])
        for x in (-2, 2):
            b.mix(x, 1, i, x, 3, i, ['stone', 'stone', 'andesite', 'coal_ore', 'iron_ore'], 0.05)
        b.mix(-2, 4, i, 2, 5 if i % 3 else 4, i, ['stone', 'cobblestone', 'dirt'], 0.08)
        if i % 4 == 0:
            for x in (-1, 1):
                b.column(x, i, 1, 2, 'oak_fence')
            b.fill(-1, 3, i, 1, 3, i, 'oak_planks')
    b.chest(0, 1, depth - 1, table)
    b.mix(-2, 1, depth, 2, 4, depth, ['stone', 'iron_ore', 'gold_ore'])


def greenhouse(b, w, d, crop, table):
    b.room(0, 0, w, d, 3, ['glass'], ['coarse_dirt', 'rooted_dirt'], ['glass'], 0.25, 'glass')
    for x in range(2, w - 1, 2):
        for z in range(2, d - 1):
            b.set(x, 0, z, 'podzol', snowy='false')
            if b.r.random() < 0.6:
                b.set(x, 1, z, crop)
    b.chest(1, 1, d - 1, table)
    b.set(w - 1, 1, d - 1, 'composter', level='3')


def pool(b, w, d, table):
    b.mix(-2, 0, -2, w + 2, 0, d + 2, WHITE)
    b.fill(0, 0, 0, w, 0, d, 'light_blue_concrete')
    for x in range(-1, w + 2):
        for z in (-1, d + 1):
            b.set(x, 1, z, 'smooth_quartz_slab', type='bottom', waterlogged='false')
    for z in range(-1, d + 2):
        for x in (-1, w + 1):
            b.set(x, 1, z, 'smooth_quartz_slab', type='bottom', waterlogged='false')
    b.mix(1, 1, 1, w - 1, 1, d - 1, ['air'] * 9 + ['cobweb', 'brown_mushroom_block'])
    b.chest(w // 2, 1, d // 2, table)
    b.column(w + 2, d // 2, 1, 4, 'iron_bars')
    b.set(w + 1, 4, d // 2, 'smooth_quartz')


def circle(b, radius, stones, block, table):
    b.disc(0, 0, 0, radius + 1, 'coarse_dirt')
    for i in range(stones):
        a = i * 2 * math.pi / stones
        x, z = round(radius * math.cos(a)), round(radius * math.sin(a))
        b.fill(x, 1, z, x, b.r.randint(3, 6), z, block)
    b.mix(-1, 1, -1, 1, 1, 1, [block])
    b.chest(0, 2, 0, table)
    b.lantern(1, 2, 1, True)


def colosseum(b, radius, stone, table):
    b.disc(0, 0, 0, radius, 'coarse_dirt')
    for y in range(1, 7):
        b.ring(0, y, 0, radius, stone, 0.7, 0.04 * y)
    for x in range(-1, 2):
        b.fill(x, 1, -radius - 1, x, 3, -radius + 1, 'air')
    for i, r in enumerate((radius - 1, radius - 2)):
        b.ring(0, 2 - i, 0, r, stone, 0.5, 0.1)
    b.chest(0, 1, radius - 3, table)
    b.chest(radius - 3, 1, 0, table, 'west')


def antenna(b, height, table):
    b.mix(-3, 0, -3, 3, 0, 3, CONCRETE)
    for y in range(1, height):
        s = max(1, 3 - y * 3 // height)
        for x in (-s, s):
            for z in (-s, s):
                b.set(x, y, z, 'iron_bars')
        if y % 4 == 0:
            for i in range(-s, s + 1):
                for x, z in ((i, -s), (i, s), (-s, i), (s, i)):
                    b.set(x, y, z, 'iron_bars')
    b.column(0, 0, height, height + 4, 'lightning_rod', facing='up', powered='false', waterlogged='false')
    b.room(4, -2, 8, 2, 3, CONCRETE, CONCRETE, CONCRETE, 0.04)
    b.chest(7, 1, 1, table)


def dish(b, radius, table):
    b.room(-3, -3, 3, 3, 3, CONCRETE, CONCRETE, CONCRETE, 0.05)
    b.column(0, 0, 5, 8, 'polished_andesite')
    for x in range(-radius, radius + 1):
        for z in range(-radius, radius + 1):
            d = math.hypot(x, z)
            if d <= radius and b.r.random() > 0.06:
                b.set(x, 9 + int(d * d / (radius * 1.6)), z, 'smooth_quartz')
    b.column(0, 0, 10, 13, 'iron_bars')
    b.chest(2, 1, 2, table)


def crater(b, radius, core, table):
    for x in range(-radius, radius + 1):
        for z in range(-radius, radius + 1):
            d = math.hypot(x, z)
            if d > radius:
                continue
            rim = int(max(0, 3 - abs(d - radius + 1.5)))
            b.mix(x, 0, z, x, rim, z, ['blackstone', 'netherrack', 'tuff', 'magma_block', 'basalt'] if d < radius - 2 else ['coarse_dirt', 'cobbled_deepslate', 'tuff'])
    b.mix(-2, 1, -2, 2, 2, 2, [core, 'obsidian', 'crying_obsidian'], 0.25)
    b.set(0, 3, 0, core)
    b.chest(0, 1, -4, table)


def nest(b, size, flesh, table):
    b.disc(0, 0, 0, size, 'soul_soil')
    for i in range(size * 5):
        x, z = b.r.randint(-size, size), b.r.randint(-size, size)
        if math.hypot(x, z) <= size:
            b.column(x, z, 1, b.r.choice([1, 1, 2]), b.r.choice([flesh, 'bone_block', 'cobweb', 'nether_wart_block']))
    for x, z in ((-size + 1, 0), (size - 1, 0), (0, size - 1)):
        b.column(x, z, 1, 5, 'bone_block', axis='y')
        b.set(x, 6, z, 'shroomlight')
    b.chest(0, 1, 0, table)
    b.chest(1, 1, 2, table)


def parking(b, cars, colours, table):
    w = cars * 5
    b.mix(0, 0, 0, w, 0, 14, ROAD)
    for i in range(cars):
        colour = b.r.choice(colours)
        x = i * 5 + 1
        for z in (1, 9):
            if b.r.random() < 0.25:
                continue
            b.fill(x, 1, z, x + 2, 1, z + 4, colour)
            b.fill(x, 2, z + 1, x + 2, 2, z + 3, 'black_stained_glass')
            b.fill(x, 3, z + 1, x + 2, 3, z + 3, colour)
            for wx in (x - 1, x + 3):
                for wz in (z, z + 4):
                    b.set(wx, 1, wz, 'black_concrete')
    b.chest(2, 2, 3, table)
    b.chest(w - 3, 1, 7, table)


def playground(b, colour, table):
    b.mix(-7, 0, -7, 7, 0, 7, ['sand', 'coarse_dirt'])
    for x in (-5, -2):
        b.column(x, -4, 1, 4, 'oak_fence')
    b.fill(-5, 5, -4, -2, 5, -4, colour)
    b.column(-4, -4, 3, 4, 'iron_bars')
    b.mix(2, 1, -5, 4, 3, -3, [colour], 0.1)
    b.fill(2, 1, -4, 4, 2, -4, 'air')
    for i in range(4):
        b.fill(2, 3 - i if i < 3 else 1, -2 + i, 4, 3 - i if i < 3 else 1, -2 + i, 'smooth_quartz')
    b.ring(3, 1, 4, 2, colour)
    b.chest(-4, 1, 4, table)


def aqueduct(b, spans, stone, table):
    for s in range(spans):
        x = s * 6
        for dx in (0, 1):
            b.mix(x + dx, 0, -1, x + dx, 6, 1, stone, 0.03)
        b.mix(x + 2, 6, -1, x + 5, 6, 1, stone, 0.05)
        b.mix(x + 2, 5, -1, x + 2, 5, 1, stone)
        b.mix(x + 5, 5, -1, x + 5, 5, 1, stone)
    b.mix(0, 7, -1, spans * 6 - 1, 7, -1, stone, 0.2)
    b.mix(0, 7, 1, spans * 6 - 1, 7, 1, stone, 0.2)
    b.chest(9, 7, 0, table, 'west')
    b.chest(1, 1, 2, table)


def fountain(b, stone, table):
    b.disc(0, 0, 0, 8, stone)
    b.ring(0, 1, 0, 4, stone)
    b.column(0, 0, 1, 4, stone)
    b.ring(0, 5, 0, 1, 'polished_andesite')
    for x, z in ((-7, 0), (7, 0), (0, -7), (0, 7)):
        b.column(x, z, 1, 3, 'stone_brick_wall')
        b.lantern(x, 4, z)
    b.chest(2, 1, 0, table, 'east')


def motel(b, rooms, wall, table):
    for i in range(rooms):
        x = i * 5
        b.room(x, 0, x + 5, 6, 3, wall, DARK, ['smooth_stone'], 0.07)
        b.set(x + 1, 1, 4, 'red_wool')
        b.set(x + 1, 1, 5, 'white_wool')
        if i % 2 == 0:
            b.chest(x + 4, 1, 5, table)
    b.mix(0, 0, -4, rooms * 5, 0, -1, ROAD)
    b.column(-2, -3, 1, 5, 'iron_bars')
    b.fill(-3, 6, -3, -1, 7, -3, 'red_concrete')


def cinema(b, w, table):
    b.room(0, 0, w, 16, 7, BRICK, DARK, DARK, 0.05, None)
    b.fill(2, 2, 15, w - 2, 6, 15, 'white_wool')
    for z in range(3, 12, 2):
        for x in range(2, w - 1):
            if x != w // 2 and b.r.random() < 0.85:
                b.set(x, 1, z, 'dark_oak_stairs', facing='north', half='bottom', shape='straight', waterlogged='false')
    b.chest(1, 1, 14, table)
    b.chest(w - 1, 1, 1, table)
    b.fill(0, 9, 0, w, 10, 0, 'red_concrete')


def silos(b, count, height, shell, table):
    b.mix(-4, 0, -4, count * 8, 0, 4, GROUND)
    for i in range(count):
        for y in range(1, height):
            b.ring(i * 8, y, 0, 3, shell, 0.6, 0.02)
        b.disc(i * 8, height, 0, 3, 'smooth_stone')
        for y in (1, 2):
            b.set(i * 8, y, -3, 'air')
        b.chest(i * 8, 1, 1, table)
        b.set(i * 8 + 1, 1, 1, 'hay_block')


def igloo(b, table):
    dome(b, 5, 'snow_block', table, 'packed_ice')


def bridge(b, length, stone, table):
    for z in range(length):
        h = 2 + round(3 * math.sin(math.pi * z / (length - 1)))
        broken = length // 2 - 1 <= z <= length // 2
        if not broken:
            b.mix(-2, h, z, 2, h, z, stone, 0.05)
            b.set(-2, h + 1, z, 'stone_brick_wall')
            b.set(2, h + 1, z, 'stone_brick_wall')
        if z % 6 == 0:
            for x in (-2, 2):
                b.column(x, z, 0, h - 1, stone[0])
    b.chest(0, 3, 1, table)
    b.chest(0, 0, length // 2, table)


def keep(b, half, wall, table):
    for s in range(3):
        b.room(-half, -half, half, half, 4, wall, DARK if s else wall, None, 0.05 + 0.05 * s, 'iron_bars', y=s * 5)
        b.fill(half - 1, s * 5 + 1, half - 1, half - 1, s * 5 + 5, half - 1, 'ladder', facing='west', waterlogged='false')
        b.column(half, half - 1, s * 5 + 1, s * 5 + 5, wall[0])
        b.chest(-half + 1, s * 5 + 1, half - 1, table)
    for i in range(-half, half + 1, 2):
        for x, z in ((i, -half), (i, half), (-half, i), (half, i)):
            b.column(x, z, 15, 16, wall[0])


def obelisk(b, height, stone, glow, table):
    b.mix(-5, 0, -5, 5, 0, 5, [stone])
    b.fill(-2, 1, -2, 2, 3, 2, stone)
    b.fill(-1, 4, -1, 1, height, 1, stone)
    b.column(0, 0, height + 1, height + 3, stone)
    b.set(0, height + 4, 0, glow)
    for y in range(6, height, 4):
        b.set(0, y, -1, glow)
    b.chest(0, 1, -4, table)
    b.chest(4, 1, 0, table, 'east')


def crane(b, height, colour, table):
    b.mix(-4, 0, -4, 12, 0, 4, GROUND)
    for y in range(1, height):
        for x in (0, 1):
            for z in (0, 1):
                b.set(x, y, z, colour if (y % 4 == 0 or (x, z) in ((0, 0), (1, 1))) else 'iron_bars')
    b.fill(-6, height, 0, 14, height, 1, colour)
    b.fill(-6, height - 2, 0, -4, height - 1, 1, 'gray_concrete')
    b.column(12, 0, height - 6, height - 1, 'iron_bars')
    b.fill(11, height - 8, -1, 13, height - 7, 1, 'red_concrete')
    b.room(5, -4, 10, -1, 3, [colour], ['smooth_stone'], [colour], 0.08)
    b.chest(9, 1, -2, table)


# ---- the sword schools: each teaches one technique at its post
def post(b, x, y, z, style):
    b.set(x, y, z, M + 'training_post', style=style)


def dojo(b, style, roof):
    b.mix(-8, 0, -8, 8, 0, 8, ['smooth_stone', 'andesite', 'gravel'])
    b.fill(-6, 0, -6, 6, 0, 6, 'stripped_spruce_wood', axis='y')
    b.fill(-6, 1, -6, 6, 5, 6, 'air')
    for x in (-6, -2, 2, 6):
        for z in (-6, 6):
            b.column(x, z, 1, 4, 'stripped_dark_oak_log', axis='y')
            b.column(z, x, 1, 4, 'stripped_dark_oak_log', axis='y')
    for i in range(0, 4):
        s = 8 - i * 2
        for x in range(-s, s + 1):
            for z in range(-s, s + 1):
                if max(abs(x), abs(z)) >= s - 1:
                    b.set(x, 5 + i, z, roof)
    b.fill(-1, 9, -1, 1, 9, 1, roof)
    b.fill(-1, 1, 3, 1, 1, 5, 'red_carpet')
    post(b, 0, 1, 2, style)
    for x in (-5, 5):
        b.column(x, 5, 1, 2, 'oak_fence')
        b.lantern(x, 3, 5, True)
        b.column(x, 0, 1, 1, 'hay_block')
        b.set(x, 2, 0, 'carved_pumpkin', facing='west' if x > 0 else 'east')
    b.chest(-4, 1, 5, 'dojo')
    for x in (-3, 3):
        b.column(x, -8, 1, 5, 'red_concrete')
    b.fill(-4, 6, -8, 4, 6, -8, 'red_concrete')


def mountain_school(b, style, stone):
    for i in range(5):
        h = 7 - i
        b.mix(-h, i, -h, h, i, h, [stone, 'stone', 'cobblestone'])
    for i in range(5):
        b.fill(-1, i, -8 + i, 1, i, -8 + i, 'stone_bricks')
        b.fill(-1, i + 1, -8 + i, 1, i + 3, -8 + i, 'air')
    b.fill(-3, 5, -3, 3, 8, 3, 'air')
    post(b, 0, 5, 1, style)
    for x in (-3, 3):
        for z in (-3, 3):
            b.column(x, z, 5, 7, 'stone_brick_wall')
            b.lantern(x, 8, z)
    b.chest(0, 5, 3, 'dojo')


def arena_school(b, style, block):
    b.disc(0, 0, 0, 9, block)
    b.disc(0, 0, 0, 4, 'red_terracotta')
    b.ring(0, 1, 0, 8, 'nether_brick_fence', 0.5)
    for x in range(-1, 2):
        b.set(x, 1, -8, 'air')
    post(b, 0, 1, 0, style)
    for i in range(8):
        a = i * math.pi / 4 + 0.4
        x, z = round(6 * math.cos(a)), round(6 * math.sin(a))
        b.column(x, z, 1, 2, 'stripped_oak_log', axis='y')
        b.set(x, 3, z, 'carved_pumpkin', facing='north')
    b.chest(0, 1, 6, 'dojo')


def designs():
    out = []

    def add(name, ar, build, *args):
        out.append((name, build, args))

    for name, wall, table, w, d, h, s in [('cottage', WOOD, 'food', 7, 7, 3, 1), ('brick_house', BRICK, 'supply', 9, 8, 4, 1),
                                          ('stone_house', STONE, 'camp', 8, 10, 4, 1), ('manor', BRICK, 'supply', 13, 11, 4, 2),
                                          ('black_manor', BLACK, 'crypt', 11, 11, 4, 2), ('white_villa', WHITE, 'medical', 11, 9, 4, 2)]:
        add(name, '', house, w, d, h, wall, table, s)
    for name, sign, shelf, table in [('pharmacy', 'lime_concrete', 'bookshelf', 'medical'), ('gun_shop', 'red_concrete', 'barrel', 'military'),
                                     ('grocery', 'yellow_concrete', 'hay_block', 'food'), ('hardware_store', 'orange_concrete', 'iron_block', 'supply'),
                                     ('bookstore', 'brown_concrete', 'bookshelf', 'tower')]:
        add(name, '', shop, 12, 10, sign, shelf, table)
    for name, w, floors, wall, table in [('apartments', 8, 4, BRICK, 'supply'), ('office_tower', 8, 6, CONCRETE, 'lab'),
                                         ('broken_hotel', 10, 3, WHITE, 'food'), ('dark_tower', 6, 5, BLACK, 'crypt')]:
        add(name, '', tower_block, w, floors, wall, table)
    add('sand_pyramid', '', pyramid, 9, SAND, 'crypt')
    add('black_pyramid', '', pyramid, 8, BLACK, 'military')
    add('ziggurat', '', ziggurat, 9, STONE, 'crypt')
    add('sand_ziggurat', '', ziggurat, 8, SAND, 'supply')
    add('bio_dome', '', dome, 7, 'white_concrete', 'lab')
    add('quarantine_dome', '', dome, 6, 'yellow_concrete', 'medical')
    add('bunker_dome', '', dome, 6, 'gray_concrete', 'military', 'iron_bars')
    add('snow_igloo', '', igloo, 'food')
    add('red_pagoda', '', pagoda, 3, ['red_terracotta'], 'dark_oak_planks', 'supply')
    add('jade_pagoda', '', pagoda, 4, ['white_terracotta'], 'dark_prismarine', 'crypt')
    add('lighthouse', '', lighthouse, 18, 'red_concrete', 'white_concrete', 'supply')
    add('signal_tower', '', lighthouse, 14, 'yellow_concrete', 'black_concrete', 'military')
    add('windmill', '', windmill, 11, 'stripped_spruce_wood', 'food')
    add('old_mill', '', windmill, 9, 'cobblestone', 'camp')
    add('shipwreck', '', ship, 21, WOOD, 'supply')
    add('ghost_ship', '', ship, 27, DARK, 'crypt')
    add('crashed_airliner', '', plane, 22, 'white_concrete', 'food')
    add('crashed_bomber', '', plane, 18, 'green_terracotta', 'military')
    add('dead_train', '', train, 3, 'green_concrete', 'supply')
    add('army_train', '', train, 2, 'gray_concrete', 'military')
    add('refugee_tents', '', tents, 5, ['white_wool', 'light_gray_wool'], 'camp')
    add('army_tents', '', tents, 6, ['green_wool'], 'military')
    add('medic_tents', '', tents, 4, ['white_wool', 'red_wool'], 'medical')
    add('stone_fort', '', fort, 10, STONE, 'military')
    add('wood_fort', '', fort, 9, ['spruce_log', 'stripped_spruce_log'], 'supply')
    add('black_fort', '', fort, 11, BLACK, 'military')
    add('giant_statue', '', statue, 'stone', 'redstone_block', 'crypt')
    add('golden_idol', '', statue, 'yellow_terracotta', 'sea_lantern', 'supply')
    add('old_mine', '', mine, 14, 'supply')
    add('deep_mine', '', mine, 22, 'crypt')
    add('wheat_greenhouse', '', greenhouse, 10, 12, 'dead_bush', 'food')
    add('mushroom_greenhouse', '', greenhouse, 9, 9, 'brown_mushroom', 'medical')
    add('empty_pool', '', pool, 10, 14, 'supply')
    add('stone_circle', '', circle, 7, 10, 'mossy_cobblestone', 'crypt')
    add('black_circle', '', circle, 6, 8, 'blackstone', 'crypt')
    add('colosseum', '', colosseum, 11, 'sandstone', 'military')
    add('fight_pit', '', colosseum, 8, 'deepslate_bricks', 'supply')
    add('radio_mast', '', antenna, 20, 'military')
    add('phone_mast', '', antenna, 14, 'supply')
    add('satellite_dish', '', dish, 7, 'lab')
    add('meteor_site', '', crater, 9, 'magma_block', 'lab')
    add('amethyst_meteor', '', crater, 7, 'amethyst_block', 'crypt')
    add('flesh_nest', '', nest, 7, 'red_mushroom_block', 'camp')
    add('bone_nest', '', nest, 9, 'bone_block', 'crypt')
    add('parking_lot', '', parking, 4, ['red_concrete', 'blue_concrete', 'white_concrete'], 'supply')
    add('army_motor_pool', '', parking, 3, ['green_terracotta'], 'military')
    add('playground', '', playground, 'red_concrete', 'food')
    add('broken_aqueduct', '', aqueduct, 5, STONE, 'camp')
    add('plaza_fountain', '', fountain, 'smooth_stone', 'supply')
    add('motel', '', motel, 4, WHITE, 'camp')
    add('old_cinema', '', cinema, 14, 'food')
    add('grain_silos', '', silos, 3, 10, 'white_terracotta', 'food')
    add('fuel_tanks', '', silos, 2, 8, 'iron_block', 'military')
    add('broken_bridge', '', bridge, 25, STONE, 'camp')
    add('castle_keep', '', keep, 5, STONE, 'military')
    add('black_keep', '', keep, 4, BLACK, 'crypt')
    add('obelisk', '', obelisk, 18, 'polished_blackstone', 'shroomlight', 'crypt')
    add('white_monument', '', obelisk, 14, 'smooth_quartz', 'sea_lantern', 'supply')
    add('tower_crane', '', crane, 18, 'yellow_concrete', 'supply')
    # sword schools, two buildings for every technique
    for style, (a, c) in enumerate([('dojo_wind', 'arena_wind'), ('dojo_lightning', 'peak_lightning'), ('peak_sky', 'dojo_sky'),
                                    ('arena_wave', 'peak_wave'), ('peak_guard', 'arena_guard')]):
        for name in (a, c):
            if name.startswith('dojo'):
                add(name, '', dojo, style, ['dark_prismarine', 'red_nether_bricks', 'purpur_block', 'dark_oak_planks', 'blackstone'][style])
            elif name.startswith('arena'):
                add(name, '', arena_school, style, ['smooth_stone', 'sandstone', 'smooth_quartz', 'prismarine_bricks', 'deepslate_tiles'][style])
            else:
                add(name, '', mountain_school, style, ['mossy_cobblestone', 'basalt', 'diorite', 'tuff', 'cobbled_deepslate'][style])
    return out


def write_json(path, value):
    with open(path, 'w') as out:
        json.dump(value, out, indent=1)


def main():
    entries, names = [], []
    for name, build, args in designs():
        b = Build(name)
        build(b, *args)
        size = b.save(name)
        assert max(size) <= 48, (name, size)
        names.append(name)
        write_json(f'{DATA}/worldgen/template_pool/{name}.json', {'fallback': 'minecraft:empty', 'elements': [{'weight': 1, 'element': {
            'element_type': 'minecraft:single_pool_element', 'location': M + name, 'projection': 'rigid', 'processors': 'minecraft:empty'}}]})
        write_json(f'{DATA}/worldgen/structure/{name}.json', {
            'type': 'minecraft:jigsaw', 'biomes': '#zombiecraftj:has_structure', 'step': 'surface_structures', 'terrain_adaptation': 'beard_thin',
            'start_pool': M + name, 'size': 1, 'start_height': {'absolute': 0}, 'project_start_to_heightmap': 'WORLD_SURFACE_WG',
            'max_distance_from_center': 80, 'use_expansion_hack': False, 'spawn_overrides': {}})
        entries.append({'structure': M + name, 'weight': 2 if name.startswith(('dojo', 'arena_', 'peak_')) else 1})
    write_json(f'{DATA}/worldgen/structure_set/more.json', {
        'placement': {'type': 'minecraft:random_spread', 'spacing': 11, 'separation': 5, 'salt': 552021774}, 'structures': entries})
    print(len(names), 'structures')
    return names


if __name__ == '__main__':
    main()
