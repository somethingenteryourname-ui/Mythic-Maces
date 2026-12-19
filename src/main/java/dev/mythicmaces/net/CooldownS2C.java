package dev.mythicmaces.net;

import dev.mythicmaces.MythicMaces;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** An ability cooldown started: {@code slot} = mace ordinal * 2 + (0 right-click, 1 ultimate), {@code ticks} left out of {@code total}. */
public record CooldownS2C(int slot, int ticks, int total) implements CustomPayload {

    public static final CustomPayload.Id<CooldownS2C> ID = new CustomPayload.Id<>(MythicMaces.id("cooldown"));

    public static final PacketCodec<RegistryByteBuf, CooldownS2C> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, CooldownS2C::slot, PacketCodecs.VAR_INT, CooldownS2C::ticks,
            PacketCodecs.VAR_INT, CooldownS2C::total, CooldownS2C::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
