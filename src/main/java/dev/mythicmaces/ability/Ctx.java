package dev.mythicmaces.ability;

import dev.mythicmaces.Config;
import dev.mythicmaces.item.MaceType;
import dev.mythicmaces.item.ModEnchants;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

/** Everything an ability needs: who, where, which mace, and how strong it is (Mace Buff level). */
public record Ctx(ServerPlayerEntity p, ServerWorld w, ItemStack stack, MaceType type, int buff) {

    public static Ctx of(ServerPlayerEntity p, ItemStack stack, MaceType type) {
        ServerWorld w = (ServerWorld) p.getEntityWorld();
        return new Ctx(p, w, stack, type, ModEnchants.level(w, stack, ModEnchants.MACE_BUFF));
    }

    /** Damage multiplier: +15% per Mace Buff level, times the setting. */
    public float power() {
        return (float) ((1.0 + 0.15 * buff) * Config.get().damageMultiplier);
    }

    /** Size multiplier: +8% per Mace Buff level. */
    public double size() {
        return 1.0 + 0.08 * buff;
    }

    public int color() {
        return type.color;
    }

    public int accent() {
        return type.accent;
    }

    public boolean mythic() {
        return type.mythic();
    }

    public Vec3d eye() {
        return p.getEyePos();
    }

    public Vec3d look() {
        return p.getRotationVector();
    }

    public Vec3d feet() {
        return p.getEntityPos();
    }

    /** Horizontal look direction (length 1). */
    public Vec3d flatLook() {
        Vec3d l = look();
        Vec3d f = new Vec3d(l.x, 0, l.z);
        if (f.lengthSquared() < 1e-6) {
            double yaw = Math.toRadians(p.getYaw());
            f = new Vec3d(-Math.sin(yaw), 0, Math.cos(yaw));
        }
        return f.normalize();
    }

    /** Horizontal right of the look direction (length 1). */
    public Vec3d right() {
        Vec3d f = flatLook();
        return new Vec3d(-f.z, 0, f.x);
    }
}
