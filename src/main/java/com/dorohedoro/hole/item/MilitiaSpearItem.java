package com.dorohedoro.hole.item;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The Militia's spear [CANON: the Militia panel's spears, heads impaled on them]. It strikes like a slower sword; held
 * down (use), it is drawn back over the shoulder as a trident is, and let go it stabs whatever stands before it at a
 * longer reach than an arm's, harder for the draw. The Militia themselves stab with it from a level guard
 * ({@code MilitiaModel}).
 */
public class MilitiaSpearItem extends SwordItem {
    /** Ticks of draw before a stab lands, the stab's reach, its bonus over a plain blow. */
    public static final int DRAW = 10;
    public static final double REACH = 5.0;
    public static final float BONUS = 2.0F;

    public MilitiaSpearItem(Tier tier, Properties properties) {
        super(tier, properties);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.SPEAR;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int timeLeft) {
        if (!(user instanceof Player player) || getUseDuration(stack, user) - timeLeft < DRAW) return;
        player.swing(player.getUsedItemHand(), true);
        if (level.isClientSide) return;
        Entity target = stabbed(level, player);
        if (target != null) {
            float damage = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE) + BONUS;
            if (target.hurt(player.damageSources().playerAttack(player), damage) && target instanceof LivingEntity living) {
                living.knockback(0.5, Math.sin(Math.toRadians(player.getYRot())), -Math.cos(Math.toRadians(player.getYRot())));
            }
            stack.hurtAndBreak(1, player, player.getUsedItemHand() == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                target != null ? SoundEvents.PLAYER_ATTACK_STRONG : SoundEvents.PLAYER_ATTACK_NODAMAGE, SoundSource.PLAYERS, 1.0F, 0.9F);
        player.getCooldowns().addCooldown(this, 15);
    }

    /** The first living thing along the player's look within the spear's reach, short of any wall. */
    private static Entity stabbed(Level level, Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(REACH));
        HitResult wall = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (wall.getType() != HitResult.Type.MISS) end = wall.getLocation();
        AABB sweep = player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(level, player, eye, end, sweep,
                e -> e instanceof LivingEntity && e.isPickable() && !e.isSpectator() && e != player);
        return hit == null ? null : hit.getEntity();
    }
}
