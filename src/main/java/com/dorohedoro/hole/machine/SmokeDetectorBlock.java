package com.dorohedoro.hole.machine;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.character.CharacterAttachments;
import com.dorohedoro.hole.magic.SmokeAttachments;
import com.dorohedoro.hole.magic.SmokeEngine;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/**
 * The smoke detector [AU, from the crafting seed: "copper, redstone, glass; detect smoke residues"]. The Hole's people
 * dread the sorcerers who come through the doors to practice on them [CANON]; this is the junk-heap answer, a copper
 * box under a grate that smells smoke. Once a second it looks for anyone within {@link #RANGE} blocks who carries
 * smoke: a sorcerer player with smoke left in them (read through {@link SmokeEngine#innate} and the player's smoke
 * state, which it never changes), or anything in {@code #dorohedoro:smoke_carriers} (the En Family's goons, and the
 * cast who use magic). It gives a redstone signal that grows as the nearest one comes closer: 15 beside it, one less
 * a block, nothing past fifteen. A lamp under the grate lights while it senses, with a copper bulb's click.
 */
public final class SmokeDetectorBlock extends Block {
    public static final IntegerProperty POWER = BlockStateProperties.POWER;
    /** How far it smells smoke, in blocks; the signal is this less the distance. */
    public static final int RANGE = 15;
    /** Ticks between looks. */
    public static final int PERIOD = 20;
    /** Beings that carry smoke besides sorcerer players. */
    public static final TagKey<EntityType<?>> SMOKE_CARRIERS = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "smoke_carriers"));
    private static final VoxelShape SHAPE = box(0, 0, 0, 16, 6, 16);

    public SmokeDetectorBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(POWER, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(POWER);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return state.getValue(POWER);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (!old.is(this)) level.scheduleTick(pos, this, 2);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        update(level, pos, state);
        level.scheduleTick(pos, this, PERIOD);
    }

    /** Looks once and sets the signal; returns the new signal. Public for the server QA. */
    public static int update(ServerLevel level, BlockPos pos, BlockState state) {
        int power = sense(level, pos);
        int was = state.getValue(POWER);
        if (power != was) {
            level.setBlock(pos, state.setValue(POWER, power), Block.UPDATE_ALL);
            if ((was == 0) != (power == 0)) level.playSound(null, pos, power > 0 ? SoundEvents.COPPER_BULB_TURN_ON
                    : SoundEvents.COPPER_BULB_TURN_OFF, SoundSource.BLOCKS, 0.8F, 1.2F);
        }
        return power;
    }

    /** The signal for the nearest carrier of smoke within {@link #RANGE} of {@code pos}, or 0. */
    public static int sense(ServerLevel level, BlockPos pos) {
        Vec3 at = Vec3.atCenterOf(pos);
        AABB box = new AABB(pos).inflate(RANGE);
        double nearest = Double.MAX_VALUE;
        for (ServerPlayer player : level.players())
            if (!player.isSpectator() && box.contains(player.position()) && carriesSmoke(player))
                nearest = Math.min(nearest, player.position().distanceTo(at));
        for (LivingEntity being : level.getEntitiesOfClass(LivingEntity.class, box, e -> !(e instanceof Player) && e.isAlive()))
            if (carriesSmoke(being)) nearest = Math.min(nearest, being.position().distanceTo(at));
        return power(nearest);
    }

    /** 15 beside the detector, one less a block, 0 at {@link #RANGE} or farther. */
    public static int power(double distance) {
        return distance >= RANGE ? 0 : Math.max(1, RANGE - (int) distance);
    }

    /** A sorcerer player with smoke left in them, or a being in {@code #dorohedoro:smoke_carriers}. */
    public static boolean carriesSmoke(LivingEntity being) {
        if (being instanceof ServerPlayer player)
            return player.hasData(CharacterAttachments.PROFILE) && SmokeEngine.innate(player) != null
                    && player.getData(SmokeAttachments.STATE).smoke() > 0;
        return being.getType().is(SMOKE_CARRIERS);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("block.dorohedoro.smoke_detector.tip").withStyle(ChatFormatting.GRAY));
    }
}
