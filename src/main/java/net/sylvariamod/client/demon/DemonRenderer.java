package net.sylvariamod.client.demon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.sounds.SoundSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.sylvariamod.SylvariaMod;
import net.sylvariamod.client.model.DemonMesh;
import net.sylvariamod.demon.DemonForm;
import net.sylvariamod.demon.ModSounds;
import net.sylvariamod.item.SylvariaArmorItem;
import net.sylvariamod.network.DemonStatePacket;

import java.util.HashMap;
import java.util.Map;

/** Рисует демона вместо игрока, его лапу от первого лица и горящие глаза черепа на проклятом шлеме. */
public final class DemonRenderer {

    private static final ResourceLocation SKIN = texture("demon");
    private static final ResourceLocation GLOW = texture("demon_glow");
    private static final ResourceLocation EYES = texture("eyes");
    private static final ResourceLocation CIRCLE = texture("demon_circle");
    private static final ResourceLocation VORTEX = texture("demon_vortex");
    private static final float MODEL_SCALE = 0.75F;
    private static final int FULL_BRIGHT = 0xF000F0;

    private static ModelPart model;
    private static ModelPart handModel;
    private static ModelPart eyes;
    private static ModelPart circle;
    private static ModelPart vortex;

    private DemonRenderer() {
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(SylvariaMod.MODID, "textures/entity/" + name + ".png");
    }

    // ------------------------------------------------------------ от третьего лица

    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        if (!(event.getEntity() instanceof AbstractClientPlayer player) || !ClientDemonState.isDemon(player.getId())) {
            return;
        }
        event.setCanceled(true);
        if (player.isInvisible()) return;
        if (model == null) model = DemonMesh.bake();

        float partial = event.getPartialTick();
        animate(player, partial);

        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        float bodyYaw = Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot);
        float grow = transformProgress(player, partial);
        float scale = player.getScale() * MODEL_SCALE * (0.6F + 0.4F * Mth.clamp(grow * 2.0F, 0.0F, 1.0F));
        MultiBufferSource buffers = event.getMultiBufferSource();
        if (grow < 1.0F) {
            ritual(player, pose, buffers, grow, partial);
        }
        pose.scale(scale, scale, scale);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        pose.scale(-1.0F, -1.0F, 1.0F);
        // лапы стоят на земле: скелет на 3.5 пикселя ниже обычной модели
        pose.translate(0.0F, -1.501F - 3.5F / 16.0F, 0.0F);

        VertexConsumer skin = buffers.getBuffer(RenderType.entityCutoutNoCull(SKIN));
        model.render(pose, skin, event.getPackedLight(), LivingEntityRenderer.getOverlayCoords(player, 0.0F));
        VertexConsumer glow = buffers.getBuffer(RenderType.eyes(GLOW));
        model.render(pose, glow, FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    /** Круг призыва под ногами и вращающийся вихрь, пока демон поднимается. */
    private static void ritual(Player player, PoseStack pose, MultiBufferSource buffers, float grow, float partial) {
        if (circle == null) {
            circle = bakeFlat(-24.0F, 0.0F, -24.0F, 48.0F, 0.0F, 48.0F, 192, 48);
            vortex = bakeFlat(-8.0F, 0.0F, 0.0F, 16.0F, 48.0F, 0.0F, 32, 48);
        }
        float time = player.tickCount + partial;
        float fade = Mth.sin(Mth.clamp(grow, 0.0F, 1.0F) * Mth.PI);
        pose.pushPose();
        pose.translate(0.0F, 0.03F, 0.0F);
        float size = 0.4F + Mth.clamp(grow * 3.0F, 0.0F, 1.0F) * 1.1F;
        pose.scale(size, 1.0F, size);
        pose.mulPose(Axis.YP.rotationDegrees(time * 6.0F));
        circle.render(pose, buffers.getBuffer(RenderType.eyes(CIRCLE)), FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        pose.popPose();

        VertexConsumer flame = buffers.getBuffer(RenderType.eyes(VORTEX));
        for (int i = 0; i < 10; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(i * 36.0F - time * 14.0F));
            pose.translate(0.0F, 0.0F, 1.7F - grow * 0.6F);
            pose.scale(1.0F, fade, 1.0F);
            vortex.render(pose, flame, FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }

    private static ModelPart bakeFlat(float x, float y, float z, float w, float h, float d, int texW, int texH) {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("flat", CubeListBuilder.create().texOffs(0, 0).addBox(x, y, z, w, h, d), PartPose.ZERO);
        return LayerDefinition.create(mesh, texW, texH).bakeRoot();
    }

    // ------------------------------------------------------------ состояние кадра

    /** Плавные величины, которые считаются раз в тик: насколько игрок "в полёте". */
    private static final Map<Integer, float[]> FLIGHT = new HashMap<>();
    private static final Map<Integer, Float> STEP_PHASE = new HashMap<>();
    private static final Map<Integer, Integer> AIR = new HashMap<>();

    static void tickAll(Minecraft mc) {
        if (mc.level == null) return;
        for (AbstractClientPlayer player : mc.level.players()) {
            int id = player.getId();
            if (!ClientDemonState.isDemon(id)) {
                FLIGHT.remove(id);
                continue;
            }
            int air = player.onGround() || player.isInWater() || player.isPassenger() ? 0 : AIR.getOrDefault(id, 0) + 1;
            AIR.put(id, air);
            float[] f = FLIGHT.computeIfAbsent(id, k -> new float[2]);
            f[0] = f[1];
            f[1] += ((air > 7 ? 1.0F : 0.0F) - f[1]) * 0.18F;

            // тяжёлый шаг: звук в момент, когда лапа касается земли
            float phase = Mth.sin(player.walkAnimation.position() * 0.45F);
            Float last = STEP_PHASE.put(id, phase);
            if (last != null && air == 0 && player.walkAnimation.speed() > 0.25F && (last < 0.0F) != (phase < 0.0F)) {
                mc.level.playLocalSound(player.getX(), player.getY(), player.getZ(), ModSounds.STEP.get(),
                        SoundSource.PLAYERS, 0.8F, 0.85F + player.getRandom().nextFloat() * 0.25F, false);
            }
        }
    }

    private static void animate(AbstractClientPlayer player, float partial) {
        if (model == null) model = DemonMesh.bake();
        DemonAnimator.State state = new DemonAnimator.State();
        state.walk = player.walkAnimation.position(partial);
        state.amount = Math.min(1.0F, player.walkAnimation.speed(partial));
        state.time = player.tickCount + partial;
        float[] flight = FLIGHT.get(player.getId());
        state.flight = flight == null ? 0.0F : Mth.lerp(partial, flight[0], flight[1]);
        state.flap = ability(player, DemonForm.FLAP, 12.0F, partial);
        state.swing = player.getAttackAnim(partial);
        state.swingRight = player.swingingArm != InteractionHand.OFF_HAND;
        state.roar = ability(player, DemonForm.ROAR, 34.0F, partial);
        state.dash = ability(player, DemonForm.DASH, 14.0F, partial);
        state.spikes = ability(player, DemonForm.FANGS, 22.0F, partial);
        float grow = transformProgress(player, partial);
        state.transform = grow < 1.0F ? grow : -1.0F;
        float yaw = Mth.wrapDegrees(player.getViewYRot(partial) - Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot));
        state.headYaw = Mth.clamp(yaw, -60.0F, 60.0F) * Mth.DEG_TO_RAD;
        state.headPitch = player.getViewXRot(partial) * Mth.DEG_TO_RAD * 0.8F;
        state.crouch = player.isCrouching();
        DemonAnimator.animate(model, state);
    }

    private static float transformProgress(Player player, float partial) {
        DemonStatePacket last = ClientDemonState.last(player.getId());
        if (last == null || last.animation() != DemonForm.TOGGLE || last.startTime() == 0L) return 1.0F;
        return Mth.clamp((player.level().getGameTime() - last.startTime() + partial) / 48.0F, 0.0F, 1.0F);
    }

    /** Доля проигранной анимации способности 0..1, либо -1, если сейчас идёт другая. */
    private static float ability(Player player, int which, float length, float partial) {
        DemonStatePacket last = ClientDemonState.last(player.getId());
        if (last == null || last.animation() != which) return -1.0F;
        float t = (player.level().getGameTime() - last.startTime() + partial) / length;
        return t >= 0.0F && t <= 1.0F ? t : -1.0F;
    }

    private static void animate(AbstractClientPlayer player, float partial, float time) {
        model.getAllParts().forEach(ModelPart::resetPose);
        ModelPart body = model.getChild("body");
        ModelPart head = body.getChild("head");
        ModelPart jaw = head.getChild("jaw");

        float walk = player.walkAnimation.position(partial);
        float amount = Math.min(1.0F, player.walkAnimation.speed(partial));
        float breath = Mth.sin(time * 0.09F);
        boolean airborne = !player.onGround() && !player.isPassenger();

        body.xRot += breath * 0.025F + amount * 0.12F + (player.isCrouching() ? 0.3F : 0.0F);
        head.yRot += (player.getViewYRot(partial) - Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot)) * Mth.DEG_TO_RAD;
        head.xRot += player.getViewXRot(partial) * Mth.DEG_TO_RAD - body.xRot + 0.22F;
        jaw.xRot += 0.05F + breath * 0.05F;

        // крылья: в покое чуть дышат, в воздухе бьют широко
        float flap = airborne ? Mth.sin(time * 0.55F) * 0.65F : breath * 0.08F + Mth.sin(walk * 0.66F) * 0.12F * amount;
        for (int s = -1; s <= 1; s += 2) {
            String side = s < 0 ? "right" : "left";
            ModelPart wing = body.getChild(side + "_wing");
            wing.zRot += s * flap;
            wing.yRot += s * flap * 0.3F;
            wing.getChild(side + "_wingtip").zRot += s * flap * 0.7F;

            ModelPart arm = body.getChild(side + "_arm");
            arm.xRot += Mth.cos(walk * 0.66F + (s < 0 ? Mth.PI : 0.0F)) * 0.8F * amount;
            arm.zRot += -s * (0.04F + breath * 0.04F);

            ModelPart leg = model.getChild(side + "_leg");
            float step = Mth.cos(walk * 0.66F + (s < 0 ? 0.0F : Mth.PI));
            leg.xRot += airborne ? -0.3F : step * 0.9F * amount;
            leg.getChild(side + "_shin").xRot += airborne ? 0.4F : Math.max(0.0F, -step) * 0.5F * amount;
        }

        ModelPart tail = body;
        for (int i = 0; i < 5; i++) {
            tail = tail.getChild("tail" + i);
            tail.yRot += Mth.sin(time * 0.12F - i * 0.7F) * 0.16F;
            tail.xRot += Mth.sin(time * 0.07F - i * 0.5F) * 0.05F;
        }

        // удар когтями
        float swing = player.getAttackAnim(partial);
        if (swing > 0.0F) {
            ModelPart arm = body.getChild(player.swingingArm == InteractionHand.MAIN_HAND ? "right_arm" : "left_arm");
            float power = Mth.sin(Mth.sqrt(swing) * Mth.PI);
            arm.xRot -= power * 2.1F;
            body.yRot += Mth.sin(Mth.sqrt(swing) * Mth.TWO_PI) * 0.25F;
        }

        float roar = ability(player, DemonForm.ROAR, 30.0F, partial);
        if (roar >= 0.0F) {
            float power = Mth.sin(roar * Mth.PI);
            jaw.xRot += power * 0.9F;
            head.xRot -= power * 0.6F;
            body.xRot -= power * 0.35F;
            body.getChild("right_arm").zRot += power * 1.3F;
            body.getChild("left_arm").zRot -= power * 1.3F;
            body.getChild("right_wing").zRot += power * 0.5F;
            body.getChild("left_wing").zRot -= power * 0.5F;
        }
        float dash = ability(player, DemonForm.DASH, 14.0F, partial);
        if (dash >= 0.0F) {
            float power = Mth.sin(dash * Mth.PI);
            body.xRot += power * 0.7F;
            head.xRot -= power * 0.6F;
            body.getChild("right_arm").xRot += power * 1.2F;
            body.getChild("left_arm").xRot += power * 1.2F;
            body.getChild("right_wing").yRot -= power * 0.8F;
            body.getChild("left_wing").yRot += power * 0.8F;
        }
        float fangs = ability(player, DemonForm.FANGS, 20.0F, partial);
        if (fangs >= 0.0F) {
            // замах обеими лапами и удар в землю
            float lift = fangs < 0.45F ? -2.6F * (fangs / 0.45F) : -2.6F + 3.2F * Math.min(1.0F, (fangs - 0.45F) / 0.2F);
            float fade = fangs > 0.8F ? (1.0F - fangs) / 0.2F : 1.0F;
            body.getChild("right_arm").xRot += lift * fade;
            body.getChild("left_arm").xRot += lift * fade;
            jaw.xRot += 0.4F * fade;
        }
    }

    // ------------------------------------------------------------ от первого лица

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !ClientDemonState.isDemon(mc.player.getId())) return;
        event.setCanceled(true);
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        if (handModel == null) handModel = DemonMesh.bake();
        ModelPart forearm = handModel.getChild("body").getChild("right_arm").getChild("right_forearm");
        forearm.x = 0.0F;
        forearm.y = 0.0F;
        forearm.z = 0.0F;
        forearm.xRot = 0.0F;
        forearm.zRot = 0.0F;

        float swing = Mth.sin(Mth.sqrt(event.getSwingProgress()) * Mth.PI);
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(0.62F - swing * 0.35F, -0.62F + swing * 0.12F, -0.45F - swing * 0.2F);
        pose.mulPose(Axis.YP.rotationDegrees(8.0F + swing * 35.0F));
        pose.mulPose(Axis.XP.rotationDegrees(-72.0F - swing * 25.0F));
        pose.scale(0.8F, 0.8F, 0.8F);
        MultiBufferSource buffers = event.getMultiBufferSource();
        forearm.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(SKIN)), event.getPackedLight(),
                OverlayTexture.NO_OVERLAY);
        forearm.render(pose, buffers.getBuffer(RenderType.eyes(GLOW)), FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    // ------------------------------------------------------------ горящие глаза под шлемом

    @SubscribeEvent
    public static void onRenderPlayerPost(RenderPlayerEvent.Post event) {
        if (!(event.getEntity() instanceof AbstractClientPlayer player) || player.isInvisible()
                || !(player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof SylvariaArmorItem helmet)
                || !helmet.set().equals("cursed")) {
            return;
        }
        if (eyes == null) eyes = bakeEyes();
        float partial = event.getPartialTick();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        float scale = player.getScale() * 0.9375F;
        pose.scale(scale, scale, scale);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot)));
        pose.scale(-1.0F, -1.0F, 1.0F);
        pose.translate(0.0F, -1.501F, 0.0F);
        event.getRenderer().getModel().head.translateAndRotate(pose);
        eyes.render(pose, event.getMultiBufferSource().getBuffer(RenderType.eyes(EYES)), FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    private static ModelPart bakeEyes() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("eyes", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-2.4F, -4.4F, -6.1F, 1.6F, 1.4F, 0.1F)
                .texOffs(0, 0).addBox(0.8F, -4.4F, -6.1F, 1.6F, 1.4F, 0.1F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 16, 16).bakeRoot();
    }
}
