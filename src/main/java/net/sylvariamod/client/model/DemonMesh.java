package net.sylvariamod.client.model;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Геометрия демона. ФАЙЛ СГЕНЕРИРОВАН tools/demon.py - правьте там. */
public final class DemonMesh {

    private DemonMesh() {
    }

    public static ModelPart bake() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition hips = root.addOrReplaceChild("hips", CubeListBuilder.create()
                .texOffs(68, 37).addBox(-4.5F, -3.0F, -3.5F, 9.0F, 6.0F, 8.0F)
                .texOffs(0, 76).addBox(-5.5F, -2.0F, -2.0F, 11.0F, 3.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition spine = hips.addOrReplaceChild("spine", CubeListBuilder.create()
                .texOffs(102, 37).addBox(-4.0F, -7.0F, -2.5F, 8.0F, 8.0F, 6.0F)
                .texOffs(144, 84).addBox(-1.0F, -6.5F, 3.2F, 2.0F, 2.0F, 3.0F)
                .texOffs(154, 84).addBox(-1.0F, -3.0F, 3.2F, 2.0F, 2.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -2.0F, 0.0F, 0.5F, 0.0F, 0.0F));
        PartDefinition chest = spine.addOrReplaceChild("chest", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7.0F, -10.0F, -4.0F, 14.0F, 11.0F, 9.0F)
                .texOffs(164, 84).addBox(-1.5F, -7.0F, -5.6F, 3.0F, 3.0F, 1.4F)
                .texOffs(0, 65).addBox(-0.8F, -10.0F, -5.0F, 1.6F, 10.0F, 1.0F)
                .texOffs(40, 99).addBox(-6.2F, -8.6F, -5.0F, 5.4F, 1.2F, 1.0F)
                .texOffs(54, 99).addBox(0.8F, -8.6F, -5.0F, 5.4F, 1.2F, 1.0F)
                .texOffs(68, 99).addBox(-5.4F, -5.6F, -5.0F, 4.6F, 1.2F, 1.0F)
                .texOffs(80, 99).addBox(0.8F, -5.6F, -5.0F, 4.6F, 1.2F, 1.0F)
                .texOffs(92, 99).addBox(-4.6F, -2.6F, -5.0F, 3.8F, 1.2F, 1.0F)
                .texOffs(102, 99).addBox(0.8F, -2.6F, -5.0F, 3.8F, 1.2F, 1.0F)
                .texOffs(208, 76).addBox(-1.0F, -9.5F, 4.6F, 2.0F, 2.0F, 3.4F)
                .texOffs(220, 76).addBox(-1.0F, -6.0F, 4.6F, 2.0F, 2.0F, 3.4F)
                .texOffs(232, 76).addBox(-1.0F, -2.5F, 4.6F, 2.0F, 2.0F, 3.4F),
                PartPose.offsetAndRotation(0.0F, -6.0F, 0.0F, 0.18F, 0.0F, 0.0F));
        PartDefinition neck = chest.addOrReplaceChild("neck", CubeListBuilder.create()
                .texOffs(0, 52).addBox(-3.0F, -6.0F, -3.0F, 6.0F, 7.0F, 6.0F)
                .texOffs(174, 84).addBox(-0.8F, -5.0F, 2.6F, 1.6F, 1.8F, 2.4F),
                PartPose.offsetAndRotation(0.0F, -9.5F, -1.5F, 0.25F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(68, 20).addBox(-4.5F, -5.5F, -5.0F, 9.0F, 8.0F, 8.0F)
                .texOffs(6, 65).addBox(-3.2F, -2.5F, -12.0F, 6.4F, 4.0F, 7.0F)
                .texOffs(184, 84).addBox(-4.8F, -5.8F, -5.8F, 9.6F, 2.4F, 2.0F)
                .texOffs(108, 76).addBox(-1.2F, -3.4F, -12.3F, 2.4F, 1.2F, 5.0F)
                .texOffs(112, 99).addBox(-4.2F, -3.6F, -5.5F, 2.4F, 1.5F, 0.6F)
                .texOffs(120, 99).addBox(1.8F, -3.6F, -5.5F, 2.4F, 1.5F, 0.6F)
                .texOffs(168, 90).addBox(-3.0F, 1.4F, -11.8F, 0.9F, 2.6F, 0.9F)
                .texOffs(172, 90).addBox(2.1F, 1.4F, -11.8F, 0.9F, 2.6F, 0.9F)
                .texOffs(128, 99).addBox(-3.0F, 1.4F, -9.6F, 0.9F, 1.6F, 0.9F)
                .texOffs(132, 99).addBox(2.1F, 1.4F, -9.6F, 0.9F, 1.6F, 0.9F)
                .texOffs(136, 99).addBox(-3.0F, 1.4F, -7.6F, 0.9F, 1.8F, 0.9F)
                .texOffs(140, 99).addBox(2.1F, 1.4F, -7.6F, 0.9F, 1.8F, 0.9F)
                .texOffs(144, 99).addBox(-1.6F, 1.4F, -12.0F, 0.7F, 1.2F, 0.7F)
                .texOffs(148, 99).addBox(0.9F, 1.4F, -12.0F, 0.7F, 1.2F, 0.7F),
                PartPose.offsetAndRotation(0.0F, -5.5F, -0.5F, -0.82F, 0.0F, 0.0F));
        PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(130, 37).addBox(-3.0F, 0.0F, -10.6F, 6.0F, 2.2F, 11.0F)
                .texOffs(160, 65).addBox(-2.2F, -0.3F, -9.0F, 4.4F, 0.4F, 8.0F)
                .texOffs(152, 99).addBox(-0.5F, 1.8F, -10.8F, 1.0F, 2.0F, 1.0F)
                .texOffs(176, 90).addBox(-2.8F, -2.2F, -10.4F, 0.9F, 2.4F, 0.9F)
                .texOffs(180, 90).addBox(1.9F, -2.2F, -10.4F, 0.9F, 2.4F, 0.9F)
                .texOffs(156, 99).addBox(-2.8F, -1.5F, -8.2F, 0.9F, 1.7F, 0.9F)
                .texOffs(160, 99).addBox(1.9F, -1.5F, -8.2F, 0.9F, 1.7F, 0.9F)
                .texOffs(164, 99).addBox(-2.8F, -1.5F, -6.0F, 0.9F, 1.7F, 0.9F)
                .texOffs(168, 99).addBox(1.9F, -1.5F, -6.0F, 0.9F, 1.7F, 0.9F),
                PartPose.offsetAndRotation(0.0F, 2.0F, -1.0F, 0.14F, 0.0F, 0.0F));
        PartDefinition right_horn = head.addOrReplaceChild("right_horn", CubeListBuilder.create()
                .texOffs(56, 65).addBox(-5.5F, -2.2F, -2.2F, 5.5F, 4.4F, 4.4F),
                PartPose.offsetAndRotation(-3.6F, -4.5F, 0.0F, 0.0F, -0.15F, 0.45F));
        PartDefinition right_horn2 = right_horn.addOrReplaceChild("right_horn2", CubeListBuilder.create()
                .texOffs(32, 76).addBox(-5.5F, -1.7F, -1.7F, 5.5F, 3.4F, 3.4F),
                PartPose.offsetAndRotation(-5.0F, 0.0F, 0.0F, 0.0F, -0.35F, 0.7F));
        PartDefinition right_horn3 = right_horn2.addOrReplaceChild("right_horn3", CubeListBuilder.create()
                .texOffs(0, 84).addBox(-5.0F, -1.2F, -1.2F, 5.0F, 2.4F, 2.4F),
                PartPose.offsetAndRotation(-5.0F, 0.0F, 0.0F, 0.0F, -0.45F, 0.5F));
        PartDefinition right_horn4 = right_horn3.addOrReplaceChild("right_horn4", CubeListBuilder.create()
                .texOffs(184, 90).addBox(-4.0F, -0.65F, -0.65F, 4.0F, 1.3F, 1.3F),
                PartPose.offsetAndRotation(-4.6F, 0.0F, 0.0F, 0.0F, -0.4F, 0.15F));
        PartDefinition right_arm = chest.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(102, 20).addBox(-2.2F, -1.0F, -2.6F, 4.4F, 10.0F, 5.2F)
                .texOffs(150, 52).addBox(-3.2F, -3.0F, -3.4F, 6.4F, 4.4F, 6.8F)
                .texOffs(196, 90).addBox(-6.0F, -4.0F, -0.8F, 3.6F, 1.6F, 1.6F)
                .texOffs(208, 90).addBox(-4.6F, -1.4F, -0.7F, 2.6F, 1.4F, 1.4F),
                PartPose.offsetAndRotation(-8.2F, -7.5F, 0.0F, -0.5F, 0.0F, 0.28F));
        PartDefinition right_forearm = right_arm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                .texOffs(164, 37).addBox(-1.8F, -0.5F, -2.0F, 3.6F, 10.0F, 4.0F)
                .texOffs(78, 65).addBox(-2.4F, 5.0F, -2.5F, 4.8F, 4.4F, 5.0F)
                .texOffs(16, 84).addBox(-0.5F, -1.0F, 1.6F, 1.0F, 2.4F, 2.6F),
                PartPose.offsetAndRotation(0.0F, 8.8F, 0.0F, -0.85F, 0.0F, -0.12F));
        PartDefinition right_hand = right_forearm.addOrReplaceChild("right_hand", CubeListBuilder.create()
                .texOffs(52, 76).addBox(-2.4F, 0.0F, -2.0F, 4.8F, 3.2F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 9.4F, 0.0F, 0.25F, 0.0F, 0.0F));
        PartDefinition right_finger0 = right_hand.addOrReplaceChild("right_finger0", CubeListBuilder.create()
                .texOffs(208, 84).addBox(-0.65F, 0.0F, -0.65F, 1.3F, 3.0F, 1.3F),
                PartPose.offsetAndRotation(-1.7F, 2.8F, -1.2F, -0.55F, 0.0F, 0.22F));
        PartDefinition right_knuckle0 = right_finger0.addOrReplaceChild("right_knuckle0", CubeListBuilder.create()
                .texOffs(216, 84).addBox(-0.55F, 0.0F, -0.55F, 1.1F, 2.4F, 1.1F),
                PartPose.offsetAndRotation(0.0F, 2.8F, 0.0F, 0.25F, 0.0F, 0.0F));
        PartDefinition right_claw0 = right_knuckle0.addOrReplaceChild("right_claw0", CubeListBuilder.create()
                .texOffs(218, 90).addBox(-0.475F, 0.0F, -0.475F, 0.95F, 2.6F, 0.95F),
                PartPose.offsetAndRotation(0.0F, 2.2F, 0.0F, 0.35F, 0.0F, 0.0F));
        PartDefinition right_claw0t = right_claw0.addOrReplaceChild("right_claw0t", CubeListBuilder.create()
                .texOffs(222, 90).addBox(-0.285F, 0.0F, -0.285F, 0.57F, 2.34F, 0.57F),
                PartPose.offsetAndRotation(0.0F, 2.392F, 0.0F, 0.75F, 0.0F, 0.0F));
        PartDefinition right_finger1 = right_hand.addOrReplaceChild("right_finger1", CubeListBuilder.create()
                .texOffs(224, 84).addBox(-0.65F, 0.0F, -0.65F, 1.3F, 3.0F, 1.3F),
                PartPose.offsetAndRotation(0.0F, 2.8F, -1.5F, -0.55F, 0.0F, 0.0F));
        PartDefinition right_knuckle1 = right_finger1.addOrReplaceChild("right_knuckle1", CubeListBuilder.create()
                .texOffs(232, 84).addBox(-0.55F, 0.0F, -0.55F, 1.1F, 2.4F, 1.1F),
                PartPose.offsetAndRotation(0.0F, 2.8F, 0.0F, 0.25F, 0.0F, 0.0F));
        PartDefinition right_claw1 = right_knuckle1.addOrReplaceChild("right_claw1", CubeListBuilder.create()
                .texOffs(226, 90).addBox(-0.475F, 0.0F, -0.475F, 0.95F, 2.6F, 0.95F),
                PartPose.offsetAndRotation(0.0F, 2.2F, 0.0F, 0.35F, 0.0F, 0.0F));
        PartDefinition right_claw1t = right_claw1.addOrReplaceChild("right_claw1t", CubeListBuilder.create()
                .texOffs(230, 90).addBox(-0.285F, 0.0F, -0.285F, 0.57F, 2.34F, 0.57F),
                PartPose.offsetAndRotation(0.0F, 2.392F, 0.0F, 0.75F, 0.0F, 0.0F));
        PartDefinition right_finger2 = right_hand.addOrReplaceChild("right_finger2", CubeListBuilder.create()
                .texOffs(240, 84).addBox(-0.65F, 0.0F, -0.65F, 1.3F, 3.0F, 1.3F),
                PartPose.offsetAndRotation(1.7F, 2.8F, -1.2F, -0.55F, 0.0F, -0.22F));
        PartDefinition right_knuckle2 = right_finger2.addOrReplaceChild("right_knuckle2", CubeListBuilder.create()
                .texOffs(248, 84).addBox(-0.55F, 0.0F, -0.55F, 1.1F, 2.4F, 1.1F),
                PartPose.offsetAndRotation(0.0F, 2.8F, 0.0F, 0.25F, 0.0F, 0.0F));
        PartDefinition right_claw2 = right_knuckle2.addOrReplaceChild("right_claw2", CubeListBuilder.create()
                .texOffs(234, 90).addBox(-0.475F, 0.0F, -0.475F, 0.95F, 2.6F, 0.95F),
                PartPose.offsetAndRotation(0.0F, 2.2F, 0.0F, 0.35F, 0.0F, 0.0F));
        PartDefinition right_claw2t = right_claw2.addOrReplaceChild("right_claw2t", CubeListBuilder.create()
                .texOffs(238, 90).addBox(-0.285F, 0.0F, -0.285F, 0.57F, 2.34F, 0.57F),
                PartPose.offsetAndRotation(0.0F, 2.392F, 0.0F, 0.75F, 0.0F, 0.0F));
        PartDefinition right_thumb = right_hand.addOrReplaceChild("right_thumb", CubeListBuilder.create()
                .texOffs(0, 90).addBox(-0.65F, 0.0F, -0.65F, 1.3F, 2.8F, 1.3F),
                PartPose.offsetAndRotation(2.2F, 0.8F, -0.4F, -0.45F, 0.0F, -0.8F));
        PartDefinition right_thumbclaw = right_thumb.addOrReplaceChild("right_thumbclaw", CubeListBuilder.create()
                .texOffs(242, 90).addBox(-0.45F, 0.0F, -0.45F, 0.9F, 2.4F, 0.9F),
                PartPose.offsetAndRotation(0.0F, 2.6F, 0.0F, 0.4F, 0.0F, 0.0F));
        PartDefinition right_thumbclawt = right_thumbclaw.addOrReplaceChild("right_thumbclawt", CubeListBuilder.create()
                .texOffs(246, 90).addBox(-0.27F, 0.0F, -0.27F, 0.54F, 2.16F, 0.54F),
                PartPose.offsetAndRotation(0.0F, 2.208F, 0.0F, 0.7F, 0.0F, 0.0F));
        PartDefinition right_wing = chest.addOrReplaceChild("right_wing", CubeListBuilder.create()
                .texOffs(24, 84).addBox(-17.0F, -1.1F, -1.1F, 17.0F, 2.2F, 2.2F)
                .texOffs(0, 37).addBox(-17.0F, 0.8F, 0.0F, 17.0F, 15.0F, 0.0F),
                PartPose.offsetAndRotation(-3.5F, -8.5F, 4.5F, 0.0F, 0.55F, 0.7F));
        PartDefinition right_wing2 = right_wing.addOrReplaceChild("right_wing2", CubeListBuilder.create()
                .texOffs(0, 95).addBox(-19.0F, -0.9F, -0.9F, 19.0F, 1.8F, 1.8F)
                .texOffs(98, 0).addBox(-19.0F, 0.6F, 0.0F, 19.0F, 18.0F, 0.0F),
                PartPose.offsetAndRotation(-16.5F, 0.0F, 0.0F, 0.0F, -0.5F, -1.05F));
        PartDefinition right_wingf0 = right_wing2.addOrReplaceChild("right_wingf0", CubeListBuilder.create()
                .texOffs(196, 99).addBox(-25.0F, -0.5F, -0.5F, 25.0F, 1.0F, 1.0F)
                .texOffs(174, 0).addBox(-25.0F, 0.3F, 0.0F, 25.0F, 17.0F, 0.0F),
                PartPose.offsetAndRotation(-18.5F, 0.0F, 0.0F, 0.0F, 0.0F, 0.35F));
        PartDefinition right_wingf1 = right_wing2.addOrReplaceChild("right_wingf1", CubeListBuilder.create()
                .texOffs(0, 103).addBox(-23.0F, -0.5F, -0.5F, 23.0F, 1.0F, 1.0F)
                .texOffs(124, 20).addBox(-23.0F, 0.3F, 0.0F, 23.0F, 16.0F, 0.0F),
                PartPose.offsetAndRotation(-18.5F, 0.0F, 0.1F, 0.0F, 0.0F, -0.45F));
        PartDefinition right_wingf2 = right_wing2.addOrReplaceChild("right_wingf2", CubeListBuilder.create()
                .texOffs(48, 103).addBox(-18.0F, -0.5F, -0.5F, 18.0F, 1.0F, 1.0F)
                .texOffs(24, 52).addBox(-18.0F, 0.3F, 0.0F, 18.0F, 13.0F, 0.0F),
                PartPose.offsetAndRotation(-18.5F, 0.0F, 0.2F, 0.0F, 0.0F, -1.15F));
        PartDefinition right_wingclaw = right_wing2.addOrReplaceChild("right_wingclaw", CubeListBuilder.create()
                .texOffs(64, 84).addBox(-0.65F, 0.0F, -0.65F, 1.3F, 3.4F, 1.3F),
                PartPose.offsetAndRotation(-18.5F, -1.0F, 0.0F, 2.6F, 0.0F, 0.0F));
        PartDefinition right_wingclawt = right_wingclaw.addOrReplaceChild("right_wingclawt", CubeListBuilder.create()
                .texOffs(8, 90).addBox(-0.39F, 0.0F, -0.39F, 0.78F, 3.06F, 0.78F),
                PartPose.offsetAndRotation(0.0F, 3.128F, 0.0F, 0.8F, 0.0F, 0.0F));
        PartDefinition right_leg = hips.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(46, 0).addBox(-2.8F, -2.5F, -3.5F, 5.6F, 13.0F, 7.0F),
                PartPose.offsetAndRotation(-5.0F, 0.0F, 0.0F, -0.75F, 0.0F, 0.07F));
        PartDefinition right_shin = right_leg.addOrReplaceChild("right_shin", CubeListBuilder.create()
                .texOffs(224, 0).addBox(-1.9F, -1.0F, -2.2F, 3.8F, 11.5F, 4.4F)
                .texOffs(12, 90).addBox(-0.5F, -1.5F, -3.4F, 1.0F, 3.0F, 1.6F),
                PartPose.offsetAndRotation(0.0F, 9.5F, -0.5F, 1.5F, 0.0F, 0.0F));
        PartDefinition right_meta = right_shin.addOrReplaceChild("right_meta", CubeListBuilder.create()
                .texOffs(60, 52).addBox(-1.4F, -0.5F, -1.7F, 2.8F, 8.5F, 3.4F)
                .texOffs(18, 90).addBox(-0.4F, -0.5F, 1.4F, 0.8F, 2.4F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 10.0F, 0.0F, -1.25F, 0.0F, 0.0F));
        PartDefinition right_paw = right_meta.addOrReplaceChild("right_paw", CubeListBuilder.create()
                .texOffs(186, 65).addBox(-3.0F, -1.0F, -3.4F, 6.0F, 3.0F, 5.6F),
                PartPose.offsetAndRotation(0.0F, 7.8F, 0.0F, 0.5F, 0.0F, 0.0F));
        PartDefinition right_toe0 = right_paw.addOrReplaceChild("right_toe0", CubeListBuilder.create()
                .texOffs(124, 76).addBox(-1.05F, -1.1F, -3.6F, 2.1F, 2.3F, 3.8F),
                PartPose.offsetAndRotation(-2.2F, 0.6F, -2.8F, 0.0F, 0.3F, 0.0F));
        PartDefinition right_toeclaw0 = right_toe0.addOrReplaceChild("right_toeclaw0", CubeListBuilder.create()
                .texOffs(24, 90).addBox(-0.6F, -0.6F, -2.6F, 1.2F, 1.2F, 2.6F),
                PartPose.offsetAndRotation(0.0F, -0.2F, -3.4F, 0.1F, 0.0F, 0.0F));
        PartDefinition right_toeclaw0t = right_toeclaw0.addOrReplaceChild("right_toeclaw0t", CubeListBuilder.create()
                .texOffs(42, 95).addBox(-0.36F, -0.36F, -2.21F, 0.72F, 0.72F, 2.21F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -2.392F, 0.7F, 0.0F, 0.0F));
        PartDefinition right_toe1 = right_paw.addOrReplaceChild("right_toe1", CubeListBuilder.create()
                .texOffs(138, 76).addBox(-1.05F, -1.1F, -3.6F, 2.1F, 2.3F, 3.8F),
                PartPose.offsetAndRotation(0.0F, 0.6F, -2.8F, 0.0F, 0.0F, 0.0F));
        PartDefinition right_toeclaw1 = right_toe1.addOrReplaceChild("right_toeclaw1", CubeListBuilder.create()
                .texOffs(34, 90).addBox(-0.6F, -0.6F, -2.6F, 1.2F, 1.2F, 2.6F),
                PartPose.offsetAndRotation(0.0F, -0.2F, -3.4F, 0.1F, 0.0F, 0.0F));
        PartDefinition right_toeclaw1t = right_toeclaw1.addOrReplaceChild("right_toeclaw1t", CubeListBuilder.create()
                .texOffs(50, 95).addBox(-0.36F, -0.36F, -2.21F, 0.72F, 0.72F, 2.21F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -2.392F, 0.7F, 0.0F, 0.0F));
        PartDefinition right_toe2 = right_paw.addOrReplaceChild("right_toe2", CubeListBuilder.create()
                .texOffs(152, 76).addBox(-1.05F, -1.1F, -3.6F, 2.1F, 2.3F, 3.8F),
                PartPose.offsetAndRotation(2.2F, 0.6F, -2.8F, 0.0F, -0.3F, 0.0F));
        PartDefinition right_toeclaw2 = right_toe2.addOrReplaceChild("right_toeclaw2", CubeListBuilder.create()
                .texOffs(44, 90).addBox(-0.6F, -0.6F, -2.6F, 1.2F, 1.2F, 2.6F),
                PartPose.offsetAndRotation(0.0F, -0.2F, -3.4F, 0.1F, 0.0F, 0.0F));
        PartDefinition right_toeclaw2t = right_toeclaw2.addOrReplaceChild("right_toeclaw2t", CubeListBuilder.create()
                .texOffs(58, 95).addBox(-0.36F, -0.36F, -2.21F, 0.72F, 0.72F, 2.21F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -2.392F, 0.7F, 0.0F, 0.0F));
        PartDefinition right_dew = right_paw.addOrReplaceChild("right_dew", CubeListBuilder.create()
                .texOffs(66, 95).addBox(-0.6F, -0.6F, -2.0F, 1.2F, 1.2F, 2.0F),
                PartPose.offsetAndRotation(2.6F, -0.4F, 1.2F, 0.0F, -2.4F, 0.0F));
        PartDefinition right_dewclaw = right_dew.addOrReplaceChild("right_dewclaw", CubeListBuilder.create()
                .texOffs(172, 99).addBox(-0.4F, -0.4F, -1.8F, 0.8F, 0.8F, 1.8F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -1.8F, 0.25F, 0.0F, 0.0F));
        PartDefinition right_dewclawt = right_dewclaw.addOrReplaceChild("right_dewclawt", CubeListBuilder.create()
                .texOffs(178, 99).addBox(-0.24F, -0.24F, -1.53F, 0.48F, 0.48F, 1.53F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -1.656F, 0.7F, 0.0F, 0.0F));
        PartDefinition left_horn = head.addOrReplaceChild("left_horn", CubeListBuilder.create()
                .texOffs(98, 65).addBox(0.0F, -2.2F, -2.2F, 5.5F, 4.4F, 4.4F),
                PartPose.offsetAndRotation(3.6F, -4.5F, 0.0F, 0.0F, 0.15F, -0.45F));
        PartDefinition left_horn2 = left_horn.addOrReplaceChild("left_horn2", CubeListBuilder.create()
                .texOffs(70, 76).addBox(0.0F, -1.7F, -1.7F, 5.5F, 3.4F, 3.4F),
                PartPose.offsetAndRotation(5.0F, 0.0F, 0.0F, 0.0F, 0.35F, -0.7F));
        PartDefinition left_horn3 = left_horn2.addOrReplaceChild("left_horn3", CubeListBuilder.create()
                .texOffs(72, 84).addBox(0.0F, -1.2F, -1.2F, 5.0F, 2.4F, 2.4F),
                PartPose.offsetAndRotation(5.0F, 0.0F, 0.0F, 0.0F, 0.45F, -0.5F));
        PartDefinition left_horn4 = left_horn3.addOrReplaceChild("left_horn4", CubeListBuilder.create()
                .texOffs(74, 95).addBox(0.0F, -0.65F, -0.65F, 4.0F, 1.3F, 1.3F),
                PartPose.offsetAndRotation(4.6F, 0.0F, 0.0F, 0.0F, 0.4F, -0.15F));
        PartDefinition left_arm = chest.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(170, 20).addBox(-2.2F, -1.0F, -2.6F, 4.4F, 10.0F, 5.2F)
                .texOffs(178, 52).addBox(-3.2F, -3.0F, -3.4F, 6.4F, 4.4F, 6.8F)
                .texOffs(86, 95).addBox(2.4F, -4.0F, -0.8F, 3.6F, 1.6F, 1.6F)
                .texOffs(98, 95).addBox(2.0F, -1.4F, -0.7F, 2.6F, 1.4F, 1.4F),
                PartPose.offsetAndRotation(8.2F, -7.5F, 0.0F, -0.5F, 0.0F, -0.28F));
        PartDefinition left_forearm = left_arm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                .texOffs(180, 37).addBox(-1.8F, -0.5F, -2.0F, 3.6F, 10.0F, 4.0F)
                .texOffs(120, 65).addBox(-2.4F, 5.0F, -2.5F, 4.8F, 4.4F, 5.0F)
                .texOffs(88, 84).addBox(-0.5F, -1.0F, 1.6F, 1.0F, 2.4F, 2.6F),
                PartPose.offsetAndRotation(0.0F, 8.8F, 0.0F, -0.85F, 0.0F, 0.12F));
        PartDefinition left_hand = left_forearm.addOrReplaceChild("left_hand", CubeListBuilder.create()
                .texOffs(90, 76).addBox(-2.4F, 0.0F, -2.0F, 4.8F, 3.2F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 9.4F, 0.0F, 0.25F, 0.0F, 0.0F));
        PartDefinition left_finger0 = left_hand.addOrReplaceChild("left_finger0", CubeListBuilder.create()
                .texOffs(54, 90).addBox(-0.65F, 0.0F, -0.65F, 1.3F, 3.0F, 1.3F),
                PartPose.offsetAndRotation(-1.7F, 2.8F, -1.2F, -0.55F, 0.0F, 0.22F));
        PartDefinition left_knuckle0 = left_finger0.addOrReplaceChild("left_knuckle0", CubeListBuilder.create()
                .texOffs(62, 90).addBox(-0.55F, 0.0F, -0.55F, 1.1F, 2.4F, 1.1F),
                PartPose.offsetAndRotation(0.0F, 2.8F, 0.0F, 0.25F, 0.0F, 0.0F));
        PartDefinition left_claw0 = left_knuckle0.addOrReplaceChild("left_claw0", CubeListBuilder.create()
                .texOffs(108, 95).addBox(-0.475F, 0.0F, -0.475F, 0.95F, 2.6F, 0.95F),
                PartPose.offsetAndRotation(0.0F, 2.2F, 0.0F, 0.35F, 0.0F, 0.0F));
        PartDefinition left_claw0t = left_claw0.addOrReplaceChild("left_claw0t", CubeListBuilder.create()
                .texOffs(112, 95).addBox(-0.285F, 0.0F, -0.285F, 0.57F, 2.34F, 0.57F),
                PartPose.offsetAndRotation(0.0F, 2.392F, 0.0F, 0.75F, 0.0F, 0.0F));
        PartDefinition left_finger1 = left_hand.addOrReplaceChild("left_finger1", CubeListBuilder.create()
                .texOffs(70, 90).addBox(-0.65F, 0.0F, -0.65F, 1.3F, 3.0F, 1.3F),
                PartPose.offsetAndRotation(0.0F, 2.8F, -1.5F, -0.55F, 0.0F, 0.0F));
        PartDefinition left_knuckle1 = left_finger1.addOrReplaceChild("left_knuckle1", CubeListBuilder.create()
                .texOffs(78, 90).addBox(-0.55F, 0.0F, -0.55F, 1.1F, 2.4F, 1.1F),
                PartPose.offsetAndRotation(0.0F, 2.8F, 0.0F, 0.25F, 0.0F, 0.0F));
        PartDefinition left_claw1 = left_knuckle1.addOrReplaceChild("left_claw1", CubeListBuilder.create()
                .texOffs(116, 95).addBox(-0.475F, 0.0F, -0.475F, 0.95F, 2.6F, 0.95F),
                PartPose.offsetAndRotation(0.0F, 2.2F, 0.0F, 0.35F, 0.0F, 0.0F));
        PartDefinition left_claw1t = left_claw1.addOrReplaceChild("left_claw1t", CubeListBuilder.create()
                .texOffs(120, 95).addBox(-0.285F, 0.0F, -0.285F, 0.57F, 2.34F, 0.57F),
                PartPose.offsetAndRotation(0.0F, 2.392F, 0.0F, 0.75F, 0.0F, 0.0F));
        PartDefinition left_finger2 = left_hand.addOrReplaceChild("left_finger2", CubeListBuilder.create()
                .texOffs(86, 90).addBox(-0.65F, 0.0F, -0.65F, 1.3F, 3.0F, 1.3F),
                PartPose.offsetAndRotation(1.7F, 2.8F, -1.2F, -0.55F, 0.0F, -0.22F));
        PartDefinition left_knuckle2 = left_finger2.addOrReplaceChild("left_knuckle2", CubeListBuilder.create()
                .texOffs(94, 90).addBox(-0.55F, 0.0F, -0.55F, 1.1F, 2.4F, 1.1F),
                PartPose.offsetAndRotation(0.0F, 2.8F, 0.0F, 0.25F, 0.0F, 0.0F));
        PartDefinition left_claw2 = left_knuckle2.addOrReplaceChild("left_claw2", CubeListBuilder.create()
                .texOffs(124, 95).addBox(-0.475F, 0.0F, -0.475F, 0.95F, 2.6F, 0.95F),
                PartPose.offsetAndRotation(0.0F, 2.2F, 0.0F, 0.35F, 0.0F, 0.0F));
        PartDefinition left_claw2t = left_claw2.addOrReplaceChild("left_claw2t", CubeListBuilder.create()
                .texOffs(128, 95).addBox(-0.285F, 0.0F, -0.285F, 0.57F, 2.34F, 0.57F),
                PartPose.offsetAndRotation(0.0F, 2.392F, 0.0F, 0.75F, 0.0F, 0.0F));
        PartDefinition left_thumb = left_hand.addOrReplaceChild("left_thumb", CubeListBuilder.create()
                .texOffs(102, 90).addBox(-0.65F, 0.0F, -0.65F, 1.3F, 2.8F, 1.3F),
                PartPose.offsetAndRotation(-2.2F, 0.8F, -0.4F, -0.45F, 0.0F, 0.8F));
        PartDefinition left_thumbclaw = left_thumb.addOrReplaceChild("left_thumbclaw", CubeListBuilder.create()
                .texOffs(132, 95).addBox(-0.45F, 0.0F, -0.45F, 0.9F, 2.4F, 0.9F),
                PartPose.offsetAndRotation(0.0F, 2.6F, 0.0F, 0.4F, 0.0F, 0.0F));
        PartDefinition left_thumbclawt = left_thumbclaw.addOrReplaceChild("left_thumbclawt", CubeListBuilder.create()
                .texOffs(136, 95).addBox(-0.27F, 0.0F, -0.27F, 0.54F, 2.16F, 0.54F),
                PartPose.offsetAndRotation(0.0F, 2.208F, 0.0F, 0.7F, 0.0F, 0.0F));
        PartDefinition left_wing = chest.addOrReplaceChild("left_wing", CubeListBuilder.create()
                .texOffs(96, 84).addBox(0.0F, -1.1F, -1.1F, 17.0F, 2.2F, 2.2F)
                .texOffs(34, 37).addBox(0.0F, 0.8F, 0.0F, 17.0F, 15.0F, 0.0F),
                PartPose.offsetAndRotation(3.5F, -8.5F, 4.5F, 0.0F, -0.55F, -0.7F));
        PartDefinition left_wing2 = left_wing.addOrReplaceChild("left_wing2", CubeListBuilder.create()
                .texOffs(140, 95).addBox(0.0F, -0.9F, -0.9F, 19.0F, 1.8F, 1.8F)
                .texOffs(136, 0).addBox(0.0F, 0.6F, 0.0F, 19.0F, 18.0F, 0.0F),
                PartPose.offsetAndRotation(16.5F, 0.0F, 0.0F, 0.0F, 0.5F, 1.05F));
        PartDefinition left_wingf0 = left_wing2.addOrReplaceChild("left_wingf0", CubeListBuilder.create()
                .texOffs(86, 103).addBox(0.0F, -0.5F, -0.5F, 25.0F, 1.0F, 1.0F)
                .texOffs(0, 20).addBox(0.0F, 0.3F, 0.0F, 25.0F, 17.0F, 0.0F),
                PartPose.offsetAndRotation(18.5F, 0.0F, 0.0F, 0.0F, 0.0F, -0.35F));
        PartDefinition left_wingf1 = left_wing2.addOrReplaceChild("left_wingf1", CubeListBuilder.create()
                .texOffs(138, 103).addBox(0.0F, -0.5F, -0.5F, 23.0F, 1.0F, 1.0F)
                .texOffs(192, 20).addBox(0.0F, 0.3F, 0.0F, 23.0F, 16.0F, 0.0F),
                PartPose.offsetAndRotation(18.5F, 0.0F, 0.1F, 0.0F, 0.0F, 0.45F));
        PartDefinition left_wingf2 = left_wing2.addOrReplaceChild("left_wingf2", CubeListBuilder.create()
                .texOffs(186, 103).addBox(0.0F, -0.5F, -0.5F, 18.0F, 1.0F, 1.0F)
                .texOffs(74, 52).addBox(0.0F, 0.3F, 0.0F, 18.0F, 13.0F, 0.0F),
                PartPose.offsetAndRotation(18.5F, 0.0F, 0.2F, 0.0F, 0.0F, 1.15F));
        PartDefinition left_wingclaw = left_wing2.addOrReplaceChild("left_wingclaw", CubeListBuilder.create()
                .texOffs(136, 84).addBox(-0.65F, 0.0F, -0.65F, 1.3F, 3.4F, 1.3F),
                PartPose.offsetAndRotation(18.5F, -1.0F, 0.0F, 2.6F, 0.0F, 0.0F));
        PartDefinition left_wingclawt = left_wingclaw.addOrReplaceChild("left_wingclawt", CubeListBuilder.create()
                .texOffs(110, 90).addBox(-0.39F, 0.0F, -0.39F, 0.78F, 3.06F, 0.78F),
                PartPose.offsetAndRotation(0.0F, 3.128F, 0.0F, 0.8F, 0.0F, 0.0F));
        PartDefinition left_leg = hips.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(72, 0).addBox(-2.8F, -2.5F, -3.5F, 5.6F, 13.0F, 7.0F),
                PartPose.offsetAndRotation(5.0F, 0.0F, 0.0F, -0.75F, 0.0F, -0.07F));
        PartDefinition left_shin = left_leg.addOrReplaceChild("left_shin", CubeListBuilder.create()
                .texOffs(50, 20).addBox(-1.9F, -1.0F, -2.2F, 3.8F, 11.5F, 4.4F)
                .texOffs(114, 90).addBox(-0.5F, -1.5F, -3.4F, 1.0F, 3.0F, 1.6F),
                PartPose.offsetAndRotation(0.0F, 9.5F, -0.5F, 1.5F, 0.0F, 0.0F));
        PartDefinition left_meta = left_shin.addOrReplaceChild("left_meta", CubeListBuilder.create()
                .texOffs(110, 52).addBox(-1.4F, -0.5F, -1.7F, 2.8F, 8.5F, 3.4F)
                .texOffs(120, 90).addBox(-0.4F, -0.5F, 1.4F, 0.8F, 2.4F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 10.0F, 0.0F, -1.25F, 0.0F, 0.0F));
        PartDefinition left_paw = left_meta.addOrReplaceChild("left_paw", CubeListBuilder.create()
                .texOffs(210, 65).addBox(-3.0F, -1.0F, -3.4F, 6.0F, 3.0F, 5.6F),
                PartPose.offsetAndRotation(0.0F, 7.8F, 0.0F, 0.5F, 0.0F, 0.0F));
        PartDefinition left_toe0 = left_paw.addOrReplaceChild("left_toe0", CubeListBuilder.create()
                .texOffs(166, 76).addBox(-1.05F, -1.1F, -3.6F, 2.1F, 2.3F, 3.8F),
                PartPose.offsetAndRotation(-2.2F, 0.6F, -2.8F, 0.0F, 0.3F, 0.0F));
        PartDefinition left_toeclaw0 = left_toe0.addOrReplaceChild("left_toeclaw0", CubeListBuilder.create()
                .texOffs(126, 90).addBox(-0.6F, -0.6F, -2.6F, 1.2F, 1.2F, 2.6F),
                PartPose.offsetAndRotation(0.0F, -0.2F, -3.4F, 0.1F, 0.0F, 0.0F));
        PartDefinition left_toeclaw0t = left_toeclaw0.addOrReplaceChild("left_toeclaw0t", CubeListBuilder.create()
                .texOffs(182, 95).addBox(-0.36F, -0.36F, -2.21F, 0.72F, 0.72F, 2.21F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -2.392F, 0.7F, 0.0F, 0.0F));
        PartDefinition left_toe1 = left_paw.addOrReplaceChild("left_toe1", CubeListBuilder.create()
                .texOffs(180, 76).addBox(-1.05F, -1.1F, -3.6F, 2.1F, 2.3F, 3.8F),
                PartPose.offsetAndRotation(0.0F, 0.6F, -2.8F, 0.0F, 0.0F, 0.0F));
        PartDefinition left_toeclaw1 = left_toe1.addOrReplaceChild("left_toeclaw1", CubeListBuilder.create()
                .texOffs(136, 90).addBox(-0.6F, -0.6F, -2.6F, 1.2F, 1.2F, 2.6F),
                PartPose.offsetAndRotation(0.0F, -0.2F, -3.4F, 0.1F, 0.0F, 0.0F));
        PartDefinition left_toeclaw1t = left_toeclaw1.addOrReplaceChild("left_toeclaw1t", CubeListBuilder.create()
                .texOffs(190, 95).addBox(-0.36F, -0.36F, -2.21F, 0.72F, 0.72F, 2.21F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -2.392F, 0.7F, 0.0F, 0.0F));
        PartDefinition left_toe2 = left_paw.addOrReplaceChild("left_toe2", CubeListBuilder.create()
                .texOffs(194, 76).addBox(-1.05F, -1.1F, -3.6F, 2.1F, 2.3F, 3.8F),
                PartPose.offsetAndRotation(2.2F, 0.6F, -2.8F, 0.0F, -0.3F, 0.0F));
        PartDefinition left_toeclaw2 = left_toe2.addOrReplaceChild("left_toeclaw2", CubeListBuilder.create()
                .texOffs(146, 90).addBox(-0.6F, -0.6F, -2.6F, 1.2F, 1.2F, 2.6F),
                PartPose.offsetAndRotation(0.0F, -0.2F, -3.4F, 0.1F, 0.0F, 0.0F));
        PartDefinition left_toeclaw2t = left_toeclaw2.addOrReplaceChild("left_toeclaw2t", CubeListBuilder.create()
                .texOffs(198, 95).addBox(-0.36F, -0.36F, -2.21F, 0.72F, 0.72F, 2.21F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -2.392F, 0.7F, 0.0F, 0.0F));
        PartDefinition left_dew = left_paw.addOrReplaceChild("left_dew", CubeListBuilder.create()
                .texOffs(206, 95).addBox(-0.6F, -0.6F, -2.0F, 1.2F, 1.2F, 2.0F),
                PartPose.offsetAndRotation(-2.6F, -0.4F, 1.2F, 0.0F, 2.4F, 0.0F));
        PartDefinition left_dewclaw = left_dew.addOrReplaceChild("left_dewclaw", CubeListBuilder.create()
                .texOffs(184, 99).addBox(-0.4F, -0.4F, -1.8F, 0.8F, 0.8F, 1.8F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -1.8F, 0.25F, 0.0F, 0.0F));
        PartDefinition left_dewclawt = left_dewclaw.addOrReplaceChild("left_dewclawt", CubeListBuilder.create()
                .texOffs(190, 99).addBox(-0.24F, -0.24F, -1.53F, 0.48F, 0.48F, 1.53F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -1.656F, 0.7F, 0.0F, 0.0F));
        PartDefinition tail0 = hips.addOrReplaceChild("tail0", CubeListBuilder.create()
                .texOffs(196, 37).addBox(-3.5F, -3.5F, -0.4F, 7.0F, 7.0F, 6.4F)
                .texOffs(156, 90).addBox(-0.35F, -5.3F, 1.6F, 0.7F, 2.2F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -1.0F, 4.0F, -0.42F, 0.0F, 0.0F));
        PartDefinition tail1 = tail0.addOrReplaceChild("tail1", CubeListBuilder.create()
                .texOffs(224, 37).addBox(-3.14F, -3.14F, -0.4F, 6.28F, 6.28F, 6.4F)
                .texOffs(162, 90).addBox(-0.35F, -4.84F, 1.6F, 0.7F, 2.08F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 5.6F, -0.12F, 0.0F, 0.0F));
        PartDefinition tail2 = tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                .texOffs(124, 52).addBox(-2.78F, -2.78F, -0.4F, 5.56F, 5.56F, 6.4F)
                .texOffs(214, 95).addBox(-0.35F, -4.38F, 1.6F, 0.7F, 1.96F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 5.6F, 0.0F, 0.0F, 0.0F));
        PartDefinition tail3 = tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                .texOffs(206, 52).addBox(-2.42F, -2.42F, -0.4F, 4.84F, 4.84F, 6.4F)
                .texOffs(220, 95).addBox(-0.35F, -3.92F, 1.6F, 0.7F, 1.84F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 5.6F, 0.06F, 0.0F, 0.0F));
        PartDefinition tail4 = tail3.addOrReplaceChild("tail4", CubeListBuilder.create()
                .texOffs(230, 52).addBox(-2.06F, -2.06F, -0.4F, 4.12F, 4.12F, 6.4F)
                .texOffs(226, 95).addBox(-0.35F, -3.46F, 1.6F, 0.7F, 1.72F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 5.6F, 0.1F, 0.0F, 0.0F));
        PartDefinition tail5 = tail4.addOrReplaceChild("tail5", CubeListBuilder.create()
                .texOffs(34, 65).addBox(-1.7F, -1.7F, -0.4F, 3.4F, 3.4F, 6.4F)
                .texOffs(232, 95).addBox(-0.35F, -3.0F, 1.6F, 0.7F, 1.6F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 5.6F, 0.12F, 0.0F, 0.0F));
        PartDefinition tail6 = tail5.addOrReplaceChild("tail6", CubeListBuilder.create()
                .texOffs(140, 65).addBox(-1.34F, -1.34F, -0.4F, 2.68F, 2.68F, 6.4F)
                .texOffs(238, 95).addBox(-0.35F, -2.54F, 1.6F, 0.7F, 1.48F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 5.6F, 0.14F, 0.0F, 0.0F));
        PartDefinition tail7 = tail6.addOrReplaceChild("tail7", CubeListBuilder.create()
                .texOffs(234, 65).addBox(-0.98F, -0.98F, -0.4F, 1.96F, 1.96F, 6.4F)
                .texOffs(0, 99).addBox(-2.8F, -0.5F, 4.5F, 5.6F, 1.0F, 2.4F)
                .texOffs(18, 99).addBox(-1.6F, -0.5F, 6.9F, 3.2F, 1.0F, 3.0F)
                .texOffs(32, 99).addBox(-0.5F, -0.5F, 9.9F, 1.0F, 1.0F, 2.6F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 5.6F, 0.16F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 256, 256).bakeRoot();
    }
}
