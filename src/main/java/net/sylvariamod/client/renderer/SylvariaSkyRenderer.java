package net.sylvariamod.client.renderer;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.sylvariamod.SylvariaMod;
import net.sylvariamod.client.SylvariaAtmosphere;
import net.sylvariamod.client.state.ClientDeathZoneState;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Небо Сильварии целиком: градиент, звёзды, сияние и две луны (кровавая - по событию). */
public final class SylvariaSkyRenderer {

    private static final ResourceLocation MOON = texture("moon");
    private static final ResourceLocation BLOOD_MOON = texture("blood_moon");
    private static final int SEGMENTS = 48;
    private static final float RADIUS = 90.0F;
    private static final float[][] STARS = stars();

    private SylvariaSkyRenderer() {
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(SylvariaMod.MODID, "textures/gui/" + name + ".png");
    }

    private static float[][] stars() {
        RandomSource random = RandomSource.create(9127L);
        float[][] stars = new float[700][];
        for (int i = 0; i < stars.length; i++) {
            double a = random.nextDouble() * Math.PI * 2;
            double y = 0.05 + random.nextDouble() * 0.95;
            double r = Math.sqrt(1 - y * y);
            stars[i] = new float[]{(float) (Math.cos(a) * r), (float) y, (float) (Math.sin(a) * r),
                    0.08F + random.nextFloat() * random.nextFloat() * 0.3F, random.nextFloat() * 6.28F};
        }
        return stars;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (!SylvariaAtmosphere.inSylvaria(Minecraft.getInstance())) return;
        float[] c = SylvariaAtmosphere.current().horizon();
        event.setRed(c[0]);
        event.setGreen(c[1]);
        event.setBlue(c[2]);
    }

    @SubscribeEvent
    public static void onSky(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;
        Minecraft mc = Minecraft.getInstance();
        if (!SylvariaAtmosphere.inSylvaria(mc)) return;

        Matrix4f matrix = new Matrix4f(event.getPoseStack());
        float time = (mc.level.getGameTime() % 240000L) / 20.0F;
        SylvariaAtmosphere.Palette palette = SylvariaAtmosphere.current();

        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        dome(matrix, palette);
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        drawStars(matrix, time);
        aurora(matrix, palette, time, 0.0F, 34.0F, 1.0F);
        aurora(matrix, palette, time * 0.7F, 2.4F, 48.0F, 0.6F);
        RenderSystem.defaultBlendFunc();

        if (ClientDeathZoneState.isBloodMoonActive()) {
            moon(matrix, BLOOD_MOON, 0.55F, 0.62F, -0.55F, 26.0F);
        } else {
            moon(matrix, MOON, 0.55F, 0.62F, -0.55F, 17.0F);
            moon(matrix, MOON, -0.70F, 0.40F, 0.58F, 6.0F);
        }

        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private static void vertex(BufferBuilder buffer, Matrix4f matrix, float azimuth, float elevation,
                               float[] color, float alpha) {
        float flat = (float) Math.cos(elevation) * RADIUS;
        buffer.addVertex(matrix, (float) Math.cos(azimuth) * flat, (float) Math.sin(elevation) * RADIUS,
                (float) Math.sin(azimuth) * flat).setColor(color[0], color[1], color[2], alpha);
    }

    private static void dome(Matrix4f matrix, SylvariaAtmosphere.Palette p) {
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float[] degrees = {-90, -5, 4, 14, 28, 48, 90};
        float[] blend = {0, 0, 0.12F, 0.38F, 0.66F, 0.88F, 1};
        float[][] colors = new float[degrees.length][3];
        for (int i = 0; i < degrees.length; i++) {
            for (int k = 0; k < 3; k++) {
                colors[i][k] = p.horizon()[k] + (p.zenith()[k] - p.horizon()[k]) * blend[i];
            }
        }
        for (int i = 0; i < degrees.length - 1; i++) {
            float low = (float) Math.toRadians(degrees[i]);
            float high = (float) Math.toRadians(degrees[i + 1]);
            for (int s = 0; s < SEGMENTS; s++) {
                float a = (float) (s * Math.PI * 2 / SEGMENTS);
                float b = (float) ((s + 1) * Math.PI * 2 / SEGMENTS);
                vertex(buffer, matrix, a, low, colors[i], 1);
                vertex(buffer, matrix, b, low, colors[i], 1);
                vertex(buffer, matrix, b, high, colors[i + 1], 1);
                vertex(buffer, matrix, a, high, colors[i + 1], 1);
            }
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }

    private static void drawStars(Matrix4f matrix, float time) {
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Vector3f side = new Vector3f();
        Vector3f up = new Vector3f();
        for (float[] s : STARS) {
            Vector3f dir = new Vector3f(s[0], s[1], s[2]);
            dir.cross(0, 1, 0, side).normalize().mul(s[3]);
            side.cross(dir, up).normalize().mul(s[3]);
            float alpha = (0.45F + 0.35F * (float) Math.sin(time * 1.7F + s[4])) * Math.min(1.0F, s[1] * 3);
            Vector3f c = dir.mul(RADIUS);
            float[][] corners = {{-1, 0}, {0, -1}, {1, 0}, {0, 1}};
            for (float[] k : corners) {
                buffer.addVertex(matrix, c.x + side.x * k[0] + up.x * k[1], c.y + side.y * k[0] + up.y * k[1],
                        c.z + side.z * k[0] + up.z * k[1]).setColor(0.85F, 0.9F, 1.0F, alpha);
            }
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }

    /** Колышущаяся лента: снизу яркая, кверху тает. */
    private static void aurora(Matrix4f matrix, SylvariaAtmosphere.Palette p, float time, float shift,
                               float baseDegrees, float scale) {
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int parts = 96;
        for (int i = 0; i < parts; i++) {
            float[][] edge = new float[2][4];
            for (int e = 0; e < 2; e++) {
                float a = (float) ((i + e) * Math.PI * 2 / parts);
                double wave = Math.sin(a * 3 + time * 0.11 + shift) * 7 + Math.sin(a * 7 - time * 0.17) * 3;
                double glow = 0.5 + 0.5 * Math.sin(a * 2 - time * 0.07 + shift) * Math.sin(a * 11 + time * 0.23);
                edge[e][0] = a;
                edge[e][1] = (float) Math.toRadians(baseDegrees + wave - 3);
                edge[e][2] = (float) Math.toRadians(baseDegrees + wave + 16 + glow * 8);
                edge[e][3] = (float) Math.max(0, glow) * p.strength() * scale * 0.32F;
            }
            float mid0 = edge[0][1] + 0.05F;
            float mid1 = edge[1][1] + 0.05F;
            vertex(buffer, matrix, edge[0][0], edge[0][1], p.aurora(), 0);
            vertex(buffer, matrix, edge[1][0], edge[1][1], p.aurora(), 0);
            vertex(buffer, matrix, edge[1][0], mid1, p.aurora(), edge[1][3]);
            vertex(buffer, matrix, edge[0][0], mid0, p.aurora(), edge[0][3]);
            vertex(buffer, matrix, edge[0][0], mid0, p.aurora(), edge[0][3]);
            vertex(buffer, matrix, edge[1][0], mid1, p.aurora(), edge[1][3]);
            vertex(buffer, matrix, edge[1][0], edge[1][2], p.zenith(), 0);
            vertex(buffer, matrix, edge[0][0], edge[0][2], p.zenith(), 0);
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }

    private static void moon(Matrix4f matrix, ResourceLocation texture, float x, float y, float z, float size) {
        Vector3f dir = new Vector3f(x, y, z).normalize();
        Vector3f side = dir.cross(0, 1, 0, new Vector3f()).normalize().mul(size);
        Vector3f up = side.cross(dir, new Vector3f()).normalize().mul(size);
        Vector3f c = dir.mul(RADIUS);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, texture);
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        int[][] corners = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        for (int[] k : corners) {
            buffer.addVertex(matrix, c.x + side.x * k[0] + up.x * k[1], c.y + side.y * k[0] + up.y * k[1],
                            c.z + side.z * k[0] + up.z * k[1])
                    .setUv((k[0] + 1) / 2.0F, (1 - k[1]) / 2.0F);
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }
}
