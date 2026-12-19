package dev.mythicmaces;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import dev.mythicmaces.ability.Powers;
import dev.mythicmaces.item.ModItems;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * /mythicmaces                          - shows the settings
 * /mythicmaces destruction true|false   - abilities really break blocks (on by default)
 * /mythicmaces drops true|false         - broken blocks drop items (off by default)
 * /mythicmaces groundslam true|false    - Sneak while landing to slam the ground (on by default)
 * /mythicmaces nocooldown               - (cheats) no cooldowns, for testing
 * /mythicmaces giveall                  - (cheats) every mace and 5 Mace Buffs
 */
public final class MaceCommands {

    private MaceCommands() {
    }

    private static void say(ServerCommandSource src, String msg) {
        src.sendFeedback(() -> Text.literal(msg).formatted(Formatting.YELLOW), false);
    }

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(CommandManager.literal("mythicmaces")
                .executes(ctx -> {
                    Config c = Config.get();
                    say(ctx.getSource(), "Mythic Maces: destruction " + (c.destruction ? "ON" : "OFF")
                            + ", block drops " + (c.dropBrokenBlocks ? "ON" : "OFF")
                            + ", ground slam " + (c.groundSlam ? "ON" : "OFF")
                            + ". Settings file: config/mythicmaces.json");
                    return 1;
                })
                .then(CommandManager.literal("destruction")
                        .then(CommandManager.argument("on", BoolArgumentType.bool()).executes(ctx -> {
                            Config.get().destruction = BoolArgumentType.getBool(ctx, "on");
                            Config.save();
                            say(ctx.getSource(), "Mace destruction " + (Config.get().destruction ? "ON: abilities break blocks." : "OFF: abilities never break blocks."));
                            return 1;
                        })))
                .then(CommandManager.literal("drops")
                        .then(CommandManager.argument("on", BoolArgumentType.bool()).executes(ctx -> {
                            Config.get().dropBrokenBlocks = BoolArgumentType.getBool(ctx, "on");
                            Config.save();
                            say(ctx.getSource(), "Broken blocks " + (Config.get().dropBrokenBlocks ? "now drop items." : "no longer drop items."));
                            return 1;
                        })))
                .then(CommandManager.literal("groundslam")
                        .then(CommandManager.argument("on", BoolArgumentType.bool()).executes(ctx -> {
                            Config.get().groundSlam = BoolArgumentType.getBool(ctx, "on");
                            Config.save();
                            say(ctx.getSource(), "Ground slam " + (Config.get().groundSlam ? "ON: hold Sneak while landing to slam." : "OFF."));
                            return 1;
                        })))
                .then(CommandManager.literal("nocooldown")
                        .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
                        .executes(ctx -> {
                            ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                            boolean on = Powers.toggleNoCooldown(p);
                            say(ctx.getSource(), "No-cooldown mode " + (on ? "ON" : "OFF"));
                            return 1;
                        }))
                .then(CommandManager.literal("giveall")
                        .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
                        .executes(ctx -> {
                            ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                            for (Item item : ModItems.ALL) p.getInventory().offerOrDrop(new ItemStack(item));
                            p.getInventory().offerOrDrop(new ItemStack(ModItems.MACE_BUFF, 4));
                            say(ctx.getSource(), "Gave you every mace and 5 Mace Buffs.");
                            return 1;
                        })));
    }
}
