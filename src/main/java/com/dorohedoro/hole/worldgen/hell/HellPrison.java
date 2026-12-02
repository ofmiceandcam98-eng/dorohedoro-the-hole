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
 * Hell's Prison [CANON: "a gigantic steel fortress" near Hell, with "constant vapor coming from Hell" that makes it
 * hard to breathe, where sorcerers condemned for offences against Devils are sent, and few return]. The layout below is
 * our reconstruction [RECON]; canon shows little of the interior.
 *
 * <p>A 47 by 47 compound, gate to the north (local z = 0):
 * <ul>
 *   <li>A steel-plated curtain wall on blackstone buttresses, iron bars along the top, and four corner watchtowers whose
 *       roofs vent smoke without end. Hell's vapour is the prison's breath.</li>
 *   <li>The gate: a portcullis of iron bars and chains, and a notice board of prison rules in the Devils' humour.</li>
 *   <li>The cell block, three storeys. Two floors of barred cells line a central corridor, holding what is left of the
 *       condemned; one cell per side has been broken open. On top are the Warden's office and control room, with windows
 *       on every side, the register, maps and the prison's stores.</li>
 *   <li>The courtyard: the discipline yard (a raised platform, a gibbet, a drain grate stained dark), vapour vents, and
 *       a supply shed.</li>
 * </ul>
 * Painted through the shared {@link Painter}, so it clips chunk by chunk like the Sorcerers' World buildings.
 */
public final class HellPrison {
    private HellPrison() {}

    public static final int SIZE = 47;
    public static final ResourceKey<LootTable> STORES = ResourceKey.create(Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "chests/hell_prison"));

    private static final BlockState BASE = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
    private static final BlockState BASE_DARK = Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
    private static final BlockState FLOOR = Blocks.POLISHED_BLACKSTONE.defaultBlockState();

    private static BlockState steel() {
        return ModBlocks.GALVANIZED_PLATING.get().defaultBlockState();
    }

    private static BlockState rust() {
        return ModBlocks.RUSTED_INDUSTRIAL_SHEET.get().defaultBlockState();
    }

    public static void paint(Painter p) {
        int n = SIZE - 1;
        // Ground: clear the site (spires and craters included), lay the yard, and found every column on rock.
        p.air(0, 1, 0, n, 32, n);
        for (int x = 0; x <= n; x++) for (int z = 0; z <= n; z++) {
            p.set(x, 0, z, (x * 7 + z * 13) % 11 == 0 ? Blocks.BLACKSTONE.defaultBlockState() : FLOOR);
            p.foundation(x, z, -1, BASE);
        }
        curtainWall(p, n);
        for (int[] c : new int[][]{{0, 0}, {n - 6, 0}, {0, n - 6}, {n - 6, n - 6}}) tower(p, c[0], c[1]);
        gate(p);
        cellBlock(p);
        disciplineYard(p, 4, 39);
        vent(p, 36, 8);
        vent(p, 9, 30);
        shed(p, 37, 16);
    }

    private static void curtainWall(Painter p, int n) {
        for (int i = 0; i <= n; i++) {
            for (int[] at : new int[][]{{i, 0}, {i, n}, {0, i}, {n, i}}) {
                boolean post = i % 6 == 0;
                p.fill(at[0], 1, at[1], at[0], 11, at[1], post ? BASE : steel());
                p.set(at[0], 12, at[1], post ? BASE : (i % 2 == 0 ? Blocks.IRON_BARS.defaultBlockState() : steel()));
                if (post) p.set(at[0], 13, at[1], Blocks.IRON_BARS);
            }
        }
        // A rust stain line along the wall, where the vapour condenses and runs.
        for (int i = 2; i < n - 1; i += 5) p.set(i, 9, 0, rust());
    }

    /** A 7 by 7 watchtower, hollow, with a ladder to a crenellated roof that vents smoke. */
    private static void tower(Painter p, int x0, int z0) {
        int x1 = x0 + 6, z1 = z0 + 6;
        p.walls(x0, z0, x1, z1, 1, 19, BASE);
        p.fill(x0 + 1, 1, z0 + 1, x1 - 1, 19, z1 - 1, Blocks.AIR);
        p.fill(x0, 20, z0, x1, 20, z1, BASE);
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
            if (edge && (x + z) % 2 == 0) p.set(x, 21, z, BASE_DARK);
        }
        // Doorway on the courtyard side, ladder up the inside of the wall beside it.
        int doorX = x0 + 3, doorZ = z0 == 0 ? z1 : z0;
        p.air(doorX, 1, doorZ, doorX, 2, doorZ);
        Direction inward = z0 == 0 ? Direction.NORTH : Direction.SOUTH;
        int ladderZ = z0 == 0 ? z0 + 1 : z1 - 1;
        for (int y = 1; y <= 20; y++) p.set(x0 + 1, y, ladderZ, Painter.facing(Blocks.LADDER, inward.getOpposite()));
        // The smoke vent: a campfire on hay keeps a tall column rising, as Hell's vapour does.
        p.set(x0 + 3, 20, z0 + 3, Blocks.HAY_BLOCK);
        p.set(x0 + 3, 21, z0 + 3, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.SIGNAL_FIRE, true));
        p.soulLantern(x0 + 5, 21, ladderZ == z0 + 1 ? z1 - 1 : z0 + 1, false);
        p.lantern(x0 + 3, 5, z0 + 3, false);
        p.set(x0 + 3, 4, z0 + 3, BASE);
    }

    private static void gate(Painter p) {
        // A 7-wide gateway through the north wall, framed by heavy posts, with the portcullis raised above head height.
        p.fill(19, 1, 0, 19, 13, 0, BASE);
        p.fill(27, 1, 0, 27, 13, 0, BASE);
        p.fill(20, 8, 0, 26, 13, 0, BASE);
        p.air(20, 1, 0, 26, 7, 0);
        p.fill(20, 7, 0, 26, 7, 0, Blocks.IRON_BARS);
        for (int x : new int[]{21, 23, 25}) p.set(x, 6, 0, Blocks.IRON_BARS);
        for (int x : new int[]{20, 26}) p.fill(x, 4, 1, x, 6, 1, Blocks.CHAIN);
        p.soulLantern(18, 6, -1, false);
        p.soulLantern(28, 6, -1, false);
        p.set(18, 5, -1, BASE);
        p.set(28, 5, -1, BASE);
        p.sign(18, 3, -1, Blocks.DARK_OAK_WALL_SIGN, Direction.NORTH, "HELL'S PRISON", "for offences", "against Devils", "no refunds");
        // The notice board just inside the gate: the rules, in the Devils' humour.
        p.fill(17, 1, 2, 17, 4, 2, Blocks.DARK_OAK_LOG);
        p.fill(16, 2, 2, 16, 4, 2, Blocks.DARK_OAK_PLANKS);
        p.fill(15, 1, 2, 15, 4, 2, Blocks.DARK_OAK_LOG);
        p.sign(16, 4, 3, Blocks.DARK_OAK_WALL_SIGN, Direction.SOUTH, "RULE 1", "No Devil-shaped", "sweets.", "Ever.");
        p.sign(16, 3, 3, Blocks.DARK_OAK_WALL_SIGN, Direction.SOUTH, "RULE 2", "Do not stare", "at a Devil", "for long.");
        p.sign(16, 2, 3, Blocks.DARK_OAK_WALL_SIGN, Direction.SOUTH, "VISITING HOURS", "", "none", "");
    }

    /** The cell block: x 12..34, z 12..38, three storeys and a roof. */
    private static void cellBlock(Painter p) {
        int x0 = 12, x1 = 34, z0 = 12, z1 = 38;
        p.walls(x0, z0, x1, z1, 1, 17, steel());
        for (int x = x0; x <= x1; x += 4) {
            p.fill(x, 1, z0, x, 18, z0, BASE);
            p.fill(x, 1, z1, x, 18, z1, BASE);
        }
        for (int z = z0; z <= z1; z += 5) {
            p.fill(x0, 1, z, x0, 18, z, BASE);
            p.fill(x1, 1, z, x1, 18, z, BASE);
        }
        p.fill(x0, 18, z0, x1, 18, z1, BASE);
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
            if (edge && (x + z) % 2 == 0) p.set(x, 19, z, BASE_DARK);
        }
        // Floors: ground (y0), first (y6), top (y12).
        p.fill(x0 + 1, 0, z0 + 1, x1 - 1, 0, z1 - 1, FLOOR);
        p.fill(x0 + 1, 6, z0 + 1, x1 - 1, 6, z1 - 1, BASE);
        p.fill(x0 + 1, 12, z0 + 1, x1 - 1, 12, z1 - 1, BASE);
        // Window slits on every floor.
        for (int y : new int[]{3, 9, 15}) {
            for (int x = x0 + 2; x < x1; x += 4) {
                p.set(x, y, z0, Blocks.IRON_BARS);
                p.set(x, y, z1, Blocks.IRON_BARS);
            }
            for (int z = z0 + 3; z < z1; z += 5) {
                p.set(x0, y, z, Blocks.IRON_BARS);
                p.set(x1, y, z, Blocks.IRON_BARS);
            }
        }
        // The entrance: heavy dark doors under a lintel, a soul lantern either side.
        p.air(22, 1, z0, 25, 4, z0);
        p.fill(22, 1, z0, 22, 4, z0, BASE);
        p.fill(25, 1, z0, 25, 4, z0, BASE);
        p.door(23, 1, z0, Blocks.DARK_OAK_DOOR, Direction.NORTH, false);
        p.door(24, 1, z0, Blocks.DARK_OAK_DOOR, Direction.NORTH, true);
        p.soulLantern(21, 3, z0 - 1, false);
        p.soulLantern(26, 3, z0 - 1, false);
        p.set(21, 2, z0 - 1, BASE);
        p.set(26, 2, z0 - 1, BASE);

        cellFloor(p, 0, x0, x1, z0, z1, 1);
        cellFloor(p, 6, x0, x1, z0, z1, 2);
        // Stairs: ground to first floor on the corridor's east side, first to top on its west side.
        for (int k = 0; k < 5; k++) {
            int z = 37 - k;
            p.set(25, 1 + k, z, Painter.stair(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Direction.NORTH, false));
            if (k < 4) p.set(25, 6, z, Blocks.AIR);
            p.set(22, 7 + k, z, Painter.stair(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Direction.NORTH, false));
            if (k < 4) p.set(22, 12, z, Blocks.AIR);
        }
        controlRoom(p, x0, x1, z0, z1);
    }

    /** One floor of cells either side of a 4-wide corridor (x 22..25). {@code floor} numbers the cells' graffiti. */
    private static void cellFloor(Painter p, int base, int x0, int x1, int z0, int z1, int floor) {
        int y = base + 1;
        for (int z = z0; z <= z1; z += 5) {
            // Cell partitions.
            p.fill(x0 + 1, y, z, 21, y + 4, z, BASE);
            p.fill(26, y, z, x1 - 1, y + 4, z, BASE);
        }
        p.fill(x0 + 1, base + 5, z0 + 1, x1 - 1, base + 5, z1 - 1, BASE);
        p.air(22, y, z0 + 1, 25, y + 3, z1 - 1);
        int cell = 0;
        for (int z = z0 + 1; z < z1; z += 5) {
            for (int side = 0; side < 2; side++) {
                cell++;
                int front = side == 0 ? 21 : 26, back = side == 0 ? x0 + 1 : x1 - 1, step = side == 0 ? -1 : 1;
                boolean broken = cell == 3 || cell == 8;
                for (int dz = 0; dz < 4; dz++) {
                    for (int dy = 0; dy < 4; dy++) {
                        boolean gap = broken && dz >= 1 && dz <= 2 && dy <= 1;
                        p.set(front, y + dy, z + dz, gap ? Blocks.AIR.defaultBlockState() : Blocks.IRON_BARS.defaultBlockState());
                    }
                }
                // What is left of the condemned: a chain from the ceiling, a skull, bones; a bucket and a cot.
                int cx = front + step * 4;
                p.set(back, y + 3, z + 1, Blocks.CHAIN);
                p.set(back, y + 2, z + 1, Blocks.CHAIN);
                if ((cell + floor) % 3 == 0) p.set(back, y, z + 1, Blocks.SKELETON_SKULL);
                else p.set(back, y, z + 1, Painter.axis(Blocks.BONE_BLOCK, Direction.Axis.Z));
                p.set(cx, y, z + 3, Blocks.CAULDRON);
                p.set(cx - step, y, z + 2, Painter.slab(Blocks.DARK_OAK_SLAB, false));
                p.set(cx - step * 2, y, z + 2, Painter.slab(Blocks.DARK_OAK_SLAB, false));
                if (cell % 4 == 1) p.set(front - step, y + 3, z + 2, Blocks.COBWEB);
            }
        }
        for (int z = z0 + 3; z < z1; z += 10) p.soulLantern(23, base + 4, z, true);
        p.sign(22, y + 2, z0 + 1, Blocks.DARK_OAK_WALL_SIGN, Direction.SOUTH, "BLOCK " + floor, "Cells " + (floor * 10 - 9) + "-" + floor * 10, "", "lights out: never");
    }

    /** The top floor: the Warden's office and the control room, windows on every side. */
    private static void controlRoom(Painter p, int x0, int x1, int z0, int z1) {
        int y = 13;
        p.air(x0 + 1, y, z0 + 1, x1 - 1, y + 4, z1 - 1);
        for (int x = x0 + 2; x < x1; x += 2) {
            p.set(x, y + 1, z0, Blocks.IRON_BARS);
            p.set(x, y + 2, z0, Blocks.IRON_BARS);
            p.set(x, y + 1, z1, Blocks.IRON_BARS);
            p.set(x, y + 2, z1, Blocks.IRON_BARS);
        }
        // The Warden's desk: a slab counter, the register on a lectern, maps, and the chair behind it.
        for (int x = 20; x <= 27; x++) p.set(x, y, 30, Painter.slab(Blocks.SMOOTH_STONE_SLAB, true));
        p.set(23, y, 33, Painter.stair(Blocks.POLISHED_BLACKSTONE_STAIRS, Direction.SOUTH, false));
        p.set(21, y, 33, Blocks.LECTERN);
        p.set(26, y, 33, Blocks.CARTOGRAPHY_TABLE);
        p.chest(14, y, 36, Direction.EAST, STORES);
        p.chest(32, y, 36, Direction.WEST, STORES);
        p.barrel(14, y, 14, Direction.UP, STORES);
        // Watch posts at the front windows, and the keys on chains.
        p.fill(18, y, 14, 18, y + 1, 14, Blocks.CHAIN);
        p.fill(29, y, 14, 29, y + 1, 14, Blocks.CHAIN);
        p.sign(23, y + 2, z1 - 1, Blocks.DARK_OAK_WALL_SIGN, Direction.NORTH, "THE WARDEN", "is out.", "The Warden", "is always out.");
        for (int z = z0 + 4; z < z1; z += 8) {
            p.soulLantern(17, y + 4, z, true);
            p.soulLantern(30, y + 4, z, true);
        }
        // Smoke vents on the roof.
        for (int[] v : new int[][]{{16, 16}, {30, 34}}) {
            p.set(v[0], 18, v[1], Blocks.HAY_BLOCK);
            p.set(v[0], 19, v[1], Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.SIGNAL_FIRE, true));
        }
    }

    /** The discipline yard behind the cell block: a raised platform with a gibbet and a stained drain. */
    private static void disciplineYard(Painter p, int x0, int z0) {
        p.fill(x0, 1, z0, x0 + 6, 1, z0 + 5, BASE);
        p.set(x0 + 3, 1, z0 - 1, Painter.stair(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Direction.SOUTH, false));
        p.fill(x0 + 1, 2, z0 + 3, x0 + 1, 7, z0 + 3, Blocks.DARK_OAK_LOG);
        p.fill(x0 + 2, 7, z0 + 3, x0 + 4, 7, z0 + 3, Painter.axis(Blocks.DARK_OAK_LOG, Direction.Axis.X));
        p.fill(x0 + 4, 4, z0 + 3, x0 + 4, 6, z0 + 3, Blocks.CHAIN);
        p.set(x0 + 4, 3, z0 + 3, Blocks.SKELETON_SKULL);
        // The drain: an iron grate in the platform, the stone around it stained the colour of old blood.
        p.set(x0 + 4, 1, z0 + 1, Painter.facing(Blocks.IRON_TRAPDOOR, Direction.NORTH));
        for (int[] s : new int[][]{{3, 1}, {5, 1}, {4, 2}, {4, 0}}) p.set(x0 + s[0], 1, z0 + s[1], Blocks.NETHER_WART_BLOCK);
        p.soulLantern(x0, 2, z0, false);
        p.soulLantern(x0 + 6, 2, z0 + 5, false);
    }

    /** A vapour vent in the yard: a grated pit with a fire beneath, venting Hell's breath. */
    private static void vent(Painter p, int x, int z) {
        p.fill(x - 1, -2, z - 1, x + 1, -1, z + 1, BASE);
        p.set(x, -2, z, Blocks.HAY_BLOCK);
        p.set(x, -1, z, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.SIGNAL_FIRE, true));
        p.fill(x - 1, 0, z - 1, x + 1, 0, z + 1, Blocks.IRON_BARS);
        p.set(x, 0, z, Blocks.AIR);
    }

    /** The supply shed by the east wall: barrels of the prison's stores, chains and tools on the wall. */
    private static void shed(Painter p, int x0, int z0) {
        int x1 = x0 + 6, z1 = z0 + 8;
        p.walls(x0, z0, x1, z1, 1, 5, rust());
        p.fill(x0, 6, z0, x1, 6, z1, steel());
        p.air(x0, 1, z0 + 4, x0, 3, z0 + 4);
        for (int z = z0 + 1; z < z1; z += 2) p.barrel(x1 - 1, 1, z, Direction.UP, z == z0 + 3 ? STORES : null);
        p.fill(x0 + 2, 3, z1 - 1, x0 + 4, 3, z1 - 1, Blocks.CHAIN);
        p.set(x0 + 3, 1, z0 + 1, Blocks.GRINDSTONE);
        p.soulLantern(x0 + 3, 5, z0 + 4, true);
    }

}
