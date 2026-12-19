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

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Thunder Mace: Thunderclap (smash) and Call Lightning (right-click). */
public final class Thunder implements MaceAbility {

    @Override
    public void smash(Ctx c, Vec3d g, LivingEntity target, double heft) {
        double r = (6.0 + 2.0 * heft) * c.size();
        float dmg = (float) ((5 + 3 * heft) * c.power());
        Kit.lightning(c.w(), g);
        Fx.sound(c.w(), g, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 1.4f, 1.1f);
        Fx.shake(c.w(), g, (float) (1.3 + heft), 26);
        Kit.flare(c, g.add(0, 1.0, 0), 0xFFF6A8, (float) (3 + heft * 1.5), 1, 2, 6);
        Kit.ring(c, g, c.accent(), r * 0.6, 6);
        Fx.ringOut(c.w(), ParticleTypes.ELECTRIC_SPARK, g.add(0, 0.3, 0), 0.5, 40, 0.6);
        if (target != null) {
            Targets.hit(c, target, (float) (2 * heft * c.power()));
            Kit.stun(c, target, 30);
        }
        // the lightning jumps from enemy to enemy
        List<LivingEntity> near = new ArrayList<>(Targets.around(c, g.add(0, 1, 0), r));
        near.remove(target);
        near.sort(Comparator.comparingDouble(e -> e.getEntityPos().squaredDistanceTo(g)));
        int jumps = Math.min(near.size(), 3 + (int) Math.round(heft * 2));
        Vec3d prev = (target != null ? target.getBoundingBox().getCenter() : g.add(0, 1, 0));
        for (int i = 0; i < jumps; i++) {
            LivingEntity e = near.get(i);
            Vec3d from = prev;
            Vec3d to = e.getBoundingBox().getCenter();
            prev = to;
            Scheduler.later(null, 2 + i * 3, () -> {
                if (!e.isAlive()) return;
                Fx.arc(c.w(), Fx.dust(0xFFF27A, 0.9f), from, to, 0.5, 6);
                Fx.arc(c.w(), ParticleTypes.ELECTRIC_SPARK, from, to, 0.4, 6);
                Kit.lightning(c.w(), e.getEntityPos());
                Targets.hit(c, e, dmg);
                Kit.stun(c, e, 30);
                Fx.sound(c.w(), to, SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT, 1.0f, 1.3f);
            });
        }
    }

    @Override
    public void use(Ctx c) {
        Powers.anim(c, Anim.SKY);
        Vec3d at = Targets.aimGround(c, 48);
        Fx.sound(c.w(), c.eye(), SoundEvents.BLOCK_RESPAWN_ANCHOR_CHARGE, 1.0f, 1.5f);
        Kit.rune(c, at, c.color(), 4.5f, 22);
        Scheduler.repeat(c.p(), 8, age -> {
            Fx.p(c.w(), ParticleTypes.ELECTRIC_SPARK, Fx.handPos(c.p()).add(0, 0.8, 0), 4, 0.15, 0.15);
            Fx.p(c.w(), ParticleTypes.ELECTRIC_SPARK, at.add(0, 0.3, 0), 6, 1.2, 0.1, 1.2, 0.1);
        });
        for (int k = 0; k < 3; k++) {
            final int bolt = k;
            Scheduler.later(null, 8 + k * 4, () -> {
                Vec3d spot = bolt == 0 ? at : at.add(Fx.rand(-1.2, 1.2), 0, Fx.rand(-1.2, 1.2));
                Kit.lightning(c.w(), spot);
                Kit.flare(c, spot.add(0, 0.8, 0), 0xFFF6A8, 3.5f, 1, 1, 5);
                Fx.ringOut(c.w(), ParticleTypes.ELECTRIC_SPARK, spot.add(0, 0.2, 0), 0.4, 24, 0.5);
                Fx.shake(c.w(), spot, 1.4f, 24);
                Kit.blast(c, spot, 3.5, 9f * c.power(), 0.4, 0.5, null, e -> Kit.stun(c, e, 30));
                if (bolt == 0) Kit.ring(c, at, c.color(), 4.5, 6);
            });
        }
    }
}
