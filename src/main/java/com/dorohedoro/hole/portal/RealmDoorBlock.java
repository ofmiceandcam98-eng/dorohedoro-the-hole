package com.dorohedoro.hole.portal;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.door.DimensionalDoorBlock;
import com.dorohedoro.hole.door.DoorType;
import com.mojang.serialization.MapCodec;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * A door to another world: the Sorcerers' World Door ({@link PortalKind#ARTIFICIAL}) or the Hell Gate Door
 * ({@link PortalKind#DEVIL}). It is a seamless door ({@link DimensionalDoorBlock}): the first time it is opened it links
 * to a door at the same coordinates in the other world (the nearest unlinked one of its kind, or a new one on safe
 * ground), and from then on opening it shows the other world through the doorway and you walk straight through.
 *
 * <p>From the Hole a Sorcerers' Door opens onto the Sorcerers' World and a Hell Door onto Hell; from either realm they
 * open onto the Hole. A Hell Door in the Sorcerers' World (the Devil Church's) opens onto Hell, and the door it makes
 * there leads back to it. The En Family Door at En's Mansion keeps the goons' timetable ({@link EnFamilyDoor}).
 */
public final class RealmDoorBlock extends DimensionalDoorBlock {
    public static final BlockSetType REALM = BlockSetType.register(new BlockSetType(Dorohedoro.MOD_ID + ":realm_door"));

    private final PortalKind kind;

    public RealmDoorBlock(PortalKind kind, Properties properties) {
        super(kind == PortalKind.ARTIFICIAL ? DoorType.SORCERERS_DOOR : DoorType.HELL_DOOR, REALM, properties);
        this.kind = kind;
    }

    public PortalKind kind() {
        return kind;
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public MapCodec<? extends DoorBlock> codec() {
        return (MapCodec) simpleCodec(properties -> new RealmDoorBlock(kind, properties));
    }

    /** The point of interest each kind's lower halves are registered under. */
    public static ResourceKey<PoiType> poi(PortalKind kind) {
        return ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE,
                ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, kind == PortalKind.ARTIFICIAL ? "sorcerers_door" : "hell_door"));
    }

    /** Lower-half states, for the point-of-interest registration. */
    public Set<BlockState> lowerStates() {
        Set<BlockState> set = new HashSet<>();
        for (BlockState s : getStateDefinition().getPossibleStates()) {
            if (s.getValue(HALF) == DoubleBlockHalf.LOWER) {
                set.add(s);
            }
        }
        return set;
    }
}
