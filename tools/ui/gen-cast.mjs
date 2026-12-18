// The cast: En's family, the named Devils and Hell's lesser Devils, and Kikurage.
// One source for two things:
//   1. the extra model parts (horns, wings, hoods, masks, tails...) as a table, written out as
//      src/main/java/com/dorohedoro/hole/client/entity/CastParts.java;
//   2. every skin, on a 128x128 sheet: the vanilla 64x64 player layout top-left, the extra parts' UVs in the rest,
//      plus a glowing-eyes sheet for the characters whose eyes shine in the dark, and Kikurage's own 64x64 texture.
// Looks follow the wiki's appearance notes [CANON] where it has them; colours are the anime's or [RECON] where the
// manga is black and white; Hell's lesser Devils use the canon's "stereotypical devil" (black horns, an arrow-tipped
// tail, a satyr look) with original outfits [RECON]. Vanilla-style palette: flat 3-4 tone ramps, per-pixel variation
// from a fixed hash, no gradients.
//   node tools/ui/gen-cast.mjs              install
//   node tools/ui/gen-cast.mjs <previewDir> textures to a folder instead, plus an enlarged sheet of them all
// Deterministic: running it again gives identical files.
import { Img } from './png.mjs';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..', '..');
const preview = process.argv[2];
const TEX = preview || path.join(ROOT, 'src/main/resources/assets/dorohedoro/textures/entity/cast');

const hash = (x, y, s) => { let h = (x * 374761393 + y * 668265263 + s * 2147483647) | 0; h = (h ^ (h >>> 13)) * 1274126177 | 0; return ((h ^ (h >>> 16)) >>> 0) / 4294967296; };
const pick = (ramp, x, y, s, bias = 0) => ramp[Math.max(0, Math.min(ramp.length - 1, Math.floor(hash(x, y, s) * ramp.length * 0.75 + bias)))];

// ---------------------------------------------------------------------------------------------------------------
// 1. Geometry. N(name, u, v, [x, y, z, w, h, d], pivot, rotation in degrees, {grow}, children).
// Model space: y down, the head's pivot at the neck (head box -4..4, -8..0, -4..4), the front is -z, the model's
// right is -x. Groups marked `both` are written for the right side and mirrored to the left.
// ---------------------------------------------------------------------------------------------------------------
const N = (name, u, v, box, pivot = [0, 0, 0], rot = [0, 0, 0], o = {}, kids = []) => ({ name, u, v, box, pivot, rot, grow: o.grow || 0, mirror: false, kids });
const mirror = n => ({
  ...n, name: n.name.replace(/_r(?=_|$)/, '_l'), mirror: true,
  box: [-n.box[0] - n.box[3], n.box[1], n.box[2], n.box[3], n.box[4], n.box[5]],
  pivot: [-n.pivot[0], n.pivot[1], n.pivot[2]], rot: [n.rot[0], -n.rot[1], -n.rot[2]], kids: n.kids.map(mirror),
});

const GROUPS = {
  // Small devil horns from the sides of the brow, curving out [CANON: pointy black horns].
  horns: { parent: 'head', both: true, parts: [N('horn_r', 64, 0, [-0.5, -3, -0.5, 1, 3, 1], [-3, -7.5, -2.5], [-15, 0, -30], {},
    [N('horn_r_tip', 68, 0, [-0.5, -2, -0.5, 1, 2, 1], [0, -2.6, 0], [0, 0, 22])])] },
  // Chidaruma's curly horns out of both sides of the head: out, down, forward, up.
  ram: { parent: 'head', both: true, parts: [N('ram_r', 72, 0, [-3, -1.5, -1.5, 3, 3, 3], [-4, -6, 0.5], [0, 0, -10], {},
    [N('ram_r_b', 84, 0, [-2, -1, -1, 2, 4, 2], [-3, 0, 0], [0, 0, 10], {},
      [N('ram_r_c', 92, 0, [-1, -1, -3, 2, 2, 3], [-1, 3, 0], [0, -20, 0], {},
        [N('ram_r_d', 102, 0, [-0.5, -2, -0.5, 1, 2, 1], [0, 0, -2.5], [-20, 0, 0])])])])] },
  // Haru's antlers through the hood: a beam and three tines.
  antlers: { parent: 'head', both: true, parts: [N('antler_r', 106, 0, [-0.5, -7, -0.5, 1, 7, 1], [-2.5, -8, 0], [0, 0, -25], {}, [
    N('antler_r_a', 110, 0, [-0.5, -3, -0.5, 1, 3, 1], [0, -3, 0], [0, 0, -50]),
    N('antler_r_b', 110, 0, [-0.5, -3, -0.5, 1, 3, 1], [0, -5, 0], [-50, 0, 0]),
    N('antler_r_c', 110, 0, [-0.5, -3, -0.5, 1, 3, 1], [0, -7, 0], [0, 0, 35])])] },
  // A long tongue hanging out over the teeth [CANON: Chidaruma; Beelzebub's mask].
  tongue: { parent: 'head', parts: [N('tongue', 114, 0, [-1, 0, -1, 2, 5, 1], [0, -1.5, -4.2], [-25, 0, 0])] },
  // GuraGura's jackal ears.
  ears: { parent: 'head', both: true, parts: [N('ear_r', 120, 0, [-1, -4, -0.5, 2, 4, 1], [-2.5, -7.5, 0.5], [0, 0, -12])] },
  // Duston's cone-shaped hood [CANON].
  cone: { parent: 'head', parts: [N('cone', 64, 8, [-3.5, -11, -3.5, 7, 3, 7], [0, 0, 0], [0, 0, 0], {}, [
    N('cone_b', 92, 8, [-2.5, -14, -2.5, 5, 3, 5]),
    N('cone_c', 112, 8, [-1.5, -17, -1.5, 3, 3, 3]),
    N('cone_d', 124, 8, [-0.5, -20, -0.5, 1, 3, 1])])] },
  // Moroku's fedora [CANON]: crown and brim.
  fedora: { parent: 'head', parts: [N('brim', 64, 18, [-6, -7.6, -6, 12, 1, 12], [0, 0, 0], [0, 0, 0], {}, [
    N('crown', 64, 31, [-4.5, -11, -4.5, 9, 4, 9])])] },
  // GuraGura's muzzle and jaw [CANON: a jackal crossed with a Doberman].
  snout: { parent: 'head', parts: [N('snout', 112, 18, [-2, -4.5, -8, 4, 3, 4], [0, 0, 0], [0, 0, 0], {}, [
    N('jaw', 112, 25, [-1.5, -1.5, -7, 3, 1, 3])])] },
  // En's spiked-up red hair [CANON].
  spikes: { parent: 'head', parts: [
    N('spike_a', 100, 31, [-1, -4, -1, 2, 4, 2], [-2.2, -7.5, -1.5], [-12, 0, -24]),
    N('spike_b', 100, 31, [-1, -4, -1, 2, 4, 2], [2.2, -7.5, -1.5], [-12, 0, 24]),
    N('spike_c', 108, 31, [-1, -5, -1, 2, 5, 2], [0, -7.5, -1], [-22, 0, 0]),
    N('spike_d', 100, 31, [-1, -4, -1, 2, 4, 2], [0, -7.5, 2], [18, 0, 0]),
    N('spike_e', 100, 31, [-1, -4, -1, 2, 4, 2], [-3, -7, 2], [12, 0, -30]),
    N('spike_f', 100, 31, [-1, -4, -1, 2, 4, 2], [3, -7, 2], [12, 0, 30])] },
  // Fujita's tengu nose and his ushanka's flaps [CANON].
  tengu: { parent: 'head', parts: [N('tengu_nose', 116, 31, [-0.5, -0.5, -4, 1, 1, 4], [0, -4.5, -4.4], [-12, 0, 0])] },
  flaps: { parent: 'head', both: true, parts: [N('flap_r', 110, 42, [-0.5, 0, -2, 1, 4, 4], [-4.6, -5.5, 0], [0, 0, 6])] },
  // Shin's mask is a human heart over his whole head [CANON: anime]: the great vessels stand up out of the crown (the
  // aorta, the pulmonary trunk, the vena cava) and the atria bulge at the upper sides.
  heart: { parent: 'head', parts: [
    N('aorta', 64, 100, [-1.5, -5, -1.5, 3, 5, 3], [-0.8, -7.6, 0.4], [-14, 0, 10]),
    N('pulmonary', 76, 100, [-1, -4, -1, 2, 4, 2], [2.0, -7.6, -1.0], [8, 0, -24]),
    N('cava', 84, 100, [-1, -3, -1, 2, 3, 2], [1.2, -7.6, 2.6], [-25, 0, -8]),
  ] },
  auricles: { parent: 'head', both: true, parts: [N('auricle_r', 92, 100, [-1.6, -2, -2, 2, 4, 4], [-4.2, -6.0, -0.5], [0, 0, 10])] },
  // Ebisu's skull mask with horns out of both sides [CANON: manga].
  side_horns: { parent: 'head', both: true, parts: [N('side_horn_r', 118, 38, [-3, -0.5, -0.5, 3, 1, 1], [-4.4, -5.5, -2.5], [0, 0, 0], {},
    [N('side_horn_r_tip', 122, 41, [-0.5, -2, -0.5, 1, 2, 1], [-3, 0, 0], [0, 0, -15])])] },
  // Turkey's mask: a whole roast bird over the head, drumsticks up [CANON].
  turkey: { parent: 'head', parts: [N('roast', 64, 45, [-5, -10, -5, 10, 9, 10], [0, 0, 0], [0, 0, 0], {}, [
    N('drum_r', 104, 50, [-1, -4, -1, 2, 4, 2], [-3, -9.5, -2], [-28, 0, -24], {}, [N('bone_r', 112, 50, [-0.5, -2, -0.5, 1, 2, 1], [0, -4, 0])]),
    N('drum_l', 104, 50, [-1, -4, -1, 2, 4, 2], [3, -9.5, -2], [-28, 0, 24], {}, [N('bone_l', 112, 50, [-0.5, -2, -0.5, 1, 2, 1], [0, -4, 0])])])] },
  // Chidaruma's large wings: a bone along the top and the membrane in three falling plates.
  wings: { parent: 'body', both: true, parts: [N('wing_r', 34, 64, [-14, -6, -1, 14, 1, 2], [-1.5, 2, 2.5], [0, 32, 0], {}, [
    N('wing_r_a', 0, 64, [-5, -5, -0.5, 5, 14, 1]),
    N('wing_r_b', 12, 64, [-10, -5, -0.5, 5, 11, 1]),
    N('wing_r_c', 24, 64, [-14, -5, -0.5, 4, 7, 1])])] },
  // The arrow-tipped tail [CANON].
  tail: { parent: 'body', parts: [N('tail', 66, 64, [-0.5, -0.5, 0, 1, 1, 6], [0, 10.5, 1.5], [-50, 0, 0], {}, [
    N('tail_b', 66, 64, [-0.5, -0.5, 0, 1, 1, 6], [0, 0, 6], [55, 0, 0], {}, [
      N('tail_spade', 80, 64, [-1.5, -0.5, 0, 3, 1, 2], [0, 0, 6], [0, 0, 0], {}, [N('tail_point', 90, 64, [-0.5, -0.5, 2, 1, 1, 1])])])])] },
  // Chidaruma's arm guards with spikes and chains [CANON].
  guards: { parent: 'right_arm', parts: [N('guard_r', 94, 64, [-3, 3, -2, 4, 6, 4], [0, 0, 0], [0, 0, 0], { grow: 0.6 }, [
    N('guard_r_spike_a', 110, 64, [-1, -0.5, -0.5, 1, 1, 1], [-3.6, 4.5, 0]),
    N('guard_r_spike_b', 110, 64, [-1, -0.5, -0.5, 1, 1, 1], [-3.6, 7.5, 0])])] },
  guards_l: { parent: 'left_arm', parts: [N('guard_l', 94, 64, [-1, 3, -2, 4, 6, 4], [0, 0, 0], [0, 0, 0], { grow: 0.6 }, [
    N('guard_l_spike_a', 110, 64, [0, -0.5, -0.5, 1, 1, 1], [3.6, 4.5, 0]),
    N('guard_l_spike_b', 110, 64, [0, -0.5, -0.5, 1, 1, 1], [3.6, 7.5, 0])])] },
  // Ebisu's knapsack holding two small scythes on her shoulders [CANON].
  scythes: { parent: 'body', parts: [N('knapsack', 0, 80, [-3, 1, 2, 6, 6, 3], [0, 0, 0], [0, 0, 0], {}, [
    N('scythe_r', 18, 80, [-0.5, -8, -0.5, 1, 8, 1], [-2, 2, 3.5], [0, 0, -18], {}, [
      N('scythe_r_blade', 22, 80, [-3, -0.5, -0.5, 3, 1, 1], [0, -7.5, 0], [0, 0, 0], {}, [N('scythe_r_tip', 30, 80, [-0.5, 0, -0.5, 1, 2, 1], [-2.5, 0, 0])])]),
    N('scythe_l', 18, 80, [-0.5, -8, -0.5, 1, 8, 1], [2, 2, 3.5], [0, 0, 18], {}, [
      N('scythe_l_blade', 22, 80, [0, -0.5, -0.5, 3, 1, 1], [0, -7.5, 0], [0, 0, 0], {}, [N('scythe_l_tip', 30, 80, [-0.5, 0, -0.5, 1, 2, 1], [2.5, 0, 0])])])])] },
  // Fujita's red-and-blue backpack [CANON].
  backpack: { parent: 'body', parts: [N('backpack', 36, 80, [-3.5, 0.5, 2, 7, 8, 3])] },
  // A scarf wound at the neck, one end hanging [CANON: Haru, Moroku].
  scarf: { parent: 'body', parts: [N('scarf', 56, 80, [-4.5, -1.5, -2.5, 9, 2, 5], [0, 0, 0], [0, 0, 0], {}, [N('scarf_end', 84, 80, [0.5, 0.5, -2.9, 2, 6, 1])])] },
  // A long robe or coat skirt from the waist, as the illagers wear [CANON: Duston's robes, Moroku's trench coat,
  // Haru's winter coats].
  robe: { parent: 'body', parts: [N('robe', 0, 96, [-4.5, 11.5, -2.5, 9, 11, 5])] },
  // En's mouthpiece [CANON: between a gas mask and a skull's mouth]: a plate of teeth standing off the jaw, and a
  // filter canister either side [RECON].
  muzzle: { parent: 'head', parts: [N('muzzle', 32, 96, [-2.5, -1.5, -1, 5, 3, 1], [0, -2.5, -4.7])] },
  filters: { parent: 'head', both: true, parts: [N('filter_r', 48, 96, [-1, -1, -1, 2, 2, 2], [-3.3, -2.2, -4.4], [0, 25, 0])] },
};
for (const g of Object.values(GROUPS)) if (g.both) g.parts = g.parts.flatMap(p => [p, mirror(p)]);

// Write CastParts.java.
const f = v => (Number.isInteger(v) ? v.toFixed(1) : String(v)) + 'F';
let java = '';
let k = 0;
const emit = (n, parentVar, indent) => {
  const v = 'p' + (k++);
  const [x, y, z, w, h, d] = n.box;
  const [rx, ry, rz] = n.rot;
  java += `${indent}PartDefinition ${v} = ${parentVar}.addOrReplaceChild("x_${n.name}", CubeListBuilder.create().texOffs(${n.u}, ${n.v})${n.mirror ? '.mirror()' : ''}\n`
    + `${indent}        .addBox(${f(x)}, ${f(y)}, ${f(z)}, ${f(w)}, ${f(h)}, ${f(d)}, new CubeDeformation(${f(n.grow)})),\n`
    + `${indent}        PartPose.offsetAndRotation(${f(n.pivot[0])}, ${f(n.pivot[1])}, ${f(n.pivot[2])}, ${f(rx)} * D, ${f(ry)} * D, ${f(rz)} * D));\n`;
  for (const c of n.kids) emit(c, v, indent);
};
const top = [];
for (const [gname, g] of Object.entries(GROUPS)) {
  java += `        // ${gname}\n`;
  for (const p of g.parts) { top.push([gname.replace(/_l$/, ''), g.parent, 'x_' + p.name]); emit(p, `root.getChild("${g.parent}")`, '        '); }
}
const javaFile = `package com.dorohedoro.hole.client.entity;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * GENERATED by {@code tools/ui/gen-cast.mjs}; edit the table there and run it again. The cast's extra model parts
 * (horns, wings, hoods, masks, tails...) added to the player model's head, body and arms; each character shows only
 * its own groups ({@code CastEntity.Who.groups}). UVs sit beside the 64x64 skin on a 128x128 sheet.
 */
public final class CastParts {
    private CastParts() {}

    private static final float D = (float) (Math.PI / 180.0);

    /** {group, parent part, extra part} for every top-level extra part. */
    public static final String[][] TOP = {
${top.map(t => `            {"${t[0]}", "${t[1]}", "${t[2]}"},`).join('\n')}
    };

    @SuppressWarnings("unused")
    public static void add(PartDefinition root) {
${java}    }
}
`;
if (!preview) fs.writeFileSync(path.join(ROOT, 'src/main/java/com/dorohedoro/hole/client/entity/CastParts.java'), javaFile);

// ---------------------------------------------------------------------------------------------------------------
// 1b. The wearable masks: each character's mask as its own helmet model, the same parts as on the character, packed
// onto a 64x64 sheet (the head cube at the top-left in the vanilla layout, the parts below it). Written out as
// MaskParts.java; the textures and item icons are painted in section 3 from the same mask art as the skins.
// ---------------------------------------------------------------------------------------------------------------
const MASK_GROUPS = {
  en: ['muzzle', 'filters'], shin: ['heart', 'auricles'], noi: [], ebisu: ['side_horns'], fujita: ['tengu', 'flaps'],
  turkey: ['turkey'], moroku: [], beelzebub: ['horns', 'tongue'], duston: ['cone'],
};
/** How far the mask's head cube stands off the head: just outside the hat layer (0.5), inside a helmet (1.0). */
const MASK_GROW = 0.6;
const MASK_NODES = {};
for (const [mask, groups] of Object.entries(MASK_GROUPS)) {
  // Shelf-pack every part below the head cube; a mirrored part reuses its original's UVs, as on the skins.
  let x = 0, y = 16, row = 0;
  const uv = {};
  const place = n => {
    const key = n.name.replace(/_l(?=_|$)/, '_r');
    if (!uv[key]) {
      const fw = 2 * (n.box[3] + n.box[5]), fh = n.box[5] + n.box[4];
      if (x + fw > 64) { x = 0; y += row; row = 0; }
      uv[key] = [x, y]; x += fw; row = Math.max(row, fh);
      if (y + fh > 64) throw new Error('mask sheet full: ' + mask);
    }
    const [u, v] = uv[key];
    return { ...n, u, v, kids: n.kids.map(place) };
  };
  MASK_NODES[mask] = groups.map(g => ({ group: g, parts: GROUPS[g].parts.map(place) }));
}
{
  let mj = '';
  for (const [mask, groups] of Object.entries(MASK_NODES)) {
    mj += `            case "${mask}" -> {\n`;
    java = '';
    for (const g of groups) for (const p of g.parts) emit(p, 'head', '                ');
    mj += java + '            }\n';
  }
  const maskFile = `package com.dorohedoro.hole.client.entity;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * GENERATED by {@code tools/ui/gen-cast.mjs}; edit the table there and run it again. The wearable masks' parts on top
 * of the head cube: the same parts as on the characters ({@link CastParts}), with UVs on each mask's 64x64 sheet.
 */
public final class MaskParts {
    private MaskParts() {}

    private static final float D = (float) (Math.PI / 180.0);

    /** The masks, by character id. */
    public static final String[] MASKS = {${Object.keys(MASK_GROUPS).map(m => `"${m}"`).join(', ')}};

    /** How far the head cube stands off the head. */
    public static final float GROW = ${f(MASK_GROW)};

    @SuppressWarnings("unused")
    public static void add(PartDefinition head, String mask) {
        switch (mask) {
${mj}            default -> throw new IllegalArgumentException(mask);
        }
    }
}
`;
  if (!preview) fs.writeFileSync(path.join(ROOT, 'src/main/java/com/dorohedoro/hole/client/entity/MaskParts.java'), maskFile);
}

// ---------------------------------------------------------------------------------------------------------------
// 2. Painting.
// ---------------------------------------------------------------------------------------------------------------
const PARTS = {
  head: { top: [8, 0, 8, 8], bottom: [16, 0, 8, 8], right: [0, 8, 8, 8], front: [8, 8, 8, 8], left: [16, 8, 8, 8], back: [24, 8, 8, 8] },
  body: { top: [20, 16, 8, 4], bottom: [28, 16, 8, 4], right: [16, 20, 4, 12], front: [20, 20, 8, 12], left: [28, 20, 4, 12], back: [32, 20, 8, 12] },
  rarm: { top: [44, 16, 4, 4], bottom: [48, 16, 4, 4], right: [40, 20, 4, 12], front: [44, 20, 4, 12], left: [48, 20, 4, 12], back: [52, 20, 4, 12] },
  larm: { top: [36, 48, 4, 4], bottom: [40, 48, 4, 4], right: [32, 52, 4, 12], front: [36, 52, 4, 12], left: [40, 52, 4, 12], back: [44, 52, 4, 12] },
  rleg: { top: [4, 16, 4, 4], bottom: [8, 16, 4, 4], right: [0, 20, 4, 12], front: [4, 20, 4, 12], left: [8, 20, 4, 12], back: [12, 20, 4, 12] },
  lleg: { top: [20, 48, 4, 4], bottom: [24, 48, 4, 4], right: [16, 52, 4, 12], front: [20, 52, 4, 12], left: [24, 52, 4, 12], back: [28, 52, 4, 12] },
};
const OUTER = { head: [32, 0], body: [0, 16], rarm: [0, 16], larm: [16, 0], rleg: [0, 16], lleg: [-16, 0] };
const SIDES = ['front', 'right', 'left', 'back'];
const ARMS = ['rarm', 'larm'], LEGS = ['rleg', 'lleg'];

class Skin {
  constructor(seed) { this.img = new Img(128, 128); this.s = seed; }
  /** Fills a part (all six faces) with a ramp, lighter on top, darker below. */
  fill(part, ramp, outer = false, seed = 0) {
    const [ox, oy] = outer ? OUTER[part] : [0, 0];
    for (const [face, [x, y, w, h]] of Object.entries(PARTS[part]))
      for (let j = 0; j < h; j++) for (let i = 0; i < w; i++) {
        const bias = face === 'top' ? -0.6 : face === 'bottom' ? 1.6 : j / h * 0.9;
        this.img.px(x + i + ox, y + j + oy, pick(ramp, x + i, y + j, this.s + seed, bias));
      }
  }
  /** Rows y0..y1 of a part's four sides. */
  band(part, y0, y1, ramp, outer = false, sides = SIDES) {
    const [ox, oy] = outer ? OUTER[part] : [0, 0];
    for (const face of sides) { const [x, y, w] = PARTS[part][face]; for (let j = y0; j <= y1; j++) for (let i = 0; i < w; i++) this.img.px(x + i + ox, y + j + oy, pick(ramp, x + i, j, this.s + 3, 0.3)); }
  }
  /** The bottom faces too (soles, hands), with a ramp. */
  cap(part, which, ramp, outer = false) {
    const [ox, oy] = outer ? OUTER[part] : [0, 0];
    const [x, y, w, h] = PARTS[part][which];
    for (let j = 0; j < h; j++) for (let i = 0; i < w; i++) this.img.px(x + i + ox, y + j + oy, pick(ramp, x + i, y + j, this.s + 5, which === 'top' ? -0.5 : 1));
  }
  /** Pixel art on one face of a part: rows of characters, '.' leaves what is there. */
  art(part, face, rows, pal, outer = false) {
    const [ox, oy] = outer ? OUTER[part] : [0, 0];
    const [x, y] = PARTS[part][face];
    this.img.art(x + ox, y + oy, rows, pal);
  }
  px(part, face, i, j, c, outer = false) { const [ox, oy] = outer ? OUTER[part] : [0, 0]; const [x, y] = PARTS[part][face]; this.img.px(x + ox + i, y + oy + j, c); }
  /** An extra part (and, unless told otherwise, its children) painted with a ramp; `fn(face, i, j, w, h)` may override. */
  extra(group, ramp, fn = null, only = null) {
    const g = GROUPS[group];
    const go = n => {
      if (!only || only.includes(n.name.replace(/_l(?=_|$)/, '_r'))) this.box(n.u, n.v, n.box[3], n.box[4], n.box[5], ramp, fn, n.name);
      n.kids.forEach(go);
    };
    g.parts.forEach(go);
  }
  box(u, v, w, h, d, ramp, fn, name) {
    const faces = { top: [u + d, v, w, d], bottom: [u + d + w, v, w, d], right: [u, v + d, d, h], front: [u + d, v + d, w, h], left: [u + d + w, v + d, d, h], back: [u + 2 * d + w, v + d, w, h] };
    for (const [face, [x, y, fw, fh]] of Object.entries(faces))
      for (let j = 0; j < fh; j++) for (let i = 0; i < fw; i++) {
        const c = fn ? fn(face, i, j, fw, fh, name) : null;
        const bias = face === 'top' ? -0.5 : face === 'bottom' ? 1.4 : j / Math.max(1, fh) * 0.8;
        this.img.px(x + i, y + j, c || pick(ramp, x + i, y + j, this.s + 9, bias));
      }
  }
}

// Palettes.
const R = {
  skinLight: ['#e0b597', '#cfa184', '#b88a6e'], skinMid: ['#c99a7b', '#b5856a', '#9c6f56'], skinPale: ['#ead2bf', '#dcc0aa', '#c9ab94'],
  black: ['#1f1f22', '#19191c', '#141416'], suit: ['#2c2b30', '#252429', '#1e1d22', '#18171b'], charcoal: ['#3a3639', '#322e31', '#2a2729'],
  shirt: ['#e6e2da', '#d4cfc5', '#bfb9ae'], shoes: ['#161414', '#0e0d0d'], white: ['#ebe8e2', '#dedad2', '#cdc8be'],
  hoof: ['#1d1a19', '#141211'], goatFur: ['#3e3026', '#33271f', '#291f18'], iron: ['#4a4a52', '#3c3c43', '#303036'], bone: ['#e8e2d0', '#d5cdb8', '#bdb39b'],
};
const EYEGLOW = { red: '#ff3a2a', yellow: '#ffd23a', pale: '#f4ecb0', white: '#f2f2ea' };

/** Plain hands at the bottom of the arms (rows 10-11) and their undersides. */
function hands(sk, ramp) { for (const a of ARMS) { sk.band(a, 10, 11, ramp); sk.cap(a, 'bottom', ramp); } }
function shoes(sk, ramp, rows = [10, 11]) { for (const l of LEGS) { sk.band(l, rows[0], rows[1], ramp); sk.cap(l, 'bottom', ramp); } }
/** Hair on the crown, back and sides (rows 0..sideRows-1). */
function hair(sk, ramp, sideRows = 3, backRows = 8) {
  sk.cap('head', 'top', ramp);
  for (const k of ['right', 'left']) for (let j = 0; j < sideRows; j++) for (let i = 0; i < 8; i++) sk.px('head', k, i, j, pick(ramp, i, j, 77));
  for (let j = 0; j < backRows; j++) for (let i = 0; i < 8; i++) sk.px('head', 'back', i, j, pick(ramp, i, j + 9, 78));
}
/** Satyr legs: goat fur from the knee and black hooves [CANON: the Devils' satyr look]. */
function satyrLegs(sk, fur = R.goatFur, from = 4) { for (const l of LEGS) { sk.band(l, from, 9, fur); sk.band(l, 10, 11, R.hoof); sk.cap(l, 'bottom', R.hoof); } }
/** A devil's arrow tail in the body's own colour with a black spade. */
function devilTail(sk, ramp, tip = R.black) { sk.extra('tail', ramp, null, ['tail', 'tail_b']); sk.extra('tail', tip, null, ['tail_spade', 'tail_point']); }

const CAST = {};
const EYES = {};

// ---------------------------------------------------------------------------------------------------------------
// The masks, painted once for both uses: on a character's skin (the head, or its hat layer) and on the wearable
// mask's own sheet (one head cube, standing just off the wearer's head). `layer` says which skin layer a stroke is on;
// the mask sheet has only the one cube. Only the mask is painted here: never skin, hair or eyes behind it.
// ---------------------------------------------------------------------------------------------------------------
// 'H' in a mask's art is an eyehole: open on the wearable sheet; on a skin it leaves what is there, and the character
// paints its own eyes behind it.
const HOLE = 'H';
const unholed = rows => rows.map(r => r.replaceAll(HOLE, '.'));
const onSkin = sk => ({
  fill: (ramp, layer) => sk.fill('head', ramp, layer === 'hat'),
  art: (face, rows, pal, layer) => sk.art('head', face, unholed(rows), pal, layer === 'hat'),
  px: (face, i, j, c, layer) => sk.px('head', face, i, j, c, layer === 'hat'),
  cap: (face, ramp, layer) => sk.cap('head', face, ramp, layer === 'hat'),
  extra: (group, ramp, fn, only) => sk.extra(group, ramp, fn, only),
});
const onSheet = (sk, mask) => ({
  fill: ramp => sk.fill('head', ramp),
  art: (face, rows, pal) => {
    sk.art('head', face, unholed(rows), pal);
    const [x, y] = PARTS.head[face];
    rows.forEach((r, j) => [...r].forEach((ch, i) => { if (ch === HOLE) { const o = ((y + j) * sk.img.w + x + i) * 4; sk.img.d.fill(0, o, o + 4); } }));
  },
  px: (face, i, j, c) => sk.px('head', face, i, j, c),
  cap: (face, ramp) => sk.cap('head', face, ramp),
  extra: (group, ramp, fn = null, only = null) => {
    const go = n => {
      if (!only || only.includes(n.name.replace(/_l(?=_|$)/, '_r'))) sk.box(n.u, n.v, n.box[3], n.box[4], n.box[5], ramp, fn, n.name);
      n.kids.forEach(go);
    };
    MASK_NODES[mask].find(g => g.group === group).parts.forEach(go);
  },
});
const SEEDS = { en: 101, shin: 202, noi: 303, ebisu: 404, fujita: 505, turkey: 606, duston: 909, moroku: 1010, beelzebub: 1212 };

const MASKS = {
  // En: the mouthpiece and its straps, the plate of teeth standing off it, a filter either side.
  en: m => {
    m.art('front', ['........', '........', '........', '........', '.mmmmmm.', 'mtbtbtbm', 'mbtbtbtm', '.mmmmmm.'], { m: '#3c3a3e', t: '#d9d2c0', b: '#1e1c1f' }, 'hat');
    for (const k of ['right', 'left', 'back']) for (let i = 0; i < 8; i++) m.px(k, i, 5, '#2a282c', 'hat');
    for (const k of ['right', 'left']) m.px(k, k === 'right' ? 7 : 0, 4, '#4a474c', 'hat'), m.px(k, k === 'right' ? 7 : 0, 6, '#4a474c', 'hat');
    m.extra('muzzle', ['#3c3a3e', '#343236', '#2c2a2e'], (f, i, j, w, h) => (f === 'front' ? (j === 1 ? (i % 2 ? '#1e1c1f' : '#d9d2c0') : j === 0 ? '#4a474c' : '#2a282c') : null));
    m.extra('filters', ['#4a474c', '#3c3a3e', '#2c2a2e'], (f, i, j) => (f === 'front' ? ((i + j) % 2 ? '#1e1c1f' : '#5a565c') : null));
  },
  // Shin: the black leather heart with its stitched rim and eyeholes, its lobes over the brow, a strap round the back.
  // Shin: a human heart over the whole head, red and veined, eyes peering out of dark-ringed holes, a notch at the
  // chin; the great vessels out of the crown and the atria at the sides [CANON: anime].
  shin: m => {
    const RED = ['#a8303a', '#a02d36', '#972a32'], V = '#5a1820', v = '#7a2129';
    m.fill(RED, 'base');
    // Veins: a few wandering lines down every face, branching now and then.
    for (const [face, n] of [['front', 2], ['right', 1], ['left', 1], ['back', 2], ['top', 1]]) {
      for (let k = 0; k < n; k++) {
        let i = Math.floor(hash(k * 5 + face.length, 3, 41) * 8);
        for (let j = 0; j < 8; j++) {
          m.px(face, i, j, j % 3 ? V : v, 'base');
          const step = hash(i + k * 11, j + face.length * 7, 42);
          i = Math.max(0, Math.min(7, i + (step < 0.3 ? -1 : step > 0.7 ? 1 : 0)));
        }
      }
    }
    m.art('front', ['........', '........', '.kk..kk.', '.HH..HH.', '........', '...nn...', '........', '...sw...'],
      { k: '#2a0a0e', n: '#5a1a20', s: '#3a0c10', w: '#e8e4dc' }, 'base');
    // The vessels: paler, their open ends dark.
    m.extra('heart', ['#bb3d46', '#b13a43', '#a6363f'], (f, i, j, w, h) => (f === 'top' ? '#3a0c10' : f === 'front' && i === 0 ? '#cf5a62' : null));
    m.extra('auricles', RED, (f, i, j, w) => (f === 'front' && i === w - 1 ? v : null));
  },
  // Noi: the whole-head gimp mask, red-lit eyeholes, the skeletal mouth, duct tape over the crown, a zip down the back.
  noi: m => {
    const M = ['#26232b', '#1e1c22', '#2e2b33'], T = ['#9a9a9a', '#8a8a8a', '#adadad'];
    m.fill(M, 'base');
    m.art('front', ['........', '..s..s..', '........', '.rH..Hr.', '........', '.tbtbtb.', '.btbtbt.', '........'], { s: '#3a3640', r: '#2a0e10', t: '#e4dcc8', b: '#3a2a26' }, 'base');
    for (let j = 1; j < 8; j++) m.px('back', 3, j, j % 2 ? '#6a6a72' : '#4a4a52', 'base');
    m.px('back', 4, 1, '#8a8a92', 'base');
    m.art('top', ['...TT...', '...TT...', 'TTTTTTTT', 'TTTTTTTT', '...TT...', '...TT...', '...TT...', '...TT...'], { T: T[0] }, 'hat');
    for (const k of ['front', 'back']) for (let i = 3; i <= 4; i++) m.px(k, i, 0, T[1], 'hat');
  },
  // Ebisu: the skull over her face, horns out of both sides, a cord round the back.
  ebisu: m => {
    const B = R.bone;
    m.art('front', ['.bbbbbb.', 'bbbbbbbb', 'bDDbbDDb', 'bD.bb.Db', 'bbbddbbb', '.bbbbbb.', '.tdtdtd.', '..bbbb..'], { b: B[0], D: '#16120f', d: '#3a3028', t: '#f2eee2' }, 'hat');
    for (const k of ['right', 'left']) for (let j = 1; j <= 6; j++) for (let i = 0; i < 8; i++) if (k === 'right' ? i >= 5 : i <= 2) m.px(k, i, j, B[1], 'hat');
    for (const k of ['right', 'left', 'back']) for (let i = 0; i < 8; i++) if (k === 'back' || (k === 'right' ? i < 5 : i > 2)) m.px(k, i, 3, '#3a3028', 'hat');
    m.extra('side_horns', ['#cfc6ae', '#bdb39b', '#a89d86']);
  },
  // Fujita: the red tengu half-mask, brows and slit eyes, its nose; the ushanka's fur band, crown and flaps.
  fujita: m => {
    const F = ['#6b4a30', '#5a3d27', '#7a5739', '#4a3220'], RED = ['#b52a22', '#9a221c', '#7f1b16'];
    m.art('front', ['FFFFFFFF', 'fFfFFfFf', 'RRRRRRRR', 'bbbRRbbb', 'R.RRRR.R', 'RRRRRRRR', '........', '........'], { F: F[0], f: F[3], R: RED[0], b: '#1c1414' }, 'hat');
    for (const k of ['right', 'left', 'back']) for (let j = 0; j < 3; j++) for (let i = 0; i < 8; i++) m.px(k, i, j, pick(F, i, j, 31), 'hat');
    m.cap('top', F, 'hat');
    m.extra('tengu', RED);
    m.extra('flaps', F);
  },
  // Turkey: the whole roast bird, eyeholes, crackling, two drumsticks and their bones.
  turkey: m => {
    const G = ['#c98a3d', '#b8722e', '#a3622a', '#8e5224'], C = '#6e3d1a';
    m.extra('turkey', G, (f, i, j, w, h, name) => {
      if (name === 'roast' && f === 'front' && j === 4 && (i === 3 || i === 6)) return '#120c08';
      if (name === 'roast' && hash(i * 3 + 1, j * 5 + (f.length), 61) > 0.86) return C;
      if (name === 'roast' && f === 'top' && hash(i, j, 62) > 0.7) return '#e0a556';
      return null;
    }, ['roast', 'drum_r']);
    m.extra('turkey', R.bone, null, ['bone_r']);
  },
  // Moroku: the luchador mask, white-trimmed eyes and mouth, laced up the back.
  moroku: m => {
    const M = ['#a8282c', '#8f2226', '#761c20'];
    m.fill(M, 'base');
    m.art('front', ['MMMwwMMM', 'MMwMMwMM', 'kwwkkwwk', 'wkHwwHkw', 'kwwkkwwk', 'MMMwwMMM', 'MM.HH.MM', 'MMMMMMMM'], { M: M[0], w: '#e8e4dc', k: '#141210' }, 'base');
    for (let j = 0; j < 8; j++) m.px('back', 3, j, '#e8e4dc', 'base'), m.px('back', 4, j, j % 2 ? '#141210' : '#e8e4dc', 'base');
  },
  // Beelzebub: his stitched mask with its horns and long tongue [CANON]; he makes the sorcerers' masks too.
  beelzebub: m => {
    m.fill(['#d9cfb8', '#cbc0a6', '#bab095'], 'base');
    m.art('front', ['..x..x..', 'xkkxxkkx', '.kHkkHk.', 'xkkxxkkx', '...xx...', '.xmmmmx.', '..mmmm..', '...xx...'], { x: '#2a2420', k: '#1a1614', m: '#3a1a1a' }, 'base');
    for (const face of ['right', 'left', 'back', 'top']) {
      const pts = face === 'top' ? [[3, 0], [3, 1], [3, 2], [3, 3], [4, 4], [4, 5], [4, 6], [4, 7]] : [[0, 3], [1, 3], [2, 4], [3, 4], [4, 4], [5, 3], [6, 3], [7, 3]];
      for (const [i, j] of pts) m.px(face, i, j, '#2a2420', 'base');
    }
    m.extra('horns', ['#1a1818', '#232020']);
    m.extra('tongue', ['#c2405a', '#a8344c', '#8e2a40']);
  },
  // Duston: the cone-shaped hood over the whole head, its eyeholes, the smoke mask over the mouth, blood and dirt.
  duston: m => {
    const W = ['#e6dfcf', '#d6cdb9', '#c2b8a2'];
    const stain = (f, i, j) => { const v = hash(i * 7 + j, j * 3 + f.length, 13); return v > 0.93 ? '#7a2a22' : v > 0.88 ? '#6b5a45' : null; };
    m.fill(W, 'base');
    m.art('front', ['........', '........', '.DD..DD.', '.DH..HD.', '........', '........', '........', '........'], { D: '#141010' }, 'base');
    m.art('front', ['........', '........', '........', '........', '.gggggg.', 'gGGooGGg', 'gGoOOoGg', '.gggggg.'], { g: '#4a4d51', G: '#5c5f63', o: '#2f3134', O: '#1e2022' }, 'hat');
    for (const k of ['right', 'left', 'back']) for (let i = 0; i < 8; i++) m.px(k, i, 5, '#3a3d41', 'hat');
    m.extra('cone', W, stain);
  },
};

// --- En [CANON: long red hair spiked up, a broad forehead, menacing eyes and no eyebrows; a mask that is only a
// mouthpiece, between a gas mask and a skull's mouth; loosely worn formal attire. RECON: the suit's colours].
CAST.en = () => {
  const sk = new Skin(101), H = ['#b3261e', '#9c2019', '#d1392b', '#7f1a14'];
  sk.fill('head', R.skinLight); hair(sk, H, 3, 8);
  sk.art('head', 'front', ['HH.HH.HH', '........', '........', '.wE..Ew.', '........', '.....s..', '........', '........'], { H: H[0], w: '#e8e4dc', E: '#2a1210', s: R.skinLight[2] });
  sk.extra('spikes', H, (f, i, j) => (f === 'top' ? '#d1392b' : null));
  MASKS.en(onSkin(sk));
  // A charcoal pinstripe suit worn open, a white shirt open at the neck, a red mushroom pin.
  const SUIT = ['#3a3236', '#322b2f', '#2a2427', '#221d20'];
  for (const p of ['body', ...ARMS, ...LEGS]) sk.fill(p, SUIT);
  for (const p of ['body', ...LEGS]) for (const face of SIDES) { const [x, y, w, h] = PARTS[p][face]; for (let i = 1; i < w; i += 3) for (let j = 0; j < h; j++) if (hash(x + i, j, 7) > 0.35) sk.img.px(x + i, y + j, '#4a4045'); }
  sk.art('body', 'front', ['..ssss..', '..sSSs..', '..wssw..', '..wwww..', '..wwww..', '.lwwwwl.', '..wwww..', '...ww...', '........', '........', '........', '........'], { s: R.skinLight[0], S: R.skinLight[1], w: '#e6e2da', l: '#1a1618' });
  sk.px('body', 'front', 6, 2, '#b3241f'); sk.px('body', 'front', 6, 3, '#e8e2d6');
  for (const a of ARMS) sk.band(a, 9, 9, R.shirt);
  hands(sk, R.skinLight); shoes(sk, R.shoes);
  return sk;
};

// --- Shin [CANON: tall and muscular, short blond hair, blue eyes, pale skin, a formal suit, a heart-shaped mask;
// stitches along his arms and hands from the surgery that gave him magic; a claw hammer].
CAST.shin = () => {
  const sk = new Skin(202), H = ['#e8d27a', '#d4bb5f', '#bfa548'];
  sk.fill('head', R.skinPale); hair(sk, H, 2, 6);
  MASKS.shin(onSkin(sk));
  // His blue eyes, looking out of the heart's eyeholes.
  sk.art('head', 'front', ['........', '........', '........', '.wb..bw.', '........', '........', '........', '........'], { w: '#eef0f2', b: '#3f6fb8' });
  // A black suit, white shirt and a dark tie; stitches across the forearms and hands.
  for (const p of ['body', ...ARMS, ...LEGS]) sk.fill(p, R.suit);
  sk.art('body', 'front', ['..wwww..', '..wtTw..', '.l.tT.l.', '...tT...', '...tT...', '...tT...', '...tT...', '....T...', '........', '........', '........', '........'], { w: '#e6e2da', t: '#2a1418', T: '#3a1c22', l: '#111013' });
  for (const a of ARMS) { sk.band(a, 9, 9, R.shirt); sk.band(a, 10, 11, R.skinPale); sk.cap(a, 'bottom', R.skinPale); for (const face of SIDES) { sk.px(a, face, 1, 10, '#6a3f38'); sk.px(a, face, 2, 11, '#6a3f38'); sk.px(a, face, 2, 10, '#8a5a50'); } }
  shoes(sk, R.shoes);
  return sk;
};

// --- Noi [CANON: very tall and muscular, red eyes; a purple zip-up tracksuit with her name on it, gloves and
// sneakers; a black gimp mask with an exposed skeletal mouth, patched with duct tape on top; duct tape round both
// forearms and calves].
CAST.noi = () => {
  const sk = new Skin(303), M = ['#26232b', '#1e1c22', '#2e2b33'], P = ['#7445ab', '#653c98', '#563285', '#472a70'], T = ['#9a9a9a', '#8a8a8a', '#adadad'];
  MASKS.noi(onSkin(sk));
  sk.px('head', 'front', 2, 3, '#d02a2a'); sk.px('head', 'front', 5, 3, '#d02a2a');
  for (const p of ['body', ...ARMS, ...LEGS]) sk.fill(p, P);
  // White stripes down the sleeves and legs, the zip, the name on the back (N O I as three marks).
  for (const p of [...ARMS, ...LEGS]) for (const face of ['right', 'left']) for (let j = 0; j < 10; j++) sk.px(p, face, 1, j, '#e0dcd4');
  for (let j = 0; j < 12; j++) sk.px('body', 'front', 4, j, j % 3 ? '#cfcac0' : '#9a96a0');
  sk.art('body', 'front', ['.PPPPPP.', 'cccccccc'], { c: P[0], P: P[3] });
  sk.art('body', 'back', ['........', '........', '........', 'w.w.w.w.', 'ww.w.ww.', 'w.ww.w.w', 'w.w.w.ww', '........'], { w: '#e8e4dc' });
  // Duct tape on the forearms and calves; black gloves; white sneakers.
  for (const a of ARMS) sk.band(a, 6, 7, T); hands(sk, R.black);
  for (const l of LEGS) sk.band(l, 6, 8, T);
  shoes(sk, R.white); for (const l of LEGS) sk.band(l, 11, 11, ['#9a948a']);
  return sk;
};

// --- Ebisu [CANON: short and skinny, short purple hair; a black turtleneck, purple leggings with chevron-like metal
// plates, black combat boots; a skull mask with horns out of both sides (manga); two small scythes held on her
// shoulders by the knapsack on her back].
CAST.ebisu = () => {
  const sk = new Skin(404), H = ['#7c4fa8', '#6b4294', '#5a3780'], B = R.bone;
  sk.fill('head', R.skinPale); hair(sk, H, 4, 8);
  sk.art('head', 'front', ['HHHHHHHH', 'H......H', '........', '.v....v.', '........', '........', '........', '........'], { H: H[1], v: '#7a4fb0' });
  sk.px('head', 'front', 2, 3, '#8a5cc0'); sk.px('head', 'front', 5, 3, '#8a5cc0');
  MASKS.ebisu(onSkin(sk));
  for (const p of ['body', ...ARMS]) sk.fill(p, R.black);
  sk.band('body', 0, 1, ['#2a2a2e']); // the roll neck
  hands(sk, R.skinPale);
  for (const l of LEGS) sk.fill(l, ['#6d4a9a', '#5f3f88', '#523676']);
  for (const l of LEGS) for (const j of [1, 4]) sk.img.art(PARTS[l].front[0], PARTS[l].front[1] + j, ['s..s', '.ss.'], { s: '#b9bec4' });
  shoes(sk, R.black, [8, 11]);
  sk.extra('scythes', ['#6b4a30', '#5a3d27', '#4a3220'], null, ['knapsack']);
  sk.extra('scythes', ['#3b2a1e', '#2e2118'], null, ['scythe_r']);
  sk.extra('scythes', ['#d4d8dc', '#bcc2c8', '#a4abb2'], null, ['scythe_r_blade', 'scythe_r_tip']);
  return sk;
};

// --- Fujita [CANON: scrawny; short, scraggly hair in black-and-white stripes; a tengu mask over the top half of the
// face and an ushanka; a black graphic T-shirt, green cargo pants, brown gloves, a red and blue backpack with white
// straps; devil funeral shoes].
CAST.fujita = () => {
  const sk = new Skin(505), F = ['#6b4a30', '#5a3d27', '#7a5739', '#4a3220'], RED = ['#b52a22', '#9a221c', '#7f1b16'];
  sk.fill('head', R.skinMid);
  for (const k of ['back', 'right', 'left']) for (let j = 3; j < 8; j++) for (let i = 0; i < 8; i++) if (k === 'back' || (k === 'right' ? i < 4 : i > 3)) sk.px('head', k, i, j, (i + (j > 5 ? 1 : 0)) % 2 ? '#e8e6e0' : '#1c1c1c');
  sk.art('head', 'front', ['........', '........', '........', '........', '........', '........', '..mmmm..', '........'], { m: '#7a4a3c' });
  sk.px('head', 'front', 1, 4, '#0e0a0a'); sk.px('head', 'front', 6, 4, '#0e0a0a');
  MASKS.fujita(onSkin(sk));
  // A black graphic T-shirt (a white skull print), bare forearms, brown gloves.
  for (const p of ['body', ...ARMS]) sk.fill(p, R.black);
  sk.art('body', 'front', ['........', '........', '..wwww..', '.wwkwkw.', '.wwwwww.', '..wkkw..', '..w..w..', '........', '........', '........', '........', '........'], { w: '#dedad2', k: '#a8322c' });
  for (const a of ARMS) sk.band(a, 4, 9, R.skinMid);
  hands(sk, ['#7a5532', '#6a482a']);
  // The backpack's straps over the shoulders.
  for (let j = 0; j < 8; j++) { sk.px('body', 'front', 1, j, '#e8e4dc'); sk.px('body', 'front', 6, j, '#e8e4dc'); }
  for (const l of LEGS) sk.fill(l, ['#4f5b33', '#434d2b', '#384124']);
  for (const l of LEGS) for (const face of ['right', 'left']) for (let j = 3; j <= 6; j++) for (let i = 0; i < 4; i++) if (j === 3 || i === 0 || i === 3) sk.px(l, face, i, j, '#2e3520');
  shoes(sk, R.shoes);
  sk.extra('backpack', ['#a8322c', '#922a25', '#7c231f'], (f, i, j, w, h) => (j >= h / 2 ? pick(['#2f4f8f', '#28447c', '#213a6a'], i, j, 4) : (f === 'back' && (i === 1 || i === w - 2) ? '#e8e4dc' : null)));
  return sk;
};

// --- Turkey [CANON: a mask shaped like a basted turkey over her whole head; cooking clothes including an apron and
// large mittens. RECON: the colours].
CAST.turkey = () => {
  const sk = new Skin(606), G = ['#c98a3d', '#b8722e', '#a3622a', '#8e5224'], C = '#6e3d1a';
  sk.fill('head', R.skinPale);
  MASKS.turkey(onSkin(sk));
  // A cook's white jacket with a double row of buttons, an apron over it, checked trousers, big oven mittens.
  for (const p of ['body', ...ARMS]) sk.fill(p, R.white);
  for (const j of [2, 4, 6, 8]) { sk.px('body', 'front', 2, j, '#9a948a'); sk.px('body', 'front', 5, j, '#9a948a'); }
  sk.art('body', 'front', ['........', '........', '........', '........', '........', '........', 'aaaaaaaa', 'aaaaaaaa', 'aaaaaaaa', 'aaaaaaaa', 'aaaaaaaa', 'ssssssss'], { a: '#d9cfb4', s: '#8a7a5a' }, true);
  for (const l of LEGS) { const [x, y] = PARTS[l].front; for (let j = 0; j < 10; j++) for (let i = 0; i < 4; i++) sk.img.px(x + i, y + j, (i + j) % 2 ? '#e2ded6' : '#26262a'); for (const face of ['right', 'left', 'back']) { const [fx, fy] = PARTS[l][face]; for (let j = 0; j < 10; j++) for (let i = 0; i < 4; i++) sk.img.px(fx + i, fy + j, (i + j) % 2 ? '#e2ded6' : '#26262a'); } }
  for (const l of LEGS) sk.art(l, 'front', ['aaaa', 'aaaa', 'aaaa', 'aaaa', 'aaaa', 'aaaa', 'aaaa'], { a: '#d9cfb4' }, true);
  for (const a of ARMS) { sk.band(a, 7, 11, ['#a8322c', '#922a25']); for (const face of SIDES) for (let j = 7; j <= 11; j++) for (let i = 0; i < 4; i++) if ((i + j) % 3 === 0) sk.px(a, face, i, j, '#e6ddd0'); sk.cap(a, 'bottom', ['#a8322c']); sk.band(a, 7, 11, ['#b8382f', '#a8322c'], true); }
  shoes(sk, R.shoes);
  return sk;
};

// --- Chidaruma [CANON: a skull head with big eye sockets and curly horns out of both sides, a long tongue over sharp
// teeth, a heavily muscled build with big arms and large wings, red eyes; a blue hoodie and two arm guards with chains
// and spikes; no trousers; hooves].
CAST.chidaruma = () => {
  const sk = new Skin(707), B = R.bone, ASH = ['#a89f94', '#958c81', '#82796f'];
  sk.fill('head', B);
  sk.art('head', 'front', ['bbbbbbbb', 'b......b', '.OOOOOO.', 'OO.OO.OO', 'OOO..OOO', '...nn...', 'tttttttt', 'tdtdtdtd'], { b: B[2], O: '#0c0a0a', n: '#3a3028', t: '#f2eee2', d: '#2a2220' });
  EYES.chidaruma = [[[1, 3], [6, 3]], EYEGLOW.red];
  for (const k of ['right', 'left']) { sk.px('head', k, k === 'right' ? 6 : 1, 3, '#2a2422'); sk.px('head', k, k === 'right' ? 6 : 1, 4, '#2a2422'); }
  sk.extra('ram', ['#4a3f38', '#3b322c', '#2d2622'], (f, i, j) => (j % 2 ? '#5e5048' : null));
  sk.extra('tongue', ['#c2405a', '#a8344c', '#8e2a40']);
  // The blue hoodie over a muscled body, hood down at the back of the neck, hem over the thighs.
  const BLUE = ['#3d5fae', '#34529a', '#2c4685', '#253a70'];
  for (const p of ['body', ...ARMS]) sk.fill(p, BLUE);
  sk.art('body', 'front', ['bbbbbbbb', '..d..d..', '..d..d..', '........', '........', '........', '........', 'pppppppp', 'p......p', 'pppppppp', '........', 'hhhhhhhh'], { b: BLUE[3], d: '#e6e2da', p: BLUE[3], h: BLUE[3] });
  sk.art('body', 'back', ['HHHHHHHH', 'HHHHHHHH', '.HHHHHH.', '..HHHH..'], { H: '#2a4178' }, true);
  for (const l of LEGS) sk.fill(l, ASH);
  for (const l of LEGS) sk.band(l, 0, 2, BLUE, true);
  for (const l of LEGS) for (const face of SIDES) for (let j = 3; j < 10; j++) if (hash(j, face.length, 3) > 0.6) sk.px(l, face, 1 + (j % 2), j, '#6e665c');
  sk.band('rleg', 10, 11, R.hoof); sk.band('lleg', 10, 11, R.hoof); sk.cap('rleg', 'bottom', R.hoof); sk.cap('lleg', 'bottom', R.hoof);
  hands(sk, ASH);
  sk.extra('guards', R.iron, (f, i, j) => (j === 2 || j === 5 ? (i % 2 ? '#8a8a92' : '#6a6a72') : null));
  sk.extra('guards_l', R.iron, (f, i, j) => (j === 2 || j === 5 ? (i % 2 ? '#8a8a92' : '#6a6a72') : null));
  for (const g of ['guards', 'guards_l']) sk.extra(g, ['#d8d8de', '#c2c2c8'], null, ['guard_r_spike_a', 'guard_r_spike_b', 'guard_l_spike_a', 'guard_l_spike_b']);
  sk.extra('wings', ['#3a2f3a', '#2f262f', '#463946'], (f, i, j, w, h, name) => {
    if (name.startsWith('wing_r') && name.length === 6) return pick(['#5b4d52', '#4d4045'], i, j, 2);
    if (name.endsWith('_l')) return pick(['#5b4d52', '#4d4045'], i, j, 2);
    return (i % 5 === 0 && f !== 'top') ? '#241c24' : null;
  });
  devilTail(sk, ASH);
  return sk;
};

// --- Haru, in her Devil form [CANON: an antlered, furry monster in winter jackets with the hood up and a scarf at
// the neck, two glowing eyes in the dark under the hood; a skull-like face close up. RECON: the colours].
CAST.haru = () => {
  const sk = new Skin(808), J = ['#6e6a4f', '#5e5a42', '#4e4b37', '#3f3d2d'], FUR = ['#4a3a2c', '#3d3024', '#56442f'];
  sk.fill('head', ['#0d0b0c', '#121011']);
  sk.art('head', 'front', ['........', '.k....k.', '.kE..Ek.', '..k..k..', '...kk...', '.k.kk.k.', '..k..k..', '........'], { k: '#262224', E: '#3a3420' });
  EYES.haru = [[[2, 2], [5, 2]], EYEGLOW.pale];
  // The hood on the hat layer, fur trim round the face.
  sk.fill('head', J, true);
  sk.art('head', 'front', ['tttttttt', 't......t', 't......t', 't......t', 't......t', 't......t', 't......t', 'tttttttt'], { t: '#d9d2c0' }, true);
  for (let j = 1; j <= 6; j++) for (let i = 1; i <= 6; i++) sk.img.d.fill(0, ((8 + j) * 128 + 40 + i) * 4, ((8 + j) * 128 + 40 + i) * 4 + 4);
  sk.extra('antlers', ['#cbb994', '#b4a27c', '#9a8963']);
  // A quilted puffer jacket, a long coat under it, a red scarf; fur at the hands; boots.
  for (const p of ['body', ...ARMS]) sk.fill(p, J);
  for (const p of ['body', ...ARMS]) for (const face of SIDES) for (const j of [3, 6, 9]) { const [x, y, w] = PARTS[p][face]; for (let i = 0; i < w; i++) sk.img.px(x + i, y + j, J[3]); }
  for (let j = 0; j < 12; j++) sk.px('body', 'front', 4, j, '#8a8670');
  hands(sk, FUR);
  for (const l of LEGS) sk.fill(l, FUR);
  shoes(sk, ['#2a2420', '#211c19']);
  sk.extra('robe', ['#5a4634', '#4d3c2c', '#403225'], (f, i, j) => (f === 'front' && i === 4 ? '#3a2d21' : null));
  sk.extra('scarf', ['#8e2b2b', '#7a2424', '#6a1f1f'], (f, i, j) => (i % 4 === 0 ? '#c9a86a' : null));
  return sk;
};

// --- Duston [CANON: a cone-shaped hood with a smoke mask over his mouth; big pope-like robes, usually stained with
// blood and dirt, adorned with collars and jewels; a priestly stole with upside-down crosses. RECON: the colours].
CAST.duston = () => {
  const sk = new Skin(909), W = ['#e6dfcf', '#d6cdb9', '#c2b8a2'];
  const stain = (fn = null) => (f, i, j, w, h, name) => { const v = hash(i * 7 + j, j * 3 + f.length, 13); return v > 0.93 ? '#7a2a22' : v > 0.88 ? '#6b5a45' : fn ? fn(f, i, j) : null; };
  MASKS.duston(onSkin(sk));
  sk.px('head', 'front', 2, 3, '#5a2a24'); sk.px('head', 'front', 5, 3, '#5a2a24');
  for (const p of ['body', ...ARMS, ...LEGS]) sk.fill(p, W);
  for (const p of ['body', ...ARMS, ...LEGS]) for (const face of SIDES) { const [x, y, w, h] = PARTS[p][face]; for (let j = 0; j < h; j++) for (let i = 0; i < w; i++) { const v = hash(x + i, y + j, 17); if (v > 0.94) sk.img.px(x + i, y + j, '#7a2a22'); else if (v > 0.9) sk.img.px(x + i, y + j, '#6b5a45'); } }
  // The gold collar with jewels; the red stole with upside-down gold crosses.
  sk.art('body', 'front', ['GGGGGGGG', 'GrGbGrGG', '.S....S.', '.S....S.', '.S....S.', '.c....c.', 'ccc..ccc', '.c....c.', '.S....S.', '.c....c.', 'ccc..ccc', '.c....c.'], { G: '#c9a43a', r: '#b3241f', b: '#2a6fb3', S: '#8c1f1f', c: '#d8b24a' });
  for (let i = 0; i < 8; i++) sk.px('body', 'back', i, 0, '#c9a43a');
  for (const a of ARMS) { sk.band(a, 9, 9, ['#c9a43a']); sk.band(a, 10, 11, ['#8a8280', '#7a7270']); sk.cap(a, 'bottom', ['#7a7270']); }
  sk.extra('robe', W, stain((f, i, j) => (f === 'front' && (i === 2 || i === 6) ? '#8c1f1f' : null)));
  shoes(sk, R.shoes);
  return sk;
};

// --- Moroku [CANON: a luchador mask, a fedora, dress shoes, a scarf and a long trench coat; an ordinary Devil's body
// with a regular face and small straight horns. RECON: the colours].
CAST.moroku = () => {
  const sk = new Skin(1010), M = ['#a8282c', '#8f2226', '#761c20'], TR = ['#a08a62', '#8f7a55', '#7d6a49'], DEV = ['#9c8f84', '#8a7e74', '#786d64'];
  MASKS.moroku(onSkin(sk));
  sk.px('head', 'front', 2, 3, '#2a1a14'); sk.px('head', 'front', 5, 3, '#2a1a14'); sk.px('head', 'front', 3, 6, '#5a3a32'); sk.px('head', 'front', 4, 6, '#5a3a32');
  sk.extra('horns', ['#1a1818', '#232020']);
  sk.extra('fedora', ['#3a2c22', '#2e231b', '#46362a'], (f, i, j, w, h, name) => (name === 'crown' && f !== 'top' && f !== 'bottom' && j === h - 2 ? '#141210' : null));
  for (const p of ['body', ...ARMS]) sk.fill(p, TR);
  sk.art('body', 'front', ['........', '..ll....', '..l.l...', '..l..lbb', '...l.l..', 'bbbbbbbb', '....l...', '....l...', '..b.l...', '....l...', '..b.l...', '....l...'], { l: '#6a5a3d', b: '#4a3b2a' });
  hands(sk, DEV);
  for (const l of LEGS) sk.fill(l, ['#2a2a2e', '#232327']);
  shoes(sk, R.shoes);
  sk.extra('robe', TR, (f, i, j, w, h) => (f === 'front' && (i === 4 || i === 5) ? '#6a5a3d' : j === 0 ? '#4a3b2a' : null));
  sk.extra('scarf', R.white);
  return sk;
};

// --- GuraGura [CANON: a diseased dog's head, a cross between a jackal and a Doberman, stained with blood, with
// completely white eyes; a white T-shirt under an open black vest, baggy black trousers and white sneakers; as a dog
// he has a long devil tail].
CAST.guragura = () => {
  const sk = new Skin(1111), D = ['#2e2622', '#3a302a', '#241d1a'];
  const sick = (f, i, j) => { const v = hash(i * 5 + f.length, j * 7, 19); return v > 0.9 ? '#6b4a46' : v > 0.85 ? '#8a1c1c' : v > 0.82 ? '#6e1414' : null; };
  sk.fill('head', D);
  sk.art('head', 'front', ['........', '.kk..kk.', '.WW..WW.', '........', '...rr...', '..r..r..', '........', '........'], { k: '#141010', W: '#e8e8e0', r: '#6e1414' });
  EYES.guragura = [[[1, 2], [2, 2], [5, 2], [6, 2]], EYEGLOW.white];
  for (const face of SIDES) for (let j = 0; j < 8; j++) for (let i = 0; i < 8; i++) { const c = sick(face, i, j); if (c && !(face === 'front' && j === 2)) sk.px('head', face, i, j, c); }
  sk.extra('snout', D, (f, i, j, w, h, name) => (name === 'snout' && f === 'front' && j === 0 ? '#0e0c0c' : name === 'jaw' && f === 'front' ? '#e8e2d6' : sick(f, i, j)));
  sk.extra('ears', D, (f, i, j) => (f === 'front' && i > 0 && j > 0 ? '#6b4a46' : null));
  // The white T-shirt, the open black vest, grey arms below the sleeves, baggy black trousers, white sneakers.
  for (const p of ['body', ...ARMS]) sk.fill(p, R.white);
  sk.art('body', 'front', ['vv....vv', 'vv....vv', 'vv....vv', 'vv....vv', 'vv..r.vv', 'vv....vv', 'vv.r..vv', 'vv....vv', 'vv....vv', 'vv....vv', 'vv....vv', 'vv....vv'], { v: '#1c1c1e', r: '#8a1c1c' });
  for (const face of ['right', 'left', 'back']) { const [x, y, w, h] = PARTS.body[face]; for (let j = 0; j < h; j++) for (let i = 0; i < w; i++) sk.img.px(x + i, y + j, pick(['#1c1c1e', '#232325'], i, j, 4)); }
  for (const a of ARMS) { sk.band(a, 0, 1, ['#1c1c1e']); sk.band(a, 4, 11, ['#5a524c', '#4e4742']); sk.cap(a, 'bottom', ['#4e4742']); }
  for (const l of LEGS) sk.fill(l, ['#222226', '#1b1b1f', '#29292d']);
  shoes(sk, R.white);
  devilTail(sk, R.black, R.black);
  return sk;
};

// --- Beelzebub [CANON: a stitched luchador mask with horns and a long tongue; denim sleeves and a black shirt; puffy
// pinstriped trousers to the knee; hairy hooved legs; a furry devil tail. He makes the special masks of sorcerers].
CAST.beelzebub = () => {
  const sk = new Skin(1212), M = ['#d9cfb8', '#cbc0a6', '#bab095'], FUR = ['#5a4532', '#4b3929', '#3d2e21'];
  MASKS.beelzebub(onSkin(sk));
  sk.px('head', 'front', 2, 2, '#7a5a3a'); sk.px('head', 'front', 5, 2, '#7a5a3a');
  sk.fill('body', R.black);
  for (const a of ARMS) sk.fill(a, ['#3d5a80', '#344e70', '#2b4160']);
  for (const a of ARMS) for (const face of SIDES) for (let j = 0; j < 10; j++) if (hash(j, face.length, 9) > 0.7) sk.px(a, face, 2, j, '#5a78a0');
  hands(sk, ['#5a524c', '#4e4742']);
  for (const l of LEGS) { sk.fill(l, FUR); for (const face of SIDES) { const [x, y, w] = PARTS[l][face]; for (let j = 0; j <= 5; j++) for (let i = 0; i < w; i++) sk.img.px(x + i, y + j, i % 2 ? '#6a6a72' : '#2b2b30'); } }
  for (const l of LEGS) sk.band(l, 0, 5, ['#2b2b30', '#33333a'], true);
  for (const l of LEGS) for (const face of SIDES) for (let i = 0; i < 4; i += 2) for (let j = 0; j <= 5; j++) sk.px(l, face, i, j, '#6a6a72', true);
  satyrLegs(sk, FUR, 6);
  devilTail(sk, FUR, ['#3d2e21', '#2e231a']);
  return sk;
};

// --- Hell's lesser Devils [CANON: Devils keep Hell running (its prison, its rebuilding of the dead); most look like
// the stereotypical devil, with pointy black horns, an arrow-tipped tail and a satyr look. RECON: faces and outfits,
// six of them by trade].
const DEVILS = [
  { skin: ['#3d3a3e', '#343135', '#2b292c'], outfit: 'warden' },
  { skin: ['#6e2a2a', '#5e2323', '#4e1d1d'], outfit: 'hooded' },
  { skin: ['#4f5a63', '#45505a', '#3b444c'], outfit: 'labourer' },
  { skin: ['#cfc4ae', '#bdb29b', '#a89d86'], outfit: 'butcher' },
  { skin: ['#8a4a2a', '#7a4024', '#6a371f'], outfit: 'reveller' },
  { skin: ['#5f6450', '#535745', '#474b3b'], outfit: 'chains' },
];
DEVILS.forEach((dv, n) => {
  CAST['devil_' + n] = () => {
    const sk = new Skin(1300 + n * 17), S = dv.skin;
    sk.fill('head', S);
    const brow = S[2];
    sk.art('head', 'front', ['........', '.bb..bb.', '..bbbb..', '.yk..ky.', '........', '...nn...', '.f....f.', '..mmmm..'], { b: brow, y: '#3a2a10', k: '#1a1410', n: '#1e1818', f: '#f2eee2', m: '#2a1414' });
    EYES['devil_' + n] = [[[1, 3], [6, 3]], EYEGLOW.yellow];
    sk.extra('horns', R.black);
    for (const p of ['body', ...ARMS]) sk.fill(p, S);
    for (const face of ['front', 'back']) for (let j = 2; j <= 8; j += 3) for (let i = 1; i < 7; i++) if (hash(i, j, n + face.length) > 0.75) sk.px('body', face, i, j, S[2]);
    hands(sk, S.map(c => c));
    satyrLegs(sk, R.goatFur, 5);
    for (const l of LEGS) sk.band(l, 0, 4, S);
    devilTail(sk, S);
    const L = ['#1a1716', '#221e1c'];
    if (dv.outfit === 'warden' || dv.outfit === 'hooded') {
      sk.art('body', 'front', ['L......L', '.L....L.', '..L..L..', '...LL...', '..L..L..', '.L....L.', 'LLLLLLLL', 'LLLgLLLL', 'LLLLLLLL', 'LLLLLLLL', 'LLLLLLLL', 'LLLLLLLL'], { L: L[0], g: '#c9a43a' });
      for (const l of LEGS) sk.art(l, 'front', ['LLLL', 'LLLL', 'LLLL', 'LLLL', 'LLLL', 'LLLL', 'LLLL'], { L: L[1] }, true);
      if (dv.outfit === 'hooded') { sk.fill('head', L, true); for (let j = 1; j < 8; j++) for (let i = 0; i < 8; i++) { const o = ((8 + j) * 128 + 40 + i) * 4; sk.img.d.fill(0, o, o + 4); } }
    } else if (dv.outfit === 'labourer') {
      for (const face of SIDES) { const [x, y, w, h] = PARTS.body[face]; for (let j = 3; j < h; j++) for (let i = 0; i < w; i++) sk.img.px(x + i, y + j, pick(['#6b4a2e', '#5c3f27'], i, j, 8)); }
      sk.art('body', 'front', ['.o....o.', '.o....o.', '.o....o.'], { o: '#6b4a2e' });
      for (const l of LEGS) sk.band(l, 0, 4, ['#6b4a2e', '#5c3f27']);
    } else if (dv.outfit === 'butcher') {
      sk.art('body', 'front', ['..aaaa..', '..aaaa..', '.aaaaaa.', '.aaaraa.', '.aaaaaa.', 'aaraaaaa', 'aaaaaaaa', 'aaaaaraa', 'aaaaaaaa', 'aaraaaaa', 'aaaaaaaa', 'aaaaaaaa'], { a: '#e6e2da', r: '#8a1c1c' }, true);
      for (const l of LEGS) sk.art(l, 'front', ['aaaa', 'araa', 'aaaa', 'aaar', 'aaaa', 'aaaa'], { a: '#e6e2da', r: '#8a1c1c' }, true);
    } else if (dv.outfit === 'reveller') {
      for (const p of ['body', ...ARMS]) for (const face of SIDES) { const [x, y, w] = PARTS[p][face]; const rows = p === 'body' ? 12 : 4; for (let j = 0; j < rows; j++) for (let i = 0; i < w; i++) if (!(p === 'body' && face === 'front' && i >= 3 && i <= 4)) sk.img.px(x + i + OUTER[p][0], y + j + OUTER[p][1], (hash(i, j, 21) > 0.7) ? '#e0b43a' : '#c43b2a'); }
    } else {
      sk.art('body', 'front', ['.k....k.', '.kkkkkk.', '.kkkkkk.', '.kkkkkk.', '.kkkkkk.', '.kkkkkk.', '.kkkkkk.', '.kkkkkk.', '.kkkkkk.'], { k: '#1c1c1e' });
      sk.art('body', 'front', ['........', '..g..g..', '...gg...', '..g..g..', '...gg...'], { g: '#d8b24a' }, true);
    }
    return sk;
  };
});

// Glowing eyes: one sheet per character that has them, only the eye pixels (rendered full bright).
function eyes(id) {
  const [pts, colour] = EYES[id];
  const img = new Img(128, 128);
  for (const [i, j] of pts) img.px(8 + i, 8 + j, colour);
  return img;
}

// --- Kikurage [CANON: a small pink chimeric creature with long fluffy ears, cloven hind legs and stumpy forelegs,
// tiny black horns and a Devil's tail; brown spots on the back; the long tongue hangs out; a red, stitched mask with
// holes for the horns]. Its own 64x64 sheet; the UVs match KikurageModel.
function kikurage() {
  const sk = new Skin(1414); sk.img = new Img(64, 64);
  const P = ['#e7a3b5', '#d98fa3', '#c97c92'], SPOT = '#8a5a3c';
  sk.box(0, 0, 6, 5, 10, P, (f, i, j) => (f === 'top' && hash(i, j, 3) > 0.78 ? SPOT : null));
  sk.box(0, 16, 6, 6, 5, P, (f, i, j) => {
    if (f === 'front') return { M: '#a82a2a', S: '#e8d8c8', k: '#120c0c', m: '#5a1a1a', p: '#d98fa3' }[['SMSMSM', 'MkMMkM', 'MMMMMM', 'SMSMSM', 'MMmmMM', 'pppppp'][j][i]];
    if (f === 'top') return i % 2 ? '#a82a2a' : '#922424';
    return null;
  });
  sk.box(22, 16, 2, 7, 2, ['#f0b8c6', '#e7a3b5', '#d98fa3']);
  sk.box(30, 16, 1, 2, 1, R.black);
  sk.box(34, 16, 1, 3, 1, ['#c2405a', '#a8344c']);
  sk.box(40, 16, 2, 5, 2, P, (f, i, j, w, h) => (j >= h - 1 ? '#5a4040' : null));
  sk.box(48, 16, 2, 5, 2, P, (f, i, j, w, h) => (j >= h - 1 ? '#1d1a19' : null));
  sk.box(0, 32, 1, 1, 5, P);
  sk.box(12, 32, 3, 1, 2, R.black);
  return sk.img;
}


// ---------------------------------------------------------------------------------------------------------------
// Jonson [CANON: a Hole sewer cockroach grown huge on the smoke in the waste water, 268 cm and 271 kg; he stands on his
// hind legs, an oval shell grey in the anime (brown in the manga) with its segmented belly to the front, two pairs of
// spiked arms with hooked claws, a small round glossy black head over a beak-like mouth of human teeth, the shell's
// two dark spikes at its foot; he wears ripped red high-top sneakers over white socks with blue stripes; wings under
// the shell]. His own model (JonsonParts.java, written here) and his own 128x128 sheet, life size: 43 pixels tall.
// Model space as the vanilla mobs': y down, the feet at y = 24, the front is -z.
// ---------------------------------------------------------------------------------------------------------------
const spike = (name, y, off = 1, side = -1) => N(name, 0, 0, side < 0 ? [-2, -0.5, -0.5, 2, 1, 1] : [0, -0.5, -0.5, 2, 1, 1], [side * off, y, 0], [0, 0, side * 30]);
const claw = name => N(name, 0, 0, [-1, 0, -1, 2, 2, 2], [0, 7, 0], [0, 0, 0], {}, [
  N(name + '_hook', 0, 0, [-0.5, 0, -0.5, 1, 3, 1], [-0.6, 1.8, 0], [0, 0, 28]),
  N(name + '_hook2', 0, 0, [-0.5, 0, -0.5, 1, 3, 1], [0.6, 1.8, 0], [0, 0, -28]),
]);
/** An arm: the upper segment (3 thick) and forearm (2 thick), each turned by its own [x, y, z] rotation. */
const arm = (name, pivot, upper, fore) => N(name, 0, 0, [-1.5, 0, -1.5, 3, 7, 3], pivot, upper, {}, [
  spike(name + '_spike', 3.5, 1.5),
  N(name + '_fore', 0, 0, [-1, 0, -1, 2, 7, 2], [0, 7, 0], fore, {}, [spike(name + '_fore_spike', 2), spike(name + '_fore_spike2', 5), claw(name + '_claw')]),
]);
const JONSON = [
  // The shell, an upright egg: widest about the middle, tapering to the shoulders and to a point between the legs. He
  // stands hunched, leaning forward over his feet, the head carried with the shell.
  N('body', 0, 0, [-9, -5, -5, 18, 10, 10], [0, 0, 0], [10, 0, 0], {}, [
    N('shell_cap', 0, 0, [-4, -13, -3, 8, 2, 6]),
    N('shell_top', 0, 0, [-6, -11, -4, 12, 3, 8]),
    N('shell_upper', 0, 0, [-8, -8, -4.5, 16, 3, 9]),
    N('shell_lower', 0, 0, [-8, 5, -4.5, 16, 3, 9]),
    N('shell_low', 0, 0, [-6, 8, -4, 12, 3, 8]),
    N('shell_tip', 0, 0, [-4, 11, -3, 8, 3, 6]),
    N('shell_point', 0, 0, [-2, 14, -2, 4, 2, 4]),
    N('cercus_r', 0, 0, [-1, 0, -1, 2, 7, 2], [-5.5, 10.5, 2], [0, 0, 25], {}, [N('cercus_r_tip', 0, 0, [-0.5, 0, -0.5, 1, 3, 1], [0, 7, 0])]),
    // The top pair reach forward, claws ready; the lower pair hang at the sides, a little forward.
    arm('arm_a_r', [-6.5, -8.5, -2], [-70, 0, 25], [45, 0, -10]),
    arm('arm_b_r', [-9, -2, -1.5], [-25, 0, 32], [-25, 0, -22]),
    N('head', 0, 0, [-3.5, -7, -3.5, 7, 7, 7], [0, -13, -2], [-10, 0, 0], {}, [
      N('jaw', 0, 0, [-2.5, 0, -4.5, 5, 3, 4], [0, -0.5, -0.5]),
    ]),
  ]),
  N('leg_r', 0, 0, [-1.5, 0, -1.5, 3, 8, 3], [-3.5, 4.4, 1], [0, 0, 18], {}, [
    spike('leg_r_spike', 4, 1.5),
    N('leg_r_shin', 0, 0, [-1.5, 0, -1.5, 3, 6, 3], [0, 8, 0], [0, 0, -18], {}, [
      spike('leg_r_shin_spike', 1.5, 1.5), spike('leg_r_shin_spike2', 4, 1.5),
      N('leg_r_sock', 0, 0, [-2, 0, -2, 4, 3, 4], [0, 6, 0], [0, 0, 0], {}, [
        N('leg_r_shoe', 0, 0, [-2.5, 0, -5, 5, 3, 7], [0, 3, 0]),
      ]),
    ]),
  ]),
];
// Both sides: every *_r part has its mirror.
const withMirrors = parts => parts.flatMap(p => (p.name.endsWith('_r') ? [p, mirror(p)] : [{ ...p, kids: withMirrors(p.kids) }]));
const JONSON_PARTS = withMirrors(JONSON);
// Shelf-pack every box on the 128x128 sheet; a mirrored part reuses its original's UVs.
{
  let x = 0, y = 0, row = 0;
  const uv = {};
  const place = n => {
    const key = n.name.replace(/_l(?=_|$)/g, '_r');
    if (!uv[key]) {
      const [, , , w, h, d] = n.box, fw = Math.ceil(2 * (w + d)), fh = Math.ceil(d + h);
      if (x + fw > 128) { x = 0; y += row; row = 0; }
      uv[key] = [x, y]; x += fw; row = Math.max(row, fh);
      if (y + fh > 128) throw new Error('Jonson sheet full');
    }
    [n.u, n.v] = uv[key];
    n.kids.forEach(place);
  };
  JONSON_PARTS.forEach(place);
}
{
  let jj = '', m = 0;
  const go = (n, parentVar) => {
    const v = 'j' + (m++);
    const [x, y, z, w, h, d] = n.box;
    jj += `        PartDefinition ${v} = ${parentVar}.addOrReplaceChild("${n.name}", CubeListBuilder.create().texOffs(${n.u}, ${n.v})${n.mirror ? '.mirror()' : ''}\n`
      + `                .addBox(${f(x)}, ${f(y)}, ${f(z)}, ${f(w)}, ${f(h)}, ${f(d)}),\n`
      + `                PartPose.offsetAndRotation(${f(n.pivot[0])}, ${f(n.pivot[1])}, ${f(n.pivot[2])}, ${f(n.rot[0])} * D, ${f(n.rot[1])} * D, ${f(n.rot[2])} * D));\n`;
    n.kids.forEach(k => go(k, v));
  };
  JONSON_PARTS.forEach(p => go(p, 'root'));
  const jf = `package com.dorohedoro.hole.client.entity;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** GENERATED by {@code tools/ui/gen-cast.mjs}; edit the table there and run it again. Jonson's model, life size. */
public final class JonsonParts {
    private JonsonParts() {}

    private static final float D = (float) (Math.PI / 180.0);

    @SuppressWarnings("unused")
    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
${jj}        return LayerDefinition.create(mesh, 128, 128);
    }
}
`;
  if (!preview) fs.writeFileSync(path.join(ROOT, 'src/main/java/com/dorohedoro/hole/client/entity/JonsonParts.java'), jf);
}

function jonson() {
  const sk = new Skin(1515);
  const GREY = ['#a7a9b0', '#9d9fa6', '#93959c', '#898b92'], SEAM = '#5f6168', EDGE = '#6e7077';
  const LIMB = ['#b4b6bd', '#a8aab1', '#9c9ea5'], DARK = ['#3a3b40', '#2e2f33'];
  const each = (fn) => { const go = n => { fn(n); n.kids.forEach(go); }; JONSON_PARTS.forEach(go); };
  const done = new Set();
  each(n => {
    const key = n.name.replace(/_l(?=_|$)/g, '_r');
    if (done.has(key)) return;
    done.add(key);
    const [, , , w, h, d] = n.box, name = n.name;
    let ramp = LIMB, fn = null;
    if (/^(body|shell_)/.test(name)) {
      ramp = GREY;
      // The belly to the front in plates, a seam down the middle; the back's shell smooth with the wings' split.
      fn = (face, i, j, fw, fh) => {
        if (face === 'front') return (j % 3 === 2) ? SEAM : (i === Math.floor(fw / 2) ? EDGE : (i === 0 || i === fw - 1) ? EDGE : null);
        if (face === 'back') return i === Math.floor(fw / 2) || i === Math.floor(fw / 2) - 1 ? SEAM : (j % 5 === 4 ? EDGE : null);
        if (face === 'right' || face === 'left') return (j % 3 === 2) ? EDGE : null;
        return null;
      };
    } else if (/cercus|spike|hook/.test(name)) {
      ramp = DARK;
    } else if (name === 'head') {
      ramp = ['#1c1c21', '#222228', '#18181c'];
      fn = (face, i, j) => (face === 'front' && i === 1 && j === 1 ? '#e8e8ec' : face === 'front' && i === 2 && j === 1 ? '#8a8a92'
        : face === 'top' && i === 1 && j === 4 ? '#5a5a62' : (face === 'right' || face === 'left') && j === 1 && i === 2 ? '#4a4a52' : null);
    } else if (name === 'jaw') {
      ramp = ['#c4687c', '#b55c70', '#a65264'];
      // Human teeth in pink gums: a top row and a bottom row.
      fn = (face, i, j, fw, fh) => {
        if (face === 'front') return j === 0 || j === 2 ? (i % 2 ? '#d6ceba' : '#ece6d6') : j === 1 ? '#3a1418' : null;
        if ((face === 'right' || face === 'left') && j !== 1 && i < 2) return '#ece6d6';
        return null;
      };
    } else if (/antenna/.test(name)) {
      ramp = ['#2a2a30', '#36363c'];
    } else if (/claw$/.test(name)) {
      ramp = ['#8e9097', '#7e8087'];
    } else if (/sock/.test(name)) {
      ramp = ['#ecebe6', '#dedcd6', '#d2d0ca'];
      fn = (face, i, j) => (face !== 'top' && face !== 'bottom' && j === 1 ? '#3a5fae' : null);
    } else if (/shoe/.test(name)) {
      ramp = ['#b3302a', '#a62c27', '#972822'];
      // A red high-top: white rubber sole and toe cap, white laces, a white star on the outer side; ripped at the heel.
      fn = (face, i, j, fw, fh) => {
        if (face === 'bottom') return '#e6e2d8';
        if (face !== 'top' && j === fh - 1) return '#e6e2d8';
        if (face === 'front' && j >= 1) return '#ece8de';
        if (face === 'top') return i >= 1 && i <= 2 && j % 2 === 0 ? '#f0ece4' : (j === fh - 1 ? '#7a1c18' : null);
        if (face === 'right' && i >= 2 && i <= 3 && j === 1) return '#f4f0e8';
        if (face === 'back' && j === 0 && i === 1) return '#3a1210';
        return null;
      };
    } else if (/^leg/.test(name) || /^arm/.test(name)) {
      fn = (face, i, j, fw, fh) => (j === 0 || j === fh - 1 ? EDGE : null);
    }
    sk.box(n.u, n.v, w, h, d, ramp, fn, name);
  });
  return sk.img;
}

// ---------------------------------------------------------------------------------------------------------------
fs.mkdirSync(TEX, { recursive: true });
const ids = Object.keys(CAST);
const sheet = new Img(64 * ids.length, 64);
for (const [n, id] of ids.entries()) {
  const img = CAST[id]().img;
  img.save(path.join(TEX, id + '.png'));
  if (EYES[id]) eyes(id).save(path.join(TEX, id + '_eyes.png'));
  for (let y = 0; y < 64; y++) for (let x = 0; x < 64; x++) { const c = img.get(x, y); if (c[3]) sheet.px(n * 64 + x, y, c); }
}
kikurage().save(path.join(TEX, 'kikurage.png'));
jonson().save(path.join(TEX, 'jonson.png'));

// ---------------------------------------------------------------------------------------------------------------
// 3. The wearable masks: each mask's 64x64 sheet (painted by the same MASKS strokes as the characters), and its item
// icon, rendered from the mask's own model: a three-quarter view, nearest texels, sides shaded as vanilla's are, the
// silhouette's edge darkened.
// ---------------------------------------------------------------------------------------------------------------
const MASK_TEX = preview || path.join(ROOT, 'src/main/resources/assets/dorohedoro/textures/models/armor');
const ICON_TEX = preview || path.join(ROOT, 'src/main/resources/assets/dorohedoro/textures/item');

/** A cube's six faces as (normal axis, sign, texture rect, texel at a point on it). */
const rad = a => a * Math.PI / 180;
const rotX = (p, a) => [p[0], p[1] * Math.cos(a) - p[2] * Math.sin(a), p[1] * Math.sin(a) + p[2] * Math.cos(a)];
const rotY = (p, a) => [p[0] * Math.cos(a) + p[2] * Math.sin(a), p[1], -p[0] * Math.sin(a) + p[2] * Math.cos(a)];
const rotZ = (p, a) => [p[0] * Math.cos(a) - p[1] * Math.sin(a), p[0] * Math.sin(a) + p[1] * Math.cos(a), p[2]];
/** The cubes of a mask in model space: each with its transform (a chain of [pivot, rot] from the head outwards). */
function maskCubes(mask) {
  const cubes = [{ u: 0, v: 0, box: [-4, -8, -4, 8, 8, 8], grow: MASK_GROW, mirror: false, chain: [] }];
  const go = (n, chain) => {
    const c = [...chain, [n.pivot, n.rot]];
    cubes.push({ u: n.u, v: n.v, box: n.box, grow: n.grow, mirror: n.mirror, chain: c });
    n.kids.forEach(k => go(k, c));
  };
  for (const g of MASK_NODES[mask]) g.parts.forEach(p => go(p, []));
  return cubes;
}
/** Local point -> model space (ModelPart: translate by the pivot, then rotate Z*Y*X, outermost first). */
const toModel = (p, chain) => {
  for (let i = chain.length - 1; i >= 0; i--) {
    const [pv, r] = chain[i];
    p = rotZ(rotY(rotX(p, rad(r[0])), rad(r[1])), rad(r[2]));
    p = [p[0] + pv[0], p[1] + pv[1], p[2] + pv[2]];
  }
  return p;
};
const toLocal = (p, chain) => {
  for (const [pv, r] of chain) {
    p = [p[0] - pv[0], p[1] - pv[1], p[2] - pv[2]];
    p = rotX(rotY(rotZ(p, -rad(r[2])), -rad(r[1])), -rad(r[0]));
  }
  return p;
};
const vecLocal = (v, chain) => { for (const [, r] of chain) v = rotX(rotY(rotZ(v, -rad(r[2])), -rad(r[1])), -rad(r[0])); return v; };
const vecModel = (v, chain) => { for (let i = chain.length - 1; i >= 0; i--) { const r = chain[i][1]; v = rotZ(rotY(rotX(v, rad(r[0])), rad(r[1])), rad(r[2])); } return v; };

/** The texel a cube shows at a point on its surface (box-relative, before growing), or null where it is see-through. */
function texel(img, c, face, rx, ry, rz) {
  const [, , , w, h, d] = c.box, { u, v } = c;
  const cl = (a, n) => Math.min(n - 1, Math.max(0, Math.floor(a)));
  let tx, ty;
  if (c.mirror) { rx = w - rx; face = face === 'east' ? 'west' : face === 'west' ? 'east' : face; }
  switch (face) {
    case 'north': tx = u + d + cl(rx, w); ty = v + d + cl(ry, h); break; // -z, the front
    case 'south': tx = u + 2 * d + w + cl(w - rx, w); ty = v + d + cl(ry, h); break;
    case 'west': tx = u + cl(d - rz, d); ty = v + d + cl(ry, h); break; // -x, the model's right
    case 'east': tx = u + d + w + cl(rz, d); ty = v + d + cl(ry, h); break;
    case 'up': tx = u + d + cl(rx, w); ty = v + cl(d - rz, d); break;
    default: tx = u + d + w + cl(rx, w); ty = v + cl(rz, d); break;
  }
  const px = img.get(tx, ty);
  return px[3] > 0 ? px : null;
}

/** Ray-casts the mask in a three-quarter view at `res` pixels; returns rows of [r,g,b,a] (a=0 for none). */
function renderMask(img, mask, res, yaw = -32, pitch = 22, opts = {}) {
  const cubes = opts.cubes || maskCubes(mask);
  // View: model space turned so the face looks out at the viewer, a little from the model's right and from above.
  const view = p => rotX(rotY([p[0], -p[1], p[2]], rad(yaw)), rad(-pitch)); // y up in view space
  const unview = p => { const q = rotY(rotX(p, rad(pitch)), -rad(yaw)); return [q[0], -q[1], q[2]]; };
  let lo = [1e9, 1e9], hi = [-1e9, -1e9];
  if (!opts.frame) for (const c of cubes) {
    const [x, y, z, w, h, d] = c.box, g = c.grow;
    for (const cx of [x - g, x + w + g]) for (const cy of [y - g, y + h + g]) for (const cz of [z - g, z + d + g]) {
      const q = view(toModel([cx, cy, cz], c.chain));
      lo = [Math.min(lo[0], q[0]), Math.min(lo[1], q[1])]; hi = [Math.max(hi[0], q[0]), Math.max(hi[1], q[1])];
    }
  }
  const [cx, cy, span] = opts.frame || [(lo[0] + hi[0]) / 2, (lo[1] + hi[1]) / 2, Math.max(hi[0] - lo[0], hi[1] - lo[1])];
  const out = [];
  const dir = unview([0, 0, 1]); // the ray runs into the screen (view -z is toward the viewer)
  for (let j = 0; j < res; j++) {
    const row = [];
    for (let i = 0; i < res; i++) {
      const sx = cx + ((i + 0.5) / res - 0.5) * span, sy = cy - ((j + 0.5) / res - 0.5) * span;
      const o = unview([sx, sy, -100]);
      let best = null;
      for (const c of cubes) {
        const [x, y, z, w, h, d] = c.box, g = c.grow;
        const lo3 = [x - g, y - g, z - g], hi3 = [x + w + g, y + h + g, z + d + g];
        const lo_ = toLocal(o, c.chain), ld = vecLocal(dir, c.chain);
        // Slab test, keeping both the entry and the exit (cutout, no culling: the inside shows through holes).
        let t0 = -1e9, t1 = 1e9, a0 = -1, a1 = -1;
        for (let k = 0; k < 3; k++) {
          if (Math.abs(ld[k]) < 1e-9) { if (lo_[k] < lo3[k] || lo_[k] > hi3[k]) { t0 = 1; t1 = 0; } continue; }
          let ta = (lo3[k] - lo_[k]) / ld[k], tb = (hi3[k] - lo_[k]) / ld[k];
          if (ta > tb) [ta, tb] = [tb, ta];
          if (ta > t0) { t0 = ta; a0 = k; }
          if (tb < t1) { t1 = tb; a1 = k; }
        }
        if (t0 > t1) continue;
        for (const [t, ax] of [[t0, a0], [t1, a1]]) {
          if (best && t >= best.t) break;
          const p = [0, 1, 2].map(k => lo_[k] + ld[k] * t);
          const rel = [0, 1, 2].map(k => (p[k] - lo3[k]) / (hi3[k] - lo3[k]) * [w, h, d][k]);
          const hiSide = Math.abs(p[ax] - hi3[ax]) < 1e-6;
          const face = ax === 0 ? (hiSide ? 'east' : 'west') : ax === 1 ? (hiSide ? 'down' : 'up') : (hiSide ? 'south' : 'north');
          if (opts.plate && c === cubes[0] && face !== 'north') continue;
          const col = texel(img, c, face, rel[0], rel[1], rel[2]);
          if (!col) continue;
          const n = [0, 0, 0]; n[ax] = hiSide ? 1 : -1;
          const nv = view(vecModel(n, c.chain));
          // Vanilla-like: lit from above and the front; faces seen from inside a hole are in shadow.
          const facing = nv[2] < 0 ? 1 : 0.55;
          const shade = facing * (0.62 + 0.26 * Math.max(0, nv[1]) + 0.22 * Math.max(0, -nv[2]));
          best = { t, col: [...col.slice(0, 3).map(v => Math.min(255, Math.round(v * Math.min(1.08, shade)))), 255] };
          break;
        }
      }
      row.push(best ? best.col : [0, 0, 0, 0]);
    }
    out.push(row);
  }
  out.frame = [cx, cy, span];
  return out;
}

/** Renders twice: once to find what actually shows, then framed tightly on it. */
function framed(img, mask, res, yaw, pitch, opts = {}) {
  const R0 = 96, first = renderMask(img, mask, R0, yaw, pitch, opts), [cx, cy, span] = first.frame;
  let i0 = R0, i1 = -1, j0 = R0, j1 = -1;
  first.forEach((row, j) => row.forEach((c, i) => { if (c[3]) { i0 = Math.min(i0, i); i1 = Math.max(i1, i); j0 = Math.min(j0, j); j1 = Math.max(j1, j); } }));
  const x0 = cx + (i0 / R0 - 0.5) * span, x1 = cx + ((i1 + 1) / R0 - 0.5) * span;
  const y0 = cy - (j0 / R0 - 0.5) * span, y1 = cy - ((j1 + 1) / R0 - 0.5) * span;
  return renderMask(img, mask, res, yaw, pitch, { ...opts, frame: [(x0 + x1) / 2, (y0 + y1) / 2, Math.max(x1 - x0, y0 - y1) * 1.02] });
}
/** Masks that are only a plate over the face: their icons leave out the straps round the head. */
const PLATES = ['en', 'ebisu'];

/** A 16x16 icon: rendered 4x over, each pixel the commonest colour of its 16 samples, the silhouette's edge darkened. */
function maskIcon(img, mask) {
  const S = 4, N = 14, big = framed(img, mask, N * S, -28, 18, { plate: PLATES.includes(mask) });
  const icon = new Img(16, 16);
  const cells = [];
  for (let j = 0; j < N; j++) for (let i = 0; i < N; i++) {
    const tally = new Map();
    let solid = 0;
    for (let b = 0; b < S; b++) for (let a = 0; a < S; a++) {
      const c = big[j * S + b][i * S + a];
      if (!c[3]) continue;
      solid++;
      const key = c.join(',');
      tally.set(key, (tally.get(key) || 0) + 1);
    }
    if (solid < 6) continue;
    const key = [...tally.entries()].sort((x, y) => y[1] - x[1] || (x[0] < y[0] ? -1 : 1))[0][0];
    cells.push([i + 1, j + 1, key.split(',').map(Number)]);
  }
  for (const [x, y, c] of cells) icon.px(x, y, c);
  const solid = (x, y) => x >= 0 && y >= 0 && x < 16 && y < 16 && icon.get(x, y)[3] > 0;
  const edge = [];
  for (const [x, y] of cells) if (!solid(x - 1, y) || !solid(x + 1, y) || !solid(x, y - 1) || !solid(x, y + 1)) edge.push([x, y]);
  for (const [x, y] of edge) { const c = icon.get(x, y); icon.d.set([Math.round(c[0] * 0.55), Math.round(c[1] * 0.55), Math.round(c[2] * 0.55), 255], (y * 16 + x) * 4); }
  return icon;
}

fs.mkdirSync(MASK_TEX, { recursive: true });
const maskSheets = [];
for (const mask of Object.keys(MASK_GROUPS)) {
  const sk = new Skin(SEEDS[mask]);
  sk.img = new Img(64, 64);
  MASKS[mask](onSheet(sk, mask));
  sk.img.save(path.join(MASK_TEX, mask + '_mask_layer_1.png'));
  maskIcon(sk.img, mask).save(path.join(ICON_TEX, mask + '_mask.png'));
  maskSheets.push([mask, sk.img]);
}
// For review: per mask, its icon at 8x, then the model at 128px from the front three-quarter, the side and the back.
if (preview) {
  const C = 128, review = new Img(C * 4, C * maskSheets.length);
  maskSheets.forEach(([m, img], n) => {
    const ic = maskIcon(img, m).scaled(8);
    for (let y = 0; y < C; y++) for (let x = 0; x < C; x++) review.px(x, n * C + y, ic.get(x, y));
    [[-32, 22], [-90, 10], [160, 18]].forEach(([yaw, pitch], k) => {
      const r = renderMask(img, m, C, yaw, pitch);
      for (let y = 0; y < C; y++) for (let x = 0; x < C; x++) if (r[y][x][3]) review.px(C * (k + 1) + x, n * C + y, r[y][x]);
    });
  });
  review.save(path.join(preview, 'masks-review.png'));
}

// Shin's claw hammer [CANON], as a held item: a steel head with a split claw, a wooden handle, a dark outline.
{
  const h = new Img(16, 16);
  h.art(0, 0, [
    '................',
    '....oo..........',
    '...oCCo.........',
    '....oCCo........',
    '.....oSSo.......',
    '......oSSoo.....',
    '.....ooSSSSo....',
    '....oWooSSSSo...',
    '...oWWo.oSSSo...',
    '..oWWo...oSo....',
    '.oWWo.....o.....',
    'oWWo............',
    'oWo.............',
    '.o..............',
    '................',
    '................',
  ], { o: '#1c1a1a', C: '#9aa2aa', S: '#c8cdd2', W: '#7a5532' });
  for (const [x, y] of [[8, 5], [9, 6], [10, 7], [11, 8]]) h.px(x, y, '#e8ecef');
  for (const [x, y] of [[3, 9], [2, 10], [1, 11]]) h.px(x, y, '#5a3d24');
  h.save(preview ? path.join(preview, 'claw_hammer.png') : path.join(ROOT, 'src/main/resources/assets/dorohedoro/textures/item/claw_hammer.png'));
}
if (preview) sheet.scaled(4).save(path.join(preview, 'cast-sheet-4x.png'));
// For review: Jonson from the front three-quarter, the side and the back.
if (preview) {
  const img = jonson(), cubes = [];
  const go = (n, chain) => { const c = [...chain, [n.pivot, n.rot]]; cubes.push({ u: n.u, v: n.v, box: n.box, grow: 0, mirror: n.mirror, chain: c }); n.kids.forEach(k => go(k, c)); };
  JONSON_PARTS.forEach(n => go(n, []));
  const C = 320, out = new Img(C * 3, C);
  [[-25, 12], [-90, 5], [155, 15]].forEach(([yaw, pitch], k) => { const r = framed(img, null, C, yaw, pitch, { cubes }); for (let y = 0; y < C; y++) for (let x = 0; x < C; x++) if (r[y][x][3]) out.px(C * k + x, y, r[y][x]); });
  out.save(path.join(preview, 'jonson-review.png'));
}
console.log('wrote', ids.length, 'cast skins,', Object.keys(EYES).length, 'eye sheets, Kikurage' + (preview ? '' : ', and CastParts.java'));
