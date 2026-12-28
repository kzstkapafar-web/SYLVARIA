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
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 35).addBox(-4.0F, -7.0F, -2.5F, 8.0F, 8.0F, 5.0F)
                .texOffs(92, 0).addBox(-7.0F, -16.0F, -4.0F, 14.0F, 9.0F, 8.0F)
                .texOffs(118, 89).addBox(-6.0F, -13.5F, -4.8F, 5.0F, 1.2F, 1.0F)
                .texOffs(130, 89).addBox(1.0F, -13.5F, -4.8F, 5.0F, 1.2F, 1.0F)
                .texOffs(142, 89).addBox(-5.0F, -11.0F, -4.8F, 4.0F, 1.2F, 1.0F)
                .texOffs(0, 93).addBox(1.0F, -11.0F, -4.8F, 4.0F, 1.2F, 1.0F)
                .texOffs(88, 48).addBox(-1.0F, -15.0F, -5.0F, 2.0F, 9.0F, 1.0F)
                .texOffs(6, 84).addBox(-1.5F, -13.0F, -5.6F, 3.0F, 3.0F, 1.0F)
                .texOffs(56, 78).addBox(-1.0F, -15.0F, 3.6F, 2.0F, 2.0F, 3.0F)
                .texOffs(66, 78).addBox(-1.0F, -11.5F, 3.6F, 2.0F, 2.0F, 3.0F)
                .texOffs(76, 78).addBox(-1.0F, -8.0F, 3.6F, 2.0F, 2.0F, 3.0F)
                .texOffs(86, 78).addBox(-1.0F, -4.5F, 3.6F, 2.0F, 2.0F, 3.0F)
                .texOffs(96, 78).addBox(-1.0F, -1.0F, 3.6F, 2.0F, 2.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 7.0F, 0.0F, 0.22F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 19).addBox(-4.5F, -8.0F, -5.0F, 9.0F, 8.0F, 8.0F)
                .texOffs(112, 70).addBox(-4.6F, -8.2F, -5.8F, 9.2F, 4.0F, 1.2F)
                .texOffs(10, 93).addBox(-3.6F, -4.6F, -5.3F, 2.4F, 1.6F, 0.5F)
                .texOffs(18, 93).addBox(1.2F, -4.6F, -5.3F, 2.4F, 1.6F, 0.5F)
                .texOffs(14, 84).addBox(-3.5F, -2.0F, -5.6F, 1.0F, 2.6F, 1.0F)
                .texOffs(26, 93).addBox(-1.6F, -2.0F, -5.6F, 0.8F, 1.4F, 1.0F)
                .texOffs(30, 93).addBox(0.8F, -2.0F, -5.6F, 0.8F, 1.4F, 1.0F)
                .texOffs(18, 84).addBox(2.5F, -2.0F, -5.6F, 1.0F, 2.6F, 1.0F)
                .texOffs(72, 70).addBox(-0.5F, -12.0F, -1.0F, 1.0F, 4.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -16.0F, -3.0F, -0.22F, 0.0F, 0.0F));
        PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(20, 60).addBox(-3.5F, 0.0F, -6.4F, 7.0F, 2.2F, 6.0F)
                .texOffs(34, 93).addBox(-3.2F, -1.6F, -6.2F, 1.0F, 1.8F, 1.0F)
                .texOffs(38, 93).addBox(2.2F, -1.6F, -6.2F, 1.0F, 1.8F, 1.0F)
                .texOffs(76, 93).addBox(-1.4F, -0.9F, -6.2F, 0.8F, 1.0F, 1.0F)
                .texOffs(80, 93).addBox(0.6F, -0.9F, -6.2F, 0.8F, 1.0F, 1.0F)
                .texOffs(106, 78).addBox(-2.6F, -0.3F, -5.0F, 5.2F, 0.4F, 4.0F),
                PartPose.offsetAndRotation(0.0F, -1.0F, 1.0F, 0.18F, 0.0F, 0.0F));
        PartDefinition right_horn = head.addOrReplaceChild("right_horn", CubeListBuilder.create()
                .texOffs(94, 48).addBox(-6.0F, -2.2F, -2.2F, 6.0F, 4.4F, 4.4F),
                PartPose.offsetAndRotation(-3.5F, -7.0F, 0.0F, 0.0F, 0.0F, 0.5F));
        PartDefinition right_horn2 = right_horn.addOrReplaceChild("right_horn2", CubeListBuilder.create()
                .texOffs(0, 70).addBox(-6.0F, -1.7F, -1.7F, 6.0F, 3.4F, 3.4F),
                PartPose.offsetAndRotation(-5.6F, 0.0F, 0.0F, 0.0F, -0.25F, 0.75F));
        PartDefinition right_horn3 = right_horn2.addOrReplaceChild("right_horn3", CubeListBuilder.create()
                .texOffs(136, 70).addBox(-5.0F, -1.1F, -1.1F, 5.0F, 2.2F, 2.2F)
                .texOffs(22, 84).addBox(-8.6F, -0.6F, -0.6F, 4.0F, 1.2F, 1.2F),
                PartPose.offsetAndRotation(-5.6F, 0.0F, 0.0F, 0.0F, -0.5F, 0.6F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-2.5F, -2.5F, -3.0F, 5.0F, 13.0F, 6.0F)
                .texOffs(26, 35).addBox(-3.5F, -4.0F, -3.8F, 7.0F, 5.0F, 7.6F)
                .texOffs(34, 84).addBox(-6.6F, -5.0F, -1.0F, 4.0F, 2.0F, 2.0F)
                .texOffs(46, 84).addBox(-5.2F, -2.4F, -0.8F, 3.0F, 1.6F, 1.6F),
                PartPose.offsetAndRotation(-8.5F, -13.5F, 0.0F, -0.12F, 0.0F, 0.22F));
        PartDefinition right_forearm = right_arm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                .texOffs(44, 0).addBox(-2.8F, 0.0F, -3.0F, 5.6F, 12.0F, 6.0F)
                .texOffs(0, 48).addBox(-3.2F, 8.5F, -3.4F, 6.4F, 4.5F, 6.8F)
                .texOffs(42, 93).addBox(-6.4F, 2.0F, -0.5F, 4.0F, 1.2F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 10.0F, 0.0F, -0.45F, 0.0F, -0.1F));
        PartDefinition right_claws = right_forearm.addOrReplaceChild("right_claws", CubeListBuilder.create()
                .texOffs(152, 70).addBox(-2.6F, -0.5F, -3.0F, 1.2F, 3.5F, 1.4F)
                .texOffs(126, 78).addBox(-2.5F, 2.6F, -3.6F, 1.0F, 4.0F, 1.0F)
                .texOffs(0, 78).addBox(-0.6F, -0.5F, -3.0F, 1.2F, 3.5F, 1.4F)
                .texOffs(130, 78).addBox(-0.5F, 2.6F, -3.6F, 1.0F, 4.0F, 1.0F)
                .texOffs(8, 78).addBox(1.4F, -0.5F, -3.0F, 1.2F, 3.5F, 1.4F)
                .texOffs(134, 78).addBox(1.5F, 2.6F, -3.6F, 1.0F, 4.0F, 1.0F)
                .texOffs(80, 70).addBox(2.6F, -2.0F, -0.5F, 1.2F, 4.5F, 1.2F),
                PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, -0.35F, 0.0F, 0.0F));
        PartDefinition right_wing = body.addOrReplaceChild("right_wing", CubeListBuilder.create()
                .texOffs(56, 84).addBox(-15.0F, -1.0F, -0.8F, 15.0F, 2.0F, 1.6F)
                .texOffs(56, 35).addBox(-14.5F, 1.0F, 0.0F, 14.0F, 13.0F, 0.0F)
                .texOffs(88, 70).addBox(-15.2F, -5.0F, -0.6F, 1.2F, 5.0F, 1.2F),
                PartPose.offsetAndRotation(-3.5F, -13.0F, 4.0F, 0.0F, 0.45F, 0.42F));
        PartDefinition right_wingtip = right_wing.addOrReplaceChild("right_wingtip", CubeListBuilder.create()
                .texOffs(90, 84).addBox(-17.0F, -0.7F, -0.6F, 17.0F, 1.4F, 1.2F)
                .texOffs(34, 19).addBox(-16.0F, 0.5F, 0.0F, 16.0F, 16.0F, 0.0F),
                PartPose.offsetAndRotation(-14.5F, 0.0F, 0.0F, 0.0F, -0.5F, -0.55F));
        PartDefinition right_leg = root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(66, 19).addBox(-2.8F, -1.0F, -3.0F, 5.6F, 10.0F, 6.0F),
                PartPose.offsetAndRotation(-4.0F, 8.0F, 0.0F, -0.55F, 0.0F, 0.06F));
        PartDefinition right_shin = right_leg.addOrReplaceChild("right_shin", CubeListBuilder.create()
                .texOffs(28, 48).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 8.0F, 4.0F)
                .texOffs(138, 78).addBox(-0.5F, -1.0F, 1.8F, 1.0F, 3.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 8.5F, -0.5F, 1.15F, 0.0F, 0.0F));
        PartDefinition right_hoof = right_shin.addOrReplaceChild("right_hoof", CubeListBuilder.create()
                .texOffs(46, 60).addBox(-2.0F, -0.5F, -1.8F, 4.0F, 4.5F, 3.6F)
                .texOffs(62, 60).addBox(-2.6F, 3.6F, -4.0F, 5.2F, 2.4F, 6.0F),
                PartPose.offsetAndRotation(0.0F, 7.5F, 0.0F, -0.6F, 0.0F, 0.0F));
        PartDefinition left_horn = head.addOrReplaceChild("left_horn", CubeListBuilder.create()
                .texOffs(116, 48).addBox(0.0F, -2.2F, -2.2F, 6.0F, 4.4F, 4.4F),
                PartPose.offsetAndRotation(3.5F, -7.0F, 0.0F, 0.0F, 0.0F, -0.5F));
        PartDefinition left_horn2 = left_horn.addOrReplaceChild("left_horn2", CubeListBuilder.create()
                .texOffs(20, 70).addBox(0.0F, -1.7F, -1.7F, 6.0F, 3.4F, 3.4F),
                PartPose.offsetAndRotation(5.6F, 0.0F, 0.0F, 0.0F, 0.25F, -0.75F));
        PartDefinition left_horn3 = left_horn2.addOrReplaceChild("left_horn3", CubeListBuilder.create()
                .texOffs(16, 78).addBox(0.0F, -1.1F, -1.1F, 5.0F, 2.2F, 2.2F)
                .texOffs(128, 84).addBox(4.6F, -0.6F, -0.6F, 4.0F, 1.2F, 1.2F),
                PartPose.offsetAndRotation(5.6F, 0.0F, 0.0F, 0.0F, 0.5F, -0.6F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(22, 0).addBox(-2.5F, -2.5F, -3.0F, 5.0F, 13.0F, 6.0F)
                .texOffs(84, 35).addBox(-3.5F, -4.0F, -3.8F, 7.0F, 5.0F, 7.6F)
                .texOffs(140, 84).addBox(2.6F, -5.0F, -1.0F, 4.0F, 2.0F, 2.0F)
                .texOffs(0, 89).addBox(2.2F, -2.4F, -0.8F, 3.0F, 1.6F, 1.6F),
                PartPose.offsetAndRotation(8.5F, -13.5F, 0.0F, -0.12F, 0.0F, -0.22F));
        PartDefinition left_forearm = left_arm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                .texOffs(68, 0).addBox(-2.8F, 0.0F, -3.0F, 5.6F, 12.0F, 6.0F)
                .texOffs(44, 48).addBox(-3.2F, 8.5F, -3.4F, 6.4F, 4.5F, 6.8F)
                .texOffs(52, 93).addBox(2.4F, 2.0F, -0.5F, 4.0F, 1.2F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 10.0F, 0.0F, -0.45F, 0.0F, 0.1F));
        PartDefinition left_claws = left_forearm.addOrReplaceChild("left_claws", CubeListBuilder.create()
                .texOffs(32, 78).addBox(-2.6F, -0.5F, -3.0F, 1.2F, 3.5F, 1.4F)
                .texOffs(144, 78).addBox(-2.5F, 2.6F, -3.6F, 1.0F, 4.0F, 1.0F)
                .texOffs(40, 78).addBox(-0.6F, -0.5F, -3.0F, 1.2F, 3.5F, 1.4F)
                .texOffs(148, 78).addBox(-0.5F, 2.6F, -3.6F, 1.0F, 4.0F, 1.0F)
                .texOffs(48, 78).addBox(1.4F, -0.5F, -3.0F, 1.2F, 3.5F, 1.4F)
                .texOffs(152, 78).addBox(1.5F, 2.6F, -3.6F, 1.0F, 4.0F, 1.0F)
                .texOffs(96, 70).addBox(-3.8F, -2.0F, -0.5F, 1.2F, 4.5F, 1.2F),
                PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, -0.35F, 0.0F, 0.0F));
        PartDefinition left_wing = body.addOrReplaceChild("left_wing", CubeListBuilder.create()
                .texOffs(10, 89).addBox(0.0F, -1.0F, -0.8F, 15.0F, 2.0F, 1.6F)
                .texOffs(114, 35).addBox(0.5F, 1.0F, 0.0F, 14.0F, 13.0F, 0.0F)
                .texOffs(104, 70).addBox(14.0F, -5.0F, -0.6F, 1.2F, 5.0F, 1.2F),
                PartPose.offsetAndRotation(3.5F, -13.0F, 4.0F, 0.0F, -0.45F, -0.42F));
        PartDefinition left_wingtip = left_wing.addOrReplaceChild("left_wingtip", CubeListBuilder.create()
                .texOffs(44, 89).addBox(0.0F, -0.7F, -0.6F, 17.0F, 1.4F, 1.2F)
                .texOffs(90, 19).addBox(0.0F, 0.5F, 0.0F, 16.0F, 16.0F, 0.0F),
                PartPose.offsetAndRotation(14.5F, 0.0F, 0.0F, 0.0F, 0.5F, 0.55F));
        PartDefinition left_leg = root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(122, 19).addBox(-2.8F, -1.0F, -3.0F, 5.6F, 10.0F, 6.0F),
                PartPose.offsetAndRotation(4.0F, 8.0F, 0.0F, -0.55F, 0.0F, -0.06F));
        PartDefinition left_shin = left_leg.addOrReplaceChild("left_shin", CubeListBuilder.create()
                .texOffs(72, 48).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 8.0F, 4.0F)
                .texOffs(0, 84).addBox(-0.5F, -1.0F, 1.8F, 1.0F, 3.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 8.5F, -0.5F, 1.15F, 0.0F, 0.0F));
        PartDefinition left_hoof = left_shin.addOrReplaceChild("left_hoof", CubeListBuilder.create()
                .texOffs(86, 60).addBox(-2.0F, -0.5F, -1.8F, 4.0F, 4.5F, 3.6F)
                .texOffs(102, 60).addBox(-2.6F, 3.6F, -4.0F, 5.2F, 2.4F, 6.0F),
                PartPose.offsetAndRotation(0.0F, 7.5F, 0.0F, -0.6F, 0.0F, 0.0F));
        PartDefinition tail0 = body.addOrReplaceChild("tail0", CubeListBuilder.create()
                .texOffs(138, 48).addBox(-1.8F, -1.8F, 0.0F, 3.6F, 3.6F, 6.0F)
                .texOffs(82, 89).addBox(-0.3F, -3.2F, 2.0F, 0.6F, 1.6F, 1.6F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 2.6F, -0.75F, 0.0F, 0.0F));
        PartDefinition tail1 = tail0.addOrReplaceChild("tail1", CubeListBuilder.create()
                .texOffs(0, 60).addBox(-1.525F, -1.525F, 0.0F, 3.05F, 3.05F, 6.0F)
                .texOffs(88, 89).addBox(-0.3F, -2.925F, 2.0F, 0.6F, 1.6F, 1.6F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 5.4F, 0.24F, 0.0F, 0.0F));
        PartDefinition tail2 = tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                .texOffs(126, 60).addBox(-1.25F, -1.25F, 0.0F, 2.5F, 2.5F, 6.0F)
                .texOffs(94, 89).addBox(-0.3F, -2.65F, 2.0F, 0.6F, 1.6F, 1.6F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 5.4F, 0.31F, 0.0F, 0.0F));
        PartDefinition tail3 = tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                .texOffs(40, 70).addBox(-0.975F, -0.975F, 0.0F, 1.95F, 1.95F, 6.0F)
                .texOffs(100, 89).addBox(-0.3F, -2.375F, 2.0F, 0.6F, 1.6F, 1.6F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 5.4F, 0.38F, 0.0F, 0.0F));
        PartDefinition tail4 = tail3.addOrReplaceChild("tail4", CubeListBuilder.create()
                .texOffs(56, 70).addBox(-0.7F, -0.7F, 0.0F, 1.4F, 1.4F, 6.0F)
                .texOffs(62, 93).addBox(-2.4F, -0.4F, 5.0F, 4.8F, 0.8F, 2.0F)
                .texOffs(106, 89).addBox(-1.2F, -0.4F, 7.0F, 2.4F, 0.8F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 5.4F, 0.45F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 160, 160).bakeRoot();
    }
}
