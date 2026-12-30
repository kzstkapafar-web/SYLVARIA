package net.sylvariamod.client.model;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;

/**
 * Объёмные модели брони: рога, наплечники, шипы и самоцветы поверх обычной формы.
 * ФАЙЛ СГЕНЕРИРОВАН tools/gear.py - правьте геометрию там.
 */
public final class SylvariaArmorModels {

    private static final Map<String, HumanoidModel<LivingEntity>> CACHE = new HashMap<>();

    private SylvariaArmorModels() {
    }

    /** key: набор и слот, например cursed_helmet. */
    public static HumanoidModel<LivingEntity> get(String key) {
        return CACHE.computeIfAbsent(key, SylvariaArmorModels::build);
    }

    private static HumanoidModel<LivingEntity> build(String key) {
        MeshDefinition mesh = HumanoidModel.createMesh(new CubeDeformation(1.0F), 0.0F);
        PartDefinition root = mesh.getRoot();
        switch (key) {
            case "umbrite_helmet" -> umbriteHelmet(root);
            case "umbrite_chestplate" -> umbriteChestplate(root);
            case "umbrite_boots" -> umbriteBoots(root);
            case "cursed_helmet" -> cursedHelmet(root);
            case "cursed_chestplate" -> cursedChestplate(root);
            case "cursed_boots" -> cursedBoots(root);
            default -> {
            }
        }
        return new HumanoidModel<>(LayerDefinition.create(mesh, 128, 128).bakeRoot());
    }

    private static void add(PartDefinition root, String part, String name, int u, int v,
                            float x, float y, float z, float w, float h, float d,
                            float px, float py, float pz, float rx, float ry, float rz) {
        root.getChild(part).addOrReplaceChild(name, CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, w, h, d),
                PartPose.offsetAndRotation(px, py, pz, rx, ry, rz));
    }

    private static void umbriteHelmet(PartDefinition root) {
        add(root, "head", "x0", 0, 32, -4.0F, -1.5F, -1.5F, 4.0F, 3.0F, 3.0F,
                -4.4F, -6.0F, 0.0F, 0.0F, 0.0F, 0.35F);
        add(root, "head", "x1", 14, 32, -4.0F, -1.0F, -1.0F, 4.0F, 2.0F, 2.0F,
                -7.8F, -7.2F, 0.0F, 0.0F, 0.0F, 1.0F);
        add(root, "head", "x6", 112, 32, 0.0F, -1.5F, -1.5F, 4.0F, 3.0F, 3.0F,
                4.4F, -6.0F, 0.0F, 0.0F, 0.0F, -0.35F);
        add(root, "head", "x7", 0, 43, 0.0F, -1.0F, -1.0F, 4.0F, 2.0F, 2.0F,
                7.8F, -7.2F, 0.0F, 0.0F, 0.0F, -1.0F);
        add(root, "head", "x12", 98, 43, -1.5F, -7.6F, -5.8F, 3.0F, 3.0F, 1.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "head", "x13", 106, 43, -0.5F, -13.0F, -4.8F, 1.0F, 4.0F, 1.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
    }

    private static void umbriteChestplate(PartDefinition root) {
        add(root, "right_arm", "x2", 26, 32, -5.2F, -4.6F, -3.5F, 7.0F, 4.0F, 7.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.12F);
        add(root, "right_arm", "x3", 54, 32, -5.8F, -1.2F, -3.2F, 5.0F, 2.0F, 6.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.2F);
        add(root, "left_arm", "x8", 12, 43, -1.8F, -4.6F, -3.5F, 7.0F, 4.0F, 7.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.12F);
        add(root, "left_arm", "x9", 40, 43, 0.8F, -1.2F, -3.2F, 5.0F, 2.0F, 6.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.2F);
        add(root, "body", "x14", 110, 43, -2.0F, 2.4F, -4.2F, 4.0F, 4.0F, 1.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "body", "x15", 0, 54, -3.0F, -0.8F, -3.6F, 6.0F, 2.0F, 1.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
    }

    private static void umbriteBoots(PartDefinition root) {
        add(root, "right_leg", "x4", 76, 32, -3.0F, 6.2F, -3.0F, 6.0F, 2.0F, 6.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "right_leg", "x5", 100, 32, -2.0F, 10.0F, -4.4F, 4.0F, 3.0F, 2.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "left_leg", "x10", 62, 43, -3.0F, 6.2F, -3.0F, 6.0F, 2.0F, 6.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "left_leg", "x11", 86, 43, -2.0F, 10.0F, -4.4F, 4.0F, 3.0F, 2.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
    }

    private static void cursedHelmet(PartDefinition root) {
        add(root, "head", "x0", 0, 32, -4.0F, -8.0F, -6.0F, 8.0F, 3.0F, 1.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "head", "x1", 18, 32, -4.0F, -5.0F, -6.0F, 1.6F, 3.0F, 1.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "head", "x2", 24, 32, 2.4F, -5.0F, -6.0F, 1.6F, 3.0F, 1.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "head", "x3", 30, 32, -0.6F, -5.0F, -6.0F, 1.2F, 3.0F, 1.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "head", "x4", 36, 32, -3.0F, -2.0F, -6.0F, 6.0F, 1.0F, 1.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "head", "x5", 50, 32, -3.0F, -1.1F, -5.9F, 0.8F, 2.6F, 0.8F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "head", "x6", 54, 32, -1.6F, -1.1F, -5.9F, 0.8F, 1.4F, 0.8F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "head", "x7", 58, 32, 0.8F, -1.1F, -5.9F, 0.8F, 1.4F, 0.8F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "head", "x8", 62, 32, 2.2F, -1.1F, -5.9F, 0.8F, 2.6F, 0.8F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "head", "x9", 66, 32, -2.4F, -4.4F, -5.4F, 1.6F, 1.4F, 0.4F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "head", "x10", 72, 32, 0.8F, -4.4F, -5.4F, 1.6F, 1.4F, 0.4F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "head", "x11", 78, 32, -3.5F, -12.0F, -3.0F, 1.0F, 3.0F, 1.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "head", "x12", 82, 32, -1.8F, -11.0F, -3.0F, 1.0F, 2.0F, 1.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "head", "x13", 86, 32, -0.5F, -14.0F, -3.0F, 1.0F, 5.0F, 1.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "head", "x14", 90, 32, 0.8F, -11.0F, -3.0F, 1.0F, 2.0F, 1.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "head", "x15", 94, 32, 2.5F, -12.0F, -3.0F, 1.0F, 3.0F, 1.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "head", "x16", 98, 32, -4.0F, -2.0F, -2.0F, 4.0F, 4.0F, 4.0F,
                -3.4F, -7.0F, 0.0F, 0.0F, 0.0F, 0.45F);
        add(root, "head", "x17", 114, 32, -4.0F, -1.6F, -1.6F, 4.0F, 3.0F, 3.0F,
                -6.6F, -8.8F, 0.0F, 0.0F, -0.2F, 1.05F);
        add(root, "head", "x18", 0, 40, -1.2F, -5.0F, -1.2F, 2.4F, 5.0F, 2.4F,
                -8.4F, -11.8F, -0.4F, 0.2F, 0.0F, -0.12F);
        add(root, "head", "x19", 12, 40, -0.8F, -4.0F, -0.8F, 1.6F, 4.0F, 1.6F,
                -7.8F, -16.4F, -1.2F, 0.55F, 0.0F, 0.55F);
        add(root, "head", "x20", 20, 40, -0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F,
                -6.0F, -19.2F, -3.0F, 0.95F, 0.0F, 0.7F);
        add(root, "head", "x46", 0, 61, 0.0F, -2.0F, -2.0F, 4.0F, 4.0F, 4.0F,
                3.4F, -7.0F, 0.0F, 0.0F, 0.0F, -0.45F);
        add(root, "head", "x47", 16, 61, 0.0F, -1.6F, -1.6F, 4.0F, 3.0F, 3.0F,
                6.6F, -8.8F, 0.0F, 0.0F, 0.2F, -1.05F);
        add(root, "head", "x48", 30, 61, -1.2F, -5.0F, -1.2F, 2.4F, 5.0F, 2.4F,
                8.4F, -11.8F, -0.4F, 0.2F, 0.0F, 0.12F);
        add(root, "head", "x49", 42, 61, -0.8F, -4.0F, -0.8F, 1.6F, 4.0F, 1.6F,
                7.8F, -16.4F, -1.2F, 0.55F, 0.0F, -0.55F);
        add(root, "head", "x50", 50, 61, -0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F,
                6.0F, -19.2F, -3.0F, 0.95F, 0.0F, -0.7F);
    }

    private static void cursedChestplate(PartDefinition root) {
        add(root, "right_arm", "x21", 24, 40, -5.4F, -4.4F, -3.6F, 7.0F, 4.0F, 7.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.14F);
        add(root, "right_arm", "x22", 52, 40, -4.2F, -3.8F, -4.8F, 4.0F, 3.0F, 1.4F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.14F);
        add(root, "right_arm", "x23", 64, 40, -1.8F, -3.1F, -5.2F, 1.0F, 1.0F, 0.6F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.14F);
        add(root, "right_arm", "x24", 68, 40, -3.6F, -3.1F, -5.2F, 1.0F, 1.0F, 0.6F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.14F);
        add(root, "right_arm", "x25", 72, 40, -0.8F, -6.0F, -0.8F, 1.6F, 6.0F, 1.6F,
                -3.0F, -4.4F, -1.0F, 0.0F, 0.0F, -0.35F);
        add(root, "right_arm", "x26", 80, 40, -0.8F, -4.0F, -0.8F, 1.6F, 4.0F, 1.6F,
                -5.4F, -4.4F, 0.0F, 0.0F, 0.0F, -0.75F);
        add(root, "right_arm", "x27", 88, 40, -0.8F, -3.0F, -0.8F, 1.6F, 3.0F, 1.6F,
                -1.4F, -4.4F, 1.0F, 0.0F, 0.0F, -0.1F);
        add(root, "right_arm", "x28", 96, 40, -3.6F, 7.0F, -3.8F, 6.2F, 4.2F, 7.6F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "right_arm", "x29", 0, 53, -0.65F, 0.0F, -0.65F, 1.3F, 2.6F, 1.3F,
                1.6F, 10.6F, -3.0F, -0.95F, 0.0F, 0.0F);
        add(root, "right_arm", "x30", 8, 53, -0.5F, 0.0F, -0.5F, 1.0F, 2.4F, 1.0F,
                1.6F, 11.961F, -4.903F, -0.35F, 0.0F, 0.0F);
        add(root, "right_arm", "x31", 12, 53, -0.3F, 0.0F, -0.3F, 0.6F, 2.2F, 0.6F,
                1.6F, 13.99F, -5.644F, 0.55F, 0.0F, 0.0F);
        add(root, "right_arm", "x32", 16, 53, -0.65F, 0.0F, -0.65F, 1.3F, 2.6F, 1.3F,
                -0.4F, 10.6F, -3.0F, -0.95F, 0.0F, 0.0F);
        add(root, "right_arm", "x33", 24, 53, -0.5F, 0.0F, -0.5F, 1.0F, 2.4F, 1.0F,
                -0.4F, 11.961F, -4.903F, -0.35F, 0.0F, 0.0F);
        add(root, "right_arm", "x34", 28, 53, -0.3F, 0.0F, -0.3F, 0.6F, 2.2F, 0.6F,
                -0.4F, 13.99F, -5.644F, 0.55F, 0.0F, 0.0F);
        add(root, "right_arm", "x35", 32, 53, -0.65F, 0.0F, -0.65F, 1.3F, 2.6F, 1.3F,
                -2.4F, 10.6F, -3.0F, -0.95F, 0.0F, 0.0F);
        add(root, "right_arm", "x36", 40, 53, -0.5F, 0.0F, -0.5F, 1.0F, 2.4F, 1.0F,
                -2.4F, 11.961F, -4.903F, -0.35F, 0.0F, 0.0F);
        add(root, "right_arm", "x37", 44, 53, -0.3F, 0.0F, -0.3F, 0.6F, 2.2F, 0.6F,
                -2.4F, 13.99F, -5.644F, 0.55F, 0.0F, 0.0F);
        add(root, "right_arm", "x38", 48, 53, -0.55F, 0.0F, -0.55F, 1.1F, 2.4F, 1.1F,
                1.2F, 9.4F, -3.6F, -1.1F, 0.0F, 0.0F);
        add(root, "right_arm", "x39", 56, 53, -0.35F, 0.0F, -0.35F, 0.7F, 2.2F, 0.7F,
                1.4F, 10.325F, -5.418F, -0.2F, 0.0F, 0.0F);
        add(root, "left_arm", "x51", 54, 61, -1.6F, -4.4F, -3.6F, 7.0F, 4.0F, 7.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.14F);
        add(root, "left_arm", "x52", 82, 61, 0.2F, -3.8F, -4.8F, 4.0F, 3.0F, 1.4F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.14F);
        add(root, "left_arm", "x53", 94, 61, 0.8F, -3.1F, -5.2F, 1.0F, 1.0F, 0.6F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.14F);
        add(root, "left_arm", "x54", 98, 61, 2.6F, -3.1F, -5.2F, 1.0F, 1.0F, 0.6F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.14F);
        add(root, "left_arm", "x55", 102, 61, -0.8F, -6.0F, -0.8F, 1.6F, 6.0F, 1.6F,
                3.0F, -4.4F, -1.0F, 0.0F, 0.0F, 0.35F);
        add(root, "left_arm", "x56", 110, 61, -0.8F, -4.0F, -0.8F, 1.6F, 4.0F, 1.6F,
                5.4F, -4.4F, 0.0F, 0.0F, 0.0F, 0.75F);
        add(root, "left_arm", "x57", 118, 61, -0.8F, -3.0F, -0.8F, 1.6F, 3.0F, 1.6F,
                1.4F, -4.4F, 1.0F, 0.0F, 0.0F, 0.1F);
        add(root, "left_arm", "x58", 0, 72, -2.6F, 7.0F, -3.8F, 6.2F, 4.2F, 7.6F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "left_arm", "x59", 30, 72, -0.65F, 0.0F, -0.65F, 1.3F, 2.6F, 1.3F,
                -1.6F, 10.6F, -3.0F, -0.95F, 0.0F, 0.0F);
        add(root, "left_arm", "x60", 38, 72, -0.5F, 0.0F, -0.5F, 1.0F, 2.4F, 1.0F,
                -1.6F, 11.961F, -4.903F, -0.35F, 0.0F, 0.0F);
        add(root, "left_arm", "x61", 42, 72, -0.3F, 0.0F, -0.3F, 0.6F, 2.2F, 0.6F,
                -1.6F, 13.99F, -5.644F, 0.55F, 0.0F, 0.0F);
        add(root, "left_arm", "x62", 46, 72, -0.65F, 0.0F, -0.65F, 1.3F, 2.6F, 1.3F,
                0.4F, 10.6F, -3.0F, -0.95F, 0.0F, 0.0F);
        add(root, "left_arm", "x63", 54, 72, -0.5F, 0.0F, -0.5F, 1.0F, 2.4F, 1.0F,
                0.4F, 11.961F, -4.903F, -0.35F, 0.0F, 0.0F);
        add(root, "left_arm", "x64", 58, 72, -0.3F, 0.0F, -0.3F, 0.6F, 2.2F, 0.6F,
                0.4F, 13.99F, -5.644F, 0.55F, 0.0F, 0.0F);
        add(root, "left_arm", "x65", 62, 72, -0.65F, 0.0F, -0.65F, 1.3F, 2.6F, 1.3F,
                2.4F, 10.6F, -3.0F, -0.95F, 0.0F, 0.0F);
        add(root, "left_arm", "x66", 70, 72, -0.5F, 0.0F, -0.5F, 1.0F, 2.4F, 1.0F,
                2.4F, 11.961F, -4.903F, -0.35F, 0.0F, 0.0F);
        add(root, "left_arm", "x67", 74, 72, -0.3F, 0.0F, -0.3F, 0.6F, 2.2F, 0.6F,
                2.4F, 13.99F, -5.644F, 0.55F, 0.0F, 0.0F);
        add(root, "left_arm", "x68", 78, 72, -0.55F, 0.0F, -0.55F, 1.1F, 2.4F, 1.1F,
                -1.2F, 9.4F, -3.6F, -1.1F, 0.0F, 0.0F);
        add(root, "left_arm", "x69", 86, 72, -0.35F, 0.0F, -0.35F, 0.7F, 2.2F, 0.7F,
                -1.4F, 10.325F, -5.418F, -0.2F, 0.0F, 0.0F);
        add(root, "body", "x76", 48, 85, -0.8F, 0.5F, -4.2F, 1.6F, 8.0F, 1.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "body", "x77", 54, 85, -5.2F, 1.2F, -4.0F, 4.4F, 1.1F, 0.9F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "body", "x78", 66, 85, 0.8F, 1.2F, -4.0F, 4.4F, 1.1F, 0.9F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "body", "x79", 78, 85, -4.8F, 3.6F, -4.0F, 4.0F, 1.1F, 0.9F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "body", "x80", 88, 85, 0.8F, 3.6F, -4.0F, 4.0F, 1.1F, 0.9F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "body", "x81", 98, 85, -4.0F, 6.0F, -4.0F, 3.2F, 1.1F, 0.9F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "body", "x82", 108, 85, 0.8F, 6.0F, -4.0F, 3.2F, 1.1F, 0.9F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "body", "x83", 118, 85, -1.1F, 2.4F, -4.7F, 2.2F, 2.2F, 0.7F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "body", "x84", 0, 94, -1.0F, -0.8F, 0.0F, 2.0F, 1.6F, 3.0F,
                0.0F, 1.0F, 2.8F, 0.35F, 0.0F, 0.0F);
        add(root, "body", "x85", 10, 94, -1.0F, -0.8F, 0.0F, 2.0F, 1.6F, 3.0F,
                0.0F, 4.0F, 2.8F, 0.35F, 0.0F, 0.0F);
        add(root, "body", "x86", 20, 94, -1.0F, -0.8F, 0.0F, 2.0F, 1.6F, 3.0F,
                0.0F, 7.0F, 2.8F, 0.35F, 0.0F, 0.0F);
        add(root, "body", "x87", 30, 94, -1.0F, -0.8F, 0.0F, 2.0F, 1.6F, 3.0F,
                0.0F, 10.0F, 2.8F, 0.35F, 0.0F, 0.0F);
        add(root, "body", "x88", 40, 94, -6.0F, -2.0F, -3.4F, 12.0F, 2.6F, 6.8F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "body", "x89", 78, 94, 0.0F, 0.0F, 0.0F, 2.2F, 17.0F, 0.4F,
                -5.6F, 0.5F, 3.4F, 0.2F, 0.0F, 0.0F);
        add(root, "body", "x90", 86, 94, 0.0F, 0.0F, 0.0F, 2.2F, 21.0F, 0.4F,
                -3.3F, 0.5F, 3.4F, 0.24F, 0.0F, 0.0F);
        add(root, "body", "x91", 94, 94, 0.0F, 0.0F, 0.0F, 2.2F, 15.0F, 0.4F,
                -1.0F, 0.5F, 3.4F, 0.17F, 0.0F, 0.0F);
        add(root, "body", "x92", 102, 94, 0.0F, 0.0F, 0.0F, 2.2F, 22.0F, 0.4F,
                1.3F, 0.5F, 3.4F, 0.26F, 0.0F, 0.0F);
        add(root, "body", "x93", 110, 94, 0.0F, 0.0F, 0.0F, 2.2F, 18.0F, 0.4F,
                3.6F, 0.5F, 3.4F, 0.21F, 0.0F, 0.0F);
    }

    private static void cursedBoots(PartDefinition root) {
        add(root, "right_leg", "x40", 60, 53, -2.0F, 5.0F, -4.6F, 4.0F, 3.0F, 2.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "right_leg", "x41", 72, 53, -0.6F, 2.0F, -4.8F, 1.2F, 3.0F, 1.2F,
                0.0F, 0.0F, 0.0F, 0.25F, 0.0F, 0.0F);
        add(root, "right_leg", "x42", 80, 53, -3.0F, 6.6F, -3.0F, 6.0F, 1.4F, 6.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "right_leg", "x43", 104, 53, -2.2F, 10.6F, -5.4F, 1.0F, 1.4F, 2.6F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "right_leg", "x44", 112, 53, -0.5F, 10.6F, -5.4F, 1.0F, 1.4F, 2.6F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "right_leg", "x45", 120, 53, 1.2F, 10.6F, -5.4F, 1.0F, 1.4F, 2.6F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "left_leg", "x70", 90, 72, -2.0F, 5.0F, -4.6F, 4.0F, 3.0F, 2.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "left_leg", "x71", 102, 72, -0.6F, 2.0F, -4.8F, 1.2F, 3.0F, 1.2F,
                0.0F, 0.0F, 0.0F, 0.25F, 0.0F, 0.0F);
        add(root, "left_leg", "x72", 0, 85, -3.0F, 6.6F, -3.0F, 6.0F, 1.4F, 6.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "left_leg", "x73", 24, 85, -2.2F, 10.6F, -5.4F, 1.0F, 1.4F, 2.6F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "left_leg", "x74", 32, 85, -0.5F, 10.6F, -5.4F, 1.0F, 1.4F, 2.6F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "left_leg", "x75", 40, 85, 1.2F, 10.6F, -5.4F, 1.0F, 1.4F, 2.6F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
    }
}
