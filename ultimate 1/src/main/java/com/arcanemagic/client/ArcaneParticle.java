package com.arcanemagic.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

public class ArcaneParticle extends TextureSheetParticle {
    private final float baseSize;

    protected ArcaneParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites, boolean rune) {
        super(level, x, y, z);
        this.xd = vx; this.yd = vy; this.zd = vz;
        this.friction = 0.92f;
        this.hasPhysics = false;
        this.lifetime = (rune ? 30 : 14) + random.nextInt(12);
        this.baseSize = rune ? 0.22f : 0.14f;
        this.quadSize = baseSize;
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        float k = age / (float) lifetime;
        alpha = 1 - k * k;
        quadSize = baseSize * (1 - 0.6f * k);
    }

    @Override public int getLightColor(float partialTick) { return 0xF000F0; }
    @Override public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        private final boolean rune;

        public Provider(SpriteSet sprites, boolean rune) { this.sprites = sprites; this.rune = rune; }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            return new ArcaneParticle(level, x, y, z, vx, vy, vz, sprites, rune);
        }
    }
}
