package com.dorohedoro.hole.worldgen.hell;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.registry.ModBlocks;
import com.dorohedoro.hole.worldgen.sorcerer.Painter;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Hell's Prison [CANON: "a gigantic steel fortress" near Hell with "constant vapor coming from Hell", where sorcerers who
 * offend Devils are sent and few return]. Drawn from the manga panel the owner supplied
 * ({@code docs/hell/reference/prison_manga_panel.png}, "HERE WE ARE."):
 * <ul>
 *   <li>a base of huge riveted steel drums, banded and patched, clustered either side of the approach;</li>
 *   <li>thick pipes curving out of the central tower and down into the drums;</li>
 *   <li>a long straight ramp with railings climbing to a platform before the entrance;</li>
 *   <li>the central tower, its face a massive steel gallows frame: a top beam with a pulley hook, a lower beam with two
 *       nooses, and a small door in a recess beneath, between hazard-striped barriers;</li>
 *   <li>scaffolding, a crane and antenna masts on top, and vapour pouring off it all.</li>
 * </ul>
 * Inside [RECON]: the drums are used (stores, a holding pen, the boiler, a pump room); the tower holds the entry hall
 * with the Warden's desk, then cell galleries round an open central shaft, up to a control room under the roof.
 */
public final class HellPrison {
    private HellPrison() {}

    public static final int SIZE = 55;
    public static final ResourceKey<LootTable> STORES = ResourceKey.create(Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "chests/hell_prison"));

    /** Platform level: the ramp's top, the drums' tops, the tower's entrance floor. */
    static final int DECK = 14;
    /** The tower's roof: squat and broad, as drawn, not an office block. */
    static final int ROOF = 46;
    /** Plate seams: a dark line every few rows and columns, the way riveted plates join. */
    private static final BlockState SEAM = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
    /** The gallows frame: dark riveted tiles, shaded like the panel's steel, not bright iron. */
    private static final BlockState FRAME = Blocks.DEEPSLATE_TILES.defaultBlockState();

    private static BlockState steel() {
        return ModBlocks.GALVANIZED_PLATING.get().defaultBlockState();
    }

    private static BlockState rust() {
        return ModBlocks.RUSTED_INDUSTRIAL_SHEET.get().defaultBlockState();
    }

    private static final BlockState RIVET = Blocks.IRON_BLOCK.defaultBlockState();
    private static final BlockState DARK = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
    private static final BlockState GRATE = Blocks.IRON_BARS.defaultBlockState();

    public static void paint(Painter p) {
        int n = SIZE - 1;
        p.air(0, 1, 0, n, 62, n);
        for (int x = 0; x <= n; x++) for (int z = 0; z <= n; z++) {
            int h = Math.floorMod((x * 73856093) ^ (z * 19349663), 11); // scattered, not a grid
            p.set(x, 0, z, (h == 0 ? ModBlocks.HELL_ROCK : ModBlocks.ASH_SOIL).get().defaultBlockState());
            p.foundation(x, z, -1, ModBlocks.HELL_ROCK.get().defaultBlockState());
        }
        // The drums: two pairs flanking the ramp, two more behind the tower.
        drum(p, 13, 30, 7, "stores");
        drum(p, 41, 30, 7, "pen");
        drum(p, 10, 45, 6, "boiler");
        drum(p, 44, 45, 6, "pumps");
        deck(p);
        // The drum hatches go in after the deck, which would otherwise pave over them.
        for (int[] d : new int[][]{{13, 30, 7}, {41, 30, 7}, {10, 45, 6}, {44, 45, 6}})
            p.set(d[0], DECK, d[1] - d[2] + 1, Painter.facing(Blocks.SPRUCE_TRAPDOOR, Direction.SOUTH));
        ramp(p);
        // Hell's lesser Devils keep the prison [CANON: Devils operate Hell's prison]: two at the entrance on the deck,
        // one at the ramp's foot.
        p.cast(23, DECK + 1, 24, "devil", 3);
        p.cast(31, DECK + 1, 24, "devil", 3);
        p.cast(22, 1, 2, "devil", 3);
        tower(p);
        pipes(p);
        top(p);
        vapour(p);
    }

    /** A riveted steel drum: banded every four blocks, rust patches, a door at its foot, a use inside. */
    private static void drum(Painter p, int cx, int cz, int r, String use) {
        for (int y = 1; y <= DECK; y++) {
            for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > r + 0.5) continue;
                boolean shell = d > r - 0.5;
                if (!shell) { p.set(cx + dx, y, cz + dz, Blocks.AIR); continue; }
                BlockState b = y % 4 == 0 ? SEAM : ((dx * 3 + dz * 5 + y) % 11 == 0 ? rust() : steel());
                p.set(cx + dx, y, cz + dz, b);
            }
        }
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            if (Math.sqrt(dx * dx + dz * dz) <= r + 0.5) p.set(cx + dx, DECK, cz + dz, steel());
        }
        int doorDx = cx < SIZE / 2 ? -r : r;
        p.air(cx + doorDx, 1, cz, cx + doorDx, 2, cz);
        p.lantern(cx, DECK - 1, cz, true);
        // From the deck: a hatch and a ladder down the inside wall.
        p.fill(cx, 1, cz - r + 1, cx, DECK - 1, cz - r + 1, Painter.facing(Blocks.LADDER, Direction.SOUTH));
        switch (use) {
            case "stores" -> {
                for (int dz = -3; dz <= 3; dz += 2) p.barrel(cx + 3, 1, cz + dz, Direction.UP, dz == -1 ? STORES : null);
                p.chest(cx - 3, 1, cz + 2, Direction.EAST, STORES);
                p.fill(cx, 1, cz - 3, cx, 4, cz - 3, Blocks.CHAIN);
            }
            case "pen" -> {
                for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) == 3) p.fill(cx + dx, 1, cz + dz, cx + dx, 3, cz + dz, GRATE);
                }
                p.air(cx - 3, 1, cz, cx - 3, 2, cz);
                p.set(cx, 1, cz, Blocks.SKELETON_SKULL);
                p.villager(cx - 1, 1, cz + 1, net.minecraft.world.entity.npc.VillagerProfession.NITWIT);
                p.set(cx + 1, 1, cz + 1, Painter.axis(Blocks.BONE_BLOCK, Direction.Axis.X));
            }
            case "boiler" -> {
                p.fill(cx - 1, 1, cz - 1, cx + 1, 3, cz + 1, Blocks.BLAST_FURNACE);
                p.set(cx, 4, cz, Blocks.HAY_BLOCK);
                p.set(cx, 5, cz, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.SIGNAL_FIRE, true));
                p.set(cx, DECK, cz, GRATE);
            }
            default -> {
                // The pump room: a pool of what drains from above.
                p.fill(cx - 2, 0, cz - 2, cx + 2, 0, cz + 2, com.dorohedoro.hole.fluid.ModFluids.BLOOD_BLOCK.get().defaultBlockState());
                p.fill(cx - 3, 1, cz - 3, cx - 3, 6, cz - 3, Blocks.CHAIN);
                p.set(cx + 3, 1, cz + 3, Blocks.CAULDRON);
            }
        }
    }

    /** The deck at the drums' tops: a platform before the tower, on columns, railed. */
    private static void deck(Painter p) {
        p.fill(9, DECK, 22, 45, DECK, 40, steel());
        for (int x = 9; x <= 45; x += 6) for (int z = 22; z <= 40; z += 6) p.fill(x, 1, z, x, DECK - 1, z, DARK);
        for (int x = 9; x <= 45; x++) if (x < 25 || x > 29) p.set(x, DECK + 1, 22, GRATE);
        for (int z = 22; z <= 40; z++) {
            p.set(9, DECK + 1, z, GRATE);
            p.set(45, DECK + 1, z, GRATE);
        }
        // Hazard-striped barriers either side of the entrance.
        for (int side : new int[]{22, 30}) {
            for (int x = side; x <= side + 2; x++) for (int y = DECK + 1; y <= DECK + 2; y++) {
                p.set(x, y, 26, (x + y) % 2 == 0 ? Blocks.YELLOW_CONCRETE.defaultBlockState() : Blocks.BLACK_CONCRETE.defaultBlockState());
            }
        }
    }

    /** The long straight ramp from the ground to the deck, railed both sides, on trestles. */
    private static void ramp(Painter p) {
        for (int z = 0; z <= 21; z++) {
            int y = (int) Math.round(z * (DECK / 21.0));
            for (int x = 25; x <= 29; x++) p.set(x, y, z, steel());
            p.set(24, y + 1, z, GRATE);
            p.set(30, y + 1, z, GRATE);
            if (z % 6 == 3) for (int ty = 1; ty < y; ty++) {
                p.set(25, ty, z, DARK);
                p.set(29, ty, z, DARK);
            }
        }
        p.sign(24, 2, 0, Blocks.DARK_OAK_WALL_SIGN, Direction.NORTH, "HELL'S PRISON", "for offences", "against Devils", "no refunds");
    }

    /** The central tower: x 18..36, z 28..46, ground to roof, with the gallows frame on its face. */
    private static void tower(Painter p) {
        int x0 = 18, x1 = 36, z0 = 28, z1 = 46, roof = ROOF;
        for (int y = 1; y <= roof; y++) {
            for (int x = x0; x <= x1; x++) for (int z : new int[]{z0, z1}) p.set(x, y, z, plate(x, y));
            for (int z = z0; z <= z1; z++) for (int x : new int[]{x0, x1}) p.set(x, y, z, plate(z, y));
        }
        p.fill(x0 + 1, 1, z0 + 1, x1 - 1, roof - 1, z1 - 1, Blocks.AIR);
        p.fill(x0, roof, z0, x1, roof, z1, steel());
        // The gallows frame standing proud of the face: two great posts, a top beam with a pulley, a lower beam with nooses.
        int fz = z0 - 1, mid = (x0 + x1) / 2;
        int low = DECK + 14;
        for (int x : new int[]{x0 + 1, x1 - 3}) p.fill(x, DECK + 1, fz - 1, x + 2, roof - 1, fz, FRAME);
        p.fill(x0 + 1, roof - 4, fz - 1, x1 - 1, roof - 1, fz, FRAME);
        p.fill(x0 + 4, low, fz - 1, x1 - 4, low + 1, fz, FRAME);
        // Rivet heads down the posts and along the beams.
        for (int y = DECK + 3; y < roof - 4; y += 3) for (int x : new int[]{x0 + 2, x1 - 2}) p.set(x, y, fz - 2, Blocks.IRON_TRAPDOOR.defaultBlockState()
                .setValue(net.minecraft.world.level.block.TrapDoorBlock.FACING, Direction.NORTH)
                .setValue(net.minecraft.world.level.block.TrapDoorBlock.OPEN, true));
        // A crossbar with the pulley hook under the top beam, and the two nooses from the lower beam.
        p.fill(x0 + 4, roof - 9, fz, x1 - 4, roof - 9, fz, GRATE);
        p.fill(mid, roof - 8, fz, mid, roof - 5, fz, Blocks.CHAIN);
        p.set(mid, roof - 10, fz, Blocks.IRON_BARS);
        p.set(mid, roof - 11, fz, Blocks.CHAIN);
        for (int nx : new int[]{mid - 4, mid + 4}) {
            p.fill(nx, low - 4, fz, nx, low - 1, fz, Blocks.CHAIN);
            p.set(nx, low - 5, fz, Painter.facing(Blocks.TRIPWIRE_HOOK, Direction.NORTH));
        }
        // The recessed entrance under the frame.
        p.fill(mid - 3, DECK + 1, z0, mid + 3, DECK + 6, z0, DARK);
        p.air(mid - 1, DECK + 1, z0, mid + 1, DECK + 4, z0);
        p.fill(mid - 2, DECK + 1, z0 + 1, mid + 2, DECK + 5, z0 + 1, DARK);
        p.door(mid, DECK + 1, z0 + 1, Blocks.IRON_DOOR, Direction.NORTH, false);
        p.door(mid + 1, DECK + 1, z0 + 1, Blocks.IRON_DOOR, Direction.NORTH, true);
        // Plates either side work the iron doors: anyone may walk in, and out again, if the guards allow.
        for (int dx = 0; dx <= 1; dx++) for (int dz : new int[]{0, 2}) p.set(mid + dx, DECK + 1, z0 + dz, Blocks.POLISHED_BLACKSTONE_PRESSURE_PLATE);
        p.soulLantern(mid - 3, DECK + 3, z0 - 1, false);
        p.soulLantern(mid + 3, DECK + 3, z0 - 1, false);
        // Inside: the entry hall at deck level, cell galleries round an open shaft, the control room.
        p.fill(x0 + 1, DECK, z0 + 1, x1 - 1, DECK, z1 - 1, Blocks.POLISHED_BLACKSTONE);
        for (int x = mid - 3; x <= mid + 3; x++) p.set(x, DECK + 1, z0 + 6, Painter.slab(Blocks.SMOOTH_STONE_SLAB, true));
        p.set(mid, DECK + 1, z0 + 8, Painter.stair(Blocks.POLISHED_BLACKSTONE_STAIRS, Direction.SOUTH, false));
        p.set(mid - 2, DECK + 1, z0 + 8, Blocks.LECTERN);
        p.chest(mid + 3, DECK + 1, z0 + 8, Direction.WEST, STORES);
        p.sign(mid, DECK + 3, z1 - 1, Blocks.DARK_OAK_WALL_SIGN, Direction.NORTH, "THE WARDEN", "is out.", "The Warden", "is always out.");
        p.sign(mid - 4, DECK + 2, z0 + 1, Blocks.DARK_OAK_WALL_SIGN, Direction.SOUTH, "RULE 1", "No Devil-shaped", "sweets.", "Ever.");
        p.sign(mid + 4, DECK + 2, z0 + 1, Blocks.DARK_OAK_WALL_SIGN, Direction.SOUTH, "VISITING HOURS", "", "none", "");
        for (int g = 1; g <= 3; g++) gallery(p, x0, x1, z0, z1, DECK + 6 * g, g);
        for (int y = DECK + 1; y < DECK + 24; y++) p.set(x0 + 1, y, z0 + 9, Painter.facing(Blocks.LADDER, Direction.EAST));
        controlRoom(p, x0, x1, z0, z1, DECK + 24);
        for (int g = 0; g <= 3; g++) stairs(p, x0, x1, z1, DECK + 6 * g, g % 2 == 0);
        // The skylight over the shaft: the one light from above, falling down through every gallery.
        p.fill(x0 + 7, roof, z0 + 7, x1 - 7, roof, z1 - 7, Blocks.GLASS);
    }

    /**
     * A straight flight of six steps from one floor to the next along the back walkway, with the opening cut in the
     * floor above it. Flights alternate ends so they never stack.
     */
    private static void stairs(Painter p, int x0, int x1, int z1, int y, boolean east) {
        int z = z1 - 2;
        for (int i = 0; i < 6; i++) {
            int x = east ? x0 + 4 + i : x1 - 4 - i;
            Direction up = east ? Direction.EAST : Direction.WEST;
            p.set(x, y + 1 + i, z, Painter.stair(Blocks.POLISHED_BLACKSTONE_STAIRS, up, false));
            p.set(x, y + 1 + i, z + 1, Painter.stair(Blocks.POLISHED_BLACKSTONE_STAIRS, up, false));
            for (int dz = 0; dz <= 1; dz++) p.air(x, y + 2 + i, z + dz, x, y + 4 + i, z + dz);
            if (i >= 2 && i < 5) p.air(x, y + 6, z, x, y + 6, z + 1); // headroom; the top step sits in the floor
            if (i < 5) p.set(x, y + 1 + i, z - 1, GRATE);
        }
    }

    private static BlockState plate(int u, int y) {
        if (y % 6 == 0 || u % 6 == 0) return SEAM;
        return (u * 7 + y * 3) % 17 == 0 ? rust() : steel();
    }

    /** A gallery of barred cells along the tower's walls, round an open central shaft hung with chains. */
    private static void gallery(Painter p, int x0, int x1, int z0, int z1, int y, int floor) {
        for (int x = x0 + 1; x <= x1 - 1; x++) for (int z = z0 + 1; z <= z1 - 1; z++) {
            boolean shaft = x > x0 + 6 && x < x1 - 6 && z > z0 + 6 && z < z1 - 6;
            p.set(x, y, z, shaft ? Blocks.AIR.defaultBlockState() : steel());
            boolean rail = shaft && (x == x0 + 7 || x == x1 - 7 || z == z0 + 7 || z == z1 - 7);
            if (rail) p.set(x, y + 1, z, GRATE);
        }
        p.air(x0 + 1, y, z0 + 9, x0 + 1, y, z0 + 9);
        for (int side : new int[]{0, 1}) {
            int wall = side == 0 ? x0 : x1, front = side == 0 ? x0 + 3 : x1 - 3, step = side == 0 ? 1 : -1;
            for (int z = z0 + 2; z <= z1 - 2; z++) {
                if (side == 0 && z >= z0 + 8 && z <= z0 + 10) continue; // keep the ladder clear
                boolean part = (z - z0) % 4 == 1;
                for (int dy = 1; dy <= 3; dy++) {
                    if (part) p.fill(wall + step, y + dy, z, front, y + dy, z, DARK);
                    else p.set(front, y + dy, z, GRATE);
                }
                if (!part && (z + floor) % 8 == 3) p.set(wall + step, y + 1, z, Blocks.SKELETON_SKULL);
                if (!part && (z + floor * 3 + side) % 12 == 6) p.villager(wall + step * 2, y + 1, z, net.minecraft.world.entity.npc.VillagerProfession.NITWIT);
                if (!part && (z + floor) % 8 == 7) p.set(wall + step, y + 1, z, Painter.slab(Blocks.SPRUCE_SLAB, false));
                if (!part && (z + floor) % 8 == 5) p.set(wall + step, y + 3, z, Blocks.CHAIN);
            }
        }
        p.soulLantern((x0 + x1) / 2, y + 4, z0 + 3, true);
        p.soulLantern((x0 + x1) / 2, y + 4, z1 - 3, true);
        p.fill((x0 + x1) / 2, y - 5, (z0 + z1) / 2, (x0 + x1) / 2, y + 5, (z0 + z1) / 2, Blocks.CHAIN);
    }

    /** The control room under the roof: windows on every side, the stores, the maps. */
    private static void controlRoom(Painter p, int x0, int x1, int z0, int z1, int y) {
        p.fill(x0 + 1, y, z0 + 1, x1 - 1, y, z1 - 1, steel());
        p.air(x0 + 7, y, z0 + 7, x1 - 7, y, z1 - 7);
        for (int x = x0 + 6; x <= x1 - 6; x++) for (int z = z0 + 6; z <= z1 - 6; z++) {
            boolean ring = x == x0 + 6 || x == x1 - 6 || z == z0 + 6 || z == z1 - 6;
            if (ring) p.set(x, y + 1, z, GRATE);
        }
        p.set(x0 + 1, y, z0 + 9, Painter.facing(Blocks.LADDER, Direction.EAST));
        for (int x = x0 + 2; x < x1; x += 3) {
            p.set(x, y + 2, z0, GRATE);
            p.set(x, y + 2, z1, GRATE);
        }
        for (int z = z0 + 2; z < z1; z += 3) {
            p.set(x0, y + 2, z, GRATE);
            p.set(x1, y + 2, z, GRATE);
        }
        int mid = (x0 + x1) / 2;
        p.set(mid, y + 1, z0 + 4, Blocks.CARTOGRAPHY_TABLE);
        p.chest(mid - 3, y + 1, z1 - 2, Direction.NORTH, STORES);
        p.barrel(mid + 3, y + 1, z0 + 2, Direction.UP, STORES);
        p.soulLantern(mid, y + 4, (z0 + z1) / 2, true);
    }

    /** The great pipes: out of the tower's sides, across, and down into the front drums. */
    private static void pipes(Painter p) {
        for (int side : new int[]{0, 1}) {
            int sx = side == 0 ? 17 : 37, dir = side == 0 ? -1 : 1, drumX = side == 0 ? 13 : 41, py = 32;
            for (int x = sx; x != drumX; x += dir) pipeRing(p, x, py, 33, true);
            for (int y = py; y > DECK; y--) pipeRing(p, drumX, y, 33, false);
        }
    }

    /** One ring of a three-wide pipe: a plus shape of steel, with a rust collar every fourth ring. */
    private static void pipeRing(Painter p, int x, int y, int z, boolean alongX) {
        BlockState b = (alongX ? x : y) % 4 == 0 ? rust() : steel();
        p.set(x, y, z, b);
        if (alongX) {
            p.set(x, y + 1, z, b);
            p.set(x, y - 1, z, b);
        } else {
            p.set(x + 1, y, z, b);
            p.set(x - 1, y, z, b);
        }
        p.set(x, y, z + 1, b);
        p.set(x, y, z - 1, b);
    }

    /** On the roof: scaffolding, a crane with its hook, antenna masts. */
    private static void top(Painter p) {
        int r = ROOF + 1;
        for (int x = 20; x <= 34; x += 7) p.fill(x, r, 31, x, r + 4, 31, GRATE);
        p.fill(20, r + 4, 31, 34, r + 4, 31, GRATE);
        p.fill(33, r, 42, 33, r + 8, 42, RIVET);
        p.fill(33, r + 8, 29, 33, r + 8, 42, GRATE);
        p.fill(33, r + 4, 29, 33, r + 7, 29, Blocks.CHAIN);
        for (int[] a : new int[][]{{21, 43}, {26, 44}}) {
            p.fill(a[0], r, a[1], a[0], r + 6, a[1], GRATE);
            p.set(a[0], r + 7, a[1], Blocks.LIGHTNING_ROD);
        }
    }

    /** Vapour: signal fires on hay, set in the deck's corners and on the roof, keep smoke rising all round. */
    private static void vapour(Painter p) {
        for (int[] v : new int[][]{{11, DECK, 23}, {43, DECK, 23}, {11, DECK, 39}, {43, DECK, 39}, {22, ROOF, 37}, {32, ROOF, 37}, {27, ROOF, 44}}) {
            p.set(v[0], v[1], v[2], Blocks.HAY_BLOCK);
            p.set(v[0], v[1] + 1, v[2], Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.SIGNAL_FIRE, true));
        }
    }
}
