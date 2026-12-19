package dev.mythicmaces.ability.mythic;

import dev.mythicmaces.ability.Ctx;
import dev.mythicmaces.ability.Kit;
import dev.mythicmaces.ability.MaceAbility;
import dev.mythicmaces.ability.Powers;
import dev.mythicmaces.fx.Vfx;
import dev.mythicmaces.item.Anim;
import dev.mythicmaces.util.Fx;
import dev.mythicmaces.util.Scheduler;
import dev.mythicmaces.util.Targets;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Thunderlord Mace: Judgment (smash), Storm Call (right-click), Wrath of the Heavens (ultimate). */
public final class Thunderlord implements MaceAbility {

    /** Glowing blue cracks spread out from the impact. */
    private static void cracks(Ctx c, Vec3d g, double r, int color) {
        for (int i = 0; i < 8; i++) {
            float ang = (float) (i * Math.PI / 4 + Fx.rand(-0.2, 0.2));
            Vec3d dir = new Vec3d(Math.sin(ang), 0, Math.cos(ang));
            Vec3d at = g.add(dir.multiply(r * 0.4)).add(0, 0.07, 0);
            DisplayEntity.ItemDisplayEntity crack = Vfx.sprite(c.w(), at, Vfx.Sprite.CRACK, color, DisplayEntity.BillboardMode.FIXED, 0.01f, 60);
            Quaternionf rot = new Quaternionf().rotationY(ang);
            Vfx.set(crack, new Vector3f(), rot, new Vector3f(0.3f, 1f, 0.3f), 0);
            Vfx.next(null, () -> Vfx.set(crack, new Vector3f(), rot, new Vector3f((float) (r * 0.5), 1f, (float) (r * 0.9)), 4));
            Scheduler.later(null, 46, () -> Vfx.set(crack, new Vector3f(), rot, new Vector3f((float) (r * 0.4), 1f, 0.02f), 12));
        }
    }

    @Override
    public void smash(Ctx c, Vec3d g, LivingEntity target, double heft) {
        double r = (8.0 + 3.0 * heft) * c.size();
        float dmg = (float) ((11 + 5 * heft) * c.power());
        Fx.sound(c.w(), g, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 3.0f, 0.8f);
        Fx.sound(c.w(), g, SoundEvents.ITEM_TRIDENT_THUNDER, 2.0f, 1.0f);
        Fx.shake(c.w(), g, (float) (3.0 + heft), 50);
        for (int i = 0; i < 3; i++) Kit.lightning(c.w(), g.add(Fx.rand(-0.4, 0.4), 0, Fx.rand(-0.4, 0.4)));
        Kit.beam(c, g, 0xCFF3FF, 1.8f, 34f, 1, 4, 7);
        Kit.flare(c, g.add(0, 1.2, 0), 0xDDF6FF, (float) (7 + 2 * heft), 1, 3, 9);
        cracks(c, g, r, c.color());
        Fx.ringOut(c.w(), ParticleTypes.ELECTRIC_SPARK, g.add(0, 0.3, 0), 0.6, 80, 0.9);
        if (target != null) Kit.stun(c, target, 50);
        Kit.wave(c, g, r, dmg, 1.0, 0.6, c.color(), ParticleTypes.ELECTRIC_SPARK, target, e -> Kit.stun(c, e, 40));
        // a ring of lightning bolts crashes down around the impact
        int bolts = (int) (8 + 2 * heft);
        for (int i = 0; i < bolts; i++) {
            double a = i * Math.PI * 2 / bolts;
            Vec3d at = Kit.ground(c, g.add(Math.cos(a) * r * 0.6, 0, Math.sin(a) * r * 0.6));
            Scheduler.later(null, 2 + i, () -> {
                Kit.lightning(c.w(), at);
                Kit.flare(c, at.add(0, 0.6, 0), 0xFFF27A, 2.6f, 1, 1, 4);
                Kit.blast(c, at, 3.2, dmg * 0.5f, 0.5, 0.6, null, e -> Kit.stun(c, e, 30));
            });
        }
    }

    @Override
    public void use(Ctx c) {
        Powers.anim(c, Anim.SKY);
        Vec3d center = Targets.aimGround(c, 48);
        int life = 110;
        double r = 9 * c.size();
        Vec3d cloud = center.add(0, 13, 0);
        Fx.sound(c.w(), center, SoundEvents.WEATHER_RAIN_ABOVE, 2.0f, 0.6f);
        Fx.sound(c.w(), c.eye(), SoundEvents.ITEM_TRIDENT_THUNDER, 1.0f, 1.4f);
        Kit.vortex(c, cloud, 0x3A4150, (float) (r * 2.6), new Quaternionf(), life, 0.08f);
        Kit.vortex(c, cloud.add(0, -0.4, 0), 0x596478, (float) (r * 2.1), new Quaternionf().rotationY(1.0f), life, -0.11f);
        Kit.vortex(c, cloud.add(0, 0.4, 0), 0x2A2F3A, (float) (r * 1.7), new Quaternionf().rotationY(2.0f), life, 0.14f);
        Kit.rune(c, center, c.color(), (float) (r * 2.0), life);
        Scheduler.repeat(null, life, age -> {
            Fx.p(c.w(), ParticleTypes.LARGE_SMOKE, cloud, 10, r * 0.75, 0.4, r * 0.75, 0.005);
            Fx.p(c.w(), ParticleTypes.CLOUD, cloud.add(0, -0.6, 0), 8, r * 0.7, 0.25, r * 0.7, 0.005);
            if (age % 3 == 0) Fx.p(c.w(), Fx.dust(0x3A4150, 3.0f), cloud, 12, r * 0.7, 0.4, r * 0.7, 0);
            if (age % 7 == 0) Fx.arc(c.w(), Fx.dust(0xBFEFFF, 0.9f), cloud.add(Fx.rand(-r, r) * 0.6, -0.5, Fx.rand(-r, r) * 0.6),
                    cloud.add(Fx.rand(-r, r) * 0.6, -0.5, Fx.rand(-r, r) * 0.6), 0.6, 6);
            Fx.p(c.w(), ParticleTypes.FALLING_WATER, cloud.add(0, -1, 0), 10, r * 0.6, 0.2, r * 0.6, 0);
            if (age % 10 != 5) return;
            List<LivingEntity> under = new ArrayList<>(Targets.cylinder(c, center, r, 3, 14));
            if (under.isEmpty()) {
                double a = Fx.rand(0, Math.PI * 2), d = Fx.rand(0, r);
                Kit.lightning(c.w(), Kit.ground(c, center.add(Math.cos(a) * d, 0, Math.sin(a) * d)));
                return;
            }
            for (int i = 0; i < Math.min(3, under.size()); i++) {
                LivingEntity e = under.get(Fx.random().nextInt(under.size()));
                Kit.lightning(c.w(), e.getEntityPos());
                Fx.arc(c.w(), Fx.dust(0xBFEFFF, 1.0f), cloud, e.getBoundingBox().getCenter(), 1.0, 8);
                Targets.hit(c, e, 9f * c.power());
                Kit.stun(c, e, 30);
            }
        });
    }

    @Override
    public void ultimate(Ctx c) {
        Powers.anim(c, Anim.CHANNEL);
        int channel = 34;
        Kit.hover(c, channel + 4, 14, 0.36);
        Fx.sound(c.w(), c.eye(), SoundEvents.ITEM_TRIDENT_THUNDER, 2.0f, 0.6f);
        Fx.sound(c.w(), c.eye(), SoundEvents.BLOCK_BEACON_ACTIVATE, 1.6f, 0.5f);
        Scheduler.repeat(c.p(), channel, age -> {
            Vec3d me = c.p().getEntityPos().add(0, 1, 0);
            Fx.sphere(c.w(), Fx.dust(age % 2 == 0 ? c.color() : c.accent(), 1.1f), me, 1.6, 30);
            Fx.p(c.w(), ParticleTypes.ELECTRIC_SPARK, me, 10, 0.8, 0.2);
            if (age % 4 == 0) Fx.arc(c.w(), Fx.dust(0xFFFFFF, 1.0f), me.add(Fx.rand(-6, 6), 22, Fx.rand(-6, 6)), me, 1.4, 10);
            if (age % 6 == 3) {
                double a = Fx.rand(0, Math.PI * 2);
                Kit.lightning(c.w(), Kit.ground(c, me.add(Math.cos(a) * Fx.rand(5, 10), 0, Math.sin(a) * Fx.rand(5, 10))));
            }
            if (age % 8 == 0) Powers.kick(c.p(), 0.6f, 6, 0f);
        });
        Scheduler.later(c.p(), channel, () -> {
            Vec3d me = c.p().getEntityPos();
            Vec3d g = Kit.ground(c, me);
            double r = 18 * c.size();
            Fx.sound(c.w(), me, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 4.0f, 0.6f);
            Fx.sound(c.w(), me, SoundEvents.ITEM_TRIDENT_THUNDER, 3.0f, 0.7f);
            Fx.shake(c.w(), me, 5.0f, 70);
            Kit.flare(c, me.add(0, 1, 0), 0xDDF6FF, 16f, 2, 4, 12);
            Kit.ring(c, g, c.color(), r, 12);
            Scheduler.later(null, 3, () -> Kit.ring(c, g, c.accent(), r * 0.65, 9));
            cracks(c, g, r * 0.7, c.color());
            for (LivingEntity e : Targets.around(c, me, r)) {
                Kit.lightning(c.w(), e.getEntityPos());
                Fx.arc(c.w(), Fx.dust(0xFFF27A, 1.0f), me.add(0, 1, 0), e.getBoundingBox().getCenter(), 1.0, 8);
                double d = e.getEntityPos().distanceTo(me);
                Targets.hit(c, e, (float) (26 * c.power() * Math.max(0.6, 1 - d / (r + 4) * 0.4)));
                Kit.stun(c, e, 60);
                Targets.knockFrom(e, me, 0.8, 0.5);
            }
            for (int i = 0; i < 14; i++) {
                double a = i * Math.PI * 2 / 14;
                Vec3d at = Kit.ground(c, g.add(Math.cos(a) * r * 0.7, 0, Math.sin(a) * r * 0.7));
                Scheduler.later(null, 1 + i / 2, () -> Kit.lightning(c.w(), at));
            }
        });
    }
}
