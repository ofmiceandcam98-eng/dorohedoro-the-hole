package com.dorohedoro.hole.worldgen.city;

import com.dorohedoro.hole.worldgen.sorcerer.Painter;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.WallHangingSignBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Lets a {@link Painter} draw into the Hole's city {@link Canvas}, so the Hole's buildings are written with the same
 * tools as the Sorcerers' World and Hell. The painter's y is canvas y (street level {@link CityPlan#STREET_Y}); the
 * canvas adds the lot's terrain offset and drops anything outside its chunk. Residents are not placed here: the city
 * populates lots in its own step ({@link CityPopulator}).
 */
public final class CanvasSink implements Painter.Sink {
    private final Canvas canvas;
    private final BoundingBox bounds;

    public CanvasSink(Canvas canvas) {
        this.canvas = canvas;
        this.bounds = new BoundingBox(canvas.minX, -2048, canvas.minZ, canvas.maxX, 2048, canvas.maxZ);
    }

    @Override
    public BoundingBox bounds() {
        return bounds;
    }

    @Override
    public boolean inside(BlockPos pos) {
        return canvas.contains(pos.getX(), pos.getZ());
    }

    @Override
    public void set(BlockPos pos, BlockState state) {
        if (canvas.hasOreProofBuildings62()) state = oreProof(state);
        canvas.set(pos.getX(), pos.getY(), pos.getZ(), state);
        if (state.getBlock() instanceof CrossCollisionBlock || state.getBlock() instanceof WallBlock
                || state.getBlock() instanceof StairBlock) {
            canvas.settle(pos.getX(), pos.getY(), pos.getZ());
        }
    }

    /**
     * The raw base stone the Hole's palettes use, swapped for a rough block no ore, blob or spring feature replaces (see
     * {@link Canvas#hasOreProofBuildings62}): cobblestone for the worn patches, cobbled deepslate for the rain streaks.
     */
    private static BlockState oreProof(BlockState state) {
        if (state.is(Blocks.ANDESITE)) return Blocks.COBBLESTONE.defaultBlockState();
        if (state.is(Blocks.TUFF)) return Blocks.COBBLED_DEEPSLATE.defaultBlockState();
        return state;
    }

    @Override
    public BlockState get(BlockPos pos) {
        return canvas.get(pos.getX(), pos.getY(), pos.getZ());
    }

    @Override
    public void loot(BlockPos pos, ResourceKey<LootTable> table) {
        BlockState state = get(pos);
        String id = state.is(Blocks.BARREL) ? "minecraft:barrel" : state.is(Blocks.TRAPPED_CHEST) ? "minecraft:trapped_chest"
                : "minecraft:chest";
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id);
        tag.putString("LootTable", table.location().toString());
        tag.putLong("LootTableSeed", canvas.lootSeed(pos.getX(), pos.getY(), pos.getZ()));
        canvas.blockEntity(pos.getX(), pos.getY(), pos.getZ(), tag);
    }

    @Override
    public void sign(BlockPos pos, String[] lines) {
        BlockState state = get(pos);
        boolean hanging = state.getBlock() instanceof WallHangingSignBlock || state.getBlock() instanceof CeilingHangingSignBlock;
        CompoundTag tag = new CompoundTag();
        tag.putString("id", hanging ? "minecraft:hanging_sign" : "minecraft:sign");
        tag.put("front_text", text(lines));
        // A hanging sign is read from both sides.
        tag.put("back_text", text(hanging ? lines : new String[0]));
        tag.putBoolean("is_waxed", true);
        canvas.blockEntity(pos.getX(), pos.getY(), pos.getZ(), tag);
    }

    private static CompoundTag text(String[] lines) {
        ListTag messages = new ListTag();
        for (int i = 0; i < 4; i++) {
            String line = i < lines.length ? lines[i] : "";
            messages.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(line), net.minecraft.core.RegistryAccess.EMPTY)));
        }
        CompoundTag side = new CompoundTag();
        side.put("messages", messages);
        side.putString("color", "black");
        side.putBoolean("has_glowing_text", false);
        return side;
    }

    @Override
    public void blockEntity(BlockPos pos, CompoundTag tag) {
        canvas.blockEntity(pos.getX(), pos.getY(), pos.getZ(), tag);
    }

    @Override
    public void villager(BlockPos pos, VillagerProfession profession) {
        // The city's own populator places residents.
    }
}
