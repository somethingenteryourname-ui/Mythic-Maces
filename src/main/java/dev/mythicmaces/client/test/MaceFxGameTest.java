package dev.mythicmaces.client.test;

import dev.mythicmaces.ability.Ctx;
import dev.mythicmaces.ability.Forge;
import dev.mythicmaces.ability.Powers;
import dev.mythicmaces.fx.Vfx;
import dev.mythicmaces.item.MaceType;
import dev.mythicmaces.item.ModEnchants;
import dev.mythicmaces.item.ModItems;
import dev.mythicmaces.util.Scheduler;
import dev.mythicmaces.util.Targets;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.option.Perspective;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

/**
 * Automated visual check, only run by the GitHub "visual test" job (never in normal play).
 * Uses every mace ability in a real game and takes screenshots (published to the fx-test branch).
 */
public class MaceFxGameTest implements FabricClientGameTest {

    private static ServerPlayerEntity player(MinecraftServer server) {
        return server.getPlayerManager().getPlayerList().get(0);
    }

    private static void view(ClientGameTestContext ctx, Perspective perspective) {
        ctx.runOnClient(mc -> mc.options.setPerspective(perspective));
    }

    private static void place(TestSingleplayerContext sp, int x, float yaw, float pitch) {
        sp.getServer().runOnServer(server -> {
            ServerPlayerEntity p = player(server);
            ServerWorld w = (ServerWorld) p.getEntityWorld();
            w.getChunk(x >> 4, 0);
            int y = w.getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING, x, 0);
            p.teleport(w, x + 0.5, y, 0.5, java.util.Set.of(), yaw, pitch, false);
        });
    }

    private static void give(TestSingleplayerContext sp, Item item) {
        sp.getServer().runOnServer(server -> player(server).setStackInHand(Hand.MAIN_HAND, new ItemStack(item)));
    }

    private static void husks(TestSingleplayerContext sp, int count, double dist) {
        sp.getServer().runOnServer(server -> {
            ServerPlayerEntity p = player(server);
            for (int i = 0; i < count; i++) {
                double a = (i - (count - 1) / 2.0) * 0.45;
                server.getCommandManager().parseAndExecute(server.getCommandSource(),
                        String.format("summon husk %.1f %.1f %.1f {PersistenceRequired:1b,NoAI:1b}", p.getX() + Math.sin(a) * dist, p.getY(), p.getZ() + Math.cos(a) * dist));
            }
        });
    }

    private static void clean(TestSingleplayerContext sp) {
        sp.getServer().runOnServer(server -> {
            Scheduler.clear();
            Vfx.clearAll();
        });
        sp.getServer().runCommand("kill @e[type=husk]");
        sp.getServer().runCommand("kill @e[type=item]");
        sp.getServer().runCommand("kill @e[type=lightning_bolt]");
        sp.getServer().runCommand("effect clear @a");
    }

    /** Shots at the given ticks after the ability. */
    private static void shots(ClientGameTestContext ctx, String name, int... at) {
        int waited = 0;
        for (int t : at) {
            ctx.waitTicks(Math.max(1, t - waited));
            waited = t;
            ctx.takeScreenshot(name + "_" + t);
        }
    }

    private static void stage(ClientGameTestContext ctx, TestSingleplayerContext sp, int x, Item mace, int husks, float pitch) {
        clean(sp);
        place(sp, x, 0, pitch);
        sp.getClientWorld().waitForChunksRender();
        give(sp, mace);
        if (husks > 0) husks(sp, husks, 7);
        ctx.waitTicks(6);
    }

    /** Fly up behind the spot to look down at what happened. */
    private static void overview(ClientGameTestContext ctx, TestSingleplayerContext sp, int x, double up, double back, String name) {
        sp.getServer().runOnServer(server -> {
            ServerPlayerEntity p = player(server);
            ServerWorld w = (ServerWorld) p.getEntityWorld();
            int y = w.getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING, x, 0);
            p.getAbilities().flying = true;
            p.sendAbilitiesUpdate();
            p.teleport(w, x + 0.5, y + up, -back, java.util.Set.of(), 0, 45, false);
        });
        view(ctx, Perspective.FIRST_PERSON);
        ctx.waitTicks(10);
        ctx.takeScreenshot(name);
        sp.getServer().runOnServer(server -> {
            ServerPlayerEntity p = player(server);
            p.getAbilities().flying = false;
            p.sendAbilitiesUpdate();
        });
    }

    private static Ctx ctxOf(MinecraftServer server, MaceType t) {
        ServerPlayerEntity p = player(server);
        return Ctx.of(p, p.getMainHandStack(), t);
    }

    /** Smash the ground 7 blocks ahead (where the husks are), as if after a 12 block fall. */
    private static void smash(TestSingleplayerContext sp, MaceType t) {
        sp.getServer().runOnServer(server -> {
            Ctx c = ctxOf(server, t);
            Vec3d at = c.feet().add(0, 0, 6.5);
            Vec3d g = Targets.ground(c.w(), at.add(0, 2, 0), 3, 6);
            t.ability().smash(c, g != null ? g : at, null, Powers.heft(12));
        });
    }

    private static void use(TestSingleplayerContext sp, MaceType t, boolean ult) {
        sp.getServer().runOnServer(server -> {
            Ctx c = ctxOf(server, t);
            if (ult) t.ability().ultimate(c);
            else t.ability().use(c);
        });
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        ctx.runOnClient(mc -> {
            mc.options.getViewDistance().setValue(6);
            mc.options.getSimulationDistance().setValue(6);
        });
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            sp.getServer().runCommand("time set noon");
            sp.getServer().runCommand("weather clear");
            sp.getServer().runCommand("gamerule doDaylightCycle false");
            sp.getServer().runCommand("gamerule doFireTick false");
            sp.getServer().runCommand("gamemode creative @a");
            ctx.setScreen(() -> null);
            sp.getServer().runOnServer(server -> Powers.toggleNoCooldown(player(server)));

            // ---- every mace on display in item frames, plus the HUD in first person
            int x = 0;
            stage(ctx, sp, x, ModItems.get(MaceType.STARFALL), 0, 0);
            sp.getServer().runCommand("execute as @a at @s run fill ~-5 ~ ~4 ~5 ~5 ~4 minecraft:smooth_quartz");
            MaceType[] all = MaceType.values();
            for (int i = 0; i < all.length; i++) {
                int col = i % 5, row = i / 5;
                String id = "mythicmaces:" + all[i].id;
                sp.getServer().runCommand(String.format(
                        "execute as @a at @s run summon item_frame ~%d ~%d ~3.97 {Facing:2b,Fixed:1b,Item:{id:\"%s\",count:1}}",
                        col * 2 - 4, 4 - row, id));
            }
            sp.getServer().runCommand("execute as @a at @s run summon item_frame ~5 ~1 ~3.97 {Facing:2b,Fixed:1b,Item:{id:\"mythicmaces:mace_buff\",count:1}}");
            sp.getServer().runCommand("execute as @a at @s run summon item_frame ~-5 ~1 ~3.97 {Facing:2b,Fixed:1b,Item:{id:\"minecraft:mace\",count:1}}");
            sp.getServer().runOnServer(server -> {
                ServerPlayerEntity p = player(server);
                p.teleport((ServerWorld) p.getEntityWorld(), p.getX(), p.getY(), p.getZ() - 4.5, java.util.Set.of(), 0, -18, false);
                for (int i = 0; i < 9; i++) p.getInventory().setStack(i, new ItemStack(ModItems.get(all[(i * 2 + 1) % all.length])));
                p.getInventory().setSelectedSlot(0);
                p.setStackInHand(Hand.MAIN_HAND, new ItemStack(ModItems.get(MaceType.STARFALL)));
            });
            view(ctx, Perspective.FIRST_PERSON);
            ctx.waitTicks(30);
            ctx.takeScreenshot("00_all_maces_frames");
            sp.getServer().runOnServer(server -> {
                ServerPlayerEntity p = player(server);
                p.teleport((ServerWorld) p.getEntityWorld(), p.getX(), p.getY(), p.getZ() + 2.4, java.util.Set.of(), 0, -8, false);
            });
            ctx.waitTicks(8);
            ctx.takeScreenshot("01_frames_close");
            sp.getServer().runOnServer(server -> {
                ServerPlayerEntity p = player(server);
                p.teleport((ServerWorld) p.getEntityWorld(), p.getX(), p.getY(), p.getZ() - 2.4, java.util.Set.of(), 0, 10, false);
                p.setStackInHand(Hand.MAIN_HAND, new ItemStack(ModItems.get(MaceType.PRISMATIC)));
            });
            ctx.waitTicks(10);
            ctx.takeScreenshot("02_hud_first_person");
            view(ctx, Perspective.THIRD_PERSON_FRONT);
            ctx.waitTicks(6);
            ctx.takeScreenshot("03_hold_mythic_front");
            give(sp, ModItems.get(MaceType.FROSTBITE));
            ctx.waitTicks(4);
            ctx.takeScreenshot("04_hold_special_front");
            // the Mace Buff power surge
            sp.getServer().runOnServer(server -> {
                ServerPlayerEntity p = player(server);
                ServerWorld w = (ServerWorld) p.getEntityWorld();
                p.setStackInHand(Hand.MAIN_HAND, new ItemStack(ModItems.get(MaceType.THUNDERLORD)));
                p.setStackInHand(Hand.OFF_HAND, new ItemStack(ModItems.MACE_BUFF, 3));
                for (int i = 0; i < 3; i++) p.getOffHandStack().use(w, p, Hand.OFF_HAND);
                System.out.println("BUFF_TEST level=" + ModEnchants.level(w, p.getMainHandStack(), ModEnchants.MACE_BUFF));
                p.setStackInHand(Hand.OFF_HAND, ItemStack.EMPTY);
            });
            shots(ctx, "05_buff_surge", 10, 26);
            sp.getServer().runCommand("kill @e[type=item_frame]");

            // ---- the forging animation for an overpowered mace
            stage(ctx, sp, x += 160, Items.AIR, 0, 30);
            sp.getServer().runCommand("execute as @a at @s run setblock ~ ~ ~2 minecraft:crafting_table");
            view(ctx, Perspective.THIRD_PERSON_BACK);
            sp.getServer().runOnServer(server -> {
                ServerPlayerEntity p = player(server);
                Forge.play(p, new ItemStack(ModItems.get(MaceType.PRISMATIC)), MaceType.PRISMATIC);
            });
            shots(ctx, "06_forge_mythic", 20, 50, 62);

            // ---- every mace: smash, right-click, and (overpowered) ultimate
            int n = 7;
            for (MaceType t : MaceType.values()) {
                String tag = String.format("%02d_%s", n++, t.id.replace("_mace", ""));
                Item mace = ModItems.get(t);
                stage(ctx, sp, x += 160, mace, 4, 8);
                view(ctx, Perspective.THIRD_PERSON_BACK);
                smash(sp, t);
                shots(ctx, tag + "_smash", 3, 9, 20);
                ctx.waitTicks(t.mythic() ? 40 : 22);

                stage(ctx, sp, x += 160, mace, 4, 4);
                view(ctx, Perspective.THIRD_PERSON_BACK);
                use(sp, t, false);
                shots(ctx, tag + "_use", 6, 14, 30);
                ctx.waitTicks(20);

                if (t.hasUltimate()) {
                    stage(ctx, sp, x += 160, mace, 6, 0);
                    view(ctx, Perspective.THIRD_PERSON_BACK);
                    use(sp, t, true);
                    int end = t == MaceType.STARFALL ? 76 : t == MaceType.SINGULARITY ? 84 : t == MaceType.PRISMATIC ? 56 : t == MaceType.DRAGONHEART ? 40 : 38;
                    shots(ctx, tag + "_ult", 12, end - 8, end + 2, end + 12);
                    if (t == MaceType.DRAGONHEART) shots(ctx, tag + "_ult_dive", 60, 70);
                    overview(ctx, sp, x, 20, 16, tag + "_ult_overview");
                    ctx.waitTicks(30);
                }
            }
            view(ctx, Perspective.FIRST_PERSON);
        }
    }
}
