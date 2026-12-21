package dev.mythicmaces.client.test;

import dev.mythicmaces.ability.Ctx;
import dev.mythicmaces.ability.Forge;
import dev.mythicmaces.ability.Powers;
import dev.mythicmaces.client.CameraFx;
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

import java.util.Locale;

/**
 * Automated visual check, only run by the GitHub "visual test" job (never in normal play).
 * Uses every mace ability in a real game and takes screenshots (published to the fx-test branch).
 */
public class MaceFxGameTest implements FabricClientGameTest {

    /** Where the shot is filmed from: behind the player, through their eyes, or a fixed spot to the side. */
    private enum Cam { BACK, FIRST, NEAR, WIDE, FAR }

    /** Where the player stood when the current stage started. */
    private static volatile Vec3d anchor = Vec3d.ZERO;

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
            anchor = new Vec3d(x + 0.5, y, 0.5);
        });
    }

    private static void cam(ClientGameTestContext ctx, Cam c) {
        Vec3d a = anchor;
        ctx.runOnClient(mc -> {
            mc.options.setPerspective(c == Cam.FIRST ? Perspective.FIRST_PERSON : Perspective.THIRD_PERSON_BACK);
            switch (c) {
                case NEAR -> CameraFx.director(a.add(9.5, 4.5, 0.5), a.add(0, 1.0, 5.0));
                case WIDE -> CameraFx.director(a.add(12.5, 5.5, 2.5), a.add(0, 1.5, 8.0));
                case FAR -> CameraFx.director(a.add(19, 10, -3), a.add(0, 3.0, 6.0));
                default -> CameraFx.director(null, null);
            }
        });
    }

    /** Screenshots at set ticks after an ability, each from its own camera. */
    private static final class Film {
        private final ClientGameTestContext ctx;
        private final String name;
        private int waited;

        Film(ClientGameTestContext ctx, String name) {
            this.ctx = ctx;
            this.name = name;
        }

        Film at(int tick, Cam c) {
            if (tick - 1 > waited) ctx.waitTicks(tick - 1 - waited);
            cam(ctx, c);
            ctx.waitTicks(1);
            waited = Math.max(tick, waited + 1);
            ctx.takeScreenshot(name + "_" + tick);
            return this;
        }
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
        CameraFx.director(null, null);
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
        // the client may not have moved yet when the first check runs, so check again after a few ticks
        ctx.waitTicks(3);
        sp.getClientWorld().waitForChunksRender();
        give(sp, mace);
        if (husks > 0) husks(sp, husks, 7);
        ctx.waitTicks(6);
        sp.getClientWorld().waitForChunksRender();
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
        cam(ctx, Cam.FIRST);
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

            // ---- every mace on display on a wall, plus the HUD in first person
            int x = 0;
            stage(ctx, sp, x, ModItems.get(MaceType.STARFALL), 0, 0);
            sp.getServer().runCommand("execute as @a at @s run fill ~-5 ~ ~4 ~5 ~5 ~4 minecraft:smooth_quartz");
            MaceType[] all = MaceType.values();
            for (int i = 0; i < all.length; i++) {
                int col = i % 5, row = i / 5;
                showcase(sp, "mythicmaces:" + all[i].id, col * 2 - 4, 4.4 - row * 1.2, all[i].mythic() ? 1.3f : 1.15f);
            }
            showcase(sp, "mythicmaces:mace_buff", 5.2, 2.6, 1.0f);
            showcase(sp, "minecraft:mace", -5.2, 2.6, 1.15f);
            sp.getServer().runOnServer(server -> {
                ServerPlayerEntity p = player(server);
                p.teleport((ServerWorld) p.getEntityWorld(), p.getX(), p.getY(), p.getZ() - 4.5, java.util.Set.of(), 0, -18, false);
                for (int i = 0; i < 9; i++) p.getInventory().setStack(i, new ItemStack(ModItems.get(all[(i * 2 + 1) % all.length])));
                p.getInventory().setSelectedSlot(0);
                p.setStackInHand(Hand.MAIN_HAND, new ItemStack(ModItems.get(MaceType.STARFALL)));
            });
            view(ctx, Perspective.FIRST_PERSON);
            ctx.waitTicks(30);
            ctx.takeScreenshot("00_all_maces_wall");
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
            sp.getServer().runCommand("kill @e[type=item_display]");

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
                cam(ctx, Cam.BACK);
                ctx.waitTicks(1);
                smash(sp, t);
                new Film(ctx, tag + "_smash").at(3, Cam.BACK).at(9, Cam.NEAR).at(20, Cam.NEAR);
                ctx.waitTicks(t.mythic() ? 40 : 22);

                stage(ctx, sp, x += 160, mace, 4, 9);
                cam(ctx, Cam.FIRST);
                ctx.waitTicks(1);
                use(sp, t, false);
                new Film(ctx, tag + "_use").at(6, Cam.FIRST).at(14, Cam.WIDE).at(30, Cam.WIDE);
                ctx.waitTicks(20);

                if (t.hasUltimate()) {
                    stage(ctx, sp, x += 160, mace, 6, 10);
                    cam(ctx, Cam.BACK);
                    ctx.waitTicks(1);
                    use(sp, t, true);
                    int end = t == MaceType.STARFALL ? 76 : t == MaceType.SINGULARITY ? 84 : t == MaceType.PRISMATIC ? 56 : t == MaceType.DRAGONHEART ? 40 : 38;
                    Film f = new Film(ctx, tag + "_ult").at(12, Cam.BACK);
                    // Dragon Dive goes where you look, so look down at the husks before it dives
                    if (t == MaceType.DRAGONHEART) ctx.runOnClient(mc -> mc.player.setPitch(72f));
                    f.at(end - 8, Cam.FAR).at(end + 2, Cam.FAR).at(end + 12, Cam.FAR);
                    if (t == MaceType.DRAGONHEART) f.at(60, Cam.FAR).at(70, Cam.FAR);
                    overview(ctx, sp, x, 20, 16, tag + "_ult_overview");
                    ctx.waitTicks(30);
                }
            }
            cam(ctx, Cam.FIRST);
        }
    }

    private static void showcase(TestSingleplayerContext sp, String id, double dx, double dy, float scale) {
        sp.getServer().runCommand(String.format(Locale.ROOT,
                "execute as @a at @s run summon item_display ~%.2f ~%.2f ~3.35 {item:{id:\"%s\",count:1},item_display:\"fixed\","
                        + "transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[%.2ff,%.2ff,%.2ff]}}",
                dx, dy, id, scale, scale, scale));
    }
}
