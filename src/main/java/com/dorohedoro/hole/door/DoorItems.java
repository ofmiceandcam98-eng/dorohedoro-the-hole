package com.dorohedoro.hole.door;

import com.dorohedoro.hole.registry.ModDoors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Items that act on dimensional doors and gates. Each does its work in {@code useOn}; gate blocks step aside for them. */
public final class DoorItems {
    private DoorItems() {}

    /** Marker: gate blocks let these items act instead of opening the gate. */
    public interface GateItem {}

    private static @Nullable GateCoreBlockEntity coreAt(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof GateCoreBlockEntity core ? core : GateCoreBlockEntity.findFor(level, pos);
    }

    private static void say(Player player, String key, Object... args) {
        player.displayClientMessage(Component.translatable(key, args), true);
    }

    /** Door Activation Tool (Artificial Door) and Ritual Dagger (Devil Gate): forms a built frame and links it. */
    public static class GateTool extends Item implements GateItem {
        private final DoorType type;

        public GateTool(DoorType type, Properties properties) {
            super(properties);
            this.type = type;
        }

        @Override
        public InteractionResult useOn(UseOnContext context) {
            Level level = context.getLevel();
            Player player = context.getPlayer();
            GateCoreBlockEntity core = coreAt(level, context.getClickedPos());
            if (core == null || player == null) {
                return InteractionResult.PASS;
            }
            if (core.doorType() != type) {
                if (!level.isClientSide()) {
                    say(player, "dorohedoro.gate.wrong_tool");
                }
                return InteractionResult.FAIL;
            }
            if (level instanceof ServerLevel server && player instanceof ServerPlayer serverPlayer) {
                if (DoorService.activateGate(server, core, serverPlayer)) {
                    context.getItemInHand().hurtAndBreak(1, player, net.minecraft.world.entity.LivingEntity.getSlotForHand(context.getHand()));
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
    }

    /** Set into an Infernal Door Core. It stays there and keeps working; breaking the core gives it back. */
    public static class DevilSigil extends Item implements GateItem {
        public DevilSigil(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResult useOn(UseOnContext context) {
            Level level = context.getLevel();
            Player player = context.getPlayer();
            GateCoreBlockEntity core = coreAt(level, context.getClickedPos());
            if (core == null || player == null || core.doorType() != DoorType.DEVIL_GATE) {
                return InteractionResult.PASS;
            }
            if (!level.isClientSide()) {
                if (core.hasSigil()) {
                    say(player, "dorohedoro.gate.sigil_present");
                    return InteractionResult.FAIL;
                }
                if (core.locked() && player instanceof ServerPlayer sp && !DoorService.mayManage(sp, core)) {
                    say(player, "dorohedoro.door.locked_by_owner");
                    return InteractionResult.FAIL;
                }
                core.setSigil(true);
                context.getItemInHand().consume(1, player);
                level.playSound(null, core.getBlockPos(), net.minecraft.sounds.SoundEvents.END_PORTAL_FRAME_FILL,
                        net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 0.6F);
                say(player, "dorohedoro.gate.sigil_set");
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
    }

    /**
     * Door Linking Key. Use it on one formed, unlinked Artificial Door, then on another in the other world, to pair the
     * two you built instead of letting the first build its own exit. Sneak-use locks or unlocks a gate you own.
     */
    public static class LinkingKey extends Item implements GateItem {
        public LinkingKey(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResult useOn(UseOnContext context) {
            Level level = context.getLevel();
            Player player = context.getPlayer();
            GateCoreBlockEntity core = coreAt(level, context.getClickedPos());
            if (core == null || player == null) {
                return InteractionResult.PASS;
            }
            if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer serverPlayer)) {
                return InteractionResult.SUCCESS;
            }
            ItemStack key = context.getItemInHand();
            if (player.isShiftKeyDown()) {
                if (!DoorService.mayManage(serverPlayer, core)) {
                    say(player, "dorohedoro.door.locked_by_owner");
                    return InteractionResult.FAIL;
                }
                core.setLocked(!core.locked());
                say(player, core.locked() ? "dorohedoro.door.locked" : "dorohedoro.door.unlocked");
                return InteractionResult.CONSUME;
            }
            GlobalPos here = GlobalPos.of(level.dimension(), core.getBlockPos());
            GlobalPos stored = key.get(ModDoors.LINKED_GATE.get());
            if (stored == null || stored.equals(here)) {
                if (DoorService.canKeyLink(server, core, serverPlayer)) {
                    key.set(ModDoors.LINKED_GATE.get(), here);
                    say(player, "dorohedoro.key.stored");
                }
                return InteractionResult.CONSUME;
            }
            if (DoorService.keyLink(server, stored, core, serverPlayer)) {
                key.remove(ModDoors.LINKED_GATE.get());
            }
            return InteractionResult.CONSUME;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            GlobalPos stored = stack.get(ModDoors.LINKED_GATE.get());
            if (stored != null) {
                lines.add(Component.translatable("dorohedoro.key.tooltip", stored.dimension().location().toString(), stored.pos().toShortString()));
            }
        }

        @Override
        public boolean isFoil(ItemStack stack) {
            return stack.has(ModDoors.LINKED_GATE.get());
        }
    }

    /**
     * Bottled Door Smoke. Interim stand-in for the sorcerer's door ability until the magic system exists: placing it
     * forms a Smoke Door through normal block placement, so protection mods see an ordinary placement.
     */
    public static class DoorSmoke extends DoubleHighBlockItem {
        public static final int COOLDOWN_TICKS = 20 * 20;

        public DoorSmoke(Properties properties) {
            super(ModDoors.SMOKE_DOOR.get(), properties);
        }

        @Override
        public InteractionResult place(BlockPlaceContext context) {
            Level level = context.getLevel();
            if (DoorType.SMOKE_DOOR.otherSide(level.dimension()) == null) {
                if (!level.isClientSide() && context.getPlayer() != null) {
                    say(context.getPlayer(), "dorohedoro.door.wrong_dimension.smoke_door");
                }
                return InteractionResult.FAIL;
            }
            InteractionResult result = super.place(context);
            if (result.consumesAction() && context.getPlayer() != null) {
                context.getPlayer().getCooldowns().addCooldown(this, COOLDOWN_TICKS);
            }
            return result;
        }

        @Override
        protected @Nullable BlockState getPlacementState(BlockPlaceContext context) {
            BlockState state = super.getPlacementState(context);
            String style = context.getItemInHand().get(ModDoors.DOOR_STYLE.get());
            return state == null ? null : state.setValue(SmokeDoorBlock.STYLE, SmokeStyle.byName(style == null ? "custom" : style));
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            String style = stack.get(ModDoors.DOOR_STYLE.get());
            lines.add(Component.translatable("dorohedoro.smoke.style." + SmokeStyle.byName(style == null ? "custom" : style).getSerializedName()));
        }

        public static ItemStack styled(SmokeStyle style) {
            ItemStack stack = new ItemStack(ModDoors.DOOR_SMOKE.get());
            stack.set(ModDoors.DOOR_STYLE.get(), style.getSerializedName());
            return stack;
        }
    }
}
