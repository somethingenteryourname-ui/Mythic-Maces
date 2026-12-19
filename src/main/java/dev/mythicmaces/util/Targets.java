package dev.mythicmaces.util;

import dev.mythicmaces.ability.Ctx;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.Tameable;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.passive.MerchantEntity;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.registry.tag.EntityTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.List;
import java.util.Optional;

/** Who the abilities hit, and where the player is aiming. */
public final class Targets {

    private Targets() {
    }

    /** Anything an ability may hit: not you, not your pets, not villagers/traders, not armor stands. */
    public static boolean isValid(LivingEntity e, ServerPlayerEntity p) {
        if (e == p || !e.isAlive() || e.isSpectator()) return false;
        if (e instanceof ArmorStandEntity) return false;
        if (e instanceof MerchantEntity) return false;
        if (e instanceof Tameable t && t.getOwner() == p) return false;
        return true;
    }

    public static List<LivingEntity> around(Ctx c, Vec3d center, double r) {
        return c.w().getEntitiesByClass(LivingEntity.class, Box.of(center, r * 2, r * 2, r * 2),
                e -> isValid(e, c.p()) && e.getBoundingBox().getCenter().squaredDistanceTo(center) <= r * r);
    }

    /** Within {@code r} horizontally and {@code up}/{@code down} blocks of {@code center} vertically. */
    public static List<LivingEntity> cylinder(Ctx c, Vec3d center, double r, double down, double up) {
        Box box = new Box(center.x - r, center.y - down, center.z - r, center.x + r, center.y + up, center.z + r);
        return c.w().getEntitiesByClass(LivingEntity.class, box, e -> {
            if (!isValid(e, c.p())) return false;
            double dx = e.getX() - center.x, dz = e.getZ() - center.z;
            return dx * dx + dz * dz <= r * r;
        });
    }

    public static List<LivingEntity> inBox(Ctx c, Box box) {
        return c.w().getEntitiesByClass(LivingEntity.class, box, e -> isValid(e, c.p()));
    }

    public static BlockHitResult lookBlock(Ctx c, double range) {
        Vec3d eye = c.eye();
        Vec3d end = eye.add(c.look().multiply(range));
        return c.w().raycast(new RaycastContext(eye, end, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, c.p()));
    }

    /** Where the player aims: the block they look at, or max range. */
    public static Vec3d lookPoint(Ctx c, double range) {
        BlockHitResult b = lookBlock(c, range);
        if (b.getType() != HitResult.Type.MISS) return b.getPos();
        return c.eye().add(c.look().multiply(range));
    }

    /** The enemy the player is looking at (not behind a wall), or null. */
    public static LivingEntity lookEntity(Ctx c, double range) {
        Vec3d eye = c.eye();
        BlockHitResult b = lookBlock(c, range);
        double max = b.getType() != HitResult.Type.MISS ? b.getPos().distanceTo(eye) : range;
        Vec3d end = eye.add(c.look().multiply(max));
        Box sweep = new Box(eye, end).expand(1.5);
        LivingEntity best = null;
        double bestD = Double.MAX_VALUE;
        for (LivingEntity e : inBox(c, sweep)) {
            Optional<Vec3d> hit = e.getBoundingBox().expand(0.35).raycast(eye, end);
            if (hit.isEmpty()) continue;
            double d = hit.get().squaredDistanceTo(eye);
            if (d < bestD) {
                bestD = d;
                best = e;
            }
        }
        return best;
    }

    /** Where an ability aimed at the ground lands: the block looked at, or the ground under the aim point. */
    public static Vec3d aimGround(Ctx c, double range) {
        LivingEntity e = lookEntity(c, range);
        Vec3d at = e != null ? e.getEntityPos() : lookPoint(c, range);
        Vec3d g = ground(c.w(), at.add(0, 0.5, 0), 2, 24);
        return g != null ? g : at;
    }

    /** Ground level near a point (scans up and down a bit), so effects sit on the floor. */
    public static Vec3d ground(ServerWorld w, Vec3d at, int up, int down) {
        BlockPos start = BlockPos.ofFloored(at);
        for (int dy = up; dy >= -down; dy--) {
            BlockPos pos = start.add(0, dy, 0);
            BlockState below = w.getBlockState(pos.down());
            if (w.getBlockState(pos).getCollisionShape(w, pos).isEmpty()
                    && !below.getCollisionShape(w, pos.down()).isEmpty()) {
                return new Vec3d(at.x, pos.getY(), at.z);
            }
        }
        return null;
    }

    /** Ability damage, credited to the player (so you get XP and loot). Ignores the hurt cooldown so every hit lands. */
    public static boolean hit(Ctx c, LivingEntity e, float amount) {
        if (!e.isAlive() || amount <= 0) return false;
        e.timeUntilRegen = 0;
        return e.damage(c.w(), c.w().getDamageSources().playerAttack(c.p()), amount);
    }

    /** Magic damage (ignores armor), credited to the player. */
    public static boolean hitMagic(Ctx c, LivingEntity e, float amount) {
        if (!e.isAlive() || amount <= 0) return false;
        e.timeUntilRegen = 0;
        return e.damage(c.w(), c.w().getDamageSources().indirectMagic(c.p(), c.p()), amount);
    }

    /** Sonic boom damage (ignores armor and most protection), credited to the player. */
    public static boolean hitSonic(Ctx c, LivingEntity e, float amount) {
        if (!e.isAlive() || amount <= 0) return false;
        e.timeUntilRegen = 0;
        return e.damage(c.w(), c.w().getDamageSources().sonicBoom(c.p()), amount);
    }

    public static boolean undead(LivingEntity e) {
        return e.getType().isIn(EntityTypeTags.UNDEAD);
    }

    public static void push(Entity e, Vec3d v) {
        e.addVelocity(v.x, v.y, v.z);
        sync(e);
    }

    public static void setVel(Entity e, Vec3d v) {
        e.setVelocity(v);
        sync(e);
    }

    /** A player's own game only moves them when the server sends the new velocity (vanilla's mace does the same). */
    private static void sync(Entity e) {
        e.velocityDirty = true;
        if (e instanceof ServerPlayerEntity sp && sp.networkHandler != null) {
            sp.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(sp));
        }
    }

    /** Push away from a point, with some lift. */
    public static void knockFrom(Entity e, Vec3d from, double strength, double lift) {
        Vec3d d = e.getEntityPos().subtract(from);
        d = new Vec3d(d.x, 0, d.z);
        if (d.lengthSquared() < 1e-4) d = new Vec3d(Fx.rand(-1, 1), 0, Fx.rand(-1, 1));
        push(e, d.normalize().multiply(strength).add(0, lift, 0));
    }

    /** Pull toward a point (strength = blocks per tick, at most). */
    public static void pullTo(Entity e, Vec3d to, double strength) {
        Vec3d d = to.subtract(e.getEntityPos());
        double len = d.length();
        if (len < 0.4) {
            setVel(e, e.getVelocity().multiply(0.3));
            return;
        }
        Vec3d v = d.multiply(Math.min(strength, len * 0.5) / len);
        setVel(e, e.getVelocity().multiply(0.35).add(v));
    }
}
