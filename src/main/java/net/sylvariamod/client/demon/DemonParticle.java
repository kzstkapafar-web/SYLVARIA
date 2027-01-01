package net.sylvariamod.client.demon;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/** Частицы демона: угли, пепел, руны и костяные шипы из земли. */
public class DemonParticle extends TextureSheetParticle {

    public enum Kind { EMBER, ASH, RUNE, SPIKE }

    private final Kind kind;
    private final double ground;
    private final float baseSize;

    protected DemonParticle(ClientLevel level, double x, double y, double z, Kind kind, SpriteSet sprites) {
        super(level, x, y, z);
        this.kind = kind;
        this.ground = y;
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.pickSprite(sprites);
        this.xd = (this.random.nextDouble() - 0.5) * 0.04;
        this.zd = (this.random.nextDouble() - 0.5) * 0.04;
        switch (kind) {
            case EMBER -> {
                this.yd = 0.04 + this.random.nextDouble() * 0.09;
                this.quadSize = 0.04F + this.random.nextFloat() * 0.07F;
                this.lifetime = 16 + this.random.nextInt(20);
            }
            case ASH -> {
                this.yd = 0.01 + this.random.nextDouble() * 0.03;
                this.quadSize = 0.2F + this.random.nextFloat() * 0.3F;
                this.lifetime = 28 + this.random.nextInt(20);
            }
            case RUNE -> {
                this.yd = 0.05 + this.random.nextDouble() * 0.04;
                this.quadSize = 0.14F + this.random.nextFloat() * 0.08F;
                this.lifetime = 30 + this.random.nextInt(14);
            }
            default -> {
                this.xd = 0;
                this.yd = 0;
                this.zd = 0;
                this.quadSize = 0.9F + this.random.nextFloat() * 0.5F;
                this.lifetime = 18 + this.random.nextInt(8);
                this.setPos(x, y - this.quadSize, z);
                this.yo = this.y;
            }
        }
        this.baseSize = this.quadSize;
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            this.remove();
            return;
        }
        float life = (float) this.age / this.lifetime;
        if (this.kind == Kind.SPIKE) {
            // шип резко вылетает из земли, стоит и уходит обратно
            float up = Mth.clamp(life * 6.0F, 0.0F, 1.0F) * (1.0F - Mth.clamp((life - 0.7F) / 0.3F, 0.0F, 1.0F));
            this.setPos(this.x, this.ground - this.baseSize + this.baseSize * 2.0F * up, this.z);
            this.alpha = up > 0.05F ? 1.0F : 0.0F;
            return;
        }
        this.move(this.xd, this.yd, this.zd);
        this.alpha = 1.0F - life * life;
        this.quadSize = this.kind == Kind.ASH ? this.baseSize * (1.0F + life) : this.baseSize * (1.0F - life * 0.4F);
    }

    @Override
    public int getLightColor(float partialTick) {
        return this.kind == Kind.ASH || this.kind == Kind.SPIKE ? super.getLightColor(partialTick) : 0xF000F0;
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
            return new DemonParticle(level, x, y, z, this.kind, this.sprites);
        }
    }
}
