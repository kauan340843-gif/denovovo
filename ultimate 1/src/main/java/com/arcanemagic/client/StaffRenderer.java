package com.arcanemagic.client;

import com.arcanemagic.ArcaneMagic;
import com.arcanemagic.core.StaffType;
import com.arcanemagic.item.StaffItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Corpo 3D (modelo JSON) + partes animadas: esfera pulsante, anéis, fragmentos em órbita e energia em espiral. */
public class StaffRenderer extends BlockEntityWithoutLevelRenderer {
    /** Altura da esfera no espaço do modelo (1.0 = 16 pixels). Igual ao ORB_Y de tools/generate_assets.py. */
    private static final double ORB_Y = 22 / 16.0;

    public StaffRenderer(BlockEntityRenderDispatcher dispatcher, EntityModelSet models) { super(dispatcher, models); }

    public static ModelResourceLocation bodyModel(StaffType type) {
        return ModelResourceLocation.standalone(ArcaneMagic.id("item/" + type.id + "_body"));
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!(stack.getItem() instanceof StaffItem staff)) return;
        BakedModel model = Minecraft.getInstance().getModelManager().getModel(bodyModel(staff.type));
        VertexConsumer body = buffers.getBuffer(Sheets.cutoutBlockSheet());
        Minecraft.getInstance().getBlockRenderer().getModelRenderer()
                .renderModel(pose.last(), body, null, model, 1f, 1f, 1f, light, overlay);

        double t = Util.getMillis() / 50.0;
        int color = staff.type.color;
        Geo g = new Geo(pose, buffers);
        Vec3 orb = new Vec3(0.5, ORB_Y, 0.5);
        double pulse = 1 + 0.08 * Math.sin(t * 0.2);
        g.sphere(orb, 0.17 * pulse, color, 0.55f, 6, t * 0.05);
        g.sphere(orb, 0.23 * pulse, color, 0.16f, 6, -t * 0.03);

        int rings = staff.type == StaffType.ARCANO ? 3 : 2;
        for (int i = 0; i < rings; i++) {
            double a = t * (0.06 + 0.02 * i) + i * 2.1, tilt = 0.5 + 0.35 * i;
            Vec3 u = new Vec3(Math.cos(a), 0, Math.sin(a));
            Vec3 v = new Vec3(-Math.sin(a) * Math.cos(tilt), Math.sin(tilt), Math.cos(a) * Math.cos(tilt));
            double r = 0.32 + 0.05 * i;
            g.band(orb, u, v, r, r + 0.018, color, 0.9f, 24);
        }
        for (int i = 0; i < 3 + staff.type.ordinal() % 3; i++) {
            double a = t * 0.08 + i * Math.PI * 2 / (3 + staff.type.ordinal() % 3);
            Vec3 at = orb.add(Math.cos(a) * 0.4, Math.sin(t * 0.1 + i) * 0.12, Math.sin(a) * 0.4);
            g.crystal(at, new Vec3(0, 1, 0), 0.08, 0.025, t * 0.1, color, 1);
        }
        for (int i = 0; i < 16; i++) { // energia subindo em espiral pela haste
            double k = (i / 16.0 + t * 0.012) % 1, a = k * Math.PI * 8;
            Vec3 at = new Vec3(0.5 + Math.cos(a) * 0.11, -0.6 + k * 1.75, 0.5 + Math.sin(a) * 0.11);
            g.crystal(at, new Vec3(0, 1, 0), 0.035, 0.014, a, color, (float) Math.sin(k * Math.PI));
        }
    }
}
