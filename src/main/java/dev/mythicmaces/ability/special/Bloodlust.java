package dev.mythicmaces.ability.special;

import dev.mythicmaces.ability.Ctx;
import dev.mythicmaces.ability.Kit;
import dev.mythicmaces.ability.MaceAbility;
import dev.mythicmaces.ability.Powers;
import dev.mythicmaces.item.Anim;
import dev.mythicmaces.util.Fx;
import dev.mythicmaces.util.Scheduler;
import dev.mythicmaces.util.Targets;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/** Bloodlust Mace: Blood Nova (smash, heals you) and Blood Frenzy (right-click: trade 2 hearts for power). */
public final class Bloodlust implements MaceAbility {

    private static final BlockState BLOOD = Blocks.REDSTONE_BLOCK.getDefaultState();

    @Override
    public void smash(Ctx c, Vec3d g, LivingEntity target, double heft) {
        double r = (4.5 + 2.0 * heft) * c.size();
        float dmg = (float) ((5 + 3 * heft) * c.power());
        Fx.sound(c.w(), g, SoundEvents.ENTITY_RAVAGER_ROAR, 1.0f, 1.3f);
        Fx.sound(c.w(), g, SoundEvents.ENTITY_WARDEN_HEARTBEAT, 2.0f, 0.8f);
        Fx.sound(c.w(), g, SoundEvents.ITEM_MACE_SMASH_GROUND_HEAVY, 1.4f, 0.7f);
        Fx.shake(c.w(), g, (float) (1.2 + heft), 22);
        Kit.flare(c, g.add(0, 0.9, 0), 0xFF3A4A, (float) (3 + heft * 1.5), 2, 2, 7);
        Kit.ring(c, g, c.color(), r, 6);
        Fx.burst(c.w(), Fx.dust(0xD0122F, 2.0f), g.add(0, 0.8, 0), 70, 0.6);
        Fx.burst(c.w(), ParticleTypes.DAMAGE_INDICATOR, g.add(0, 0.8, 0), 20, 0.4);
        List<LivingEntity> hit = Kit.blast(c, g, r, dmg, 0.8, 0.4, target, null);
        // thorns of blood burst out of the ground
        int n = (int) (10 + 4 * heft);
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n + Fx.rand(-0.15, 0.15);
            Vec3d out = new Vec3d(Math.cos(a), 0, Math.sin(a));
            Vec3d base = Kit.ground(c, g.add(out.multiply(Fx.rand(0.8, r * 0.7))));
            Kit.spike(c, base.add(0, -0.2, 0), BLOOD, (float) Fx.rand(0.18, 0.32), (float) Fx.rand(1.4, 2.6), Kit.lean(out, 0.8), 2, 16, 5);
        }
        // the blood flows back into you
        float heal = Math.min(10f, (hit.size() * dmg + (target != null ? dmg : 0)) * 0.3f);
        for (LivingEntity e : hit) {
            Fx.line(c.w(), Fx.dust(0xD0122F, 1.2f), e.getBoundingBox().getCenter(), c.p().getEntityPos().add(0, 1, 0), 0.4, 1, 0.05);
        }
        if (heal > 0) {
            c.p().heal(heal);
            Fx.p(c.w(), ParticleTypes.HEART, c.p().getEntityPos().add(0, 2, 0), 2 + (int) (heal / 3), 0.4, 0);
        }
    }

    @Override
    public void use(Ctx c) {
        Powers.anim(c, Anim.SKY);
        float hp = c.p().getHealth();
        if (hp > 1f) c.p().setHealth(Math.max(1f, hp - 4f));
        Kit.effect(c, c.p(), StatusEffects.STRENGTH, 200, 1);
        Kit.effect(c, c.p(), StatusEffects.SPEED, 200, 1);
        Kit.effect(c, c.p(), StatusEffects.HASTE, 200, 0);
        Powers.frenzy(c.p(), 200);
        Vec3d at = c.p().getEntityPos();
        Fx.sound(c.w(), at, SoundEvents.ENTITY_RAVAGER_ROAR, 1.4f, 1.0f);
        Fx.sound(c.w(), at, SoundEvents.ENTITY_WARDEN_HEARTBEAT, 2.0f, 1.2f);
        Fx.shake(c.w(), at, 1.0f, 14);
        Kit.flare(c, at.add(0, 1.2, 0), 0xFF3A4A, 4f, 2, 3, 8);
        Kit.ring(c, at, c.color(), 4, 6);
        Scheduler.repeat(c.p(), 20, age -> {
            Fx.spiral(c.w(), Fx.dust(age % 2 == 0 ? 0xD0122F : 0x5A0010, 1.4f), c.p().getEntityPos(), 1.2, 2.4, 1.5, 14, age * 0.5);
        });
        c.p().sendMessage(Text.literal("Blood Frenzy! Your hits heal you for 10 seconds.").withColor(0xFF3A4A), true);
    }
}
