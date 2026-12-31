package com.arcanemagic.spell;

import com.arcanemagic.config.ServerConfig;
import com.arcanemagic.core.CrystalPlan;
import com.arcanemagic.core.Spell;
import com.arcanemagic.mana.ManaService;
import com.arcanemagic.net.Network;
import com.arcanemagic.registry.ModContent;
import com.arcanemagic.world.DestructionManager;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Linha do tempo autoritativa das magias. */
public final class CastManager {
    private static final class Cast {
        UUID caster; Spell spell; ResourceKey<Level> dim; Vec3 origin, target; long seed; int age;
    }

    private static final List<Cast> ACTIVE = new ArrayList<>();
    private static int nextId;

    private CastManager() {}

    public static void cast(ServerPlayer p, Spell spell) {
        ServerLevel level = p.serverLevel();
        // Uma conjuração da mesma magia por jogador de cada vez (vale também para o modo criativo).
        if (ACTIVE.stream().anyMatch(c -> c.spell == spell && c.caster.equals(p.getUUID()))) return;
        Cast c = new Cast();
        c.caster = p.getUUID(); c.spell = spell; c.dim = level.dimension(); c.seed = level.random.nextLong();
        c.origin = p.getEyePosition().add(p.getLookAngle().scale(1.2));
        List<Vec3> points = new ArrayList<>();
        switch (spell) {
            case IMPACTO -> c.target = aim(p, 48, true);
            case RUPTURA, LUNAR -> c.target = surface(level, aim(p, 96, false));
            case DOMINIO, TEMPESTADE -> c.target = surface(level, aim(p, 48, false));
            case NOVA, VEU -> c.target = p.position();
            case CADEIA -> {
                c.target = aim(p, 32, true);
                Vec3 from = c.target;
                List<LivingEntity> pool = new ArrayList<>(targets(level, p, c.target, 16));
                for (int i = 0; i < 6 && !pool.isEmpty(); i++) {
                    Vec3 at = from;
                    LivingEntity next = pool.stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(at))).get();
                    pool.remove(next);
                    from = next.position().add(0, next.getBbHeight() / 2, 0);
                    points.add(from);
                }
            }
        }
        ManaService.consume(p, spell);
        ACTIVE.add(c);
        sound(level, p.position(), "cast", 1.5f, 1f);
        Network.sendNear(level, c.target, new Network.CastStart(nextId++, spell.ordinal(), p.getId(), c.origin, c.target, c.seed, points));
        if (spell == Spell.CADEIA) {
            for (Vec3 point : points) hurt(level, p, point, 1.5, 9, 0);
            if (!points.isEmpty()) sound(level, points.get(0), "thunder", 2f, 1.2f);
        }
    }

    private static Vec3 aim(ServerPlayer p, double range, boolean entities) {
        Vec3 eye = p.getEyePosition(), end = eye.add(p.getLookAngle().scale(range));
        HitResult block = p.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 hit = block.getLocation();
        if (entities) {
            EntityHitResult e = ProjectileUtil.getEntityHitResult(p.level(), p, eye, hit,
                    new AABB(eye, hit).inflate(1), x -> x instanceof LivingEntity && x.isAlive());
            if (e != null) return e.getEntity().getBoundingBox().getCenter();
        }
        return hit;
    }

    private static Vec3 surface(ServerLevel level, Vec3 v) {
        BlockPos pos = BlockPos.containing(v);
        if (!level.hasChunk(pos.getX() >> 4, pos.getZ() >> 4)) return v;
        return new Vec3(v.x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()), v.z);
    }

    private static List<LivingEntity> targets(ServerLevel level, ServerPlayer caster, Vec3 at, double radius) {
        return level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, radius * 2, radius * 2, radius * 2), e ->
                e != caster && e.isAlive() && e.position().distanceTo(at) <= radius + e.getBbWidth()
                        && !(e instanceof Player other && !caster.canHarmPlayer(other))
                        && !(e instanceof OwnableEntity pet && caster.getUUID().equals(pet.getOwnerUUID())));
    }

    private static void hurt(ServerLevel level, ServerPlayer caster, Vec3 at, double radius, float damage, double knockback) {
        float amount = (float) (damage * ServerConfig.DAMAGE_MULTIPLIER.get());
        for (LivingEntity e : targets(level, caster, at, radius)) {
            if (amount > 0) e.hurt(level.damageSources().indirectMagic(caster, caster), amount);
            if (knockback != 0) {
                Vec3 d = e.position().subtract(at).multiply(1, 0, 1).normalize().scale(knockback);
                e.push(d.x, Math.abs(knockback) * 0.4, d.z);
                e.hurtMarked = true;
            }
        }
    }

    private static void sound(ServerLevel level, Vec3 at, String name, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, ModContent.SOUND.get(name).get(), SoundSource.PLAYERS, volume, pitch);
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        for (Iterator<Cast> it = ACTIVE.iterator(); it.hasNext(); ) {
            Cast c = it.next();
            ServerLevel level = event.getServer().getLevel(c.dim);
            ServerPlayer p = event.getServer().getPlayerList().getPlayer(c.caster);
            if (level == null || p == null || p.level() != level) { it.remove(); continue; }
            c.age++;
            tick(level, p, c);
            if (c.age >= c.spell.duration) it.remove();
        }
    }

    private static void tick(ServerLevel level, ServerPlayer p, Cast c) {
        int t = c.age;
        switch (c.spell) {
            case IMPACTO -> {
                // Mesma velocidade usada pelo cliente: 2 blocos por tick.
                if (t == Math.max(1, (int) Math.ceil(c.origin.distanceTo(c.target) / 2))) {
                    hurt(level, p, c.target, 4, 12, 1.2);
                    sound(level, c.target, "explosion", 1f, 1.3f);
                }
            }
            case RUPTURA, LUNAR -> {
                boolean rupture = c.spell == Spell.RUPTURA;
                if (t == 40) sound(level, c.target, "celestial", 1f, rupture ? 0.8f : 1.1f);
                if (t == c.spell.impactTick - 20) sound(level, c.target, "cast", 4f, 0.5f);
                if (t == c.spell.impactTick) {
                    if (p.position().distanceTo(c.target) < 48) p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200));
                    hurt(level, p, c.target, rupture ? 20 : 18, rupture ? 40 : 48, 2.2);
                    sound(level, c.target, "explosion", 1f, 0.7f);
                    sound(level, c.target, "impact", 1f, 1f);
                    DestructionManager.start(level, p, BlockPos.containing(c.target).below(), rupture,
                            rupture ? ServerConfig.RUPTURE_RADIUS.get() : ServerConfig.LUNAR_RADIUS.get(),
                            rupture ? ServerConfig.RUPTURE_DEPTH.get() : ServerConfig.LUNAR_DEPTH.get());
                }
                if (t > c.spell.impactTick && t % 15 == 0 && t < c.spell.impactTick + 60) sound(level, c.target, "crack", 4f, 0.8f);
            }
            case DOMINIO -> {
                if (t == 20) sound(level, c.target, "celestial", 0.6f, 1.3f);
                if (t >= 30 && t < c.spell.impactTick) {
                    for (LivingEntity e : targets(level, p, c.target, 9)) {
                        e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 8, 0, false, false));
                        e.resetFallDistance();
                    }
                    if (t % 10 == 0) hurt(level, p, c.target, 9, 3, 0);
                }
                if (t == c.spell.impactTick) {
                    hurt(level, p, c.target, 10, 18, 1.8);
                    sound(level, c.target, "explosion", 1f, 1f);
                }
            }
            case TEMPESTADE -> {
                for (int i = 0; i < CrystalPlan.COUNT; i++) {
                    CrystalPlan.Shard s = CrystalPlan.shard(c.seed, i);
                    if (s.impactTick() != t) continue;
                    Vec3 at = surface(level, c.target.add(s.dx(), 0, s.dz()));
                    hurt(level, p, at, 2, 5, 0.2);
                    if (i % 8 == 0) sound(level, at, "crystal", 1.5f, 0.8f + level.random.nextFloat() * 0.6f);
                }
            }
            case NOVA -> {
                if (t == 2) hurt(level, p, c.target, 10, 2, -1.1); // puxa
                if (t == c.spell.impactTick) {
                    hurt(level, p, c.target, 10, 10, 1.9);
                    sound(level, c.target, "explosion", 1f, 1.6f);
                }
            }
            case VEU -> {
                if (t == c.spell.impactTick) {
                    for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(c.target, 12, 8, 12),
                            x -> x == p || (x instanceof Player ally && p.isAlliedTo(ally)) || (x instanceof OwnableEntity pet && p.getUUID().equals(pet.getOwnerUUID())))) {
                        e.heal(10);
                        e.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 1));
                        e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 300, 0));
                    }
                    sound(level, c.target, "heal", 1.5f, 1f);
                }
            }
            case CADEIA -> {}
        }
    }

    public static void onServerStopping(ServerStoppingEvent event) { ACTIVE.clear(); }
}
