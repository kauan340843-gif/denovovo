package com.arcanemagic.client;

import com.arcanemagic.item.StaffItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

public class StaffClientExtensions implements IClientItemExtensions {
    private StaffRenderer renderer;

    @Override
    public BlockEntityWithoutLevelRenderer getCustomRenderer() {
        if (renderer == null) {
            Minecraft mc = Minecraft.getInstance();
            renderer = new StaffRenderer(mc.getBlockEntityRenderDispatcher(), mc.getEntityModels());
        }
        return renderer;
    }

    /** Primeira pessoa: o cajado é erguido, centralizado e vibra conforme a energia se acumula. */
    @Override
    public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack,
                                           float partialTick, float equipProcess, float swingProcess) {
        if (!player.isUsingItem() || !(stack.getItem() instanceof StaffItem staff)) return false;
        HumanoidArm using = player.getUsedItemHand() == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        if (using != arm) return false;
        float t = player.getTicksUsingItem() + partialTick;
        float k = Mth.clamp(t / staff.selected(stack).chargeTicks, 0, 1);
        float raise = Mth.clamp(t / 12f, 0, 1);
        raise = raise * raise * (3 - 2 * raise);
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        pose.translate(side * (0.56f - 0.18f * raise) + Mth.sin(t * 2.7f) * 0.012f * k,
                -0.52f + 0.22f * raise + Mth.sin(t * 3.4f) * 0.01f * k, -0.72f - 0.12f * raise);
        pose.mulPose(Axis.ZP.rotationDegrees(side * 12 * raise));
        pose.mulPose(Axis.XP.rotationDegrees(-14 * raise));
        return true;
    }
}
