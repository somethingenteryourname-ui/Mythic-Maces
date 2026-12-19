package dev.mythicmaces;

import dev.mythicmaces.ability.Powers;
import dev.mythicmaces.fx.FxItems;
import dev.mythicmaces.fx.Vfx;
import dev.mythicmaces.item.ModItems;
import dev.mythicmaces.net.Net;
import dev.mythicmaces.util.Carver;
import dev.mythicmaces.util.Scheduler;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MythicMaces implements ModInitializer {

    public static final String MOD_ID = "mythicmaces";
    public static final Logger LOG = LoggerFactory.getLogger("Mythic Maces");

    public static Identifier id(String path) {
        return Identifier.of(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        Config.load();
        FxItems.init();
        ModItems.init();
        Net.initCommon();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                MaceCommands.register(dispatcher));

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            Powers.tick(server);
            Carver.tick();
            Scheduler.tick();
            Vfx.tick();
        });

        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> Vfx.onEntityLoad(entity));

        // holding Sneak while you land from a big fall with a special mace = Ground Slam (no fall damage)
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(Powers::allowDamage);
        // Bloodlust frenzy: your hits heal you
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damageTaken, blocked) ->
                Powers.afterDamage(entity, source, damageTaken));

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> Powers.forget(handler.getPlayer()));

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            Scheduler.clear();
            Vfx.clearAll();
            Powers.clear();
        });

        LOG.info("Mythic Maces loaded: {} maces.", ModItems.MACES.size());
    }
}
