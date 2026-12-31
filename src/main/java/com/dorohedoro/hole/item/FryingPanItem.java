package com.dorohedoro.hole.item;

import com.dorohedoro.hole.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.Optional;

/**
 * A heavy iron frying pan [AU; gyoza are fried in a pan at the Hungry Bug, which is CANON]. Held over heat (a lit
 * campfire, a lit furnace, smoker or blast furnace, fire, or a magma block) and used for two seconds, it fries up to
 * four of one food from the inventory: raw gyoza first, then anything a campfire can cook. That is a campfire's batch in
 * two seconds rather than thirty, paid for in iron and one point of the pan's wear a batch. It is also a blunt weapon.
 */
public final class FryingPanItem extends SwordItem {
    public static final int USE_TICKS = 40, BATCH = 4;

    public FryingPanItem(Tier tier, Properties props) { super(tier, props); }

    /** Runs before the block's own use, so a furnace fries rather than opening its screen. */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || player.isUsingItem() || !isHeat(context.getLevel().getBlockState(context.getClickedPos())))
            return InteractionResult.PASS;
        if (food(player).isEmpty()) {
            if (!context.getLevel().isClientSide)
                player.displayClientMessage(Component.translatable("item.dorohedoro.frying_pan.nothing"), true);
            return InteractionResult.FAIL;
        }
        player.startUsingItem(context.getHand());
        return InteractionResult.CONSUME;
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (!(level instanceof ServerLevel server) || remaining % 5 != 0) return;
        BlockPos heat = heatInSight(level, entity);
        if (heat == null) {
            entity.releaseUsingItem();
            return;
        }
        server.sendParticles(ParticleTypes.SMOKE, heat.getX() + 0.5, heat.getY() + 1.1, heat.getZ() + 0.5, 3, 0.2, 0.05, 0.2, 0.01);
        level.playSound(null, heat, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.PLAYERS, 0.8F, 1.4F);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (level.isClientSide || !(entity instanceof ServerPlayer player) || heatInSight(level, player) == null) return stack;
        Optional<Fry> fry = food(player);
        if (fry.isEmpty()) return stack;
        ItemStack raw = player.getInventory().getItem(fry.get().slot());
        int count = Math.min(BATCH, raw.getCount());
        ItemStack cooked = fry.get().recipe().value().assemble(new SingleRecipeInput(raw), level.registryAccess());
        cooked.setCount(cooked.getCount() * count);
        raw.shrink(count);
        if (!player.getInventory().add(cooked)) player.drop(cooked, false);
        float xp = fry.get().recipe().value().getExperience() * count;
        int whole = (int) xp + (level.random.nextFloat() < xp - (int) xp ? 1 : 0);
        if (whole > 0) ExperienceOrb.award((ServerLevel) level, player.position(), whole);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.5F, 1.6F);
        stack.hurtAndBreak(1, player, player.getUsedItemHand() == net.minecraft.world.InteractionHand.OFF_HAND ? EquipmentSlot.OFFHAND : EquipmentSlot.MAINHAND);
        return stack;
    }

    @Override public int getUseDuration(ItemStack stack, LivingEntity entity) { return USE_TICKS; }
    /** The pan's own movement: it shakes slightly in the hand ({@code client/PanShake}). */
    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.CUSTOM; }

    /** A slot to fry from and its campfire recipe: raw gyoza first, else the first food a campfire cooks. */
    public record Fry(int slot, RecipeHolder<CampfireCookingRecipe> recipe) {}

    public static Optional<Fry> food(Player player) {
        var inventory = player.getInventory();
        Optional<Fry> other = Optional.empty();
        for (int i = 0; i < inventory.items.size(); i++) {
            ItemStack item = inventory.items.get(i);
            if (item.isEmpty()) continue;
            boolean gyoza = item.is(ModItems.RAW_GYOZA.get());
            if (!gyoza && other.isPresent()) continue;
            var recipe = player.level().getRecipeManager().getRecipeFor(RecipeType.CAMPFIRE_COOKING, new SingleRecipeInput(item), player.level());
            if (recipe.isEmpty()) continue;
            Fry fry = new Fry(i, recipe.get());
            if (gyoza) return Optional.of(fry);
            other = Optional.of(fry);
        }
        return other;
    }

    public static boolean isHeat(BlockState state) {
        if (CampfireBlock.isLitCampfire(state) || state.is(BlockTags.FIRE) || state.is(Blocks.MAGMA_BLOCK)) return true;
        return state.getBlock() instanceof AbstractFurnaceBlock && state.getValue(AbstractFurnaceBlock.LIT);
    }

    /** The heat the user is still looking at, within reach; null once they look away or it goes out. */
    private static BlockPos heatInSight(Level level, LivingEntity entity) {
        if (!(entity instanceof Player player)) return null;
        HitResult hit = player.pick(player.blockInteractionRange(), 1.0F, false);
        if (hit.getType() != HitResult.Type.BLOCK) return null;
        BlockPos pos = ((BlockHitResult) hit).getBlockPos();
        return isHeat(level.getBlockState(pos)) ? pos : null;
    }
}
