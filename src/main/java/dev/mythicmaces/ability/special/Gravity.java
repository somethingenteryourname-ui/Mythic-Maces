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
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;

/** Gravity Mace: Gravity Crush (smash) and Gravity Well (right-click). */
public final class Gravity implements MaceAbility {

    @Override
    public void smash(Ctx c, Vec3d g, LivingEntity target, double heft) {
        double r = (5.0 + 2.5 * heft) * c.size();
        float dmg = (float) ((5 + 3 * heft) * c.power());
        Fx.sound(c.w(), g, SoundEvents.BLOCK_BEACON_POWER_SELECT, 1.6f, 0.5f);
        Fx.sound(c.w(), g, SoundEvents.ENTITY_SHULKER_SHOOT, 1.4f, 0.5f);
        Fx.shake(c.w(), g, (float) (1.0 + heft * 0.8), 20);
        Kit.ring(c, g, c.color(), r, 7);
        Kit.rune(c, g, c.color(), (float) (r * 1.15), 34);
        Kit.flare(c, g.add(0, 0.6, 0), c.accent(), (float) (2.5 + heft), 2, 2, 6);
        List<LivingEntity> lifted = new ArrayList<>(Targets.around(c, g.add(0, 1, 0), r));
        // up they go...
        for (LivingEntity e : lifted) {
            Targets.setVel(e, new Vec3d(0, 1.15 + 0.15 * heft, 0));
            Fx.p(c.w(), ParticleTypes.PORTAL, e.getBoundingBox().getCenter(), 20, 0.4, 0.5);
        }
        Scheduler.repeat(null, 12, age -> {
            for (LivingEntity e : lifted) {
                if (!e.isAlive()) continue;
                Fx.spiral(c.w(), Fx.dust(age % 2 == 0 ? c.color() : c.accent(), 1.0f), e.getEntityPos(), 0.8, e.getHeight() + 0.4, 1.2, 8, age * 0.6);
            }
        });
        // ...and SLAM down
        Scheduler.later(null, 12, () -> {
            Fx.sound(c.w(), g, SoundEvents.ENTITY_SHULKER_BULLET_HIT, 1.6f, 0.5f);
            for (LivingEntity e : lifted) {
                if (!e.isAlive()) continue;
                Targets.setVel(e, new Vec3d(0, -3.2, 0));
                Fx.line(c.w(), Fx.dust(c.color(), 1.4f), e.getEntityPos(), e.getEntityPos().add(0, 3, 0), 0.4, 1, 0.1);
            }
        });
        Scheduler.later(null, 16, () -> {
            for (LivingEntity e : lifted) {
                if (!e.isAlive()) continue;
                Vec3d at = Kit.ground(c, e.getEntityPos());
                if (e != target) Targets.hit(c, e, dmg);
                else Targets.hit(c, e, dmg * 0.4f);
                Kit.ring(c, at, c.accent(), 2.2, 5);
                Kit.dust(c, at, 20, 0.5);
                Fx.sound(c.w(), at, SoundEvents.ITEM_MACE_SMASH_GROUND, 1.2f, 0.8f);
            }
        });
    }

    @Override
    public void use(Ctx c) {
        Powers.anim(c, Anim.THRUST);
        Vec3d at = Targets.lookPoint(c, 26).subtract(c.look().multiply(0.6)).add(0, 0.8, 0);
        int life = 64;
        double r = 9 * c.size();
        Fx.sound(c.w(), at, SoundEvents.BLOCK_BEACON_ACTIVATE, 1.4f, 0.6f);
        Fx.sound(c.w(), at, SoundEvents.BLOCK_PORTAL_TRIGGER, 0.6f, 1.8f);
        Kit.orb(c, at, c.color(), 1.6f, 4, life - 8, 4);
        Kit.vortex(c, at, c.color(), 5.0f, new Quaternionf(), life, 0.3f);
        Kit.vortex(c, at, c.accent(), 3.2f, new Quaternionf().rotationX(1.3f), life, -0.4f);
        Scheduler.repeat(null, life, age -> {
            Fx.implode(c.w(), ParticleTypes.PORTAL, at, 3.5, 8, 0.25);
            Fx.implode(c.w(), Fx.dust(age % 2 == 0 ? c.color() : c.accent(), 1.2f), at, r * 0.7, 4, 0.5);
            for (LivingEntity e : Targets.around(c, at, r)) {
                Targets.pullTo(e, at, 0.5);
                e.fallDistance = 0;
                if (age % 10 == 0) Targets.hitMagic(c, e, 2f * c.power());
            }
            if (age % 10 == 0) Fx.sound(c.w(), at, SoundEvents.BLOCK_BEACON_AMBIENT, 1.4f, 1.6f);
        });
        Scheduler.later(null, life, () -> {
            Kit.flare(c, at, c.accent(), 3.5f, 1, 1, 6);
            Fx.sound(c.w(), at, SoundEvents.BLOCK_BEACON_DEACTIVATE, 1.2f, 0.8f);
            for (LivingEntity e : Targets.around(c, at, r)) Targets.setVel(e, new Vec3d(0, -1.2, 0));
        });
    }
}
