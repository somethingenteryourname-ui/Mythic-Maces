package dev.mythicmaces.net;

import dev.mythicmaces.MythicMaces;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** Camera shake (strength in degrees, ticks) plus an optional pitch kick in degrees (negative = view dips down). */
public record ShakeS2C(float strength, int ticks, float kick) implements CustomPayload {

    public static final CustomPayload.Id<ShakeS2C> ID = new CustomPayload.Id<>(MythicMaces.id("shake"));

    public static final PacketCodec<RegistryByteBuf, ShakeS2C> CODEC = PacketCodec.tuple(
            PacketCodecs.FLOAT, ShakeS2C::strength, PacketCodecs.VAR_INT, ShakeS2C::ticks,
            PacketCodecs.FLOAT, ShakeS2C::kick, ShakeS2C::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
