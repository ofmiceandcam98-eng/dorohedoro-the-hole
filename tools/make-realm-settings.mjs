// Rebuilds the noise settings for the Sorcerers' World and Hell from the pinned client jar.
// Node port of make-realm-settings.ps1 (same output). Run: node tools/make-realm-settings.mjs [client.jar]
//
// Sorcerers' World keeps vanilla's natural terrain, caves and aquifers, and blends it into flat basins where cities sit.
// The basin noise is also routed through the climate "depth" slot, which terrain does not read, so the biome source can
// find city land without any shared state.
//
// Hell is built from scratch and deliberately avoids the Nether's shape: open wastes under an open sky, tablelands,
// caverns, and huge curved horns. There is no lava sea and no ceiling.
import { execFileSync } from 'node:child_process';
import { mkdirSync, writeFileSync } from 'node:fs';
import { dirname } from 'node:path';
import { homedir } from 'node:os';

const jar = process.argv[2] ?? `${homedir()}/.gradle/caches/neoformruntime/artifacts/minecraft_1.21.1_client.jar`;
const outDir = 'src/main/resources/data/dorohedoro/worldgen/noise_settings';
const vanilla = JSON.parse(execFileSync('unzip', ['-p', jar, 'data/minecraft/worldgen/noise_settings/overworld.json'], { encoding: 'utf8' }));

const gradient = (fromY, toY, fromValue, toValue) => ({ type: 'minecraft:y_clamped_gradient', from_y: fromY, to_y: toY, from_value: fromValue, to_value: toValue });
const op = (type, a, b) => ({ type: `minecraft:${type}`, argument1: a, argument2: b });
const noise = (name, xz, y) => ({ type: 'minecraft:noise', noise: name, xz_scale: xz, y_scale: y });
const clamp = (input, min, max) => ({ type: 'minecraft:clamp', input, min, max });
const square = (a) => ({ type: 'minecraft:square', argument: a });

const save = (object, path) => {
  mkdirSync(dirname(path), { recursive: true });
  const json = JSON.stringify(object, null, 2);
  writeFileSync(path, json + '\n');
  console.log(`wrote ${path} (${json.length} chars)`);
};

// Noise parameters. firstOctave sets feature size: -9 is roughly 512 blocks, -6 roughly 64.
save({ firstOctave: -9, amplitudes: [1.0, 1.0, 0.5] }, 'src/main/resources/data/dorohedoro/worldgen/noise/city_basin.json');
save({ firstOctave: -6, amplitudes: [1.0, 0.5] }, 'src/main/resources/data/dorohedoro/worldgen/noise/hell_horns.json');
save({ firstOctave: -9, amplitudes: [1.0, 0.5] }, 'src/main/resources/data/dorohedoro/worldgen/noise/hell_regions.json');
save({ firstOctave: -7, amplitudes: [1.0, 0.75, 0.5] }, 'src/main/resources/data/dorohedoro/worldgen/noise/hell_mesas.json');
save({ firstOctave: -5, amplitudes: [1.0, 0.5, 0.25] }, 'src/main/resources/data/dorohedoro/worldgen/noise/hell_ground.json');

// Caves shared by city basins: vanilla's underground, capped so nothing natural opens under foundations.
const caveLayer = op('mul', 4.0, square(noise('minecraft:cave_layer', 1.0, 8.0)));
const cheese = clamp(op('add', 0.27, noise('minecraft:cave_cheese', 1.0, 0.6666666666666666)), -1.0, 1.0);
const caves = op('min', op('min', op('add', caveLayer, cheese), 'minecraft:overworld/caves/entrances'),
  op('add', 'minecraft:overworld/caves/spaghetti_2d', 'minecraft:overworld/caves/spaghetti_roughness_function'));

// --- Sorcerers' World ---------------------------------------------------------------------------------------------
// The basin noise, raised around the origin (dorohedoro:origin_basin, OriginBasin.java) so the land where doors from the
// Hole's spawn arrive one-to-one is always a city basin, never open sea.
const basin = op('max', noise('dorohedoro:city_basin', 1.0, 0.0), { type: 'dorohedoro:origin_basin', value: 0.6, plateau: 320, radius: 560 });
const mask = clamp(op('mul', op('add', basin, -0.30), 7.0), 0.0, 1.0);
const inverse = op('add', 1.0, op('mul', -1.0, mask));
const cityGround = op('min', gradient(68, 76, 2.0, -2.0), op('max', op('max', caves, gradient(30, 48, -1.5, 1.5)), gradient(-64, -56, 1.5, -1.5)));

const natural = vanilla.noise_router.final_density.argument1.argument.argument2.argument.argument;
const blended = op('add', op('mul', mask, cityGround), op('mul', inverse, natural));
const finalDensity = structuredClone(vanilla.noise_router.final_density);
finalDensity.argument1.argument.argument2.argument.argument = blended;

save({
  aquifers_enabled: true,
  default_block: vanilla.default_block,
  default_fluid: vanilla.default_fluid,
  disable_mob_generation: false,
  legacy_random_source: false,
  noise: vanilla.noise,
  noise_router: { ...vanilla.noise_router, final_density: finalDensity, depth: basin },
  ore_veins_enabled: true,
  sea_level: 63,
  spawn_target: vanilla.spawn_target,
  surface_rule: vanilla.surface_rule,
}, `${outDir}/sorcerers_world.json`);

// --- Hell ---------------------------------------------------------------------------------------------------------
// Column height comes from three layers: gently broken ground around y=70, flat-topped mesas, and horns.
const slope = op('add', gradient(30, 270, 1.0, -1.0), -0.667);
const ground = op('mul', 0.05, noise('dorohedoro:hell_ground', 1.0, 0.0));
const mesa = op('mul', 0.30, clamp(op('mul', op('add', noise('dorohedoro:hell_mesas', 1.0, 0.0), -0.32), 9.0), 0.0, 1.0));

// Regions decide where horns stand. Everywhere else stays open waste.
const regions = noise('dorohedoro:hell_regions', 1.0, 0.0);
const hornField = clamp(op('mul', op('add', regions, 0.05), 6.0), 0.0, 1.0);

// Shifting the sample point with height bends a straight spike into a curved horn.
const hornNoise = {
  type: 'minecraft:shifted_noise', noise: 'dorohedoro:hell_horns',
  shift_x: gradient(70, 280, 0.0, 34.0), shift_y: 0.0, shift_z: gradient(90, 280, 0.0, -18.0),
  xz_scale: 1.0, y_scale: 0.0,
};
const hornCore = clamp(op('mul', op('add', hornNoise, -0.40), 5.0), 0.0, 1.0);
const horn = op('mul', 1.50, op('mul', hornField, square(hornCore)));

const surface = op('add', slope, op('add', ground, op('add', mesa, horn)));

// Vast caverns below the wastes, closed off from bedrock and the surface.
const cavern = op('add', 0.22, noise('minecraft:cave_cheese', 0.5, 0.3));
const cavernCap = op('max', cavern, gradient(24, 54, -1.5, 1.5));
const cavernFloor = op('max', cavernCap, gradient(-64, -50, 1.5, -1.5));
const solid = op('min', surface, cavernFloor);

const hellRouter = {
  barrier: 0.0,
  continents: 0.0,
  depth: regions,
  erosion: 0.0,
  final_density: { type: 'minecraft:squeeze', argument: op('mul', 0.64, { type: 'minecraft:interpolated', argument: solid }) },
  fluid_level_floodedness: 0.0,
  fluid_level_spread: 0.0,
  initial_density_without_jaggedness: slope,
  lava: 0.0,
  ridges: 0.0,
  temperature: vanilla.noise_router.temperature,
  vegetation: vanilla.noise_router.vegetation,
  vein_gap: 0.0,
  vein_ridged: 0.0,
  vein_toggle: 0.0,
};

const bedrock = {
  type: 'minecraft:condition',
  if_true: { type: 'minecraft:vertical_gradient', random_name: 'minecraft:bedrock_floor', true_at_and_below: { above_bottom: 0 }, false_at_and_above: { above_bottom: 5 } },
  then_run: { type: 'minecraft:block', result_state: { Name: 'minecraft:bedrock' } },
};
const ash = {
  type: 'minecraft:condition',
  if_true: { type: 'minecraft:stone_depth', offset: 0, add_surface_depth: true, secondary_depth_range: 0, surface_type: 'floor' },
  then_run: { type: 'minecraft:block', result_state: { Name: 'dorohedoro:ash_soil' } },
};

save({
  aquifers_enabled: false,
  default_block: { Name: 'dorohedoro:hell_rock' },
  default_fluid: { Name: 'minecraft:air' },
  disable_mob_generation: true,
  legacy_random_source: false,
  noise: vanilla.noise,
  noise_router: hellRouter,
  ore_veins_enabled: false,
  sea_level: -64,
  spawn_target: [],
  surface_rule: { type: 'minecraft:sequence', sequence: [bedrock, ash] },
}, `${outDir}/hell.json`);
