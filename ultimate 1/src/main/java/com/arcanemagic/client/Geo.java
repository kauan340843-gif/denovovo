package com.arcanemagic.client;

import com.arcanemagic.ArcaneMagic;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Primitivas de efeitos. "glow" usa mistura aditiva (a intensidade vai no RGB);
 * "solid" usa transparência normal. Ambas ignoram a iluminação do mundo.
 */
public final class Geo {
    public static final ResourceLocation WHITE = tex("white"), SOFT = tex("soft"), CIRCLE = tex("magic_circle"),
            RING = tex("ring"), BEAM = tex("beam"), MOON = tex("moon");
    private static final int FULL = 0xF000F0;

    private final PoseStack pose;
    private final MultiBufferSource buffers;

    public Geo(PoseStack pose, MultiBufferSource buffers) { this.pose = pose; this.buffers = buffers; }

    private static ResourceLocation tex(String n) { return ArcaneMagic.id("textures/effect/" + n + ".png"); }

    private void vertex(VertexConsumer c, Vec3 p, float u, float v, int r, int g, int b, int a) {
        PoseStack.Pose last = pose.last();
        c.addVertex(last, (float) p.x, (float) p.y, (float) p.z).setColor(r, g, b, a).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL).setNormal(last, 0, 1, 0);
    }

    private void quad(ResourceLocation tex, boolean additive, int color, float alpha, Vec3 a, Vec3 b, Vec3 c, Vec3 d) {
        alpha = Mth.clamp(alpha, 0, 1);
        if (alpha <= 0.004f) return;
        float k = additive ? alpha : 1;
        int r = (int) ((color >> 16 & 255) * k), g = (int) ((color >> 8 & 255) * k), bl = (int) ((color & 255) * k);
        int al = (int) (255 * alpha);
        VertexConsumer vc = buffers.getBuffer(additive ? RenderType.eyes(tex) : RenderType.entityTranslucentEmissive(tex));
        vertex(vc, a, 0, 0, r, g, bl, al); vertex(vc, b, 1, 0, r, g, bl, al);
        vertex(vc, c, 1, 1, r, g, bl, al); vertex(vc, d, 0, 1, r, g, bl, al);
        if (additive) { // o tipo aditivo descarta o verso, então desenhamos os dois lados
            vertex(vc, d, 0, 1, r, g, bl, al); vertex(vc, c, 1, 1, r, g, bl, al);
            vertex(vc, b, 1, 0, r, g, bl, al); vertex(vc, a, 0, 0, r, g, bl, al);
        }
    }

    public void glow(ResourceLocation tex, int color, float alpha, Vec3 a, Vec3 b, Vec3 c, Vec3 d) { quad(tex, true, color, alpha, a, b, c, d); }
    public void solid(int color, float alpha, Vec3 a, Vec3 b, Vec3 c, Vec3 d) { quad(WHITE, false, color, alpha, a, b, c, d); }

    /** Disco texturizado horizontal, girando. */
    public void flat(ResourceLocation tex, Vec3 center, double radius, double spin, int color, float alpha) {
        plane(tex, center, new Vec3(1, 0, 0), new Vec3(0, 0, 1), radius, spin, color, alpha);
    }

    /** Disco texturizado no plano (u, v). */
    public void plane(ResourceLocation tex, Vec3 center, Vec3 u, Vec3 v, double radius, double spin, int color, float alpha) {
        double cos = Math.cos(spin) * radius, sin = Math.sin(spin) * radius;
        Vec3 x = u.scale(cos).add(v.scale(sin)), y = u.scale(-sin).add(v.scale(cos));
        glow(tex, color, alpha, center.subtract(x).subtract(y), center.add(x).subtract(y),
                center.add(x).add(y), center.subtract(x).add(y));
    }

    /** Sprite sempre voltado para a câmera (camera = posição da câmera). */
    public void billboard(ResourceLocation tex, Vec3 center, double radius, double spin, int color, float alpha, Vec3 camera, boolean additive) {
        Vec3 n = camera.subtract(center).normalize();
        Vec3 u = n.cross(Math.abs(n.y) > 0.99 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize(), v = u.cross(n);
        if (additive) plane(tex, center, u, v, radius, spin, color, alpha);
        else quad(tex, false, color, alpha, center.subtract(u.scale(radius)).add(v.scale(radius)),
                center.add(u.scale(radius)).add(v.scale(radius)), center.add(u.scale(radius)).subtract(v.scale(radius)),
                center.subtract(u.scale(radius)).subtract(v.scale(radius)));
    }

    public void sphere(Vec3 c, double radius, int color, float alpha, int seg, double spin) {
        for (int i = 0; i < seg; i++) {
            double p0 = Math.PI * i / seg - Math.PI / 2, p1 = Math.PI * (i + 1) / seg - Math.PI / 2;
            for (int j = 0; j < seg * 2; j++) {
                double t0 = Math.PI * j / seg + spin, t1 = Math.PI * (j + 1) / seg + spin;
                float shade = alpha * (0.6f + 0.4f * Mth.sin((float) (j * 1.7 + i * 2.3 + spin * 4)));
                glow(WHITE, color, shade, point(c, radius, p0, t0), point(c, radius, p0, t1), point(c, radius, p1, t1), point(c, radius, p1, t0));
            }
        }
    }

    private static Vec3 point(Vec3 c, double r, double lat, double lon) {
        return c.add(r * Math.cos(lat) * Math.cos(lon), r * Math.sin(lat), r * Math.cos(lat) * Math.sin(lon));
    }

    /** Anel em faixa no plano (u, v) — ondas de choque e anéis do cajado. */
    public void band(Vec3 c, Vec3 u, Vec3 v, double inner, double outer, int color, float alpha, int seg) {
        for (int i = 0; i < seg; i++) {
            double a = Math.PI * 2 * i / seg, b = Math.PI * 2 * (i + 1) / seg;
            Vec3 da = u.scale(Math.cos(a)).add(v.scale(Math.sin(a))), db = u.scale(Math.cos(b)).add(v.scale(Math.sin(b)));
            glow(WHITE, color, alpha, c.add(da.scale(inner)), c.add(db.scale(inner)), c.add(db.scale(outer)), c.add(da.scale(outer)));
        }
    }

    /** Parede cilíndrica que esmaece (pilares, borda de onda de choque). */
    public void cylinder(Vec3 base, double radius, double height, int color, float alpha, int seg, double spin) {
        for (int i = 0; i < seg; i++) {
            double a = Math.PI * 2 * i / seg + spin, b = Math.PI * 2 * (i + 1) / seg + spin;
            Vec3 pa = base.add(Math.cos(a) * radius, 0, Math.sin(a) * radius), pb = base.add(Math.cos(b) * radius, 0, Math.sin(b) * radius);
            glow(BEAM, color, alpha, pa.add(0, height, 0), pb.add(0, height, 0), pb, pa);
        }
    }

    /** Feixe entre dois pontos, voltado para a câmera, com núcleo claro. */
    public void beam(Vec3 from, Vec3 to, double width, int color, float alpha, Vec3 camera) {
        Vec3 side = to.subtract(from).cross(camera.subtract(from)).normalize();
        if (side.lengthSqr() < 1e-6) side = new Vec3(1, 0, 0);
        Vec3 w = side.scale(width), core = side.scale(width * 0.3);
        glow(BEAM, color, alpha, from.subtract(w), from.add(w), to.add(w), to.subtract(w));
        glow(BEAM, 0xFFFFFF, alpha, from.subtract(core), from.add(core), to.add(core), to.subtract(core));
    }

    /** Cristal octaédrico pontiagudo. */
    public void crystal(Vec3 c, Vec3 axis, double length, double width, double spin, int color, float alpha) {
        Vec3 d = axis.normalize();
        Vec3 u = d.cross(Math.abs(d.y) > 0.99 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize(), v = d.cross(u);
        Vec3 top = c.add(d.scale(length)), bottom = c.subtract(d.scale(length * 0.6));
        for (int i = 0; i < 4; i++) {
            double a = spin + i * Math.PI / 2, b = a + Math.PI / 2;
            Vec3 pa = c.add(u.scale(Math.cos(a) * width)).add(v.scale(Math.sin(a) * width));
            Vec3 pb = c.add(u.scale(Math.cos(b) * width)).add(v.scale(Math.sin(b) * width));
            float shade = alpha * (0.45f + 0.18f * i);
            glow(WHITE, color, shade, top, pa, pb, top);
            glow(WHITE, color, shade * 0.7f, bottom, pb, pa, bottom);
        }
    }
}
