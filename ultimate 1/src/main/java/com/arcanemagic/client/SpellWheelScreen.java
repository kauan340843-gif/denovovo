package com.arcanemagic.client;

import com.arcanemagic.core.Spell;
import com.arcanemagic.item.StaffItem;
import com.arcanemagic.net.Network;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

public class SpellWheelScreen extends Screen {
    private final StaffItem staff;
    private final Spell current;

    SpellWheelScreen(StaffItem staff, Spell current) {
        super(Component.translatable("screen.arcanemagic.wheel"));
        this.staff = staff; this.current = current;
    }

    private int[] slot(int i) {
        double a = -Math.PI / 2 + Math.PI * 2 * i / staff.type.spells.size();
        return new int[]{width / 2 + (int) (Math.cos(a) * 64), height / 2 + (int) (Math.sin(a) * 64)};
    }

    private Spell hovered(double mx, double my) {
        for (int i = 0; i < staff.type.spells.size(); i++) {
            int[] c = slot(i);
            if (Math.abs(mx - c[0]) <= 18 && Math.abs(my - c[1]) <= 18) return staff.type.spells.get(i);
        }
        return null;
    }

    @Override public void renderBackground(GuiGraphics g, int mx, int my, float partial) { g.fill(0, 0, width, height, 0x50100820); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        Spell over = hovered(mx, my);
        for (int i = 0; i < staff.type.spells.size(); i++) {
            Spell s = staff.type.spells.get(i);
            int[] c = slot(i);
            g.fill(c[0] - 19, c[1] - 19, c[0] + 19, c[1] + 19, s == over ? 0xFFFFFFFF : s == current ? 0xFFC070FF : 0xFF3A1866);
            g.fill(c[0] - 17, c[1] - 17, c[0] + 17, c[1] + 17, 0xFF120820);
            g.blit(Hud.icon(s), c[0] - 16, c[1] - 16, 0, 0, 32, 32, 32, 32);
        }
        Spell info = over != null ? over : current;
        g.drawCenteredString(font, Component.translatable("spell.arcanemagic." + info.id), width / 2, height / 2 - 10, 0xE6CCFF);
        g.drawCenteredString(font, Component.translatable("tooltip.arcanemagic.cost", info.mana), width / 2, height / 2 + 3, 0xA0A0C0);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        Spell s = hovered(mx, my);
        if (s == null) return super.mouseClicked(mx, my, button);
        PacketDistributor.sendToServer(new Network.SelectSpell(s.ordinal()));
        onClose();
        return true;
    }

    @Override public boolean isPauseScreen() { return false; }
}
