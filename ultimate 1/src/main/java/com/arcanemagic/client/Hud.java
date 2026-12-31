package com.arcanemagic.client;

import com.arcanemagic.ArcaneMagic;
import com.arcanemagic.core.Spell;
import com.arcanemagic.item.StaffItem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public final class Hud {
    static float mana = 100;
    static int max = 100, emptyFlash;
    static int[] cooldowns = new int[Spell.values().length];
    private static float shown = 100;

    private Hud() {}

    static ResourceLocation icon(Spell s) { return ArcaneMagic.id("textures/gui/spell_" + s.id + ".png"); }

    static void tick() {
        shown += (mana - shown) * 0.25f;
        if (emptyFlash > 0) emptyFlash--;
        for (int i = 0; i < cooldowns.length; i++) if (cooldowns[i] > 0) cooldowns[i]--;
    }

    /** Canto inferior esquerdo, e só com um cajado na mão: não atrapalha a visão. */
    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.options.hideGui || p.isSpectator()) return;
        ItemStack stack = p.getMainHandItem();
        if (!(stack.getItem() instanceof StaffItem)) stack = p.getOffhandItem();
        if (!(stack.getItem() instanceof StaffItem staff)) return;
        Spell s = staff.selected(stack);
        int x = 8, y = g.guiHeight() - 38;

        g.fill(x - 2, y - 2, x + 30, y + 30, emptyFlash % 8 > 3 ? 0xFFFF3355 : 0xFF6A2FB0);
        g.fill(x - 1, y - 1, x + 29, y + 29, 0xFF120820);
        g.blit(icon(s), x, y - 0, 0, 0, 28, 28, 28, 28);
        int cd = cooldowns[s.ordinal()];
        if (cd > 0) {
            int h = Math.min(28, (int) Math.ceil(28.0 * cd / s.cooldown));
            g.fill(x, y + 28 - h, x + 28, y + 28, 0xB0000000);
            g.drawCenteredString(mc.font, String.valueOf((cd + 19) / 20), x + 14, y + 10, 0xFFFFFF);
        }

        int bx = x + 36, by = y + 16, width = 100;
        g.fill(bx - 1, by - 1, bx + width + 1, by + 9, emptyFlash % 8 > 3 ? 0xFFFF3355 : 0xFF6A2FB0);
        g.fill(bx, by, bx + width, by + 8, 0xFF120820);
        int filled = (int) (width * Math.min(1f, shown / Math.max(1, max)));
        g.fillGradient(bx, by, bx + filled, by + 8, 0xFFC070FF, 0xFF4A1FA8);
        if (filled > 4) { // brilho que percorre a barra
            int gleam = (int) ((p.tickCount + delta.getGameTimeDeltaPartialTick(false)) * 2 % filled);
            g.fill(bx + gleam, by, bx + Math.min(filled, gleam + 3), by + 8, 0x66FFFFFF);
        }
        g.drawString(mc.font, Component.translatable("spell.arcanemagic." + s.id), bx, by - 12, 0xE6CCFF);
        g.drawString(mc.font, (int) mana + "/" + max, bx + width + 5, by, 0xFFFFFF);

        if (p.isUsingItem()) {
            float k = Math.min(1f, p.getTicksUsingItem() / (float) s.chargeTicks);
            int cx = g.guiWidth() / 2 - 30, cy = g.guiHeight() / 2 + 14;
            g.fill(cx, cy, cx + 60, cy + 3, 0x80000000);
            g.fill(cx, cy, cx + (int) (60 * k), cy + 3, 0xFF000000 | s.color);
        }
    }
}
