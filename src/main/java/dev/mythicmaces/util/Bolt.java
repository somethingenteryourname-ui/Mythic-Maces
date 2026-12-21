package dev.mythicmaces.util;

import dev.mythicmaces.ability.Ctx;
import dev.mythicmaces.fx.Vfx;
import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.joml.Quaternionf;

import java.util.HashSet;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * A projectile made by the mod (ice shards, fireballs, skulls, venom, void orbs...): a 3D display that flies,
 * leaves a trail, hits enemies and blocks, and can arc, bounce, pierce or home in on enemies.
 * It never hurts you or breaks anything by itself: the ability decides what happens on impact.
 */
public final class Bolt {

    private final Ctx c;
    private Vec3d pos;
    private Vec3d vel;
    private double gravity = 0;
    private double drag = 1.0;
    private int life = 60;
    private double radius = 0.5;
    private boolean pierce = false;
    private int bounces = 0;
    private double homing = 0;
    private float spin = 0;
    private float angle = 0;
    private DisplayEntity visual;
    private boolean blockVisual;
    private float visualScale = 0.5f;
    /** The visual stays tiny until the bolt is this far from the shooter's eyes, so it never fills their screen. */
    private static final double REVEAL = 2.4;
    private final Vec3d shooterEye;
    private boolean revealed;
    private Consumer<Vec3d> trail;
    private BiConsumer<Bolt, LivingEntity> onEntity;
    private Consumer<Vec3d> onEnd;
    private Consumer<Vec3d> onBounce;
    private boolean ended;
    private final Set<Integer> hit = new HashSet<>();

    private Bolt(Ctx c, Vec3d from, Vec3d vel) {
        this.c = c;
        this.pos = from;
        this.vel = vel;
        this.shooterEye = c.eye();
        this.revealed = from.squaredDistanceTo(shooterEye) > REVEAL * REVEAL;
    }

    private float startScale(float scale) {
        return revealed ? scale : 0.01f;
    }

    public static Bolt of(Ctx c, Vec3d from, Vec3d vel) {
        return new Bolt(c, from, vel);
    }

    // ------------------------------------------------------------------ settings

    /** Looks like a glowing sprite (faces the camera). */
    public Bolt sprite(Vfx.Sprite s, int color, float scale) {
        visual = Vfx.glow(c.w(), pos, s, color, startScale(scale), life + 4);
        visualScale = scale;
        return this;
    }

    /** Looks like an item (skull, fire charge...). */
    public Bolt item(ItemStack stack, float scale) {
        visual = Vfx.item(c.w(), pos, stack, startScale(scale), life + 4);
        visualScale = scale;
        return this;
    }

    /** Looks like a block (ice, slime...). */
    public Bolt block(BlockState state, float scale) {
        visual = Vfx.block(c.w(), pos, state, startScale(scale), life + 4);
        blockVisual = true;
        visualScale = scale;
        return this;
    }

    public Bolt gravity(double g) {
        gravity = g;
        return this;
    }

    public Bolt drag(double d) {
        drag = d;
        return this;
    }

    /** Set before {@link #sprite}/{@link #item}/{@link #block} so the visual lives long enough. */
    public Bolt life(int ticks) {
        life = ticks;
        return this;
    }

    public Bolt radius(double r) {
        radius = r;
        return this;
    }

    /** Flies on through enemies. */
    public Bolt pierce() {
        pierce = true;
        return this;
    }

    public Bolt bounces(int n) {
        bounces = n;
        return this;
    }

    /** Steers toward the nearest enemy (0.05 = gentle .. 0.3 = sharp turns). */
    public Bolt homing(double strength) {
        homing = strength;
        return this;
    }

    public Bolt spin(float radiansPerTick) {
        spin = radiansPerTick;
        return this;
    }

    public Bolt trail(Consumer<Vec3d> t) {
        trail = t;
        return this;
    }

    public Bolt onEntity(BiConsumer<Bolt, LivingEntity> f) {
        onEntity = f;
        return this;
    }

    /** Runs where the bolt stops: hit a block, hit an enemy (unless piercing), or ran out of time. */
    public Bolt onEnd(Consumer<Vec3d> f) {
        onEnd = f;
        return this;
    }

    public Bolt onBounce(Consumer<Vec3d> f) {
        onBounce = f;
        return this;
    }

    public Vec3d pos() {
        return pos;
    }

    public Vec3d vel() {
        return vel;
    }

    // ------------------------------------------------------------------ flight

    public void launch() {
        if (visual != null) Vfx.extend(visual, life + 6);
        Scheduler.run(null, age -> {
            if (ended) return true;
            if (age >= life) {
                end(pos);
                return true;
            }
            if (homing > 0) steer();
            Vec3d next = pos.add(vel);
            BlockHitResult bh = c.w().raycast(new RaycastContext(pos, next, RaycastContext.ShapeType.COLLIDER,
                    RaycastContext.FluidHandling.NONE, c.p()));
            // enemies along this step
            Box sweep = new Box(pos, next).expand(radius);
            for (LivingEntity e : Targets.inBox(c, sweep)) {
                if (hit.contains(e.getId())) continue;
                if (e.getBoundingBox().expand(radius).raycast(pos, next).isEmpty()
                        && !e.getBoundingBox().expand(radius).contains(pos)) continue;
                hit.add(e.getId());
                if (onEntity != null) onEntity.accept(this, e);
                if (!pierce) {
                    end(e.getBoundingBox().getCenter());
                    return true;
                }
            }
            if (bh.getType() == HitResult.Type.BLOCK) {
                if (bounces > 0) {
                    bounces--;
                    Direction side = bh.getSide();
                    Vec3d n = new Vec3d(side.getOffsetX(), side.getOffsetY(), side.getOffsetZ());
                    vel = vel.subtract(n.multiply(2 * vel.dotProduct(n))).multiply(0.75);
                    pos = bh.getPos().add(n.multiply(0.2));
                    hit.clear();
                    if (onBounce != null) onBounce.accept(pos);
                    move();
                    return false;
                }
                end(bh.getPos());
                return true;
            }
            pos = next;
            vel = vel.multiply(drag).subtract(0, gravity, 0);
            move();
            if (trail != null) trail.accept(pos);
            return false;
        });
    }

    private void move() {
        if (visual == null || visual.isRemoved()) return;
        Vfx.moveTo(visual, pos);
        boolean reveal = !revealed && pos.squaredDistanceTo(shooterEye) > REVEAL * REVEAL;
        if (reveal) revealed = true;
        if (spin != 0) angle += spin;
        if (spin != 0 || reveal) {
            float s = revealed ? visualScale : 0.01f;
            Quaternionf rot = new Quaternionf().rotationXYZ(angle * 0.7f, angle, angle * 0.4f);
            if (blockVisual) Vfx.blockTo(visual, s, rot, reveal ? 2 : 1);
            else Vfx.scaleTo(visual, new org.joml.Vector3f(s), rot, reveal ? 2 : 1);
        }
    }

    private void steer() {
        LivingEntity best = null;
        double bestD = 16 * 16;
        for (LivingEntity e : Targets.around(c, pos, 16)) {
            if (hit.contains(e.getId())) continue;
            double d = e.getBoundingBox().getCenter().squaredDistanceTo(pos);
            if (d < bestD) {
                bestD = d;
                best = e;
            }
        }
        if (best == null) return;
        double speed = vel.length();
        Vec3d want = best.getBoundingBox().getCenter().subtract(pos).normalize().multiply(speed);
        vel = vel.lerp(want, homing).normalize().multiply(speed);
    }

    private void end(Vec3d at) {
        if (ended) return;
        ended = true;
        Vfx.kill(visual);
        if (onEnd != null) onEnd.accept(at);
    }
}
