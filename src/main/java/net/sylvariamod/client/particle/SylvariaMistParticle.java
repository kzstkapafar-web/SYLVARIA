package net.sylvariamod.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/**
 * ДОБАВЛЕНО по запросу "хочу видимый дым/туман, витающий повсюду в Sylvaria" - раньше был
 * только SylvariaHazeParticle (мелкие яркие искры-мотыльки, quadSize 0.12-0.26 блока), это
 * визуально читается как светлячки, а не как дым. Эта частица - крупная (1.5-3.5 блока),
 * тускло-полупрозрачная, дрейфует очень медленно горизонтально - именно "клубящаяся дымка",
 * а не искры. Использует отдельную процедурно сгенерированную мягкую текстуру
 * (sylvaria_mist_0.png - несколько перекрывающихся размытых кругов, не идеальный диск).
 *
 * Структура класса намеренно повторяет уже проверенный SylvariaHazeParticle (setSpriteFromAge
 * в конструкторе и в tick()) - это рабочий, подтверждённый паттерн в этом проекте.
 */
public class SylvariaMistParticle extends TextureSheetParticle {

    private static final float BASE_R = 0.55F;
    private static final float BASE_G = 0.45F;
    private static final float BASE_B = 0.62F;
    private static final float MAX_ALPHA = 0.22F;

    private final SpriteSet spriteSet;
    private final float targetAlpha;

    protected SylvariaMistParticle(ClientLevel level, double x, double y, double z,
                                    double dx, double dy, double dz, SpriteSet sprites) {
        super(level, x, y, z, dx, dy, dz);
        this.spriteSet = sprites;
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.friction = 1.0F;

        // Очень медленный горизонтальный дрейф - никакого разгона, дым "висит" и еле плывёт.
        this.xd = dx + (this.random.nextDouble() - 0.5D) * 0.006D;
        this.yd = (this.random.nextDouble() - 0.5D) * 0.0015D;
        this.zd = dz + (this.random.nextDouble() - 0.5D) * 0.006D;

        this.quadSize = 1.5F + this.random.nextFloat() * 2.0F;
        this.lifetime = 260 + this.random.nextInt(200);

        float variance = 0.85F + this.random.nextFloat() * 0.3F;
        this.rCol = Math.min(1.0F, BASE_R * variance);
        this.gCol = Math.min(1.0F, BASE_G * variance);
        this.bCol = Math.min(1.0F, BASE_B * variance);
        this.targetAlpha = MAX_ALPHA * (0.6F + this.random.nextFloat() * 0.4F);
        this.alpha = 0.0F;

        this.setSpriteFromAge(spriteSet);
    }

    @Override
    public void tick() {
        super.tick();

        if (!this.removed) {
            this.setSpriteFromAge(this.spriteSet);

            float lifeRatio = (float) this.age / (float) this.lifetime;
            // Долгое плавное появление и угасание - дым не должен мигать/выскакивать резко.
            if (lifeRatio < 0.25F) {
                this.alpha = Mth.lerp(lifeRatio / 0.25F, 0.0F, targetAlpha);
            } else if (lifeRatio > 0.55F) {
                this.alpha = Mth.lerp((lifeRatio - 0.55F) / 0.45F, targetAlpha, 0.0F);
            } else {
                this.alpha = targetAlpha;
            }
        }
    }

    @Override
    public float getQuadSize(float partialTicks) {
        // Медленное дыхание размера - клуб дыма чуть пульсирует, а не статичен.
        float pulse = 0.9F + 0.1F * Mth.sin((this.age + partialTicks) * 0.03F);
        return this.quadSize * pulse;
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
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                        double x, double y, double z,
                                        double dx, double dy, double dz) {
            return new SylvariaMistParticle(level, x, y, z, dx, dy, dz, sprites);
        }
    }
}
