package com.arcanemagic.client;

import com.arcanemagic.core.Spell;
import com.arcanemagic.registry.ModContent;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Uma página por magia e uma página final com o catálogo de itens. */
public class SpellbookScreen extends Screen {
    private static final int W = 220, H = 180;
    private int page;

    SpellbookScreen() { super(Component.translatable("item.arcanemagic.livro_de_feiticos")); }

    @Override
    protected void init() {
        int x = (width - W) / 2, y = (height - H) / 2, pages = Spell.values().length + 1;
        addRenderableWidget(Button.builder(Component.literal("<"), b -> page = (page + pages - 1) % pages).bounds(x + 10, y + H - 26, 30, 20).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> page = (page + 1) % pages).bounds(x + W - 40, y + H - 26, 30, 20).build());
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        int x = (width - W) / 2, y = (height - H) / 2;
        g.fill(0, 0, width, height, 0x80000000);
        g.fill(x - 3, y - 3, x + W + 3, y + H + 3, 0xFF6A2FB0);
        g.fillGradient(x, y, x + W, y + H, 0xFF1C0C33, 0xFF0A0616);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        int x = (width - W) / 2, y = (height - H) / 2;
        if (page < Spell.values().length) {
            Spell s = Spell.values()[page];
            g.blit(Hud.icon(s), x + 12, y + 12, 0, 0, 32, 32, 32, 32);
            g.drawString(font, Component.translatable("spell.arcanemagic." + s.id), x + 52, y + 16, 0xE6CCFF);
            g.drawString(font, Component.translatable("book.arcanemagic.stats", s.mana, s.cooldown / 20), x + 52, y + 30, 0x9090B0);
            g.drawWordWrap(font, Component.translatable("spell.arcanemagic." + s.id + ".desc"), x + 14, y + 56, W - 28, 0xD0D0E8);
        } else {
            g.drawString(font, Component.translatable("book.arcanemagic.items"), x + 14, y + 12, 0xE6CCFF);
            List<Item> items = new java.util.ArrayList<>();
            ModContent.STAVES.values().forEach(i -> items.add(i.get()));
            items.add(ModContent.MANA_CRYSTAL.get()); items.add(ModContent.ARCANE_ESSENCE.get());
            items.add(ModContent.SPELLBOOK.get()); items.add(ModContent.POUCH.get());
            ItemStack over = ItemStack.EMPTY;
            for (int i = 0; i < items.size(); i++) {
                int ix = x + 20 + (i % 6) * 32, iy = y + 40 + (i / 6) * 34;
                ItemStack stack = new ItemStack(items.get(i));
                g.renderItem(stack, ix, iy);
                if (mx >= ix && mx < ix + 16 && my >= iy && my < iy + 16) over = stack;
            }
            if (!over.isEmpty()) g.renderTooltip(font, over, mx, my);
        }
    }

    @Override public boolean isPauseScreen() { return false; }
}
