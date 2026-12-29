package net.sylvariamod.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.sylvariamod.particle.ModParticles;

/** Солнечная фея: кружит восьмёрками возле апельсиновой кроны, машет крыльями и сыплет искрами. */
public class SylvariaFairyParticle extends TextureSheetParticle {

    private static final int WING_FRAMES = 4;

    private final SpriteSet sprites;
    private final double homeX;
    private final double homeY;
    private final double homeZ;
    private final double radius;
    private final float speed;
    private final float phase;

    protected SylvariaFairyParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y, z);
        this.sprites = sprites;
        this.homeX = x;
        this.homeY = y;
        this.homeZ = z;
        this.radius = 0.8 + this.random.nextDouble() * 1.8;
        this.speed = (0.035F + this.random.nextFloat() * 0.035F) * (this.random.nextBoolean() ? 1 : -1);
        this.phase = this.random.nextFloat() * 6.28F;
        this.lifetime = 180 + this.random.nextInt(140);
        this.quadSize = 0.14F + this.random.nextFloat() * 0.06F;
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.alpha = 0.0F;
        this.xd = 0;
        this.yd = 0;
        this.zd = 0;
        // солнечные оттенки: от лимонного до апельсинового
        this.rCol = 1.0F;
        this.gCol = 0.78F + this.random.nextFloat() * 0.22F;
        this.bCol = 0.35F + this.random.nextFloat() * 0.35F;
        this.setSprite(sprites.get(0, WING_FRAMES - 1));
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.isAlive()) return;

        float life = (float) this.age / this.lifetime;
        this.alpha = Mth.clamp(Math.min(life * 8, (1 - life) * 5), 0.0F, 1.0F);
        this.setSprite(this.sprites.get((this.age + (int) (this.phase * 3)) % WING_FRAMES, WING_FRAMES - 1));

        float a = this.age * this.speed + this.phase;
        double targetX = this.homeX + Mth.cos(a) * this.radius;
        double targetY = this.homeY + Mth.sin(a * 2.0F) * 0.45 + Mth.sin(this.age * 0.21F + this.phase) * 0.18;
        double targetZ = this.homeZ + Mth.sin(a) * this.radius;
        // мягкое притяжение к траектории плюс лёгкое дрожание, как у живого существа
        this.xd = (targetX - this.x) * 0.08 + (this.random.nextDouble() - 0.5) * 0.012;
        this.yd = (targetY - this.y) * 0.10 + (this.random.nextDouble() - 0.5) * 0.012;
        this.zd = (targetZ - this.z) * 0.08 + (this.random.nextDouble() - 0.5) * 0.012;

        if (this.age % 3 == 0 && life < 0.9F) {
            this.level.addParticle(ModParticles.FAIRY_DUST.get(), this.x, this.y - 0.05, this.z, 0, 0, 0);
        }
    }

    @Override
    public int getLightColor(float partialTick) {
        return 0xF000F0;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double dx, double dy, double dz) {
            return new SylvariaFairyParticle(level, x, y, z, this.sprites);
        }
    }

    /** Искра за феей: медленно оседает и гаснет. */
    public static class Dust extends TextureSheetParticle {

        protected Dust(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
            super(level, x, y, z);
            this.pickSprite(sprites);
            this.lifetime = 14 + this.random.nextInt(14);
            this.quadSize = 0.035F + this.random.nextFloat() * 0.035F;
            this.hasPhysics = false;
            this.gravity = 0.0F;
            this.xd = (this.random.nextDouble() - 0.5) * 0.008;
            this.yd = -0.006;
            this.zd = (this.random.nextDouble() - 0.5) * 0.008;
            this.rCol = 1.0F;
            this.gCol = 0.86F;
            this.bCol = 0.42F;
        }

        @Override
        public void tick() {
            super.tick();
            this.alpha = 1.0F - (float) this.age / this.lifetime;
        }

        @Override
        public int getLightColor(float partialTick) {
            return 0xF000F0;
        }

        @Override
        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }

        public static class Provider implements ParticleProvider<SimpleParticleType> {
            private final SpriteSet sprites;

            public Provider(SpriteSet sprites) {
                this.sprites = sprites;
            }

            @Override
            public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                           double dx, double dy, double dz) {
                return new Dust(level, x, y, z, this.sprites);
            }
        }
    }
}
