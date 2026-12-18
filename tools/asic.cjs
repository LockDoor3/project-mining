// ASIC Rock's block model and hand-drawn, 1 pixel per block-model unit textures.
const fs = require('node:fs');
const path = require('node:path');
const zlib = require('node:zlib');

// Run from the project directory, like tools/assets.cjs.
const root = 'src/main/resources';
const mod = 'project_mining';
const assets = 'assets/' + mod;
const block = 'asic_rock';
const modelPath = assets + '/models/block/';
const texPath = assets + '/textures/block/';

function write(file, value) {
    const target = path.join(root, file);
    fs.mkdirSync(path.dirname(target), {recursive: true});
    fs.writeFileSync(target, Buffer.isBuffer(value) ? value : JSON.stringify(value, null, 2) + '\n');
}

function uint(n) {
    const bytes = Buffer.alloc(4);
    bytes.writeUInt32BE(n >>> 0);
    return bytes;
}

function pngChunk(type, payload) {
    const bytes = Buffer.concat([Buffer.from(type), payload]);
    let crc = ~0;
    for (const byte of bytes) {
        crc ^= byte;
        for (let bit = 0; bit < 8; bit++) {
            crc = (crc >>> 1) ^ ((crc & 1) ? 0xedb88320 : 0);
        }
    }
    return Buffer.concat([uint(payload.length), bytes, uint(~crc)]);
}

const atlasSize = 64;
const stride = atlasSize * 3 + 1;
const pixels = Buffer.alloc(atlasSize * stride);

function tile(index, width, height, paint) {
    const left = index % 4 * 16;
    const top = Math.floor(index / 4) * 16;
    // Extend tile edges into unused pixels to keep mipmaps clean.
    for (let y = 0; y < 16; y++) {
        for (let x = 0; x < 16; x++) {
            const rgb = paint(Math.min(x, width - 1), Math.min(y, height - 1));
            const offset = (top + y) * stride + 1 + (left + x) * 3;
            pixels.writeUIntBE(rgb, offset, 3);
        }
    }
}

const metal = 0x45535e;
const bright = 0x72818a;
const shadow = 0x252f37;
const seam = 0x151d22;
const brass = 0xb18960;
const darkBrass = 0x694e37;
const inset = 0x28343c;

function screw(x, y, width, height) {
    return (x === 1 || x === width - 2) && (y === 1 || y === height - 2);
}

function steel(x, y) {
    return (x + 2 * y) % 7 === 0 ? 0x495761 : metal;
}

const tiles = {
    side: 0, top: 1, front: 2, rear: 3, fan: 4, feet: 5, socket: 6,
    off: 7, standby: 8, mining: 9, rail: 10, bottom: 11,
};

tile(tiles.side, 14, 14, (x, y) => {
    const along = Math.min(x, 13 - x);
    if (y === 0 || y === 13) return y === 0 ? bright : shadow;
    if (screw(x, y, 14, 14)) return bright;
    if ((y === 2 || y === 11) && along > 1) return y === 2 ? brass : darkBrass;
    if (along > 2 && y >= 4 && y <= 9) {
        return y % 2 === 0 ? 0x151e26 : 0x52636c;
    }
    return steel(x, y);
});

tile(tiles.top, 14, 14, (x, y) => {
    const edge = Math.min(x, 13 - x, y, 13 - y);
    const edgeX = Math.min(x, 13 - x);
    if (edge === 0) return shadow;
    if (screw(x, y, 14, 14)) return 0x9ca7ac;
    if (edgeX === 2) return brass;
    if (edgeX === 3) return darkBrass;
    const mark = ['..##..', '.####.', '##..##', '##..##', '.####.', '..##..'];
    if (mark[y - 4]?.[x - 4] === '#') return 0x52616a;
    return steel(x, y);
});

tile(tiles.front, 14, 14, (x, y) => {
    if (y === 0) return bright;
    if (y === 1) return x >= 4 && x <= 9 ? brass : darkBrass;
    if (x === 0 || x === 13 || y === 13) return shadow;
    if (y >= 11) return x % 2 === 0 ? shadow : inset;
    return 0x35434d;
});

tile(tiles.rear, 14, 14, (x, y) => {
    const along = Math.min(x, 13 - x);
    if (screw(x, y, 14, 14)) return bright;
    if (y === 0 || y === 13) return y === 0 ? bright : shadow;
    if (along === 0) return shadow;
    if (along > 1 && ((y >= 3 && y <= 5) || (y >= 8 && y <= 10))) {
        return along % 2 === 0 ? seam : 0x52616a;
    }
    return steel(x, y);
});

const fanPattern = [
    'SkkkkS',
    'kLkkLk',
    'kkkkkk',
    'kkkkkk',
    'kLkkLk',
    'SkkkkS',
];
const fanPalette = {
    S: 0x779096, k: 0x161f27, L: 0x657783, d: 0x40515d,
    H: 0xa2adb2, h: 0x536670,
};
tile(tiles.fan, 6, 8, (x, y) => {
    if (y === 0 || y === 7) return y === 0 ? 0x52636c : 0x151e25;
    return fanPalette[fanPattern[y - 1][x]];
});

tile(tiles.socket, 6, 6, (x, y) => {
    const edge = Math.min(x, 5 - x, y, 5 - y);
    if (edge === 0) return x === 0 || y === 0 ? 0x5b6b73 : 0x242f35;
    if (edge === 1) return x === 1 || y === 1 ? 0x44d99c : 0x167756;
    return 0x101b20;
});

tile(tiles.feet, 2, 1, () => 0x283239);
tile(tiles.rail, 2, 2, (x, y) => y === 0 ? bright : metal);
tile(tiles.bottom, 14, 14, (x, y) => screw(x, y, 14, 14) ? bright : shadow);
for (const [index, color] of [[tiles.off, 0x6d4243], [tiles.standby, 0xd69539], [tiles.mining, 0x47d988]]) {
    tile(index, 4, 1, (x) => x === 0 || x === 3 ? seam : color);
}

write(texPath + block + '.png', Buffer.concat([
    Buffer.from('89504e470d0a1a0a', 'hex'),
    pngChunk('IHDR', Buffer.concat([uint(atlasSize), uint(atlasSize), Buffer.from([8, 2, 0, 0, 0])])),
    pngChunk('IDAT', zlib.deflateSync(pixels)),
    pngChunk('IEND', Buffer.alloc(0)),
]));

function cuboid(from, to, fallbackTile, faces = {}) {
    const [dx, dy, dz] = to.map((value, i) => value - from[i]);
    const uv = {};
    for (const [side, width, height] of [
        ['north', dx, dy], ['south', dx, dy], ['east', dz, dy],
        ['west', dz, dy], ['up', dx, dz], ['down', dx, dz],
    ]) {
        const index = faces[side] ?? fallbackTile;
        const x = index % 4 * 4;
        const y = Math.floor(index / 4) * 4;
        uv[side] = {texture: '#skin', uv: [x, y, x + width / 4, y + height / 4]};
    }
    return {from, to, faces: uv};
}

const variants = {};
for (const [led, light] of [tiles.off, tiles.standby, tiles.mining].entries()) {
    const parts = [
        cuboid([1, 1, 1], [15, 15, 15], tiles.side,
            {north: tiles.front, south: tiles.rear, up: tiles.top, down: tiles.bottom}),
        cuboid([1, 0, 1], [3, 1, 15], tiles.feet),
        cuboid([13, 0, 1], [15, 1, 15], tiles.feet),
        cuboid([1, 15, 1], [3, 16, 15], tiles.rail),
        cuboid([13, 15, 1], [15, 16, 15], tiles.rail),
        cuboid([2, 4, 0], [8, 12, 1], tiles.feet, {north: tiles.fan}),
        cuboid([8, 4, 0], [14, 12, 1], tiles.feet, {north: tiles.fan}),
        cuboid([6, 2, 0], [10, 3, 1], tiles.feet, {north: light}),
        cuboid([5, 5, 15], [11, 11, 16], tiles.feet, {south: tiles.socket}),
    ];
    parts[0].faces.south={texture:'#basicRear',uv:[4,12,7.5,15.5]};
    parts[parts.length-1].faces.south={texture:'#socket',uv:[5,5,11,11]};
    const texture = mod + ':block/' + block;
    write(modelPath + block + led + '.json', {
        parent: 'minecraft:block/block',
        textures: {skin: texture, particle: texture, socket:'mekanism:block/sps_port', basicRear:'project_mining:block/basic_mining_rig'},
        elements: parts,
    });
    for (const [i, facing] of ['north', 'east', 'south', 'west'].entries()) {
        variants['facing=' + facing + ',led=' + led] = {model: texture + led, y: 90 * i};
    }
}
write(assets + '/blockstates/' + block + '.json', {variants});
write(assets + '/models/item/' + block + '.json', {parent: mod + ':block/' + block + '0'});

const copiedTags = ['UpgradeInput', 'UpgradeOutput', 'Install', 'Items', 'Public', 'Owner', 'OwnerName', 'To', 'Name', 'Energy', 'Serial',
    'Seq', 'Work', 'Paused', 'Remainders', 'Ticks', 'Coin', 'Mode', 'On'];
write('data/' + mod + '/loot_tables/blocks/' + block + '.json', {
    type: 'minecraft:block',
    pools: [{
        rolls: 1,
        entries: [{
            type: 'minecraft:item',
            name: mod + ':' + block,
            functions: [{
                function: 'minecraft:copy_nbt',
                source: 'block_entity',
                ops: copiedTags.map(source => ({source, target: 'BlockEntityTag.' + source, op: 'replace'})),
            }],
        }],
    }],
});

const pickaxeTag = 'data/minecraft/tags/blocks/mineable/pickaxe.json';
const mineable = JSON.parse(fs.readFileSync(path.join(root, pickaxeTag), 'utf8'));
if (!mineable.values.includes(mod + ':' + block)) {
    mineable.values.push(mod + ':' + block);
    write(pickaxeTag, mineable);
}
