package com.dorohedoro.hole.client.entity;

import com.dorohedoro.hole.entity.fight.FightAnim;
import com.dorohedoro.hole.entity.fight.FightStyle;
import com.dorohedoro.hole.entity.fight.Fighter;
import com.dorohedoro.hole.entity.fight.Gait;
import com.dorohedoro.hole.entity.fight.Move;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Walking and fighting for every humanoid fighter, on top of Minecraft's own humanoid animation (call after
 * {@code super.setupAnim}).
 * <ul>
 *   <li><b>Walking</b>: the shoulders turn against the hips, the body drops at each stride, rocks if the gait rolls,
 *       and leans into a run; each character's {@link Gait}.</li>
 *   <li><b>The guard</b>, whenever they are fighting: fists up and the lead shoulder forward, a weapon held ready, two
 *       scythes crossed, a Devil's claws spread, the Militia's spear levelled.</li>
 *   <li><b>Moves</b>: every blow is three keyframes, from the guard to the wind-up, to the strike (on the tick it
 *       lands), back to the guard; the body turns into it and the lead foot steps in. Casts point the arm at the
 *       target, or breathe the smoke out, or bring both hands down.</li>
 * </ul>
 * Angles are written for a right-handed fighter and mirrored for a left-handed one.
 */
public final class FightPoses {
    private FightPoses() {}

    /** The pose being built: arms relative to the torso, the torso's turn, lean, drop and rock. */
    private static final class Pose {
        float mx, my, mz, ox, oy, oz, twist, lean, drop, roll, mainForward, headX;
        boolean posedArms, armsFollowTwist = true;
    }

    /** One channel of a move: from the guard {@code g} to the wind-up {@code w}, to the strike {@code s}, back to g. */
    private static final class Keys {
        final float wind, hit, back;

        Keys(float p, float impact) {
            // The arm arrives on the tick the blow lands, holds a moment, then recovers.
            wind = ease(seg(p, 0F, Math.max(0.05F, impact - 0.12F)));
            hit = ease(seg(p, impact - 0.12F, impact));
            back = ease(seg(p, impact + 0.1F, 1F));
        }

        float k(float g, float w, float s) {
            return Mth.lerp(back, Mth.lerp(hit, Mth.lerp(wind, g, w), s), g);
        }

        /** 1 through the strike, falling away in the recovery. */
        float strike() {
            return hit * (1F - back);
        }
    }

    /** The widest a leg swings from upright while walking, in radians: legs about 80 degrees apart. */
    private static final float MAX_STRIDE = 0.8F;

    /** Minecraft's swing for a small one, easing smoothly toward {@link #MAX_STRIDE} for a large one. */
    static float walkSwing(float vanilla) {
        double x = vanilla / MAX_STRIDE;
        return (float) (MAX_STRIDE * Math.tanh(x));
    }

    private static float seg(float p, float a, float b) {
        return b <= a ? (p >= b ? 1F : 0F) : Mth.clamp((p - a) / (b - a), 0F, 1F);
    }

    private static float ease(float t) {
        return t * t * (3F - 2F * t);
    }

    public static <T extends LivingEntity & Fighter> void pose(HumanoidModel<T> m, T e, float limbSwing, float amount, float age,
                                                               float headYawDeg, float headPitchDeg) {
        pose(m, e, limbSwing, amount, age, headYawDeg, headPitchDeg, 1F);
    }

    /** {@code stride} scales how far the legs swing and step: below 1 for someone in a long robe. */
    public static <T extends LivingEntity & Fighter> void pose(HumanoidModel<T> m, T e, float limbSwing, float amount, float age,
                                                               float headYawDeg, float headPitchDeg, float stride) {
        float partial = Mth.clamp(age - e.tickCount, 0F, 1F);
        Gait g = e.gait();
        // Shorter steps under a robe are quicker steps, so the feet keep up with the ground.
        float w0 = limbSwing * 0.6662F, w = w0 / stride;
        float amt = Math.min(1F, amount);
        // Minecraft swings the legs 1.4 * amount radians each way, near the splits at a brisk walk. Here the swing eases
        // toward MAX_STRIDE instead: a slow walk is Minecraft's, a fast one a long stride, never a lunge.
        float vanilla = 1.4F * amount, swing = walkSwing(vanilla * stride);
        m.rightLeg.xRot += Mth.cos(w) * swing - Mth.cos(w0) * vanilla;
        m.leftLeg.xRot += Mth.cos(w + Mth.PI) * swing - Mth.cos(w0 + Mth.PI) * vanilla;
        // The arms swing opposite the legs, in step with them, scaled from vanilla's swing and eased with the legs.
        float arms = amount * g.arms() * (vanilla * stride > 1.0E-4F ? swing / (vanilla * stride) : 1F);
        m.rightArm.xRot += Mth.cos(w + Mth.PI) * arms - Mth.cos(w0 + Mth.PI) * amount;
        m.leftArm.xRot += Mth.cos(w) * arms - Mth.cos(w0) * amount;
        Pose p = new Pose();
        p.mx = m.rightArm.xRot;
        p.my = m.rightArm.yRot;
        p.mz = m.rightArm.zRot;
        p.ox = m.leftArm.xRot;
        p.oy = m.leftArm.yRot;
        p.oz = m.leftArm.zRot;
        // When the right leg leads, the left shoulder does.
        p.twist = -Mth.cos(w) * 0.12F * g.sway() * amt;
        p.drop = Math.abs(Mth.cos(w)) * 0.7F * g.bob() * amt;
        p.roll = Mth.sin(w) * g.roll() * amt;
        p.lean = g.lean() * Math.max(amt, 0.4F) + Math.max(0F, amt - 0.6F) * 0.35F;

        FightAnim f = e.fight();
        Move move = f.move();
        boolean right = e.getMainArm() != HumanoidArm.LEFT;
        float s = right ? 1F : -1F;
        FightStyle.Guard guard = e.fightStyle().guard;
        boolean fighting = e instanceof net.minecraft.world.entity.Mob mob && mob.isAggressive() || move != Move.NONE;
        if (fighting) {
            float pitch = headPitchDeg * Mth.DEG_TO_RAD, yaw = headYawDeg * Mth.DEG_TO_RAD;
            Keys k = new Keys(f.progress(partial), move == Move.NONE ? 1F : f.impactShare(move));
            if (!right) mirror(p);
            if (guard == FightStyle.Guard.SPEAR && (move == Move.NONE || move.kind == Move.Kind.STRIKE)) spear(p, k, move);
            else {
                guard(p, guard);
                if (move.cast()) cast(m, p, k, move, pitch, yaw * s);
                else if (move != Move.NONE) strike(p, k, move);
            }
            if (!right) mirror(p);
            stance(m, e, k, move, amt, s, stride);
        }
        apply(m, p, right);
        if (m instanceof PlayerModel<?> pm) {
            pm.hat.copyFrom(m.head);
            pm.jacket.copyFrom(m.body);
            pm.rightSleeve.copyFrom(m.rightArm);
            pm.leftSleeve.copyFrom(m.leftArm);
            pm.rightPants.copyFrom(m.rightLeg);
            pm.leftPants.copyFrom(m.leftLeg);
        } else {
            m.hat.copyFrom(m.head);
        }
    }

    /** Swaps the arms and turns the angles over, between a left-handed fighter and the right-handed tables below. */
    private static void mirror(Pose p) {
        float x = p.mx, y = p.my, z = p.mz;
        p.mx = p.ox;
        p.my = -p.oy;
        p.mz = -p.oz;
        p.ox = x;
        p.oy = -y;
        p.oz = -z;
        p.twist = -p.twist;
        p.roll = -p.roll;
    }

    private static void guard(Pose p, FightStyle.Guard guard) {
        switch (guard) {
            case FISTS -> set(p, -1.15F, -0.30F, 0.10F, -1.45F, 0.40F, -0.10F, 0.30F, 0.08F);
            case WEAPON -> set(p, -0.75F, -0.20F, 0.15F, -0.55F, 0.35F, -0.05F, 0.25F, 0.06F);
            case TWIN -> set(p, -0.90F, -0.25F, 0.20F, -0.90F, 0.25F, -0.20F, 0.0F, 0.08F);
            case CLAWS -> set(p, -0.80F, -0.10F, 0.45F, -0.80F, 0.10F, -0.45F, 0.0F, 0.15F);
            default -> { }
        }
    }

    private static void set(Pose p, float mx, float my, float mz, float ox, float oy, float oz, float twist, float lean) {
        p.mx = mx;
        p.my = my;
        p.mz = mz;
        p.ox = ox;
        p.oy = oy;
        p.oz = oz;
        p.twist = twist;
        p.lean = Math.max(p.lean * 0.5F, lean);
        p.posedArms = true;
    }

    private static void strike(Pose p, Keys k, Move move) {
        p.posedArms = true;
        switch (move) {
            case JAB -> {
                p.ox = k.k(p.ox, -1.30F, -1.62F);
                p.oy = k.k(p.oy, 0.45F, 0.05F);
                p.twist = k.k(p.twist, 0.38F, 0.60F);
            }
            case HOOK -> {
                p.ox = k.k(p.ox, -1.40F, -1.50F);
                p.oy = k.k(p.oy, -0.60F, 0.90F);
                p.oz = k.k(p.oz, -0.30F, -0.10F);
                p.twist = k.k(p.twist, 0.60F, -0.30F);
            }
            case UPPERCUT -> {
                p.mx = k.k(p.mx, -0.30F, -2.40F);
                p.my = k.k(p.my, -0.20F, -0.25F);
                p.twist = k.k(p.twist, 0.45F, -0.35F);
                p.lean = k.k(p.lean, 0.20F, -0.08F);
            }
            case CHOP -> {
                p.mx = k.k(p.mx, -3.00F, -0.60F);
                p.my = k.k(p.my, -0.15F, -0.10F);
                p.mz = k.k(p.mz, 0.15F, 0.0F);
                p.twist = k.k(p.twist, 0.45F, -0.25F);
                p.lean = k.k(p.lean, -0.10F, 0.30F);
            }
            case SLAM -> {
                p.mx = k.k(p.mx, -2.90F, -0.70F);
                p.ox = k.k(p.ox, -2.90F, -0.70F);
                p.my = k.k(p.my, -0.25F, -0.35F);
                p.oy = k.k(p.oy, 0.25F, 0.35F);
                p.mz = k.k(p.mz, 0.15F, 0.05F);
                p.oz = k.k(p.oz, -0.15F, -0.05F);
                p.twist = k.k(p.twist, 0.0F, 0.0F);
                p.lean = k.k(p.lean, -0.15F, 0.35F);
            }
            case SWING -> {
                p.mx = k.k(p.mx, -1.60F, -1.35F);
                p.my = k.k(p.my, 1.10F, -0.90F);
                p.mz = k.k(p.mz, 0.30F, -0.10F);
                p.ox = k.k(p.ox, -0.50F, -0.30F);
                p.twist = k.k(p.twist, 0.65F, -0.55F);
            }
            case BACKHAND -> {
                p.mx = k.k(p.mx, -1.50F, -1.35F);
                p.my = k.k(p.my, -1.10F, 0.80F);
                p.twist = k.k(p.twist, -0.50F, 0.50F);
            }
            case OVERHEAD -> {
                p.mx = k.k(p.mx, -2.95F, -0.35F);
                p.my = k.k(p.my, -0.10F, -0.15F);
                p.ox = k.k(p.ox, -1.00F, -0.20F);
                p.twist = k.k(p.twist, 0.35F, -0.20F);
                p.lean = k.k(p.lean, -0.12F, 0.30F);
            }
            case STAB -> {
                p.mx = k.k(p.mx, -0.90F, -1.60F);
                p.my = k.k(p.my, 0.25F, -0.05F);
                p.twist = k.k(p.twist, 0.55F, -0.40F);
                p.mainForward = k.k(0F, -2.5F, 2.5F);
            }
            case PALM -> {
                p.ox = k.k(p.ox, -1.20F, -1.62F);
                p.oy = k.k(p.oy, 0.60F, 0.0F);
                p.mx = k.k(p.mx, -0.30F, -0.50F);
                p.twist = k.k(p.twist, -0.20F, 0.60F);
            }
            case SLASH_R -> {
                p.mx = k.k(p.mx, -2.40F, -0.60F);
                p.my = k.k(p.my, 0.60F, -0.60F);
                p.mz = k.k(p.mz, 0.50F, -0.20F);
                p.twist = k.k(p.twist, 0.40F, -0.40F);
            }
            case SLASH_L -> {
                p.ox = k.k(p.ox, -2.40F, -0.60F);
                p.oy = k.k(p.oy, -0.60F, 0.60F);
                p.oz = k.k(p.oz, -0.50F, 0.20F);
                p.twist = k.k(p.twist, -0.40F, 0.40F);
            }
            case TWIN_CROSS -> {
                p.mx = k.k(p.mx, -2.50F, -1.20F);
                p.my = k.k(p.my, 0.70F, -0.70F);
                p.ox = k.k(p.ox, -2.50F, -1.20F);
                p.oy = k.k(p.oy, -0.70F, 0.70F);
                p.lean = k.k(p.lean, -0.10F, 0.20F);
            }
            case CLAW_R -> {
                p.mx = k.k(p.mx, -2.20F, -0.70F);
                p.my = k.k(p.my, 0.70F, -0.70F);
                p.mz = k.k(p.mz, 0.60F, -0.10F);
                p.twist = k.k(p.twist, 0.45F, -0.45F);
            }
            case CLAW_L -> {
                p.ox = k.k(p.ox, -2.20F, -0.70F);
                p.oy = k.k(p.oy, -0.70F, 0.70F);
                p.oz = k.k(p.oz, -0.60F, 0.10F);
                p.twist = k.k(p.twist, -0.45F, 0.45F);
            }
            default -> {
                // A straight blow with the main hand: the cross.
                p.mx = k.k(p.mx, -1.00F, -1.60F);
                p.my = k.k(p.my, -0.10F, 0.05F);
                p.twist = k.k(p.twist, 0.50F, -0.45F);
            }
        }
    }

    /** {@code yaw} is the head's turn relative to the body, already mirrored for the main hand. */
    private static void cast(HumanoidModel<?> m, Pose p, Keys k, Move move, float pitch, float yaw) {
        p.posedArms = true;
        float aim = -Mth.HALF_PI + pitch;
        switch (move) {
            case CAST_HAND -> {
                // The arm comes up and points; the smoke leaves the fingertips with a kick.
                p.twist = k.k(p.twist, -0.25F, -0.30F);
                p.mx = k.k(p.mx, aim, aim - 0.30F);
                p.my = k.k(p.my, yaw + 0.25F, yaw + 0.30F);
                p.mz = k.k(p.mz, 0.0F, 0.0F);
                p.ox = k.k(p.ox, -0.55F, -0.45F);
                p.oy = k.k(p.oy, 0.55F, 0.50F);
            }
            case CAST_MOUTH -> {
                // A breath in, the chest up and the arms out; then breathed out, leaning into it, the arms back.
                p.headX = k.k(0F, -0.45F, 0.30F);
                p.lean = k.k(p.lean, -0.12F, 0.25F);
                p.mx = k.k(p.mx, -0.20F, 0.40F);
                p.ox = k.k(p.ox, -0.20F, 0.40F);
                p.mz = k.k(p.mz, 0.35F, 0.15F);
                p.oz = k.k(p.oz, -0.35F, -0.15F);
                p.my = k.k(p.my, 0.0F, 0.0F);
                p.oy = k.k(p.oy, 0.0F, 0.0F);
                p.twist = k.k(p.twist, 0.0F, 0.0F);
            }
            case CAST_BOTH -> {
                p.mx = k.k(p.mx, -2.90F, -0.70F);
                p.ox = k.k(p.ox, -2.90F, -0.70F);
                p.mz = k.k(p.mz, 0.30F, 0.05F);
                p.oz = k.k(p.oz, -0.30F, -0.05F);
                p.my = k.k(p.my, 0.0F, -0.15F);
                p.oy = k.k(p.oy, 0.0F, 0.15F);
                p.twist = k.k(p.twist, 0.0F, 0.0F);
                p.lean = k.k(p.lean, -0.15F, 0.30F);
            }
            case FLICK -> {
                // A lazy hand out, then the flick.
                p.mx = k.k(p.mx, aim + 0.2F, aim + 0.05F);
                p.my = k.k(p.my, yaw - 0.30F, yaw + 0.35F);
                p.mz = k.k(p.mz, 0.0F, -0.15F);
            }
            default -> { }
        }
    }

    /** The Militia's spear: bladed behind it, levelled at the hip, the leading hand on the shaft; the stab drives both hands. */
    private static void spear(Pose p, Keys k, Move move) {
        p.posedArms = true;
        p.armsFollowTwist = false;
        float thrust = move == Move.THRUST || move == Move.LUNGE ? k.k(0F, -0.35F, 1.0F) : 0F;
        p.twist = 0.5F - 0.3F * thrust;
        p.mainForward = 5.0F * thrust;
        p.mx = MilitiaModel.GUARD;
        p.my = -0.3F;
        p.mz = 0.0F;
        p.ox = -0.93F;
        p.oy = 0.69F;
        p.oz = 0.0F;
        if (move == Move.LUNGE) p.lean = Math.max(p.lean, 0.3F * thrust);
    }

    /** The feet: the lead foot forward and the rear back while standing in the guard; a step in with each blow. */
    private static void stance(HumanoidModel<?> m, LivingEntity e, Keys k, Move move, float amt, float s, float stride) {
        ModelPart lead = s > 0 ? m.leftLeg : m.rightLeg, rear = s > 0 ? m.rightLeg : m.leftLeg;
        float still = 1F - Math.min(1F, amt * 2.5F);
        lead.xRot -= 0.22F * still * stride;
        rear.xRot += 0.26F * still * stride;
        if (move.kind == Move.Kind.STRIKE || move == Move.CAST_BOTH) {
            float step = k.strike() * stride;
            lead.xRot -= 0.35F * step;
            rear.xRot += 0.20F * step;
        }
    }

    /**
     * Places the torso, head and arms from the pose. The torso turns about the hips, not the neck: the hips stay on top
     * of the legs whatever the lean, turn and rock, so the legs never slide in and out of the shirt. The body drops by
     * {@code p.drop} at each stride, legs and all; the drop is never more than the spread legs allow, so the feet stay
     * on the ground.
     */
    private static void apply(HumanoidModel<?> m, Pose p, boolean right) {
        float lean = p.lean, twist = p.twist, roll = p.roll;
        float spread = Math.min(Math.abs(m.rightLeg.xRot), Math.abs(m.leftLeg.xRot));
        float drop = Math.min(p.drop, 12F * (1F - Mth.cos(Math.min(spread, 1.2F))));
        m.rightLeg.y += drop;
        m.leftLeg.y += drop;
        Quaternionf turn = new Quaternionf().rotationZYX(roll, twist, lean);
        Vector3f hip = turn.transform(new Vector3f(0F, 12F, 0F));
        float nx = -hip.x, ny = 12F + drop - hip.y, nz = -hip.z;
        m.body.xRot = lean;
        m.body.yRot = twist;
        m.body.zRot = roll;
        m.body.x = nx;
        m.body.y = ny;
        m.body.z = nz;
        m.head.x = nx;
        m.head.y = ny;
        m.head.z = nz;
        m.head.xRot += p.headX;
        if (p.posedArms) {
            m.rightArm.xRot = p.mx;
            m.rightArm.yRot = p.my;
            m.rightArm.zRot = p.mz;
            m.leftArm.xRot = p.ox;
            m.leftArm.yRot = p.oy;
            m.leftArm.zRot = p.oz;
        }
        float armLean = p.posedArms ? lean : lean * 0.5F;
        shoulder(m.rightArm, -1F, turn, nx, ny, nz, twist, roll, p.armsFollowTwist, armLean);
        shoulder(m.leftArm, 1F, turn, nx, ny, nz, twist, roll, p.armsFollowTwist, armLean);
        ModelPart main = right ? m.rightArm : m.leftArm, off = right ? m.leftArm : m.rightArm;
        main.z -= p.mainForward;
        if (!p.armsFollowTwist) off.z -= p.mainForward;
    }

    /** The shoulder at (5 * side, 2) on the torso, carried by the torso's lean, turn and rock. */
    private static void shoulder(ModelPart arm, float side, Quaternionf turn, float nx, float ny, float nz, float twist,
                                 float roll, boolean follow, float armLean) {
        Vector3f at = turn.transform(new Vector3f(5F * side, 2F, 0F));
        arm.x = nx + at.x;
        arm.y = ny + at.y;
        arm.z = nz + at.z;
        arm.xRot += armLean;
        if (follow) arm.yRot += twist;
        arm.zRot += roll;
    }

    /**
     * A skirt or robe on the torso hangs straight down from the hips instead of swinging out with the torso's lean and
     * rock (which would push the legs out through it). Call after {@link #pose}; {@code part} is a child of the body
     * with its pivot at the body's origin.
     */
    public static void hangFromHips(HumanoidModel<?> m, ModelPart part) {
        // A part turns in Z-Y-X order only, so this is not the torso's exact inverse, but near enough for the small
        // angles a torso moves through; the hip point itself is placed exactly.
        part.xRot = -m.body.xRot;
        part.yRot = -m.body.yRot;
        part.zRot = -m.body.zRot;
        Vector3f exact = new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot).transform(new Vector3f(0F, 12F, 0F));
        part.x = 0F - exact.x;
        part.y = 12F - exact.y;
        part.z = 0F - exact.z;
    }
}
