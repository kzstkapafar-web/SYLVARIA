package net.sylvariamod.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/** Частицы биомов: лепестки, листья, кристальные блики, пепел и болотные огни. */
public class SylvariaAmbientParticle extends TextureSheetParticle {

    public enum Kind { PETAL, LEAF, GLINT, ASH, WISP }

    private final Kind kind;
    private final float phase;

    protected SylvariaAmbientParticle(ClientLevel level, double x, double y, double z, Kind kind, SpriteSet sprites) {
        super(level, x, y, z);
        this.kind = kind;
        this.phase = this.random.nextFloat() * 6.28F;
        this.pickSprite(sprites);
        this.gravity = 0.0F;
        this.friction = 1.0F;
        this.hasPhysics = kind == Kind.PETAL || kind == Kind.LEAF;
        this.xd = (this.random.nextDouble() - 0.5) * 0.02;
        this.zd = (this.random.nextDouble() - 0.5) * 0.02;
        this.yd = switch (kind) {
            case PETAL -> -0.018;
            case LEAF -> -0.028;
            case ASH -> 0.012;
            case GLINT, WISP -> 0.0;
        };
        this.quadSize = switch (kind) {
            case PETAL, LEAF -> 0.09F + this.random.nextFloat() * 0.06F;
            case GLINT -> 0.08F + this.random.nextFloat() * 0.14F;
            case ASH -> 0.04F + this.random.nextFloat() * 0.05F;
            case WISP -> 0.22F + this.random.nextFloat() * 0.18F;
        };
        this.lifetime = kind == Kind.GLINT ? 30 + this.random.nextInt(30) : 200 + this.random.nextInt(160);
        this.alpha = 0.0F;
    }

    @Override
    public void tick() {
        super.tick();
        float life = (float) this.age / this.lifetime;
        this.alpha = Mth.clamp(Math.min(life * 6, (1 - life) * 4), 0.0F, 1.0F);
        this.oRoll = this.roll;
        float t = this.age * 0.08F + this.phase;
        switch (this.kind) {
            case PETAL, LEAF -> {
                if (this.onGround) {
                    this.xd = 0;
                    this.zd = 0;
                } else {
                    this.xd += Mth.sin(t) * 0.0016;
                    this.zd += Mth.cos(t * 0.8F) * 0.0016;
                    this.xd *= 0.96;
                    this.zd *= 0.96;
                    this.roll += 0.06F * Mth.sin(t * 0.6F);
                }
            }
            case ASH -> this.xd += Mth.sin(t * 0.7F) * 0.0008;
            case WISP -> {
                this.xd = Mth.sin(t * 0.35F) * 0.02;
                this.zd = Mth.cos(t * 0.27F) * 0.02;
                this.yd = Mth.sin(t * 0.9F) * 0.008;
                this.alpha *= 0.75F + 0.25F * Mth.sin(t * 2.2F);
            }
            case GLINT -> this.alpha *= Math.abs(Mth.sin(life * 9.42F));
        }
    }

    @Override
    public int getLightColor(float partialTick) {
        return this.kind == Kind.LEAF || this.kind == Kind.ASH ? super.getLightColor(partialTick) : 0xF000F0;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        private final Kind kind;

        public Provider(SpriteSet sprites, Kind kind) {
            this.sprites = sprites;
            this.kind = kind;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double dx, double dy, double dz) {
            return new SylvariaAmbientParticle(level, x, y, z, this.kind, this.sprites);
        }
    }
}
