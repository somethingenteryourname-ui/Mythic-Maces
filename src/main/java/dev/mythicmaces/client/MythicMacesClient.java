package dev.mythicmaces.client;

import dev.mythicmaces.MythicMaces;
import dev.mythicmaces.item.Anim;
import dev.mythicmaces.net.AnimS2C;
import dev.mythicmaces.net.CooldownS2C;
import dev.mythicmaces.net.ShakeS2C;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

public final class MythicMacesClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(CooldownS2C.ID, (payload, context) ->
                MaceHud.setCooldown(payload.slot(), payload.ticks(), payload.total()));
        ClientPlayNetworking.registerGlobalReceiver(AnimS2C.ID, (payload, context) ->
                ClientAnims.start(payload.entityId(), Anim.byId(payload.anim())));
        ClientPlayNetworking.registerGlobalReceiver(ShakeS2C.ID, (payload, context) ->
                CameraFx.start(payload.strength(), payload.ticks(), payload.kick()));

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            ClientAnims.clear();
            MaceHud.clear();
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            CameraFx.tick();
            MaceHud.tick();
        });

        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, MythicMaces.id("mace_hud"), MaceHud::render);
    }
}
