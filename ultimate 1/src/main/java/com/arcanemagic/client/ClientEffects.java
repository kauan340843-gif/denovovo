package com.arcanemagic.client;

import com.arcanemagic.config.ClientConfig;
import com.arcanemagic.core.CrystalPlan;
import com.arcanemagic.core.Spell;
import com.arcanemagic.item.StaffItem;
import com.arcanemagic.net.Network;
import com.arcanemagic.registry.ModContent;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** Efeitos cinematográficos: cada um é função apenas do pacote recebido e da própria idade. */
public final class ClientEffects {
    private static final class Effect {
        Network.CastStart m; Spell spell; int age;
    }

    private static final class Chunklet {
        Vec3 pos, velocity; BlockState state; int age; float spin;
    }

    private static final List<Effect> EFFECTS = new ArrayList<>();
    private static final List<Chunklet> DEBRIS = new ArrayList<>();
    private static final Set<Integer> SEEN = new HashSet<>(); // protege contra pacote repetido
    private static ClientLevel level;
    private static final Vec3 X = new Vec3(1, 0, 0), Z = new Vec3(0, 0, 1);

    private ClientEffects() {}

    public static void clear() { EFFECTS.clear(); DEBRIS.clear(); SEEN.clear(); }

    public static void start(Network.CastStart m) {
        if (m.spell() < 0 || m.spell() >= Spell.values().length || !SEEN.add(m.castId()) || EFFECTS.size() >= 24) return;
        Effect e = new Effect();
        e.m = m; e.spell = Spell.values()[m.spell()];
        EFFECTS.add(e);
    }

    public static void debris(Network.Debris m) {
        int cap = 120 * (quality() + 1);
        for (int i = 0; i < m.positions().size() && DEBRIS.size() < cap; i++) {
            Chunklet c = new Chunklet();
            c.pos = m.positions().get(i).getCenter();
            c.state = Block.stateById(m.states().get(i));
            Vec3 out = c.pos.subtract(m.center().getCenter()).multiply(1, 0, 1).normalize();
            c.velocity = out.scale(0.15 + Math.random() * 0.25).add(0, 0.35 + Math.random() * 0.5, 0);
            c.spin = (float) (Math.random() * 20 - 10);
            DEBRIS.add(c);
        }
    }

    private static int quality() { return ClientConfig.QUALITY.get().ordinal(); }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != level) { clear(); level = mc.level; }
        if (mc.player == null || level == null || mc.isPaused()) return;
        Hud.tick();
        while (ClientScreens.WHEEL_KEY.consumeClick()) ClientScreens.openWheel();

        EFFECTS.removeIf(e -> ++e.age > e.spell.duration);
        DEBRIS.removeIf(c -> {
            c.pos = c.pos.add(c.velocity);
            c.velocity = c.velocity.add(0, -0.035, 0).scale(0.97);
            return ++c.age > 45;
        });

        // Carga: derivada do estado "usando item", já sincronizado pelo jogo para todos os jogadores.
        for (Player p : level.players()) {
            if (!p.isUsingItem() || !(p.getUseItem().getItem() instanceof StaffItem staff)) continue;
            Spell s = staff.selected(p.getUseItem());
            float k = Math.min(1f, p.getTicksUsingItem() / (float) s.chargeTicks);
            Vec3 tip = tip(p);
            for (int i = 0; i <= quality(); i++) {
                Vec3 off = randomDir().scale(1.6 - k);
                particle(ModContent.SPARK.get(), tip.add(off), off.scale(-0.12));
            }
            double a = p.tickCount * 0.35;
            particle(ModContent.RUNE.get(), p.position().add(Math.cos(a) * 1.4, 0.3 + k, Math.sin(a) * 1.4), new Vec3(0, 0.03, 0));
        }
        for (Effect e : EFFECTS) particles(e);
    }

    private static Vec3 tip(Player p) {
        Vec3 look = p.getLookAngle(), right = look.cross(new Vec3(0, 1, 0)).normalize();
        return p.position().add(0, 2.35, 0).add(right.scale(0.4)).add(look.scale(0.35));
    }

    private static Vec3 randomDir() {
        return new Vec3(Math.random() - .5, Math.random() - .5, Math.random() - .5).normalize();
    }

    private static void particle(ParticleOptions type, Vec3 p, Vec3 v) {
        level.addParticle(type, p.x, p.y, p.z, v.x, v.y, v.z);
    }

    private static void burst(Vec3 at, int count, double speed) {
        for (int i = 0; i < count * (quality() + 1); i++) {
            particle(i % 6 == 0 ? ModContent.RUNE.get() : ModContent.SPARK.get(), at, randomDir().scale(speed * (0.4 + Math.random())));
        }
    }

    private static void particles(Effect e) {
        Vec3 t = e.m.target();
        int age = e.age;
        if (e.spell == Spell.IMPACTO) {
            if (age == travel(e)) burst(t, 40, 0.45);
        } else if (e.spell == Spell.TEMPESTADE) {
            for (int i = 0; i < CrystalPlan.COUNT; i++) {
                CrystalPlan.Shard s = CrystalPlan.shard(e.m.seed(), i);
                if (s.impactTick() == age) burst(t.add(s.dx(), 0.4, s.dz()), 3, 0.25);
            }
        } else if (age == e.spell.impactTick) {
            burst(t.add(0, 1, 0), e.spell == Spell.RUPTURA || e.spell == Spell.LUNAR ? 250 : 80, 0.9);
        } else if (age > e.spell.impactTick) {
            for (int i = 0; i <= quality(); i++) {
                particle(ModContent.SPARK.get(), t.add((Math.random() - .5) * 20, Math.random() * 3, (Math.random() - .5) * 20), new Vec3(0, 0.12, 0));
            }
        }
    }

    private static int travel(Effect e) { return Math.max(1, (int) Math.ceil(e.m.origin().distanceTo(e.m.target()) / 2)); }

    private static boolean visible(Effect e, Vec3 camera) {
        double d = ClientConfig.EFFECT_DISTANCE.get();
        return e.m.target().distanceToSqr(camera) < d * d;
    }

    /** Progresso 0..1 entre dois ticks. */
    private static float seg(float t, float from, float to) { return Mth.clamp((t - from) / (to - from), 0, 1); }

    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || level == null) return;
        Minecraft mc = Minecraft.getInstance();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 cam = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        float fogStart = RenderSystem.getShaderFogStart(), fogEnd = RenderSystem.getShaderFogEnd();
        RenderSystem.setShaderFogStart(100000f);
        RenderSystem.setShaderFogEnd(200000f);
        Geo g = new Geo(pose, buffers);

        for (DebrisView d : debrisViews(partial)) {
            pose.pushPose();
            pose.translate(d.pos.x, d.pos.y, d.pos.z);
            pose.mulPose(Axis.XP.rotationDegrees(d.angle));
            pose.mulPose(Axis.YP.rotationDegrees(d.angle * 0.7f));
            pose.scale(d.scale, d.scale, d.scale);
            pose.translate(-0.5, -0.5, -0.5);
            mc.getBlockRenderer().renderSingleBlock(d.state, pose, buffers, 0xF000F0, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }

        for (Player p : level.players()) {
            if (p.isUsingItem() && p.getUseItem().getItem() instanceof StaffItem staff) charge(g, p, staff, p.getUseItem(), partial, cam);
        }
        for (Effect e : EFFECTS) {
            if (visible(e, cam)) draw(g, e, e.age + partial, cam);
        }

        buffers.endBatch();
        RenderSystem.setShaderFogStart(fogStart);
        RenderSystem.setShaderFogEnd(fogEnd);
        pose.popPose();
    }

    private record DebrisView(Vec3 pos, BlockState state, float angle, float scale) {}

    private static List<DebrisView> debrisViews(float partial) {
        List<DebrisView> out = new ArrayList<>(DEBRIS.size());
        for (Chunklet c : DEBRIS) {
            out.add(new DebrisView(c.pos.add(c.velocity.scale(partial)), c.state, c.spin * (c.age + partial),
                    0.7f * (1 - Math.min(1f, (c.age + partial) / 45f))));
        }
        return out;
    }

    private static void charge(Geo g, Player p, StaffItem staff, ItemStack stack, float partial, Vec3 cam) {
        Spell s = staff.selected(stack);
        float t = p.getTicksUsingItem() + partial, k = Math.min(1, t / s.chargeTicks);
        Vec3 feet = p.getPosition(partial);
        g.flat(Geo.CIRCLE, feet.add(0, 0.06, 0), 0.6 + 1.8 * k, t * 0.06, s.color, k);
        // Na primeira pessoa a esfera fica na ponta do cajado desenhado pelo renderizador do item.
        if (p != Minecraft.getInstance().player || !Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
            g.billboard(Geo.SOFT, tip(p), 0.2 + 0.6 * k, t * 0.2, s.color, 1, cam, true);
            g.sphere(tip(p), 0.08 + 0.22 * k, s.color, 0.8f, 6, t * 0.15);
        }
        g.band(feet.add(0, 0.2 + 2 * ((t * 0.03) % 1), 0), X, Z, 0.9, 1.0, s.color, k * 0.6f, 32);
    }

    private static void draw(Geo g, Effect e, float t, Vec3 cam) {
        Vec3 target = e.m.target();
        int color = e.spell.color, seg = 16 + quality() * 16;
        float fade = 1 - seg(t, e.spell.duration - 30, e.spell.duration);
        switch (e.spell) {
            case IMPACTO -> {
                float travel = travel(e);
                if (t < travel) {
                    Vec3 head = e.m.origin().lerp(target, t / travel), tail = e.m.origin().lerp(target, Math.max(0, t - 5) / travel);
                    g.beam(tail, head, 0.3, color, 0.9f, cam);
                    g.sphere(head, 0.4, color, 0.9f, 7, t * 0.5);
                    g.billboard(Geo.SOFT, head, 1.3, 0, color, 1, cam, true);
                    g.billboard(Geo.RING, head, 0.8, t * 0.6, color, 1, cam, true);
                } else {
                    explosion(g, target, t - travel, 4, color, seg, cam);
                }
            }
            case RUPTURA -> rupture(g, e, t, fade, seg, cam);
            case LUNAR -> lunar(g, e, t, fade, seg, cam);
            case DOMINIO -> {
                float open = seg(t, 0, 20), end = 1 - seg(t, 120, 150);
                g.flat(Geo.CIRCLE, target.add(0, 0.1, 0), 9 * open, t * 0.03, color, open * end);
                g.flat(Geo.CIRCLE, target.add(0, 0.15, 0), 5 * open, -t * 0.06, 0xE0A0FF, open * end);
                g.cylinder(target, 9 * open, 2.5, color, 0.6f * end, seg, t * 0.02);
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4 + t * 0.004;
                    float up = seg(t, 20 + i * 4, 40 + i * 4);
                    if (up <= 0) continue;
                    Vec3 base = target.add(Math.cos(a) * 7, 0, Math.sin(a) * 7);
                    g.cylinder(base, 0.55, 11 * up, color, end, 8, t * 0.2);
                    g.cylinder(base, 0.25, 12 * up, 0xFFFFFF, 0.5f * end, 6, -t * 0.2);
                    g.crystal(base.add(0, 11 * up + 1, 0), new Vec3(0, 1, 0), 0.9, 0.35, t * 0.2, color, end);
                }
                if (t > e.spell.impactTick) explosion(g, target.add(0, 1, 0), t - e.spell.impactTick, 9, color, seg, cam);
            }
            case TEMPESTADE -> {
                g.flat(Geo.CIRCLE, target.add(0, 24, 0), 16 * seg(t, 0, 30), t * 0.02, color, fade);
                g.flat(Geo.CIRCLE, target.add(0, 0.1, 0), CrystalPlan.RADIUS * seg(t, 30, 60), -t * 0.02, color, 0.7f * fade);
                int step = 3 - quality(); // qualidade baixa desenha 1 a cada 3 cristais
                for (int i = 0; i < CrystalPlan.COUNT; i += step) {
                    CrystalPlan.Shard s = CrystalPlan.shard(e.m.seed(), i);
                    double a = s.skyAngle() + t * 0.05;
                    Vec3 sky = target.add(Math.cos(a) * s.skyRadius(), s.height(), Math.sin(a) * s.skyRadius());
                    Vec3 ground = target.add(s.dx(), 0, s.dz());
                    float appear = seg(t, i * 0.2f, i * 0.2f + 8), fall = seg(t, s.launchTick(), s.impactTick());
                    if (t < s.launchTick()) {
                        g.crystal(sky, new Vec3(0, -1, 0), 0.8 * appear, 0.22 * appear, t * 0.25 + i, color, appear);
                    } else if (fall < 1) {
                        Vec3 pos = sky.lerp(ground, fall * fall), dir = ground.subtract(sky);
                        g.crystal(pos, dir, 1.0, 0.25, t * 0.6 + i, color, 1);
                        g.beam(pos, pos.subtract(dir.normalize().scale(3)), 0.15, color, 0.6f, cam);
                    } else if (t - s.impactTick() < 10) {
                        float k = (t - s.impactTick()) / 10f;
                        g.band(ground.add(0, 0.15, 0), X, Z, k * 2, k * 2 + 0.3, color, 1 - k, 16);
                    }
                }
            }
            case NOVA -> {
                if (t < 10) g.band(target.add(0, 1, 0), X, Z, 10 - t, 10.6 - t, color, t / 10, seg);
                else explosion(g, target.add(0, 1, 0), t - 10, 10, color, seg, cam);
                g.flat(Geo.CIRCLE, target.add(0, 0.1, 0), 6, -t * 0.15, color, fade);
            }
            case CADEIA -> {
                Vec3 from = e.m.origin();
                long frame = (long) (t / 2);
                for (int n = 0; n < e.m.points().size(); n++) {
                    Vec3 to = e.m.points().get(n), prev = from;
                    for (int i = 1; i <= 10; i++) {
                        Vec3 next = from.lerp(to, i / 10.0);
                        if (i < 10) next = next.add((CrystalPlan.rnd(frame, i + n * 16, 1) - .5) * 1.2,
                                (CrystalPlan.rnd(frame, i + n * 16, 2) - .5) * 1.2, (CrystalPlan.rnd(frame, i + n * 16, 3) - .5) * 1.2);
                        g.beam(prev, next, 0.14, color, fade, cam);
                        prev = next;
                    }
                    g.billboard(Geo.SOFT, to, 1.4, t, color, fade, cam, true);
                    from = to;
                }
            }
            case VEU -> {
                g.flat(Geo.CIRCLE, target.add(0, 0.1, 0), 6 * seg(t, 0, 15), t * 0.05, color, fade);
                g.cylinder(target, 6, 3, color, 0.5f * fade, seg, t * 0.03);
                for (int i = 0; i < 3; i++) {
                    g.band(target.add(0, ((t * 0.05 + i / 3.0) % 1) * 3, 0), X, Z, 2.6, 2.75, color, fade, seg);
                }
            }
        }
    }

    private static void explosion(Geo g, Vec3 at, float t, double radius, int color, int seg, Vec3 cam) {
        if (t > 40) return;
        float k = t / 40f, ease = 1 - (1 - k) * (1 - k) * (1 - k);
        if (t < 8) g.billboard(Geo.SOFT, at, radius * 2.2 * (t / 8 + 0.3), 0, 0xFFFFFF, 1 - t / 8, cam, true);
        g.sphere(at, radius * ease, color, (1 - k) * 0.7f, 8 + quality() * 3, t * 0.05);
        g.band(at.add(0, -0.6, 0), X, Z, radius * 2 * ease, radius * 2 * ease + 1.2, color, 1 - k, seg);
        g.cylinder(at.add(0, -1, 0), radius * 1.6 * ease, 2.5, color, 1 - k, seg, 0);
        g.billboard(Geo.SOFT, at, radius * 1.5, 0, color, 1 - k, cam, true);
    }

    private static void rupture(Geo g, Effect e, float t, float fade, int seg, Vec3 cam) {
        Vec3 target = e.m.target(), sky = target.add(0, 45, 0);
        int color = e.spell.color, impact = e.spell.impactTick;
        float dark = skyWeight(t, impact, e.spell.duration);
        if (ClientConfig.SKY_DARKENING.get()) dome(g, cam, 0.75f * dark);

        float circle = seg(t, 30, 60);
        g.flat(Geo.CIRCLE, sky, 28 * circle, t * 0.015, color, circle * fade);
        g.flat(Geo.CIRCLE, sky.add(0, 4, 0), 18 * circle, -t * 0.03, 0xD080FF, circle * fade);
        // Runas gigantes em órbita
        float runes = seg(t, 50, 75) * fade;
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + t * 0.03;
            Vec3 at = sky.add(Math.cos(a) * 31, -3, Math.sin(a) * 31);
            g.billboard(Geo.CIRCLE, at, 3.5, -t * 0.08, color, runes, cam, true);
        }
        // Energia convergindo
        if (t > 60 && t < impact) {
            for (int i = 0; i < 24 + quality() * 16; i++) {
                double a = CrystalPlan.rnd(e.m.seed(), i, 9) * Math.PI * 2;
                float k = (float) ((t * 0.04 + CrystalPlan.rnd(e.m.seed(), i, 8)) % 1);
                Vec3 from = sky.add(Math.cos(a) * 34, (CrystalPlan.rnd(e.m.seed(), i, 7) - .5) * 24, Math.sin(a) * 34);
                g.beam(from.lerp(sky, k), from.lerp(sky, Math.min(1, k + 0.12)), 0.25, color, k, cam);
            }
        }
        // Estrutura nas nuvens: três anéis inclinados e um anel de cristais
        float build = seg(t, 90, 120) * fade;
        if (build > 0) {
            for (int i = 0; i < 3; i++) {
                double tilt = t * 0.02 + i * 2.1;
                Vec3 u = new Vec3(Math.cos(tilt), 0, Math.sin(tilt)), v = new Vec3(-Math.sin(tilt) * 0.6, 0.8, Math.cos(tilt) * 0.6);
                g.band(sky, u, v, (12 + i * 2.5) * build, (12.5 + i * 2.5) * build, color, build, seg);
            }
            for (int i = 0; i < 12; i++) {
                double a = i * Math.PI / 6 - t * 0.02;
                g.crystal(sky.add(Math.cos(a) * 22, 6, Math.sin(a) * 22), new Vec3(0, -1, 0), 6 * build, 1.2 * build, t * 0.05, color, build * 0.8f);
            }
        }
        // Esfera
        float orb = seg(t, 110, 150) * (1 - seg(t, impact, impact + 25));
        if (orb > 0) {
            double r = 8 * orb + Math.sin(t * 0.5) * 0.3;
            g.sphere(sky, r, color, 0.75f * orb, 10 + quality() * 4, t * 0.04);
            g.sphere(sky, r * 0.55, 0xFFFFFF, 0.5f * orb, 8, -t * 0.09);
            g.billboard(Geo.SOFT, sky, r * 2.6, 0, color, orb, cam, true);
        }
        // Feixe descendo
        float descend = seg(t, 150, impact), beamEnd = 1 - seg(t, impact + 20, impact + 45);
        if (descend > 0 && beamEnd > 0) {
            Vec3 tip = sky.lerp(target, descend * descend);
            g.beam(sky, tip, 3.5 * beamEnd, color, beamEnd, cam);
            g.cylinder(tip, 2.2 * beamEnd, sky.y - tip.y, color, beamEnd, 16, t * 0.4);
            g.billboard(Geo.SOFT, tip, 7, 0, 0xFFFFFF, beamEnd, cam, true);
        }
        if (t > impact) aftermath(g, e, t - impact, 18, fade, seg, cam);
    }

    private static void lunar(Geo g, Effect e, float t, float fade, int seg, Vec3 cam) {
        Vec3 target = e.m.target();
        int color = e.spell.color, impact = e.spell.impactTick;
        // Representação da Lua: na direção da Lua real quando ela está alta; senão, num ponto fixo do céu.
        double angle = level.getTimeOfDay(1f) * Math.PI * 2;
        Vec3 dir = new Vec3(Math.sin(angle), -Math.cos(angle), 0);
        if (dir.y < 0.4) dir = new Vec3(0.5, 0.75, 0.3).normalize();
        double dist = Mth.clamp(Minecraft.getInstance().options.getEffectiveRenderDistance() * 16 * 0.85, 96, 200);
        Vec3 moon = target.add(dir.scale(dist));
        Vec3 toGround = target.subtract(moon).normalize();
        Vec3 u = toGround.cross(new Vec3(0, 0, 1)).normalize(), v = toGround.cross(u);

        if (ClientConfig.SKY_DARKENING.get()) dome(g, cam, 0.7f * skyWeight(t, impact, e.spell.duration));
        float appear = seg(t, 0, 40) * fade;
        g.billboard(Geo.MOON, moon, 11, 0, 0xFFFFFF, appear, cam, false);
        g.billboard(Geo.SOFT, moon, 26, 0, color, 0.6f * appear, cam, true);
        g.band(moon, u, v, 15 * appear, 15.8 * appear, color, appear, seg);
        float circle = seg(t, 40, 75) * fade;
        g.plane(Geo.CIRCLE, moon.add(toGround.scale(9)), u, v, 27 * circle, t * 0.02, color, circle);
        g.plane(Geo.CIRCLE, moon.add(toGround.scale(18)), u, v, 15 * circle, -t * 0.05, 0xC070FF, circle);
        Vec3 muzzle = moon.add(toGround.scale(22));
        float orb = seg(t, 70, 120) * (1 - seg(t, 150, 170));
        if (orb > 0) {
            g.sphere(muzzle, 7 * orb, 0xA040FF, 0.8f * orb, 10 + quality() * 4, t * 0.06);
            g.billboard(Geo.SOFT, muzzle, 18 * orb, 0, 0xC080FF, orb, cam, true);
        }
        // O ataque viaja visivelmente da Lua ao solo (ticks 120 a 170).
        float travel = seg(t, 120, impact), trail = 1 - seg(t, impact + 15, impact + 45);
        if (travel > 0 && trail > 0) {
            Vec3 head = muzzle.lerp(target, travel * travel);
            g.beam(muzzle, head, 2.2 * trail, color, trail, cam);
            if (t < impact) {
                g.sphere(head, 4, 0xB050FF, 0.9f, 10, t * 0.3);
                g.billboard(Geo.SOFT, head, 12, 0, 0xFFFFFF, 0.9f, cam, true);
                for (int i = 0; i < 3; i++) {
                    g.band(head.subtract(toGround.scale(4 + i * 5)), u, v, 5 + i, 5.6 + i, color, 0.8f - i * 0.2f, seg);
                }
            }
        }
        g.flat(Geo.CIRCLE, target.add(0, 0.2, 0), 14 * seg(t, 130, 165), t * 0.05, color, fade);
        if (t > impact) aftermath(g, e, t - impact, 15, fade, seg, cam);
    }

    private static void aftermath(Geo g, Effect e, float since, double radius, float fade, int seg, Vec3 cam) {
        Vec3 target = e.m.target().add(0, 1, 0);
        explosion(g, target, since, radius, e.spell.color, seg, cam);
        explosion(g, target, since - 12, radius * 0.7, 0xD070FF, seg, cam);
        float k = seg(since, 0, 50);
        g.band(target, X, Z, 45 * k, 45 * k + 2.5, e.spell.color, 1 - k, seg * 2);
        // Raios rasteiros de energia enquanto o terreno é desintegrado
        for (int i = 0; i < 10; i++) {
            double a = CrystalPlan.rnd((long) (since / 3), i, 4) * Math.PI * 2, r = 4 + CrystalPlan.rnd((long) (since / 3), i, 5) * radius;
            Vec3 p = target.add(Math.cos(a) * r, -1, Math.sin(a) * r);
            g.beam(p, p.add(0, 3 + i % 4, 0), 0.25, e.spell.color, fade * (1 - k * 0.5f), cam);
        }
    }

    private static float skyWeight(float t, int impact, int duration) {
        return Math.min(seg(t, 5, 50), 1 - seg(t, impact + 40, duration));
    }

    /** Cúpula escura além do terreno visível: o teste de profundidade faz com que só cubra o céu. */
    private static void dome(Geo g, Vec3 cam, float alpha) {
        double r = Minecraft.getInstance().options.getEffectiveRenderDistance() * 16 * 1.6;
        int n = 12;
        for (int i = 0; i < n; i++) {
            double p0 = -0.2 + (Math.PI / 2 + 0.2) * i / n, p1 = -0.2 + (Math.PI / 2 + 0.2) * (i + 1) / n;
            for (int j = 0; j < n * 2; j++) {
                double a = Math.PI * j / n, b = Math.PI * (j + 1) / n;
                g.solid(0x0A0318, alpha, dp(cam, r, p0, a), dp(cam, r, p0, b), dp(cam, r, p1, b), dp(cam, r, p1, a));
            }
        }
    }

    private static Vec3 dp(Vec3 c, double r, double lat, double lon) {
        return c.add(r * Math.cos(lat) * Math.cos(lon), r * Math.sin(lat), r * Math.cos(lat) * Math.sin(lon));
    }

    public static void shake(ViewportEvent.ComputeCameraAngles event) {
        if (!ClientConfig.SCREEN_SHAKE.get()) return;
        Vec3 cam = event.getCamera().getPosition();
        float power = 0;
        for (Effect e : EFFECTS) {
            float since = e.age - (e.spell == Spell.IMPACTO ? travel(e) : e.spell.impactTick);
            if (since < 0 || since > 40 || e.spell == Spell.VEU || e.spell == Spell.CADEIA || e.spell == Spell.TEMPESTADE) continue;
            double reach = e.spell == Spell.RUPTURA || e.spell == Spell.LUNAR ? 120 : 30;
            power = Math.max(power, (float) ((1 - since / 40) * Math.max(0, 1 - cam.distanceTo(e.m.target()) / reach)) * 4);
        }
        if (power <= 0) return;
        double t = level.getGameTime() + event.getPartialTick();
        event.setPitch(event.getPitch() + (float) Math.sin(t * 2.9) * power);
        event.setRoll(event.getRoll() + (float) Math.sin(t * 3.7) * power);
    }

    public static void fog(ViewportEvent.ComputeFogColor event) {
        if (!ClientConfig.SKY_DARKENING.get()) return;
        float dark = 0;
        for (Effect e : EFFECTS) {
            if ((e.spell == Spell.RUPTURA || e.spell == Spell.LUNAR) && visible(e, event.getCamera().getPosition())) {
                dark = Math.max(dark, skyWeight(e.age, e.spell.impactTick, e.spell.duration));
            }
        }
        float k = 1 - 0.8f * dark;
        event.setRed(event.getRed() * k);
        event.setGreen(event.getGreen() * k * 0.9f);
        event.setBlue(event.getBlue() * k);
    }
}
