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

/** Tempest Mace: Cyclone (smash, and you bounce back up) and Updraft (right-click). */
public final class Tempest implements MaceAbility {

    @Override
    public void smash(Ctx c, Vec3d g, LivingEntity target, double heft) {
        double r = (5.0 + 2.0 * heft) * c.size();
        float dmg = (float) ((3 + 2 * heft) * c.power());
        Fx.sound(c.w(), g, SoundEvents.ENTITY_BREEZE_WIND_BURST, 1.6f, 0.7f);
        Fx.sound(c.w(), g, SoundEvents.ENTITY_WIND_CHARGE_WIND_BURST, 1.6f, 0.6f);
        Fx.sound(c.w(), g, SoundEvents.ENTITY_BREEZE_WHIRL, 1.4f, 0.6f);
        Fx.p(c.w(), ParticleTypes.GUST_EMITTER_LARGE, g.add(0, 0.5, 0), 1, 0, 0);
        Fx.shake(c.w(), g, (float) (1.0 + heft * 0.8), 20);
        Kit.ring(c, g, c.color(), r, 6);
        Kit.blast(c, g, r * 0.5, dmg, 0.2, 0.3, target, null);
        // you ride the blast back up into the sky for another smash
        Vec3d v = c.p().getVelocity();
        Targets.setVel(c.p(), new Vec3d(v.x * 0.4, 1.0 + 0.18 * heft, v.z * 0.4));
        c.p().fallDistance = 0;

        // the tornado: spins in place, pulls enemies in and lifts them
        double height = 6 + 2 * heft;
        Kit.vortex(c, g.add(0, 0.12, 0), 0xEFFFFF, (float) (r * 1.3), new Quaternionf(), 54, 0.45f);
        Scheduler.repeat(null, 50, age -> {
            double phase = age * 0.55;
            for (int s = 0; s < 3; s++) {
                Fx.spiral(c.w(), Fx.dust(s == 0 ? 0xFFFFFF : c.color(), 1.6f), g, r * 0.55, height, 2.0, 18, phase + s * Math.PI * 2 / 3);
            }
            if (age % 2 == 0) Fx.spiral(c.w(), ParticleTypes.CLOUD, g, r * 0.5, height, 1.5, 6, phase * 1.3);
            if (age % 6 == 0) Fx.p(c.w(), ParticleTypes.SMALL_GUST, g.add(0, height * 0.5, 0), 4, r * 0.3, height * 0.3, r * 0.3, 0);
            if (age % 12 == 0) Fx.sound(c.w(), g, SoundEvents.ENTITY_BREEZE_IDLE_AIR, 1.2f, 0.7f);
            for (LivingEntity e : Targets.cylinder(c, g, r, 1.5, height)) {
                Vec3d axis = new Vec3d(g.x, e.getY(), g.z);
                Vec3d in = axis.subtract(e.getEntityPos());
                Vec3d swirl = new Vec3d(-in.z, 0, in.x).normalize().multiply(0.25);
                double lift = e.getY() < g.y + height * 0.8 ? 0.16 : -0.02;
                Targets.setVel(e, in.multiply(0.12).add(swirl).add(0, lift, 0));
                e.fallDistance = 0;
                if (age % 10 == 0) Targets.hit(c, e, 1.5f * c.power());
            }
            if (age == 49) {
                // fling them out of the top
                for (LivingEntity e : Targets.cylinder(c, g, r + 1, 2, height + 2)) Targets.knockFrom(e, g, 1.2, 0.9);
                Fx.p(c.w(), ParticleTypes.GUST_EMITTER_SMALL, g.add(0, height * 0.6, 0), 1, 0, 0);
            }
        });
    }

    @Override
    public void use(Ctx c) {
        Powers.anim(c, Anim.LEAP);
        Vec3d feet = c.feet();
        Fx.sound(c.w(), feet, SoundEvents.ENTITY_WIND_CHARGE_WIND_BURST, 1.5f, 0.8f);
        Fx.sound(c.w(), feet, SoundEvents.ENTITY_BREEZE_JUMP, 1.5f, 0.7f);
        Fx.p(c.w(), ParticleTypes.GUST_EMITTER_LARGE, feet.add(0, 0.3, 0), 1, 0, 0);
        Fx.ringOut(c.w(), ParticleTypes.CLOUD, feet.add(0, 0.15, 0), 0.5, 30, 0.45);
        Kit.ring(c, feet, c.color(), 3.5, 5);
        Kit.blast(c, feet, 4.0, 2f * c.power(), 1.1, 0.5, null, null);
        Vec3d l = c.look();
        double up = 1.75 + 0.06 * c.buff();
        Targets.setVel(c.p(), new Vec3d(l.x * 0.3, up, l.z * 0.3));
        c.p().fallDistance = 0;
        Powers.kick(c.p(), 0.6f, 8, 5f);
        Scheduler.repeat(c.p(), 16, age -> {
            Vec3d at = c.p().getEntityPos();
            Fx.p(c.w(), ParticleTypes.CLOUD, at, 2, 0.25, 0.02);
            Fx.p(c.w(), Fx.dust(0xFFFFFF, 1.2f), at.add(0, 0.4, 0), 3, 0.3, 0.3, 0.3, 0);
        });
    }
}
