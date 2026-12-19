package com.dorohedoro.hole.door;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Posted on {@code NeoForge.EVENT_BUS} before a dimensional door does anything that reaches another place. Cancel it to
 * refuse the action. Claim, protection and faction systems hook in here instead of patching the door code.
 */
public class DimensionalDoorEvent extends Event implements ICancellableEvent {
    public enum Action {
        /** Pairing an unlinked door with a destination. {@link #target} is the chosen exit. */
        ATTUNE,
        /** Clearing space and laying a floor for a new exit door at {@link #target}. */
        BUILD_EXIT,
        /** Opening a linked door. {@link #target} is the partner door. */
        OPEN
    }

    private final Action action;
    private final @Nullable ServerPlayer player;
    private final ServerLevel level;
    private final BlockPos pos;
    private final DoorType type;
    private final @Nullable GlobalPos target;

    public DimensionalDoorEvent(Action action, @Nullable ServerPlayer player, ServerLevel level, BlockPos pos, DoorType type,
                                @Nullable GlobalPos target) {
        this.action = action;
        this.player = player;
        this.level = level;
        this.pos = pos;
        this.type = type;
        this.target = target;
    }

    public Action action() {
        return action;
    }

    public @Nullable ServerPlayer player() {
        return player;
    }

    public ServerLevel level() {
        return level;
    }

    public BlockPos pos() {
        return pos;
    }

    public DoorType type() {
        return type;
    }

    public @Nullable GlobalPos target() {
        return target;
    }
}
