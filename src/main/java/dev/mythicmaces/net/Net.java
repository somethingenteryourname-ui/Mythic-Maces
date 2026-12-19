package dev.mythicmaces.net;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

public final class Net {

    private Net() {
    }

    /** Payload types must be registered on both client and server. */
    public static void initCommon() {
        PayloadTypeRegistry.playS2C().register(CooldownS2C.ID, CooldownS2C.CODEC);
        PayloadTypeRegistry.playS2C().register(AnimS2C.ID, AnimS2C.CODEC);
        PayloadTypeRegistry.playS2C().register(ShakeS2C.ID, ShakeS2C.CODEC);
    }

    /** Camera shake for everyone near a big impact. */
    public static void shake(ServerWorld w, Vec3d at, float strength, double radius) {
        for (ServerPlayerEntity p : w.getPlayers()) {
            double d = p.getEntityPos().distanceTo(at);
            if (d > radius) continue;
            float s = (float) (strength * (1.0 - d / radius * 0.7));
            if (s < 0.15f) continue;
            if (ServerPlayNetworking.canSend(p, ShakeS2C.ID)) {
                ServerPlayNetworking.send(p, new ShakeS2C(s, (int) (8 + strength * 5), 0f));
            }
        }
    }
}
