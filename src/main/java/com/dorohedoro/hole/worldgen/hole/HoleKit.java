package com.dorohedoro.hole.worldgen.hole;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.registry.ModBlocks;
import com.dorohedoro.hole.worldgen.sorcerer.Painter;
import com.dorohedoro.hole.worldgen.sorcerer.TownRandom;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.LightningRodBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallHangingSignBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The Hole's building parts, shared by every design in {@link HoleBuildings}: palettes of the Hole's materials, grimy
 * walls, storeyed shells with floor bands and cornices, windows, galleries, flights, utilities (drainpipes, cables,
 * air-conditioning units, meters), signs and furniture. Coordinates are a {@link Painter}'s local frame: x along the
 * street front, y = 0 at the ground floor's feet, z from the front wall (0) to the back; NORTH points at the street.
 *
 * <p>The Hole [CANON] is a city of crowded concrete and brick blocks, dirty and run down, its streets strung with
 * pipes and cables. Nothing here is copied from a real building; the forms are original, in vanilla's block style.
 */
public final class HoleKit {
    private HoleKit() {}

    public static final Direction N = Direction.NORTH, S = Direction.SOUTH, E = Direction.EAST, W = Direction.WEST;

    /** Storey height, floor slab included: feet at {@code k * SH}, the slab under them at {@code k * SH - 1}. */
    public static final int SH = 4;

    public static final ResourceKey<LootTable> APARTMENT = loot("apartment"), SHOP = loot("shop"), CLINIC = loot("clinic"),
            WAREHOUSE = loot("warehouse"), FACTORY = loot("factory"), MARKET = loot("market"), SCRAP = loot("scrap"),
            GUARD = loot("guard"), HUNGRY_BUG = loot("hungry_bug"), DEPARTMENT = loot("department"),
            SQUARE = loot("square"), COUNCIL_RECORDS = loot("council_records"), RUIN_RECORDS = loot("militia_ruin_records"),
            RUIN_ARMOURY = loot("militia_ruin_armoury"), RUIN_FILING = loot("militia_ruin_filing"), RUIN_OFFICE = loot("militia_ruin_office");

    private static ResourceKey<LootTable> loot(String name) {
        return ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "chests/" + name));
    }

    // ------------------------------------------------------------ palettes

    /**
     * A building's materials. {@code wall} is the main face, {@code aged} and {@code stain} its weathering, {@code plinth}
     * the base course; {@code trim} for pilasters, bands and cornices with its stairs, slab and wall; {@code pane} the
     * window glass. Nothing raw (stone, andesite, tuff, deepslate) stands above the street: ore features would vein it.
     */
    public record Palette(String name, BlockState wall, BlockState aged, BlockState stain, BlockState plinth,
                          BlockState trim, Block trimStairs, Block trimSlab, Block trimWall, Block pane, Block door,
                          Block floor, Block stairs) {
    }

    static BlockState mod(net.neoforged.neoforge.registries.DeferredBlock<?> block) {
        return block.get().defaultBlockState();
    }

    /** Grey stained concrete with polished andesite trim: the Hole's commonest block. */
    public static Palette concrete() {
        return new Palette("concrete", mod(ModBlocks.SMOKE_STAINED_CONCRETE), Blocks.ANDESITE.defaultBlockState(),
                Blocks.TUFF.defaultBlockState(), Blocks.POLISHED_DEEPSLATE.defaultBlockState(),
                Blocks.POLISHED_ANDESITE.defaultBlockState(), Blocks.POLISHED_ANDESITE_STAIRS, Blocks.POLISHED_ANDESITE_SLAB,
                Blocks.ANDESITE_WALL, Blocks.GRAY_STAINED_GLASS_PANE, Blocks.SPRUCE_DOOR, Blocks.SPRUCE_PLANKS, Blocks.STONE_BRICK_STAIRS);
    }

    /** Cream plaster, water-stained, with red-brick quoins. */
    public static Palette plaster() {
        return new Palette("plaster", mod(ModBlocks.WATER_DAMAGED_PLASTER), Blocks.SMOOTH_SANDSTONE.defaultBlockState(),
                Blocks.TERRACOTTA.defaultBlockState(), Blocks.BRICKS.defaultBlockState(),
                Blocks.BRICKS.defaultBlockState(), Blocks.BRICK_STAIRS, Blocks.BRICK_SLAB, Blocks.BRICK_WALL,
                Blocks.BROWN_STAINED_GLASS_PANE, Blocks.DARK_OAK_DOOR, Blocks.DARK_OAK_PLANKS, Blocks.BRICK_STAIRS);
    }

    /** Patched brick: red, grey and buff bricks mended over the years, stone-brick trim. */
    public static Palette brick() {
        return new Palette("brick", mod(ModBlocks.PATCHWORK_MASONRY), Blocks.BRICKS.defaultBlockState(),
                Blocks.MUD_BRICKS.defaultBlockState(), Blocks.STONE_BRICKS.defaultBlockState(),
                Blocks.STONE_BRICKS.defaultBlockState(), Blocks.STONE_BRICK_STAIRS, Blocks.STONE_BRICK_SLAB, Blocks.STONE_BRICK_WALL,
                Blocks.BROWN_STAINED_GLASS_PANE, Blocks.SPRUCE_DOOR, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_STAIRS);
    }

    /** Soot-black brick near the works, deepslate trim. */
    public static Palette soot() {
        return new Palette("soot", mod(ModBlocks.SOOT_BLACKENED_BRICK), Blocks.DEEPSLATE_BRICKS.defaultBlockState(),
                Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState(), Blocks.POLISHED_BLACKSTONE.defaultBlockState(),
                Blocks.POLISHED_DEEPSLATE.defaultBlockState(), Blocks.POLISHED_DEEPSLATE_STAIRS, Blocks.POLISHED_DEEPSLATE_SLAB,
                Blocks.POLISHED_DEEPSLATE_WALL, Blocks.GRAY_STAINED_GLASS_PANE, Blocks.DARK_OAK_DOOR, Blocks.DARK_OAK_PLANKS,
                Blocks.DARK_OAK_STAIRS);
    }

    /** Green seepage brick by the canals, tuff trim. */
    public static Palette seep() {
        return new Palette("seep", mod(ModBlocks.SEEPAGE_BRICK), Blocks.DARK_PRISMARINE.defaultBlockState(),
                Blocks.DEEPSLATE_BRICKS.defaultBlockState(), Blocks.TUFF_BRICKS.defaultBlockState(),
                Blocks.POLISHED_TUFF.defaultBlockState(), Blocks.POLISHED_TUFF_STAIRS, Blocks.POLISHED_TUFF_SLAB,
                Blocks.POLISHED_TUFF_WALL, Blocks.GREEN_STAINED_GLASS_PANE, Blocks.SPRUCE_DOOR, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_STAIRS);
    }

    /** Mud brick and packed earth: the poorest streets. */
    public static Palette mud() {
        return new Palette("mud", Blocks.MUD_BRICKS.defaultBlockState(), Blocks.PACKED_MUD.defaultBlockState(),
                Blocks.BROWN_TERRACOTTA.defaultBlockState(), Blocks.COBBLED_DEEPSLATE.defaultBlockState(),
                Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState(), Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_SLAB, Blocks.MUD_BRICK_WALL,
                Blocks.BROWN_STAINED_GLASS_PANE, Blocks.SPRUCE_DOOR, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_STAIRS);
    }

    /** Corrugated rusted sheet over a brick base: sheds, warehouses, works. */
    public static Palette metal() {
        return new Palette("metal", mod(ModBlocks.RUSTED_INDUSTRIAL_SHEET), mod(ModBlocks.RUSTED_PLATING),
                mod(ModBlocks.RUSTED_PLATING), Blocks.BRICKS.defaultBlockState(),
                Blocks.POLISHED_BLACKSTONE.defaultBlockState(), Blocks.POLISHED_BLACKSTONE_STAIRS, Blocks.POLISHED_BLACKSTONE_SLAB,
                Blocks.POLISHED_BLACKSTONE_WALL, Blocks.GRAY_STAINED_GLASS_PANE, Blocks.IRON_DOOR, Blocks.SPRUCE_PLANKS,
                Blocks.POLISHED_BLACKSTONE_STAIRS);
    }

    public static Palette pick(TownRandom r, Palette... options) {
        return options[r.nextInt(options.length)];
    }

    // ------------------------------------------------------------ the building being drawn

    /** One building: its painter, palette, footprint and the hash its weathering comes from. */
    public static final class B {
        public final Painter p;
        public final Palette pal;
        public final TownRandom r;
        public final int w, d;
        final long grime;

        public B(Painter p, Palette pal, long seed) {
            this.p = p;
            this.pal = pal;
            this.r = p.rng;
            this.w = p.w();
            this.d = p.d();
            this.grime = seed * 0x9E3779B97F4A7C15L + 0x51ED;
        }

        long h(int x, int y, int z) {
            return TownRandom.mix(grime, ((long) x * 73856093L) ^ ((long) y * 19349663L) ^ ((long) z * 83492791L));
        }

        /**
         * A wall block at a cell, weathered: rain streaks run down under some columns (stain), a few blocks are aged.
         * Pure in the cell, so the same block comes out from every chunk.
         */
        public BlockState wall(int x, int y, int z) {
            long column = TownRandom.mix(grime, x * 31L + z * 1_000_003L);
            int streakTop = (int) Math.floorMod(column >>> 8, 9) + 2;
            if (Math.floorMod(column, 5) == 0 && Math.floorMod(y, 12) < streakTop) return pal.stain;
            long cell = h(x, y, z);
            if (Math.floorMod(cell, 9) == 0) return pal.aged;
            return pal.wall;
        }

        public void wallAt(int x, int y, int z) {
            p.set(x, y, z, wall(x, y, z));
        }

        /** Fills a box with weathered wall. */
        public void wallFill(int x0, int y0, int z0, int x1, int y1, int z1) {
            for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++)
                for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++)
                    for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) wallAt(x, y, z);
        }

        public BlockState trimStair(Direction facing, boolean top) {
            return Painter.stair(pal.trimStairs, facing, top);
        }

        public BlockState trimSlab(boolean top) {
            return Painter.slab(pal.trimSlab, top);
        }
    }

    // ------------------------------------------------------------ site and shell

    /** Founds the footprint (and a margin of {@code margin} round it) to the street, and clears the volume to {@code top}. */
    public static void site(B b, int top, int margin) {
        Painter p = b.p;
        p.fill(-margin, -2, -margin, b.w - 1 + margin, -1, b.d - 1 + margin, b.pal.plinth);
        p.air(-margin, 0, -margin, b.w - 1 + margin, top, b.d - 1 + margin);
    }

    /**
     * The walls of {@code storeys} storeys over the rectangle [x0..x1] x [z0..z1], their floor slabs, a plinth course,
     * pilasters at the corners and a floor band at every slab line (flush; {@link #bands} adds the projecting lip).
     */
    public static void shell(B b, int x0, int z0, int x1, int z1, int storeys) {
        Painter p = b.p;
        int top = storeys * SH - 1;
        for (int y = 0; y <= top; y++) {
            for (int x = x0; x <= x1; x++) {
                b.wallAt(x, y, z0);
                b.wallAt(x, y, z1);
            }
            for (int z = z0 + 1; z < z1; z++) {
                b.wallAt(x0, y, z);
                b.wallAt(x1, y, z);
            }
        }
        p.fill(x0 + 1, -1, z0 + 1, x1 - 1, -1, z1 - 1, b.pal.floor);
        for (int k = 1; k <= storeys; k++) {
            int y = k * SH - 1;
            p.fill(x0 + 1, y, z0 + 1, x1 - 1, y, z1 - 1, b.pal.floor);
            p.walls(x0, z0, x1, z1, y, y, b.pal.trim);
        }
        p.walls(x0, z0, x1, z1, 0, 0, b.pal.plinth);
        for (int y = 0; y <= top; y++) {
            p.set(x0, y, z0, b.pal.trim);
            p.set(x1, y, z0, b.pal.trim);
            p.set(x0, y, z1, b.pal.trim);
            p.set(x1, y, z1, b.pal.trim);
        }
    }

    /** A projecting lip of trim slabs along the front (z = -1) and back (z = d) at each slab line above the ground. */
    public static void bands(B b, int x0, int x1, int storeys, boolean front, boolean back) {
        for (int k = 1; k < storeys; k++) {
            int y = k * SH - 1;
            for (int x = x0; x <= x1; x++) {
                if (front) b.p.set(x, y, -1, b.trimSlab(false));
                if (back) b.p.set(x, y, b.d, b.trimSlab(false));
            }
        }
    }

    /**
     * A cornice and parapet over the roof at {@code roofY} (the roof slab): upside-down trim stairs project round the
     * top, a one-block parapet of trim wall stands on the edge. Returns the roof's walking y.
     */
    public static int roof(B b, int roofY, boolean cornice) {
        Painter p = b.p;
        int w = b.w, d = b.d;
        p.fill(0, roofY, 0, w - 1, roofY, d - 1, b.pal.trim);
        p.fill(1, roofY, 1, w - 2, roofY, d - 2, Blocks.SMOOTH_STONE);
        if (cornice) {
            for (int x = -1; x <= w; x++) {
                p.set(x, roofY, -1, b.trimStair(S, true));
                p.set(x, roofY, d, b.trimStair(N, true));
            }
            for (int z = 0; z < d; z++) {
                p.set(-1, roofY, z, b.trimStair(E, true));
                p.set(w, roofY, z, b.trimStair(W, true));
            }
        }
        for (int x = 0; x < w; x++) {
            p.set(x, roofY + 1, 0, b.pal.trimWall.defaultBlockState());
            p.set(x, roofY + 1, d - 1, b.pal.trimWall.defaultBlockState());
        }
        for (int z = 1; z < d - 1; z++) {
            p.set(0, roofY + 1, z, b.pal.trimWall.defaultBlockState());
            p.set(w - 1, roofY + 1, z, b.pal.trimWall.defaultBlockState());
        }
        return roofY + 1;
    }

    // ------------------------------------------------------------ windows and doors

    public enum Glazing { GLASS, BARRED, BOARDED, SHUTTERED, BROKEN }

    /** Which glazing a window gets: mostly glass, some barred, a few boarded or shuttered. */
    public static Glazing glazing(B b, boolean ground) {
        int roll = b.r.nextInt(20);
        if (ground && roll < 6) return Glazing.BARRED;
        if (roll < 2) return Glazing.BOARDED;
        if (roll < 4) return Glazing.SHUTTERED;
        if (roll < 5) return Glazing.BROKEN;
        if (roll < 7) return Glazing.BARRED;
        return Glazing.GLASS;
    }

    /**
     * A window two high at (x, base + 1..2) in the wall at {@code z} that faces {@code out}, with a sill outside. A
     * window in a side wall passes x as the wall's x and z as the position along it.
     */
    public static void window(B b, int x, int base, int z, Direction out, Glazing g) {
        Painter p = b.p;
        int ox = x + out.getStepX(), oz = z + out.getStepZ();
        BlockState glass = switch (g) {
            case BARRED -> Blocks.IRON_BARS.defaultBlockState();
            case BOARDED -> Blocks.SPRUCE_PLANKS.defaultBlockState();
            default -> b.pal.pane.defaultBlockState();
        };
        p.set(x, base + 1, z, glass);
        p.set(x, base + 2, z, g == Glazing.BROKEN ? Blocks.AIR.defaultBlockState() : glass);
        if (g == Glazing.BOARDED) p.set(x, base + 2, z, Blocks.DARK_OAK_PLANKS.defaultBlockState());
        // Sill: an upside-down trim stair under the opening, outside.
        p.set(ox, base, oz, b.trimStair(out.getOpposite(), true));
        if (g == Glazing.SHUTTERED) {
            // Open shutters folded flat against the wall either side.
            Direction along = out.getClockWise();
            int lx = ox - along.getStepX(), lz = oz - along.getStepZ(), rx = ox + along.getStepX(), rz = oz + along.getStepZ();
            for (int h = 1; h <= 2; h++) {
                p.set(lx, base + h, lz, trapdoor(Blocks.SPRUCE_TRAPDOOR, along.getOpposite(), true, false));
                p.set(rx, base + h, rz, trapdoor(Blocks.SPRUCE_TRAPDOOR, along, true, false));
            }
        }
    }

    public static BlockState trapdoor(Block block, Direction facing, boolean open, boolean top) {
        return block.defaultBlockState().setValue(TrapDoorBlock.FACING, facing).setValue(TrapDoorBlock.OPEN, open)
                .setValue(TrapDoorBlock.HALF, top ? Half.TOP : Half.BOTTOM);
    }

    /** A row of windows along the front (z = 0) or back (z = d - 1) wall of storey {@code k}, skipping the listed x. */
    public static void windowRow(B b, int k, boolean front, int x0, int x1, int step, int... skip) {
        int base = k * SH;
        int z = front ? 0 : b.d - 1;
        Direction out = front ? N : S;
        outer:
        for (int x = x0; x <= x1; x += step) {
            for (int s : skip) if (Math.abs(s - x) <= 1) continue outer;
            window(b, x, base, z, out, glazing(b, k == 0));
        }
    }

    /** Windows along a side wall (x = 0 or x = w - 1) of storey {@code k}. */
    public static void sideWindows(B b, int k, boolean east, int z0, int z1, int step) {
        int base = k * SH, x = east ? b.w - 1 : 0;
        for (int z = z0; z <= z1; z += step) window(b, x, base, z, east ? E : W, glazing(b, k == 0));
    }

    // ------------------------------------------------------------ utilities on the walls

    /** A drainpipe down a wall: copper rods from {@code topY} to the ground, a hopper head at the gutter. */
    public static void drainpipe(B b, int x, int z, int topY) {
        BlockState rod = Blocks.LIGHTNING_ROD.defaultBlockState().setValue(LightningRodBlock.FACING, Direction.UP);
        for (int y = 0; y < topY; y++) b.p.set(x, y, z, rod);
        b.p.set(x, topY, z, Blocks.HOPPER.defaultBlockState());
    }

    /** A pipe run along x at height y in the cells (x0..x1, y, z): copper rods laid on their side. */
    public static void pipeX(B b, int x0, int x1, int y, int z) {
        BlockState rod = Blocks.LIGHTNING_ROD.defaultBlockState().setValue(LightningRodBlock.FACING, E);
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) b.p.set(x, y, z, rod);
    }

    public static void pipeZ(B b, int z0, int z1, int y, int x) {
        BlockState rod = Blocks.LIGHTNING_ROD.defaultBlockState().setValue(LightningRodBlock.FACING, S);
        for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) b.p.set(x, y, z, rod);
    }

    /** A cable slung along x: chains from x0 to x1 at height y. */
    public static void cableX(B b, int x0, int x1, int y, int z) {
        BlockState chain = Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.X);
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) b.p.set(x, y, z, chain);
    }

    public static void cableZ(B b, int z0, int z1, int y, int x) {
        BlockState chain = Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Z);
        for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) b.p.set(x, y, z, chain);
    }

    /**
     * An air-conditioning condenser in the cell (x, y, z) against a wall: a pale box with its fan grille (an iron
     * trapdoor) lying on top. It takes one column only, so it never reaches past a railing or the lot.
     */
    public static void airCon(B b, int x, int y, int z, Direction out) {
        b.p.set(x, y, z, Blocks.SMOOTH_STONE.defaultBlockState());
        b.p.set(x, y + 1, z, trapdoor(Blocks.IRON_TRAPDOOR, out, false, false));
    }

    /** A window with no sill: for walls that face a walk or a balcony, where a sill would trip people. */
    public static void plainWindow(B b, int x, int base, int z, HoleKit.Glazing g) {
        BlockState glass = g == Glazing.BARRED ? Blocks.IRON_BARS.defaultBlockState() : b.pal.pane.defaultBlockState();
        b.p.set(x, base + 1, z, glass);
        b.p.set(x, base + 2, z, glass);
    }

    /** A meter box: an iron trapdoor flat on the wall. */
    public static void meter(B b, int x, int y, int z, Direction out) {
        b.p.set(x, y, z, trapdoor(Blocks.IRON_TRAPDOOR, out, true, false));
    }

    /** A shop sign hung out from the wall over the street, readable from both directions along it. */
    public static void blade(B b, int x, int y, int z, String... lines) {
        BlockState sign = Blocks.DARK_OAK_WALL_HANGING_SIGN.defaultBlockState().setValue(WallHangingSignBlock.FACING, E);
        b.p.set(x, y, z, sign);
        hangingText(b, x, y, z, lines);
    }

    /** Writes the text of a hanging sign already set at (x, y, z). */
    static void hangingText(B b, int x, int y, int z, String... lines) {
        var pos = b.p.pos(x, y, z);
        if (b.p.sink().inside(pos)) b.p.sink().sign(pos, lines);
    }

    // ------------------------------------------------------------ stairs

    /**
     * A straight flight of {@link #SH} steps from (x, base, z) climbing {@code dir}: no fill under it (steel or
     * concrete stairs on stringers), headroom cut through the slab above its middle steps. Flights may stack in the
     * same cells storey over storey: each clears the one below by two blocks.
     */
    public static void flight(B b, int x, int z, int base, Direction dir, Block stairs) {
        Painter p = b.p;
        for (int i = 0; i < SH; i++) {
            int sx = x + dir.getStepX() * i, sz = z + dir.getStepZ() * i;
            p.set(sx, base + i, sz, Painter.stair(stairs, dir, false));
            // Three clear above every step: climbing off a step the head passes through the cell over it.
            p.air(sx, base + i + 1, sz, sx, base + i + 3, sz);
        }
    }

    // ------------------------------------------------------------ light and furniture

    public static void hangingLamp(B b, int x, int y, int z) {
        b.p.lantern(x, y, z, true);
    }

    /** A bare bulb on a chain from the ceiling at {@code ceilingY} (the slab), {@code drop} links long. */
    public static void bulb(B b, int x, int ceilingY, int z, int drop) {
        for (int i = 1; i <= drop; i++) b.p.set(x, ceilingY - i, z, Blocks.CHAIN.defaultBlockState());
        b.p.lantern(x, ceilingY - drop - 1, z, true);
    }

    public static void stool(B b, int x, int y, int z) {
        b.p.set(x, y, z, Blocks.DARK_OAK_FENCE.defaultBlockState());
        b.p.set(x, y + 1, z, Blocks.DARK_OAK_PRESSURE_PLATE.defaultBlockState());
    }

    /** A low table (a chabudai): a trapdoor lying on the floor. */
    public static void lowTable(B b, int x, int y, int z) {
        b.p.set(x, y, z, trapdoor(Blocks.SPRUCE_TRAPDOOR, N, false, false));
    }

    /** A cushion beside a low table. */
    public static void cushion(B b, int x, int y, int z, Block carpet) {
        b.p.set(x, y, z, carpet.defaultBlockState());
    }

    public static void campfire(B b, int x, int y, int z, boolean lit) {
        b.p.set(x, y, z, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, lit)
                .setValue(CampfireBlock.SIGNAL_FIRE, false));
    }

    /** A smoking chimney pot: campfire in a cauldron-topped brick stack. */
    public static void smoke(B b, int x, int y, int z) {
        campfire(b, x, y, z, true);
    }

    public static Block carpet(TownRandom r) {
        Block[] c = {Blocks.RED_CARPET, Blocks.BROWN_CARPET, Blocks.GRAY_CARPET, Blocks.CYAN_CARPET, Blocks.GREEN_CARPET,
                Blocks.ORANGE_CARPET, Blocks.LIGHT_GRAY_CARPET, Blocks.BLUE_CARPET, Blocks.YELLOW_CARPET, Blocks.PURPLE_CARPET};
        return r.pick(c);
    }

    public static Block bed(TownRandom r) {
        Block[] c = {Blocks.RED_BED, Blocks.BROWN_BED, Blocks.GRAY_BED, Blocks.CYAN_BED, Blocks.GREEN_BED, Blocks.ORANGE_BED,
                Blocks.LIGHT_GRAY_BED, Blocks.BLUE_BED, Blocks.YELLOW_BED, Blocks.WHITE_BED};
        return r.pick(c);
    }

    public static BlockState pot(TownRandom r) {
        Block[] c = {Blocks.POTTED_DEAD_BUSH, Blocks.POTTED_FERN, Blocks.POTTED_RED_MUSHROOM, Blocks.POTTED_BROWN_MUSHROOM,
                Blocks.POTTED_CACTUS, Blocks.POTTED_SPRUCE_SAPLING, Blocks.POTTED_WITHER_ROSE, Blocks.POTTED_BAMBOO};
        return r.pick(c).defaultBlockState();
    }

    public static BlockState lit(Block block) {
        BlockState s = block.defaultBlockState();
        return s.hasProperty(BlockStateProperties.LIT) ? s.setValue(BlockStateProperties.LIT, true) : s;
    }

    /** Words for names on Hole signs: original, in the Hole's run-down spirit. */
    static final String[] NAME_A = {"Ash", "Rust", "Gutter", "Lantern", "Smoke", "Cinder", "Mire", "Soot", "Grey",
            "Iron", "Canal", "Drain", "Cog", "Rain", "Ember", "Moth", "Tin", "Slag", "Kettle", "Pipe"};
    static final String[] NAME_B = {"Heights", "Court", "House", "Rooms", "Block", "Lodgings", "Flats", "Arms", "Annex", "Manor"};

    static String buildingName(TownRandom r) {
        return r.pick(NAME_A) + " " + r.pick(NAME_B);
    }
}
