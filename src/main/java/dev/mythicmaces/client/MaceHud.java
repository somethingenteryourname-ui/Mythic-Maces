package dev.mythicmaces.client;

import dev.mythicmaces.item.MaceType;
import dev.mythicmaces.item.SpecialMaceItem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

/** Small panel right of the hotbar while you hold a special mace: its abilities, how to use them, and the cooldowns. */
public final class MaceHud {

    /** Cooldown ticks left / total, per mace and slot (ordinal * 2 + 0 right-click / 1 ultimate), counted down here. */
    private static final int[] LEFT = new int[MaceType.values().length * 2];
    private static final int[] TOTAL = new int[MaceType.values().length * 2];

    private MaceHud() {
    }

    public static void setCooldown(int slot, int ticks, int total) {
        if (slot < 0 || slot >= LEFT.length) return;
        LEFT[slot] = ticks;
        TOTAL[slot] = Math.max(1, total);
    }

    public static void tick() {
        for (int i = 0; i < LEFT.length; i++) if (LEFT[i] > 0) LEFT[i]--;
    }

    public static void clear() {
        for (int i = 0; i < LEFT.length; i++) {
            LEFT[i] = 0;
            TOTAL[i] = 1;
        }
    }

    public static void render(DrawContext ctx, RenderTickCounter tick) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        ItemStack main = mc.player.getMainHandStack();
        if (!(main.getItem() instanceof SpecialMaceItem mace)) return;
        MaceType t = mace.type;
        TextRenderer tr = mc.textRenderer;
        int rows = t.hasUltimate() ? 4 : 3;
        int sw = ctx.getScaledWindowWidth();
        int sh = ctx.getScaledWindowHeight();
        String use = "[RClick] " + t.useName;
        String ult = "[Sneak+RClick] " + t.ultName;
        int w = Math.max(tr.getWidth(main.getName()), tr.getWidth("Smash: " + t.smashName)) + 8;
        w = Math.max(w, tr.getWidth(use) + 40);
        if (t.hasUltimate()) w = Math.max(w, tr.getWidth(ult) + 40);
        w = Math.max(w, 120);
        int x = sw / 2 + 98;
        int rowH = 11;
        int y = sh - rows * rowH - 4;
        if (x + w > sw - 2) {
            // narrow window: put the panel in the top left instead
            x = 4;
            y = 4;
        }
        w = Math.min(w, sw - x - 4);
        int col = 0xFF000000 | t.textColor();
        ctx.fill(x - 2, y - 2, x + w, y + rows * rowH, 0x88000000);
        ctx.fill(x - 2, y - 2, x, y + rows * rowH, col);
        // the mace's name and its smash ability
        ctx.drawText(tr, main.getName(), x + 3, y + 1, 0xFFFFFFFF, true);
        ctx.drawText(tr, Text.literal("Smash: " + t.smashName), x + 3, y + rowH + 1, 0xFFDDDDDD, true);
        row(ctx, tr, x, y + 2 * rowH, w, use, t.ordinal() * 2, col);
        if (t.hasUltimate()) row(ctx, tr, x, y + 3 * rowH, w, ult, t.ordinal() * 2 + 1, 0xFFFFD24A);
    }

    private static void row(DrawContext ctx, TextRenderer tr, int x, int ry, int w, String label, int slot, int col) {
        boolean ready = LEFT[slot] <= 0;
        String shown = label;
        int maxText = w - 36;
        while (tr.getWidth(shown) > maxText && shown.length() > 4) shown = shown.substring(0, shown.length() - 2);
        if (!shown.equals(label)) shown = shown + ".";
        ctx.drawText(tr, Text.literal(shown), x + 3, ry + 1, ready ? 0xFFFFFFFF : 0xFF9A9A9A, true);
        int bx = x + w - 30, bw = 26;
        ctx.fill(bx, ry + 1, bx + bw, ry + 9, 0xFF1E1E1E);
        if (ready) {
            ctx.fill(bx, ry + 1, bx + bw, ry + 9, col);
        } else {
            float f = 1f - LEFT[slot] / (float) TOTAL[slot];
            ctx.fill(bx, ry + 1, bx + Math.round(bw * f), ry + 9, 0xFF5A5A5A);
            String secs = String.format("%.1f", LEFT[slot] / 20f);
            ctx.drawText(tr, Text.literal(secs), bx + (bw - tr.getWidth(secs)) / 2, ry + 1, 0xFFFF9090, true);
        }
    }
}
