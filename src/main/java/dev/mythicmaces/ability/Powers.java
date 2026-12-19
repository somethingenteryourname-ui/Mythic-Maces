package dev.mythicmaces.ability;

import dev.mythicmaces.Config;
import dev.mythicmaces.item.Anim;
import dev.mythicmaces.item.MaceType;
import dev.mythicmaces.item.SpecialMaceItem;
import dev.mythicmaces.net.AnimS2C;
import dev.mythicmaces.net.CooldownS2C;
import dev.mythicmaces.net.ShakeS2C;
import dev.mythicmaces.util.Fx;
import dev.mythicmaces.util.Targets;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Runs the mace abilities: smash abilities when a smash attack lands, right-click abilities and ultimates
 * with their cooldowns, the Ground Slam, and the Bloodlust frenzy.
 */
public final class Powers {

    private static final Map<UUID, long[]> READY_AT = new HashMap<>();
    private static final Set<UUID> NO_COOLDOWN = new HashSet<>();
    private static final Map<UUID, Long> LAST_SMASH = new HashMap<>();
    /** Fall distance at the end of the previous tick (to detect landings). */
    private static final Map<UUID, Double> FALL = new HashMap<>();
    /** No fall damage until this tick (after a slam, a dive, a launch). */
    private static final Map<UUID, Long> SAFE_UNTIL = new HashMap<>();
    /** Bloodlust frenzy: your hits heal you until this tick. */
    private static final Map<UUID, Long> FRENZY_UNTIL = new HashMap<>();
    private static long now;

    private Powers() {
    }

    public static long now() {
        return now;
    }

    // ------------------------------------------------------------------ ticking

    public static void tick(MinecraftServer server) {
        now++;
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            double fall = p.fallDistance;
            Double last = FALL.put(p.getUuid(), fall);
            // landed this tick after a big fall (creative players take no fall damage, so the damage event never fires)
            if (last != null && last >= 3.5 && fall < 0.5 && p.isOnGround() && p.isSneaking()) {
                groundSlam(p, last);
            }
            Long frenzy = FRENZY_UNTIL.get(p.getUuid());
            if (frenzy != null) {
                if (frenzy < now) {
                    FRENZY_UNTIL.remove(p.getUuid());
                } else if (now % 3 == 0) {
                    ServerWorld w = (ServerWorld) p.getEntityWorld();
                    Fx.p(w, Fx.dust(0xD0122F, 1.0f), p.getEntityPos().add(0, 1.0, 0), 3, 0.35, 0.6, 0.35, 0.01);
                }
            }
        }
    }

    // ------------------------------------------------------------------ smash

    /** How hard a smash was from the fall distance: 0.6 .. 2.4. */
    public static double heft(double fall) {
        return MathHelper.clamp(0.55 + fall / 12.0, 0.6, 2.4);
    }

    private static boolean smashReady(ServerPlayerEntity p, MaceType type) {
        Long last = LAST_SMASH.get(p.getUuid());
        int gap = type.mythic() ? 12 : 6;
        if (last != null && now - last < gap) return false;
        LAST_SMASH.put(p.getUuid(), now);
        return true;
    }

    /** A smash attack with a special mace hit {@code target}. */
    public static void smashHit(ServerPlayerEntity p, ItemStack stack, SpecialMaceItem item, LivingEntity target, double fall) {
        if (!smashReady(p, item.type)) return;
        Ctx c = Ctx.of(p, stack, item.type);
        Vec3d g = Targets.ground(c.w(), target.getEntityPos().add(0, 0.5, 0), 1, 6);
        Vec3d ground = g != null ? g : target.getEntityPos();
        anim(c, Anim.IMPACT);
        kick(p, 1.2f + (float) heft(fall), 8, -4f);
        safe(p, 10);
        item.type.ability().smash(c, ground, target, heft(fall));
    }

    /** Sneak while landing from a fall of 3.5+ blocks with a special mace: smash the ground itself. */
    private static boolean groundSlam(ServerPlayerEntity p, double fall) {
        if (!Config.get().groundSlam || !p.isAlive() || p.isSpectator()) return false;
        ItemStack stack = p.getMainHandStack();
        if (!(stack.getItem() instanceof SpecialMaceItem item)) return false;
        if (!smashReady(p, item.type)) return true; // already slammed: still no fall damage
        Ctx c = Ctx.of(p, stack, item.type);
        Vec3d g = Targets.ground(c.w(), p.getEntityPos().add(0, 0.5, 0), 1, 3);
        Vec3d ground = g != null ? g : p.getEntityPos();
        double h = heft(fall);
        anim(c, Anim.IMPACT);
        kick(p, 1.5f + (float) h, 10, -6f);
        safe(p, 10);
        Fx.sound(c.w(), ground, net.minecraft.sound.SoundEvents.ITEM_MACE_SMASH_GROUND_HEAVY, 1.4f, 0.8f);
        Fx.p(c.w(), ParticleTypes.EXPLOSION, ground.add(0, 0.3, 0), 1, 0, 0);
        item.type.ability().smash(c, ground, null, h);
        if (!p.isCreative()) stack.damage(2, p, EquipmentSlot.MAINHAND);
        return true;
    }

    /** No fall damage for the next {@code ticks} ticks. */
    public static void safe(ServerPlayerEntity p, int ticks) {
        SAFE_UNTIL.put(p.getUuid(), now + ticks);
    }

    /** Fall damage: Ground Slam instead (when sneaking with a special mace), or none right after a slam. */
    public static boolean allowDamage(LivingEntity entity, DamageSource source, float amount) {
        if (!(entity instanceof ServerPlayerEntity p) || !source.isOf(DamageTypes.FALL)) return true;
        Long safe = SAFE_UNTIL.get(p.getUuid());
        if (safe != null && safe >= now) return false;
        if (p.isSneaking()) {
            Double last = FALL.get(p.getUuid());
            double fall = Math.max(last == null ? 0 : last, amount + 3.0);
            if (groundSlam(p, fall)) return false;
        }
        return true;
    }

    // ------------------------------------------------------------------ frenzy

    public static void frenzy(ServerPlayerEntity p, int ticks) {
        FRENZY_UNTIL.put(p.getUuid(), now + ticks);
    }

    /** During Blood Frenzy every hit you deal heals you for 30% of it. */
    public static void afterDamage(LivingEntity victim, DamageSource source, float taken) {
        if (taken <= 0 || !(source.getAttacker() instanceof ServerPlayerEntity p) || victim == p) return;
        Long until = FRENZY_UNTIL.get(p.getUuid());
        if (until == null || until < now) return;
        p.heal(Math.max(1f, taken * 0.3f));
        ServerWorld w = (ServerWorld) p.getEntityWorld();
        Fx.line(w, Fx.dust(0xD0122F, 1.1f), victim.getBoundingBox().getCenter(), p.getEntityPos().add(0, 1.1, 0), 0.4, 1, 0.05);
        Fx.p(w, ParticleTypes.HEART, p.getEntityPos().add(0, 2.1, 0), 1, 0.2, 0);
    }

    // ------------------------------------------------------------------ right-click / ultimate

    public static ActionResult use(ServerPlayerEntity p, ItemStack stack, SpecialMaceItem item) {
        if (!p.isAlive() || p.isSpectator()) return ActionResult.FAIL;
        MaceType type = item.type;
        boolean ult = type.hasUltimate() && p.isSneaking();
        int slot = ult ? 1 : 0;
        long[] ready = READY_AT.computeIfAbsent(p.getUuid(), u -> new long[MaceType.values().length * 2]);
        int idx = type.ordinal() * 2 + slot;
        if (ready[idx] > now) {
            double secs = (ready[idx] - now) / 20.0;
            p.sendMessage(Text.literal((ult ? type.ultName : type.useName) + " recharging: " + String.format("%.1fs", secs))
                    .formatted(Formatting.GRAY), true);
            return ActionResult.FAIL;
        }
        Ctx c = Ctx.of(p, stack, type);
        if (ult) type.ability().ultimate(c);
        else type.ability().use(c);
        if (!NO_COOLDOWN.contains(p.getUuid())) {
            double cd = (ult ? type.ultCooldown : type.useCooldown) * (1.0 - 0.06 * c.buff()) * Config.get().cooldownMultiplier;
            int ticks = Math.max(10, (int) Math.round(cd));
            ready[idx] = now + ticks;
            sendCooldown(p, type, slot, ticks, ticks);
        }
        if (!p.isCreative()) stack.damage(ult ? 10 : 3, p, EquipmentSlot.MAINHAND);
        return ActionResult.SUCCESS_SERVER;
    }

    public static boolean toggleNoCooldown(ServerPlayerEntity p) {
        if (!NO_COOLDOWN.remove(p.getUuid())) {
            NO_COOLDOWN.add(p.getUuid());
            READY_AT.remove(p.getUuid());
            for (MaceType t : MaceType.values()) {
                sendCooldown(p, t, 0, 0, 1);
                sendCooldown(p, t, 1, 0, 1);
            }
            return true;
        }
        return false;
    }

    public static void sendCooldown(ServerPlayerEntity p, MaceType type, int slot, int ticks, int total) {
        if (ServerPlayNetworking.canSend(p, CooldownS2C.ID)) {
            ServerPlayNetworking.send(p, new CooldownS2C(type.ordinal() * 2 + slot, ticks, total));
        }
    }

    // ------------------------------------------------------------------ animation helpers

    /** Plays a body animation on everyone's screen (including the player's own first person view). */
    public static void anim(Ctx c, Anim anim) {
        anim(c.w(), c.p(), anim);
    }

    public static void anim(ServerWorld w, ServerPlayerEntity who, Anim anim) {
        AnimS2C packet = new AnimS2C(who.getId(), anim.ordinal());
        for (ServerPlayerEntity pl : w.getPlayers()) {
            if (pl != who && pl.getEntityPos().squaredDistanceTo(who.getEntityPos()) > 128 * 128) continue;
            if (ServerPlayNetworking.canSend(pl, AnimS2C.ID)) ServerPlayNetworking.send(pl, packet);
        }
    }

    /** Camera kick for the user only: a short shake plus a pitch dip (negative) or lift (positive). */
    public static void kick(ServerPlayerEntity p, float shake, int ticks, float pitch) {
        if (ServerPlayNetworking.canSend(p, ShakeS2C.ID)) ServerPlayNetworking.send(p, new ShakeS2C(shake, ticks, pitch));
    }

    // ------------------------------------------------------------------ bookkeeping

    public static void forget(ServerPlayerEntity p) {
        UUID u = p.getUuid();
        READY_AT.remove(u);
        LAST_SMASH.remove(u);
        FALL.remove(u);
        SAFE_UNTIL.remove(u);
        FRENZY_UNTIL.remove(u);
    }

    public static void clear() {
        READY_AT.clear();
        LAST_SMASH.clear();
        FALL.clear();
        SAFE_UNTIL.clear();
        FRENZY_UNTIL.clear();
    }
}
