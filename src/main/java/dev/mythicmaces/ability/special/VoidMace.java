package dev.mythicmaces.ability.special;

import dev.mythicmaces.ability.Ctx;
import dev.mythicmaces.ability.Kit;
import dev.mythicmaces.ability.MaceAbility;
import dev.mythicmaces.ability.Powers;
import dev.mythicmaces.item.Anim;
import dev.mythicmaces.util.Fx;
import dev.mythicmaces.util.Scheduler;
import dev.mythicmaces.util.Targets;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;

import java.util.Set;

/** Void Mace: Singularity (smash) and Blink Strike (right-click). */
public final class VoidMace implements MaceAbility {

    @Override
    public void smash(Ctx c, Vec3d g, LivingEntity target, double heft) {
        double r = (6.0 + 2.5 * heft) * c.size();
        float dmg = (float) ((5 + 3 * heft) * c.power());
        Vec3d center = g.add(0, 1.3, 0);
        int hold = 26;
        Fx.sound(c.w(), center, SoundEvents.BLOCK_PORTAL_TRIGGER, 0.9f, 1.6f);
        Fx.sound(c.w(), center, SoundEvents.ENTITY_ENDERMAN_TELEPORT, 1.2f, 0.5f);
        Fx.sound(c.w(), center, SoundEvents.BLOCK_BEACON_DEACTIVATE, 1.2f, 0.6f);
        Fx.shake(c.w(), g, (float) (1.0 + heft * 0.8), 20);
        Kit.orb(c, center, 0x000000, (float) (1.2 + 0.4 * heft), 4, hold, 4);
        Kit.vortex(c, center, c.color(), (float) (3.2 + heft), new Quaternionf().rotationX(1.2f), hold + 6, 0.35f);
        Kit.pull(c, center, r, 0.45, hold);
        Scheduler.repeat(null, hold, age -> {
            Fx.implode(c.w(), ParticleTypes.REVERSE_PORTAL, center, 2.5, 6, 0.2);
            Fx.implode(c.w(), Fx.dust(age % 2 == 0 ? c.color() : 0x2B0A4D, 1.3f), center, r * 0.6, 5, 0.6);
            if (age % 8 == 0) Fx.sound(c.w(), center, SoundEvents.BLOCK_PORTAL_AMBIENT, 1.0f, 1.8f);
        });
        Scheduler.later(null, hold, () -> {
            Kit.flare(c, center, c.color(), (float) (4 + heft * 1.5), 1, 2, 6);
            Fx.p(c.w(), ParticleTypes.EXPLOSION, center, 2, 0.3, 0);
            Fx.burst(c.w(), ParticleTypes.REVERSE_PORTAL, center, 70, 0.7);
            Fx.sound(c.w(), center, SoundEvents.ENTITY_GENERIC_EXPLODE, 1.1f, 1.4f);
            Fx.sound(c.w(), center, SoundEvents.ENTITY_ENDERMAN_SCREAM, 0.6f, 0.6f);
            Fx.shake(c.w(), center, 1.6f, 22);
            Kit.ring(c, g, c.color(), r * 0.8, 6);
            Kit.blast(c, center, r * 0.6, dmg, 1.1, 0.55, null, null);
        });
    }

    @Override
    public void use(Ctx c) {
        Powers.anim(c, Anim.THRUST);
        LivingEntity t = Targets.lookEntity(c, 32);
        Vec3d dest;
        float pitch = c.p().getPitch();
        if (t != null) {
            // right above the enemy, looking down: ready for a smash
            dest = t.getEntityPos().add(0, Math.max(2.5, freeAbove(c, t.getEntityPos().add(0, t.getHeight(), 0), 7)), 0);
            pitch = 75f;
        } else {
            Vec3d look = Targets.lookPoint(c, 28);
            dest = look.subtract(c.look().multiply(0.8)).add(0, -0.6, 0);
        }
        dest = clear(c, dest);
        Vec3d from = c.feet();
        Fx.p(c.w(), ParticleTypes.PORTAL, from.add(0, 1, 0), 60, 0.4, 0.8, 0.4, 0.4);
        Fx.p(c.w(), Fx.dust(c.color(), 1.6f), from.add(0, 1, 0), 30, 0.3, 0.7, 0.3, 0.02);
        Fx.line(c.w(), Fx.dust(0xC48BFF, 0.8f), from.add(0, 1, 0), dest.add(0, 1, 0), 0.6, 1, 0.1);
        Fx.sound(c.w(), from, SoundEvents.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.0f);
        c.p().teleport(c.w(), dest.x, dest.y, dest.z, Set.of(), c.p().getYaw(), pitch, false);
        c.p().fallDistance = 0;
        Fx.p(c.w(), ParticleTypes.REVERSE_PORTAL, dest.add(0, 1, 0), 50, 0.4, 0.8, 0.4, 0.15);
        Kit.flare(c, dest.add(0, 1, 0), c.color(), 2.4f, 1, 1, 4);
        Fx.sound(c.w(), dest, SoundEvents.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.3f);
    }

    /** How much free space there is above {@code top}, up to {@code max}. */
    private static double freeAbove(Ctx c, Vec3d top, int max) {
        for (int i = 1; i <= max; i++) {
            Box box = new Box(top.x - 0.3, top.y + i - 1, top.z - 0.3, top.x + 0.3, top.y + i + 0.8, top.z + 0.3);
            if (!c.w().isSpaceEmpty(box)) return Math.max(1, i - 1);
        }
        return max;
    }

    /** Steps back toward the player until there is room to stand. */
    private static Vec3d clear(Ctx c, Vec3d dest) {
        Vec3d back = c.feet().subtract(dest);
        double len = back.length();
        Vec3d step = len > 1e-3 ? back.multiply(0.5 / len) : Vec3d.ZERO;
        Vec3d at = dest;
        for (int i = 0; i < 64; i++) {
            Box box = c.p().getBoundingBox().offset(at.subtract(c.feet()));
            if (c.w().isSpaceEmpty(c.p(), box)) return at;
            at = at.add(step).add(0, i % 2 == 0 ? 0.5 : 0, 0);
        }
        return c.feet();
    }
}
