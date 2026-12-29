/*
 * Wand of Variance: a tiny pixel-art engine shared by every branding page.
 *
 * Art is drawn on small canvases (1 canvas pixel = 1 art pixel) and scaled up
 * with nearest-neighbour sampling, so every output image stays crisp.
 * Everything is deterministic: random scenery uses a seeded generator.
 */
(function (global) {
  'use strict';

  // ---------------------------------------------------------------- palette
  const C = {
    ink: '#1a0b1b',        // outlines

    // Plum: panels, headers, badges, the night sky behind the wall.
    p0: '#1d0c1f',
    p1: '#2a112b',
    p2: '#3a173b',
    p3: '#4b1e4b',
    p4: '#5e285d',
    p5: '#733471',
    p6: '#8c4688',
    p7: '#ab62a3',
    p8: '#cf91c6',

    white: '#ffffff',
    mist: '#f3eaf6',       // text
    mistDim: '#d3c0d8',
    mistDark: '#a88fb0',
    pink: '#f5b9ec',       // captions

    // The light in the wand.
    glow: '#f6ec5c',
    glowLight: '#fdffb8',
    glowDark: '#d3bd2b',
    glowDeep: '#8c741b',

    // The wand's head.
    silver: '#b9c9c9',
    silverLight: '#e8f0f0',
    silverDark: '#6f9696',
    silverDeep: '#46615f',

    // The wand's handle.
    wood: '#7a4540',
    woodLight: '#a86a5c',
    woodDark: '#4b2829',
    woodDeep: '#2b1517',

    // Building blocks.
    s0: '#3f3f48',
    s1: '#55555f',
    s2: '#6c6c76',
    s3: '#84848d',
    s4: '#9c9ca4',
    s5: '#b6b6bd',
    moss: '#6f9a3c',
    mossLight: '#94c054',
    mossDark: '#4a6e2c',
    clay: '#a55a45',
    clayLight: '#c67a5e',
    clayDark: '#7b3d31',
  };

  // ----------------------------------------------------------------- random
  function rng(seed) {
    let a = seed >>> 0;
    return function () {
      a = (a + 0x6d2b79f5) >>> 0;
      let t = a;
      t = Math.imul(t ^ (t >>> 15), t | 1);
      t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
      return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
    };
  }

  // ---------------------------------------------------------------- canvas
  function canvas(w, h) {
    const c = document.createElement('canvas');
    c.width = w;
    c.height = h;
    const ctx = c.getContext('2d');
    ctx.imageSmoothingEnabled = false;
    return c;
  }

  function px(ctx, x, y, color) {
    if (!color) return;
    ctx.fillStyle = color;
    ctx.fillRect(x, y, 1, 1);
  }

  function rect(ctx, x, y, w, h, color) {
    ctx.fillStyle = color;
    ctx.fillRect(x, y, w, h);
  }

  /** Nearest-neighbour upscale of an art canvas into a new canvas. */
  function scaled(src, s) {
    const c = canvas(src.width * s, src.height * s);
    const ctx = c.getContext('2d');
    ctx.imageSmoothingEnabled = false;
    ctx.drawImage(src, 0, 0, c.width, c.height);
    return c;
  }

  /** Shades a hex colour by factor `f` (below 1 darkens, above 1 lightens). */
  function shade(hex, f) {
    return '#' + [0, 2, 4].map((i) => Math.max(0, Math.min(255,
      Math.round(parseInt(hex.slice(1 + i, 3 + i), 16) * f))).toString(16).padStart(2, '0')).join('');
  }

  /** Mixes `t` (0..1) of colour `b` into colour `a`. */
  function mix(a, b, t) {
    return '#' + [1, 3, 5].map((i) => Math.round(parseInt(a.slice(i, i + 2), 16) * (1 - t) + parseInt(b.slice(i, i + 2), 16) * t).toString(16).padStart(2, '0')).join('');
  }

  // ------------------------------------------------------------- dithering
  const BAYER4 = [
    [0, 8, 2, 10],
    [12, 4, 14, 6],
    [3, 11, 1, 9],
    [15, 7, 13, 5],
  ];

  /** Picks between two colours using an ordered dither (t in 0..1). */
  function dither(x, y, t, a, b) {
    return (BAYER4[y & 3][x & 3] + 0.5) / 16 < t ? b : a;
  }

  /** Vertical gradient through `stops` (array of colours) with ordered dithering. */
  function vGradient(ctx, x0, y0, w, h, stops) {
    const n = stops.length - 1;
    for (let y = 0; y < h; y++) {
      const f = (y / Math.max(1, h - 1)) * n;
      const i = Math.min(n - 1, Math.floor(f));
      const t = f - i;
      for (let x = 0; x < w; x++) {
        px(ctx, x0 + x, y0 + y, dither(x0 + x, y0 + y, t, stops[i], stops[i + 1]));
      }
    }
  }

  /** Soft circular glow made of dithered rings, drawn only where `mask` allows. */
  function glow(ctx, cx, cy, radius, colors, mask, squash = 1) {
    const n = colors.length;
    for (let y = Math.floor(cy - radius); y <= cy + radius; y++) {
      for (let x = Math.floor(cx - radius); x <= cx + radius; x++) {
        if (mask && !mask(x, y)) continue;
        const d = Math.hypot(x + 0.5 - cx, (y + 0.5 - cy) / squash) / radius;
        if (d >= 1) continue;
        const f = (1 - d) * n; // 0 at the rim, n at the centre
        const i = Math.floor(f);
        const t = f - i;
        if (i === 0) {
          if ((BAYER4[y & 3][x & 3] + 0.5) / 16 < t) px(ctx, x, y, colors[0]);
        } else {
          px(ctx, x, y, dither(x, y, t, colors[i - 1], colors[Math.min(i, n - 1)]));
        }
      }
    }
  }

  // ---------------------------------------------------------------- sprites
  /**
   * A sprite from an ASCII map. `.` and space are transparent; every other
   * character is looked up in `pal`.
   */
  function sprite(rows, pal) {
    const w = rows[0].length;
    rows.forEach((r, i) => {
      if (r.length !== w) throw new Error(`sprite row ${i} is ${r.length} wide, expected ${w}`);
      [...r].forEach((ch) => {
        if (ch !== '.' && ch !== ' ' && !(ch in pal)) throw new Error(`no colour for '${ch}'`);
      });
    });
    const data = rows.map((r) => [...r].map((ch) => (ch === '.' || ch === ' ' ? null : pal[ch])));
    return { w, h: rows.length, data };
  }

  /**
   * A shaded sprite from an inside-test: pixels touching the outside on the top
   * or left get the light shade, on the bottom or right the dark shade, and a
   * one-pixel outline is added around the shape (so the sprite grows by 2).
   */
  function bevel(w, h, inside, col) {
    const ins = (x, y) => x >= 0 && y >= 0 && x < w && y < h && inside(x, y);
    const data = [];
    for (let y = -1; y <= h; y++) {
      const row = [];
      for (let x = -1; x <= w; x++) {
        let c = null;
        if (ins(x, y)) {
          if (!ins(x, y - 1) || !ins(x - 1, y)) c = col.light || col.fill;
          else if (!ins(x, y + 1) || !ins(x + 1, y)) c = col.dark || col.fill;
          else c = col.fill;
          if (col.paint) c = col.paint(x, y, c) || c;
        } else if (col.outline && (ins(x - 1, y) || ins(x + 1, y) || ins(x, y - 1) || ins(x, y + 1))) {
          c = col.outline;
        }
        row.push(c);
      }
      data.push(row);
    }
    return { w: w + 2, h: h + 2, data };
  }

  /** Shaded sprite from a mask drawn with `#` (inside) and `.` (outside). */
  function mask(rows, col) {
    const w = rows[0].length;
    return bevel(w, rows.length, (x, y) => rows[y][x] === '#', col);
  }

  function draw(ctx, spr, x, y, opts = {}) {
    for (let j = 0; j < spr.h; j++) {
      for (let i = 0; i < spr.w; i++) {
        const c = spr.data[j][opts.flip ? spr.w - 1 - i : i];
        if (c) px(ctx, x + i, y + j, opts.tint || c);
      }
    }
  }

  /** Stacks sprites into one: each part is [sprite, x, y]; later parts sit on top. */
  function compose(w, h, parts) {
    const data = Array.from({ length: h }, () => Array(w).fill(null));
    parts.forEach(([spr, ox, oy]) => spr.data.forEach((row, j) => row.forEach((c, i) => {
      const X = ox + i, Y = oy + j;
      if (c && X >= 0 && Y >= 0 && X < w && Y < h) data[Y][X] = c;
    })));
    return { w, h, data };
  }

  /** Adds a one-pixel outline around every opaque pixel (the sprite grows by 2). */
  function outline(spr, color = C.ink) {
    const at = (x, y) => (x >= 0 && y >= 0 && x < spr.w && y < spr.h ? spr.data[y][x] : null);
    const data = [];
    for (let y = -1; y <= spr.h; y++) {
      const row = [];
      for (let x = -1; x <= spr.w; x++) {
        const c = at(x, y);
        row.push(c || (at(x - 1, y) || at(x + 1, y) || at(x, y - 1) || at(x, y + 1) ? color : null));
      }
      data.push(row);
    }
    return { w: spr.w + 2, h: spr.h + 2, data };
  }

  /** Draws a sprite onto its own canvas, scaled by `s`. */
  function spriteCanvas(spr, s) {
    const c = canvas(spr.w, spr.h);
    draw(c.getContext('2d'), spr, 0, 0);
    return scaled(c, s);
  }

  // ------------------------------------------------------------- textures
  /** The mod's own textures, relative to the pages in branding/src. */
  const TEX = '../../common/src/main/resources/assets/wandofvariance/textures/';

  /**
   * Loads one of the mod's textures (e.g. 'item/wand_of_variance') as a sprite.
   * Needs Chromium started with --allow-file-access-from-files (render.js does).
   */
  function texture(name) {
    return new Promise((resolve, reject) => {
      const img = new Image();
      img.onload = () => {
        const c = canvas(img.width, img.height);
        const ctx = c.getContext('2d');
        ctx.drawImage(img, 0, 0);
        const d = ctx.getImageData(0, 0, img.width, img.height).data;
        const data = [];
        for (let y = 0; y < img.height; y++) {
          const row = [];
          for (let x = 0; x < img.width; x++) {
            const i = (y * img.width + x) * 4;
            row.push(d[i + 3] < 128 ? null : '#' + [d[i], d[i + 1], d[i + 2]].map((v) => v.toString(16).padStart(2, '0')).join(''));
          }
          data.push(row);
        }
        resolve({ w: img.width, h: img.height, data });
      };
      img.onerror = () => reject(new Error('missing texture ' + name));
      img.src = TEX + name + '.png';
    });
  }

  /** Loads several textures at once: resolves to { name: sprite }. */
  function textures(names) {
    return Promise.all(names.map(texture)).then((list) => Object.fromEntries(names.map((n, i) => [n, list[i]])));
  }

  // -------------------------------------------------------- sprite library
  const S = {};

  /**
   * A sprite from an ASCII map of materials: each character names a material
   * ({ fill, light, dark }). Pixels on the top or left edge of the shape get the
   * light shade, on the bottom or right edge the dark shade, and the shape gets
   * a one-pixel outline (so the sprite grows by 2). `flat` lists characters that
   * keep their fill colour wherever they are (for hand-placed details).
   */
  function shaded(rows, mats, opts = {}) {
    const h = rows.length, w = rows[0].length;
    rows.forEach((r, i) => { if (r.length !== w) throw new Error(`row ${i} is ${r.length} wide, expected ${w}`); });
    const at = (x, y) => (x >= 0 && y >= 0 && x < w && y < h && rows[y][x] !== '.' ? rows[y][x] : null);
    const flat = opts.flat || '';
    const data = [];
    for (let y = -1; y <= h; y++) {
      const row = [];
      for (let x = -1; x <= w; x++) {
        const ch = at(x, y);
        let c = null;
        if (ch) {
          const m = mats[ch];
          if (!m) throw new Error(`no material for '${ch}'`);
          if (flat.includes(ch)) c = m.fill;
          else if (!at(x, y - 1) || !at(x - 1, y)) c = m.light || m.fill;
          else if (!at(x, y + 1) || !at(x + 1, y)) c = m.dark || m.fill;
          else c = m.fill;
        } else if (at(x - 1, y) || at(x + 1, y) || at(x, y - 1) || at(x, y + 1)) {
          c = opts.outline === undefined ? C.ink : opts.outline;
        }
        row.push(c);
      }
      data.push(row);
    }
    return { w: w + 2, h: h + 2, data };
  }

  // ------------------------------------------------------- lit 3D shapes
  /*
   * For the mod icon: each part is a rounded solid seen from above (spheres,
   * rods, bevelled plates). Where parts overlap, the one standing taller wins;
   * each pixel is lit from the top left and takes its colour from its
   * material's ramp.
   */

  /** Height and surface normal of a sphere at point (X, Y), or null outside it. */
  function dome(X, Y, cx, cy, r) {
    const dx = X - cx, dy = Y - cy, d2 = dx * dx + dy * dy;
    if (d2 > r * r) return null;
    const z = Math.sqrt(r * r - d2);
    return { z, nx: dx / r, ny: dy / r, nz: z / r };
  }

  /** The point of segment a-b nearest to (X, Y), and how far along it lies (0..1). */
  function nearest(X, Y, ax, ay, bx, by) {
    const dx = bx - ax, dy = by - ay;
    const t = Math.max(0, Math.min(1, ((X - ax) * dx + (Y - ay) * dy) / (dx * dx + dy * dy || 1)));
    return [ax + t * dx, ay + t * dy, t];
  }

  /** A rod from a to b; with `square`, its ends are cut off flat instead of rounded. */
  function rod(ax, ay, bx, by, r, square = false) {
    return (X, Y) => {
      const [cx, cy, t] = nearest(X, Y, ax, ay, bx, by);
      if (square && (t <= 0 || t >= 1)) return null;
      return dome(X, Y, cx, cy, r);
    };
  }

  // Light from the top left, a little in front.
  const SUN = (() => { const v = [-0.62, -0.72, 0.78], m = Math.hypot(...v); return v.map((k) => k / m); })();

  // Colour ramps, brightest first: [lowest brightness for this colour, colour].
  const RAMPS = {
    silver: [[0.9, C.white], [0.62, C.silverLight], [0.2, C.silver], [-0.25, C.silverDark], [-9, C.silverDeep]],
    wood: [[0.82, C.woodLight], [0.25, C.wood], [-0.25, C.woodDark], [-9, C.woodDeep]],
    glow: [[0.86, C.white], [0.5, C.glowLight], [-0.05, C.glow], [-0.5, C.glowDark], [-9, C.glowDeep]],
  };

  /**
   * Renders parts ({ mat, z, group, at, paint? }) into a w×h sprite. `at(X, Y)`
   * gives a part's height and normal there; `z` raises the whole part; `paint`
   * can shift the ramp step (or return a colour) per pixel. A part tucked under
   * another is shaded where they meet. Returns the sprite, plus `cell` (what is
   * on top at each pixel) for touching up.
   */
  function solids(W, H, parts) {
    const cell = Array.from({ length: H }, () => Array(W).fill(null));
    for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) {
      let top = null;
      parts.forEach((p) => {
        const h = p.at(x + 0.5, y + 0.5);
        if (h && (!top || h.z + (p.z || 0) > top.z)) top = { ...h, z: h.z + (p.z || 0), p };
      });
      if (!top) continue;
      const ramp = RAMPS[top.p.mat];
      const b = top.nx * SUN[0] + top.ny * SUN[1] + top.nz * SUN[2];
      let k = ramp.findIndex(([min]) => b >= min);
      if (top.p.paint) k = top.p.paint(x, y, k, ramp) ?? k;
      cell[y][x] = { k, z: top.z, mat: top.p.mat, group: top.p.group };
    }
    const data = cell.map((row, y) => row.map((c, x) => {
      if (!c) return null;
      if (typeof c.k === 'string') return c.k;
      const over = (dx, dy) => { const n = cell[y + dy] && cell[y + dy][x + dx]; return n && n.group !== c.group && n.z > c.z + 0.3; };
      const ramp = RAMPS[c.mat];
      const k = c.k + (over(-1, 0) || over(0, -1) ? 2 : over(1, 0) || over(0, 1) ? 1 : 0);
      return ramp[Math.min(ramp.length - 1, k)][1];
    }));
    return { w: W, h: H, data, cell };
  }

  // Four-pointed twinkle star.
  S.star = () => mask([
    '....#....',
    '....#....',
    '...###...',
    '..#####..',
    '#########',
    '..#####..',
    '...###...',
    '....#....',
    '....#....',
  ], { fill: C.glow, light: C.glowLight, dark: C.glowDark, outline: C.ink });

  /**
   * The wand, lit from the top left, in an n×n box (32 by default; outlined, so
   * the sprite is 2 larger): a dark wooden handle rising to the top right, a
   * silver crescent lined with light, and the spark it holds.
   */
  S.wand = (opts = {}) => {
    const n = 32, cx = 21.6, cy = 10.4, R = 7.7, mid = Math.PI * 0.75, span = 1.62;
    const arc = (r, thick) => (X, Y) => {
      let a = Math.atan2(Y - cy, X - cx) - mid;
      a = Math.atan2(Math.sin(a), Math.cos(a));
      const t = Math.max(-span, Math.min(span, a));
      return dome(X, Y, cx + r * Math.cos(mid + t), cy + r * Math.sin(mid + t), thick(Math.abs(t) / span));
    };
    const parts = [
      { mat: 'wood', group: 'handle', z: 0, at: rod(5.4, 26.6, 15.4, 16.6, 1.75) },
      { mat: 'silver', group: 'pommel', z: 1, at: (X, Y) => dome(X, Y, 5.3, 26.7, 2.5) },
      { mat: 'silver', group: 'ring', z: 1, at: rod(12.2, 19.8, 13.4, 18.6, 2.3, true) },
      { mat: 'silver', group: 'head', z: 2, at: arc(R, (t) => 2.5 - 1.5 * t * t) },
      { mat: 'glow', group: 'head', z: 3.2, at: arc(R - 2, (t) => 1.1 - 0.5 * t) },
    ];
    if (opts.spark !== false) parts.push({ mat: 'glow', group: 'spark', z: 4, at: (X, Y) => dome(X, Y + (opts.lift || 0), cx + 0.9, cy - 0.9, 2.6) });
    return outline(solids(n, n, parts));
  };

  /** A four-pointed twinkle, `r` pixels from the centre to each point. */
  S.twinkle = (r = 2, core = C.white, mid = C.glowLight, tip = C.glow) => {
    const n = r * 2 + 1;
    const data = Array.from({ length: n }, (_, y) => Array.from({ length: n }, (__, x) => {
      const dx = Math.abs(x - r), dy = Math.abs(y - r);
      if (dx && dy) return dx === 1 && dy === 1 && r > 2 ? mid : null;
      const d = dx + dy;
      return d === 0 ? core : d < r ? mid : tip;
    }));
    return { w: n, h: n, data };
  };

  // --------------------------------------------------------------- blocks
  /**
   * An 8×8 building block, drawn from scratch. `seed` varies the details, so
   * two mossy blocks don't look the same.
   */
  const BLOCKS = {
    bricks: () => brickwork(C.s3, C.s4, C.s2, C.s1),
    cracked: (rand) => {
      const b = brickwork(C.s3, C.s4, C.s2, C.s1);
      let x = 1 + Math.floor(rand() * 5), y = 0;
      while (y < 8) {
        b[y][x] = C.s0;
        if (rand() < 0.55) x = Math.max(0, Math.min(7, x + (rand() < 0.5 ? 1 : -1))); else y++;
      }
      return b;
    },
    mossy: (rand) => {
      const b = brickwork(C.s3, C.s4, C.s2, C.s1);
      const spots = [[Math.floor(rand() * 4), 0], [4 + Math.floor(rand() * 3), 6], [Math.floor(rand() * 7), 3]];
      for (let y = 0; y < 8; y++) for (let x = 0; x < 8; x++) {
        const d = Math.min(...spots.map(([a, c]) => Math.hypot(x - a, (y - c) * 1.1)));
        if (d < 1.3 + rand() * 1.4) b[y][x] = d < 0.8 ? C.mossLight : rand() < 0.35 ? C.mossDark : C.moss;
      }
      return b;
    },
    cobble: () => pattern([
      'dllmdmld',
      'dlmmddmm',
      'ddmddlld',
      'lldddlmm',
      'lmmdldmd',
      'dmdllmdl',
      'ddlmmmdl',
      'mddmmddm',
    ], { l: C.s4, m: C.s2, d: C.s1 }),
    andesite: (rand) => grid((x, y) => (y === 0 || x === 0 ? C.s5 : y === 7 || x === 7 ? C.s3 : rand() < 0.2 ? C.s3 : rand() < 0.2 ? C.s5 : C.s4)),
    chiseled: () => pattern([
      'llllllld',
      'lmmmmmmd',
      'lmddddld',
      'lmdmmdld',
      'lmdmmdld',
      'lmdllllm',
      'lmmmmmmd',
      'dddddddd',
    ], { l: C.s4, m: C.s3, d: C.s1 }),
    clay: () => brickwork(C.clay, C.clayLight, C.clayDark, '#5a2c28'),
  };
  function grid(f) {
    return Array.from({ length: 8 }, (_, y) => Array.from({ length: 8 }, (__, x) => f(x, y)));
  }
  function pattern(rows, pal) {
    return grid((x, y) => pal[rows[y][x]]);
  }
  /** Two courses of bricks: a full one on top, and one shifted by half a brick below it. */
  function brickwork(fill, light, dark, mortar) {
    return grid((x, y) => {
      const row = y % 4, col = (x + (y < 4 ? 0 : 4)) % 8;
      if (row === 3 || col === 7) return mortar;
      if (row === 0 || col === 0) return light;
      return row === 2 || col === 6 ? dark : fill;
    });
  }
  function block(kind, seed = 1) {
    return { w: 8, h: 8, data: BLOCKS[kind](rng(seed)) };
  }
  /** What the wand turns plain bricks into, in the pictures. */
  const MIX = ['mossy', 'cracked', 'cobble', 'andesite', 'chiseled'];
  /** A block from the mix that differs from its neighbours to the left and above. */
  function mixed(rand, left, above) {
    const options = MIX.filter((k) => k !== left && k !== above);
    return options[Math.floor(rand() * options.length)];
  }

  /** The three ingredients: a nether star, a piece of netherite scrap and a stick. */
  S.netherStar = () => sprite([
    '.......o.......',
    '......owo......',
    '......owo......',
    '.....owwbo.....',
    '.....owwbo.....',
    '..oooowwboooo..',
    '.owwwwwcwwwbbo.',
    'owwwwwcwcwwwbbo',
    '.obbwwwcwwbbbo.',
    '..oooowwboooo..',
    '.....owwbo.....',
    '.....owbbo.....',
    '......obo......',
    '......obo......',
    '.......o.......',
  ], { o: C.ink, w: C.white, b: '#c8d6e6', c: '#fff3a6' });

  S.netheriteScrap = () => shaded([
    '....aaaa.....',
    '..aaaabbba...',
    '.aabbbbccbba.',
    'aabbccbbbbbba',
    'abbbbbbccbbba',
    'abccbbbbbbca.',
    '.abbbbccbbba.',
    '..aabbbbbaa..',
    '....aaaba....',
  ], {
    a: { fill: '#5b4348', light: '#8f7175', dark: '#38272c' },
    b: { fill: '#6e5358', light: '#8f7175', dark: '#46323a' },
    c: { fill: '#9a7d74' },
  });

  S.stick = () => sprite([
    '..........oo',
    '.........olo',
    '........olwo',
    '.......olwo.',
    '......olwo..',
    '.....olwo...',
    '....olwo....',
    '...olwo.....',
    '..olwo......',
    '.olwo.......',
    'olwo........',
    'oo..........',
  ], { o: C.ink, l: C.woodLight, w: C.wood });

  /** A shield with a tick, for the versions that keep getting updates. */
  S.shield = () => sprite([
    '.oooooooooooo.',
    'ollllllllllllo',
    'olggggggggggdo',
    'olggggggggkgdo',
    'olgggggggkkgdo',
    'olgkgggggkggdo',
    'olgkkgggkkggdo',
    'olggkkgkkgggdo',
    '.olggkkkgggdo.',
    '.olgggkggggdo.',
    '..olgggggddo..',
    '...olgggddo...',
    '....oldddo....',
    '.....oooo.....',
  ], { o: C.ink, l: C.glowLight, g: C.glow, d: C.glowDark, k: C.p2 });

  /** A crafting table: a grid on top, a saw and a hammer hanging on the front. */
  S.craftingTable = () => sprite([
    'oooooooooooooooo',
    'oTtTtTtTTtTtTtTo',
    'otDtttDttttDtttO',
    'oTDDDDDDDDDDDDTo',
    'otttDtttDtttDtto',
    'oDDDDDDDDDDDDDDo',
    'oWwwwwwwWwwwwwwo',
    'oWwsswwwWwwhhwwo',
    'oWwsSswwWwwhHwwo',
    'oWwwsSswWwwlhwwo',
    'oWwwwsSwWwwlwwwo',
    'oWwwwwswWwwlwwwo',
    'oWwwwwwwWwwlwwwo',
    'oWwwwwwwWwwwwwwo',
    'oWWWWWWWWWWWWWWo',
    'oooooooooooooooo',
  ], {
    o: C.ink, O: C.ink, T: '#c98f78', t: C.woodLight, D: C.woodDark,
    W: C.woodDark, w: C.wood, s: C.silver, S: C.silverLight, h: C.silverDark, H: C.silver, l: C.woodLight,
  });

  S.arrow = () => mask([
    '..#####..',
    '..#####..',
    '..#####..',
    '..#####..',
    '#########',
    '.#######.',
    '..#####..',
    '...###...',
    '....#....',
  ], { fill: C.glow, light: C.glowLight, dark: C.glowDark, outline: C.ink });

  S.tray = () => mask([
    '#.........#',
    '#.........#',
    '###########',
  ], { fill: C.mist, light: C.white, dark: C.mistDark, outline: C.ink });

  /** A small right-pointing arrow for diagrams. */
  S.crafts = () => mask([
    '..........#.....',
    '..........##....',
    '..........###...',
    '##############..',
    '###############.',
    '################',
    '###############.',
    '##############..',
    '..........###...',
    '..........##....',
    '..........#.....',
  ], { fill: C.mist, light: C.white, dark: C.mistDark, outline: C.ink });

  S.next = () => mask([
    '....#...',
    '....##..',
    '#######.',
    '########',
    '#######.',
    '....##..',
    '....#...',
  ], { fill: C.mist, light: C.white, dark: C.mistDark, outline: C.ink });

  S.plus = () => mask([
    '..##..',
    '..##..',
    '######',
    '######',
    '..##..',
    '..##..',
  ], { fill: C.mist, light: C.white, dark: C.mistDark, outline: C.ink });

  S.question = () => mask([
    '.#####.',
    '###.###',
    '##...##',
    '....###',
    '...###.',
    '..###..',
    '..##...',
    '.......',
    '..##...',
    '..##...',
  ], { fill: C.mist, light: C.white, dark: C.mistDark, outline: C.ink });

  S.gear = (d = 13, turned = 0) => {
    const c = d / 2;
    const inside = (x, y) => {
      const dx = x + 0.5 - c, dy = y + 0.5 - c;
      const r = Math.hypot(dx, dy);
      const a = Math.atan2(dy, dx) + Math.PI / 8 - turned;
      const tooth = ((a / (Math.PI / 4)) % 1 + 1) % 1 < 0.5;
      if (r < d * 0.16) return false;
      return r <= d * 0.36 || (r <= d * 0.5 && tooth);
    };
    return bevel(d, d, inside, { fill: C.glow, light: C.glowLight, dark: C.glowDark, outline: C.ink });
  };

  S.puzzle = () => mask([
    '...####.......',
    '...####.......',
    '...####.......',
    '##########....',
    '##########....',
    '##########....',
    '#############.',
    '.#############',
    '.#############',
    '#############.',
    '##########....',
    '##########....',
    '##########....',
  ], { fill: C.p7, light: C.p8, dark: C.p5, outline: C.ink });

  S.bubble = (typed = 3) => {
    const inside = (x, y) => {
      const X = x + 0.5, Y = y + 0.5;
      const inRect = (X >= 1 && X <= 14 && Y >= 0 && Y <= 9) && !(
        (X < 2 && Y < 1) || (X > 13 && Y < 1) || (X < 2 && Y > 8) || (X > 13 && Y > 8));
      const tail = Y > 9 && Y <= 12 && X >= 3 && X <= 3 + (12 - Y) * 1.4 + 0.5;
      return inRect || tail;
    };
    const dots = [[4, 4], [5, 4], [4, 5], [5, 5], [7, 4], [8, 4], [7, 5], [8, 5], [10, 4], [11, 4], [10, 5], [11, 5]].slice(0, typed * 4);
    return bevel(15, 12, inside, {
      fill: C.mist, light: C.white, dark: C.mistDark, outline: C.ink,
      paint: (x, y) => (dots.some(([a, b]) => a === x && b === y) ? C.p3 : null),
    });
  };

  S.hammer = () => {
    const head = mask([
      '.##########.',
      '############',
      '############',
      '.##########.',
    ], { fill: C.silver, light: C.silverLight, dark: C.silverDark, outline: C.ink });
    const handle = mask(['##', '##', '##', '##', '##', '##', '##', '##'],
      { fill: C.wood, light: C.woodLight, dark: C.woodDark, outline: C.ink });
    return compose(head.w, head.h + handle.h - 1, [[handle, 5, head.h - 1], [head, 0, 0]]);
  };

  // ------------------------------------------------------------- scenery
  /** Blocky heightmap: steps of random width, flat across `flats` ([x0, x1, y]). */
  function heights(w, seed, base, spread, step, flats = []) {
    const rand = rng(seed), h = [];
    let cur = base, run = 0;
    for (let x = 0; x < w; x++) {
      const flat = flats.find(([a, b]) => x >= a && x <= b);
      if (flat) { cur = flat[2]; run = 0; } else if (run-- <= 0) {
        cur = Math.max(base - spread, Math.min(base + spread, cur + Math.round((rand() - 0.5) * 2 * step)));
        run = 2 + Math.floor(rand() * 6);
      }
      h.push(cur);
    }
    return h;
  }

  /**
   * Rock texture: sprinkles darker and lighter specks over whatever is there,
   * where `mask` allows. `cols` are [dark, light].
   */
  function grain(ctx, x0, y0, w, h, seed, density, cols, mask) {
    const rand = rng(seed);
    for (let y = y0; y < y0 + h; y++) {
      for (let x = x0; x < x0 + w; x++) {
        const r = rand();
        if (r >= density || (mask && !mask(x, y))) continue;
        px(ctx, x, y, r < density * 0.6 ? cols[0] : cols[1]);
      }
    }
  }

  /** Rounded-rectangle frame: clears the corners and draws a 1px outline. */
  function frame(ctx, w, h, r, outlineColor, inner) {
    const inside = (x, y) => {
      if (x < 0 || y < 0 || x >= w || y >= h) return false;
      const cx = x < r ? r : x >= w - r ? w - r : x + 0.5;
      const cy = y < r ? r : y >= h - r ? h - r : y + 0.5;
      return Math.hypot(x + 0.5 - cx, y + 0.5 - cy) <= r;
    };
    for (let y = 0; y < h; y++) {
      for (let x = 0; x < w; x++) {
        if (!inside(x, y)) ctx.clearRect(x, y, 1, 1);
        else if (!inside(x - 1, y) || !inside(x + 1, y) || !inside(x, y - 1) || !inside(x, y + 1)) px(ctx, x, y, outlineColor);
        else if (inner && (!inside(x, y - 2) || !inside(x - 2, y) || !inside(x + 2, y))) px(ctx, x, y, inner);
      }
    }
    return inside;
  }

  // ------------------------------------------------------------- movement
  /** Where the loop is: frame `at` of `frames`. `show` sets it and everything that moves reads it. A PNG is frame 0. */
  const clock = { at: 0, frames: 24 };

  /** A sine wave from -1 to 1 that fits `times` whole periods into 24 frames. It is 0 on the first frame. */
  function sway(times = 1) {
    return Math.sin(2 * Math.PI * clock.at * times / 24);
  }

  /** How far (0..1) something is on its way that starts over `times` times per loop. It is `phase` on the first frame. */
  function loop(times = 1, phase = 0) {
    return ((clock.at * times / clock.frames + phase) % 1 + 1) % 1;
  }

  /** How far (0..1) something is that starts at frame `from` and takes `long` frames. */
  function part(from, long) {
    return Math.max(0, Math.min(1, (clock.at - from) / long));
  }

  /** A shine that sweeps over a sprite once per loop, from the top left. `t` is how far it is. */
  function glint(spr, t = loop(), color = '#ffffff', keep = C.ink) {
    const at = Math.round(t * 2.2 * (spr.w + spr.h)) - 3;
    return { w: spr.w, h: spr.h, data: spr.data.map((row, y) => row.map((c, x) => (
      c && c !== keep && at > 0 && x + y >= at && x + y < at + 3 ? mix(c, color, x + y === at + 1 ? 0.6 : 0.3) : c))) };
  }

  /** How bright a block is that changes at one of these frames: it lights up, and fades on the next frame. */
  function flash(...at) {
    return at.includes(clock.at) ? 0.55 : at.includes(clock.at - 1) ? 0.25 : 0;
  }

  /** The same sprite with `much` (0..1) of the wand's light on it. */
  function lit(spr, much) {
    return much ? { ...spr, data: spr.data.map((row) => row.map((c) => c && mix(c, C.glowLight, much))) } : spr;
  }

  /** Twinkles ([x, y, r] each). One after the other they shrink to a dot and grow back, or `size` (0..1) tells how big they are. */
  function twinkles(ctx, list, size = (i) => Math.abs(Math.cos(Math.PI * part(1 + (i * 7) % (clock.frames - 12), 11)))) {
    list.forEach(([x, y, most], i) => {
      const k = size(i), r = Math.round(most * k);
      if (k > 0.1) draw(ctx, S.twinkle(r), x - r, y - r);
    });
  }

  /** Dust that rises slowly. Each speck goes back to its start at a moment of its own, so the loop has no seam. */
  function rise(seed) {
    const when = rng(seed);
    return () => {
      const turnsAt = 1 + Math.floor(when() * clock.frames);
      return Math.round((clock.at - (clock.at >= turnsAt ? clock.frames : 0)) * (0.08 + 0.1 * when()));
    };
  }

  /** Paints the art `scale` times as big into `into`, and lets the renderer ask for every other frame of the loop. */
  function show(w, h, scale, paint, frames = 1, into = document.getElementById('art')) {
    const big = canvas(w * scale, h * scale), out = big.getContext('2d');
    out.imageSmoothingEnabled = false;
    into.prepend(big);
    global.FRAMES = frames;
    global.renderFrame = (at) => {
      clock.at = at;
      clock.frames = frames;
      const art = canvas(w, h);
      paint(art.getContext('2d', { willReadFrequently: true }));
      out.clearRect(0, 0, big.width, big.height);
      out.drawImage(art, 0, 0, big.width, big.height);
    };
    global.renderFrame(0);
    ready();
  }

  /**
   * The 32×32 mod icon: the wand laid across a wall. Below it the bricks are
   * all the same, above it they are a mix. In icon.gif the wand swaps a few of
   * them and swaps them back; the first of its frames is icon.png.
   */
  function icon(f = 0) {
    const W = 32, H = 32;
    const sub = canvas(W, H);
    const c = sub.getContext('2d', { willReadFrequently: true });
    const rand = rng(21);
    const kinds = [
      ['mossy', 'andesite', 'cracked', 'mossy'],
      ['chiseled', 'mossy', 'andesite', 'cobble'],
      ['bricks', 'bricks', 'bricks', 'andesite'],
      ['bricks', 'bricks', 'bricks', 'bricks'],
    ];
    // Blocks the wand swaps: column, row, the other block, and the frames it is there for.
    const swaps = [[0, 2, 'cracked', 5, 17], [1, 2, 'chiseled', 7, 19], [2, 0, 'cobble', 9, 21], [2, 3, 'mossy', 11, 22], [3, 1, 'chiseled', 3, 14], [0, 0, 'andesite', 13, 23]];
    swaps.forEach(([i, j, kind, from, to]) => { if (f >= from && f < to) kinds[j][i] = kind; });
    kinds.forEach((row, j) => row.forEach((k, i) => draw(c, block(k, 1 + Math.floor(rand() * 99)), i * 8, j * 8)));

    // Dusk over the wall, so the wand stands out, and its light on the bricks.
    const tone = (x, y, f, mixTo, m) => {
      const d = c.getImageData(x, y, 1, 1).data;
      const t = [0, 2, 4].map((i) => parseInt(mixTo.slice(1 + i, 3 + i), 16));
      px(c, x, y, '#' + [0, 1, 2].map((i) => Math.max(0, Math.min(255, Math.round((d[i] * (1 - m) + t[i] * m) * f))).toString(16).padStart(2, '0')).join(''));
    };
    const inside = frame(c, W, H, 3, C.ink, null);
    const inner = (x, y) => inside(x, y) && x > 0 && y > 0 && x < W - 1 && y < H - 1;
    for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) {
      if (!inner(x, y)) continue;
      const d = Math.hypot(x + 0.5 - 22, y + 0.5 - 10);
      const changed = kinds[y >> 3][x >> 3] !== 'bricks';
      if (d < 6 + Math.sin(2 * Math.PI * f / 12)) tone(x, y, 1.05, C.glow, 0.3);
      else if (changed) tone(x, y, d < 14 ? 0.96 : 0.82, d < 14 ? C.glowLight : C.p6, d < 14 ? 0.08 : 0.12);
      else tone(x, y, 0.6, C.p5, 0.42);
    }

    // A block that has just been swapped lights up for a moment.
    swaps.forEach(([i, j, , from, to]) => [[from, 0.55], [from + 1, 0.25], [to, 0.55], [to + 1, 0.25]].forEach(([at, much]) => {
      if (f !== at) return;
      for (let y = j * 8; y < j * 8 + 8; y++) for (let x = i * 8; x < i * 8 + 8; x++) if (inner(x, y)) tone(x, y, 1, C.glowLight, much);
    }));

    // The wand with its shadow. The light between its horns floats up and down.
    const art = S.wand({ lift: f > 5 && f < 18 ? 1 : 0 });
    for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) {
      if (inner(x, y) && art.data[y] && art.data[y][x]) tone(x, y, 0.5, C.p1, 0.2);
    }
    draw(c, art, -1, -1);

    // Bevelled edge: lit along the top and left, in shadow along the bottom and right.
    frame(c, W, H, 3, C.ink, null);
    for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) {
      if (!inner(x, y)) continue;
      const tl = !inner(x - 1, y) || !inner(x, y - 1), br = !inner(x + 1, y) || !inner(x, y + 1);
      if (tl && !br) px(c, x, y, C.p7);
      else if (br && !tl) px(c, x, y, C.p1);
    }
    return sub;
  }

  /** Marks the page as finished once fonts are loaded (the renderer waits on this). */
  function ready() {
    document.fonts.ready.then(() => requestAnimationFrame(() => { document.body.dataset.ready = '1'; }));
  }

  function param(name, fallback) {
    const v = new URLSearchParams(location.search).get(name);
    return v === null ? fallback : v;
  }

  global.PX = {
    C, rng, canvas, px, rect, scaled, shade, mix, dither, vGradient, glow, sprite, bevel, mask, draw, compose,
    outline, shaded, spriteCanvas, texture, textures, S, block, mixed, heights, grain, frame, icon,
    clock, sway, loop, part, glint, flash, lit, twinkles, rise, show, ready, param,
  };
})(window);
