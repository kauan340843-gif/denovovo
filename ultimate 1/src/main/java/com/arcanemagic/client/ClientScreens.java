package com.arcanemagic.client;

import com.arcanemagic.core.Spell;
import com.arcanemagic.item.StaffItem;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

public final class ClientScreens {
    public static final KeyMapping WHEEL_KEY = new KeyMapping("key.arcanemagic.wheel", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R, "key.categories.arcanemagic");

    private ClientScreens() {}

    public static boolean looksReady(Spell s) { return Hud.mana >= s.mana && Hud.cooldowns[s.ordinal()] <= 0; }

    public static void openBook() { Minecraft.getInstance().setScreen(new SpellbookScreen()); }

    public static void openWheel() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = mc.player.getItemInHand(hand);
            if (stack.getItem() instanceof StaffItem staff) {
                if (staff.type.spells.size() > 1) mc.setScreen(new SpellWheelScreen(staff, staff.selected(stack)));
                return;
            }
        }
    }
}
