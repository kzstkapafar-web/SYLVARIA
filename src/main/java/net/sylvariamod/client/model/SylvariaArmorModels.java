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
        add(root, "head", "x38", 94, 51, 0.0F, -2.0F, -2.0F, 4.0F, 4.0F, 4.0F,
                3.4F, -7.0F, 0.0F, 0.0F, 0.0F, -0.45F);
        add(root, "head", "x39", 110, 51, 0.0F, -1.6F, -1.6F, 4.0F, 3.0F, 3.0F,
                6.6F, -8.8F, 0.0F, 0.0F, 0.2F, -1.05F);
        add(root, "head", "x40", 0, 61, -1.2F, -5.0F, -1.2F, 2.4F, 5.0F, 2.4F,
                8.4F, -11.8F, -0.4F, 0.2F, 0.0F, 0.12F);
        add(root, "head", "x41", 12, 61, -0.8F, -4.0F, -0.8F, 1.6F, 4.0F, 1.6F,
                7.8F, -16.4F, -1.2F, 0.55F, 0.0F, -0.55F);
        add(root, "head", "x42", 20, 61, -0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F,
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
        add(root, "right_arm", "x28", 96, 40, -1.2F, 9.5F, -2.6F, 1.0F, 4.0F, 1.0F,
                0.0F, 0.0F, 0.0F, -0.18F, 0.0F, 0.0F);
        add(root, "right_arm", "x29", 100, 40, -1.4F, 9.5F, -0.5F, 1.0F, 4.0F, 1.0F,
                0.0F, 0.0F, 0.0F, -0.18F, 0.0F, 0.0F);
        add(root, "right_arm", "x30", 104, 40, -1.6F, 9.5F, 1.6F, 1.0F, 4.0F, 1.0F,
                0.0F, 0.0F, 0.0F, -0.18F, 0.0F, 0.0F);
        add(root, "right_arm", "x31", 0, 51, -3.6F, 6.6F, -3.2F, 5.2F, 2.6F, 6.4F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "left_arm", "x43", 24, 61, -1.6F, -4.4F, -3.6F, 7.0F, 4.0F, 7.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.14F);
        add(root, "left_arm", "x44", 52, 61, 0.2F, -3.8F, -4.8F, 4.0F, 3.0F, 1.4F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.14F);
        add(root, "left_arm", "x45", 64, 61, 0.8F, -3.1F, -5.2F, 1.0F, 1.0F, 0.6F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.14F);
        add(root, "left_arm", "x46", 68, 61, 2.6F, -3.1F, -5.2F, 1.0F, 1.0F, 0.6F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.14F);
        add(root, "left_arm", "x47", 72, 61, -0.8F, -6.0F, -0.8F, 1.6F, 6.0F, 1.6F,
                3.0F, -4.4F, -1.0F, 0.0F, 0.0F, 0.35F);
        add(root, "left_arm", "x48", 80, 61, -0.8F, -4.0F, -0.8F, 1.6F, 4.0F, 1.6F,
                5.4F, -4.4F, 0.0F, 0.0F, 0.0F, 0.75F);
        add(root, "left_arm", "x49", 88, 61, -0.8F, -3.0F, -0.8F, 1.6F, 3.0F, 1.6F,
                1.4F, -4.4F, 1.0F, 0.0F, 0.0F, 0.1F);
        add(root, "left_arm", "x50", 96, 61, 0.2F, 9.5F, -2.6F, 1.0F, 4.0F, 1.0F,
                0.0F, 0.0F, 0.0F, -0.18F, 0.0F, 0.0F);
        add(root, "left_arm", "x51", 100, 61, 0.4F, 9.5F, -0.5F, 1.0F, 4.0F, 1.0F,
                0.0F, 0.0F, 0.0F, -0.18F, 0.0F, 0.0F);
        add(root, "left_arm", "x52", 104, 61, 0.6F, 9.5F, 1.6F, 1.0F, 4.0F, 1.0F,
                0.0F, 0.0F, 0.0F, -0.18F, 0.0F, 0.0F);
        add(root, "left_arm", "x53", 0, 72, -1.6F, 6.6F, -3.2F, 5.2F, 2.6F, 6.4F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "body", "x60", 94, 72, -0.8F, 0.5F, -4.2F, 1.6F, 8.0F, 1.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "body", "x61", 100, 72, -5.2F, 1.2F, -4.0F, 4.4F, 1.1F, 0.9F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "body", "x62", 112, 72, 0.8F, 1.2F, -4.0F, 4.4F, 1.1F, 0.9F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "body", "x63", 0, 82, -4.8F, 3.6F, -4.0F, 4.0F, 1.1F, 0.9F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "body", "x64", 10, 82, 0.8F, 3.6F, -4.0F, 4.0F, 1.1F, 0.9F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "body", "x65", 20, 82, -4.0F, 6.0F, -4.0F, 3.2F, 1.1F, 0.9F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "body", "x66", 30, 82, 0.8F, 6.0F, -4.0F, 3.2F, 1.1F, 0.9F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "body", "x67", 40, 82, -1.1F, 2.4F, -4.7F, 2.2F, 2.2F, 0.7F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "body", "x68", 48, 82, -1.0F, -0.8F, 0.0F, 2.0F, 1.6F, 3.0F,
                0.0F, 1.0F, 2.8F, 0.35F, 0.0F, 0.0F);
        add(root, "body", "x69", 58, 82, -1.0F, -0.8F, 0.0F, 2.0F, 1.6F, 3.0F,
                0.0F, 4.0F, 2.8F, 0.35F, 0.0F, 0.0F);
        add(root, "body", "x70", 68, 82, -1.0F, -0.8F, 0.0F, 2.0F, 1.6F, 3.0F,
                0.0F, 7.0F, 2.8F, 0.35F, 0.0F, 0.0F);
        add(root, "body", "x71", 78, 82, -1.0F, -0.8F, 0.0F, 2.0F, 1.6F, 3.0F,
                0.0F, 10.0F, 2.8F, 0.35F, 0.0F, 0.0F);
        add(root, "body", "x72", 88, 82, -6.0F, -2.0F, -3.4F, 12.0F, 2.6F, 6.8F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "body", "x73", 0, 92, 0.0F, 0.0F, 0.0F, 2.2F, 17.0F, 0.4F,
                -5.6F, 0.5F, 3.4F, 0.2F, 0.0F, 0.0F);
        add(root, "body", "x74", 8, 92, 0.0F, 0.0F, 0.0F, 2.2F, 21.0F, 0.4F,
                -3.3F, 0.5F, 3.4F, 0.24F, 0.0F, 0.0F);
        add(root, "body", "x75", 16, 92, 0.0F, 0.0F, 0.0F, 2.2F, 15.0F, 0.4F,
                -1.0F, 0.5F, 3.4F, 0.17F, 0.0F, 0.0F);
        add(root, "body", "x76", 24, 92, 0.0F, 0.0F, 0.0F, 2.2F, 22.0F, 0.4F,
                1.3F, 0.5F, 3.4F, 0.26F, 0.0F, 0.0F);
        add(root, "body", "x77", 32, 92, 0.0F, 0.0F, 0.0F, 2.2F, 18.0F, 0.4F,
                3.6F, 0.5F, 3.4F, 0.21F, 0.0F, 0.0F);
    }

    private static void cursedBoots(PartDefinition root) {
        add(root, "right_leg", "x32", 26, 51, -2.0F, 5.0F, -4.6F, 4.0F, 3.0F, 2.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "right_leg", "x33", 38, 51, -0.6F, 2.0F, -4.8F, 1.2F, 3.0F, 1.2F,
                0.0F, 0.0F, 0.0F, 0.25F, 0.0F, 0.0F);
        add(root, "right_leg", "x34", 46, 51, -3.0F, 6.6F, -3.0F, 6.0F, 1.4F, 6.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "right_leg", "x35", 70, 51, -2.2F, 10.6F, -5.4F, 1.0F, 1.4F, 2.6F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "right_leg", "x36", 78, 51, -0.5F, 10.6F, -5.4F, 1.0F, 1.4F, 2.6F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "right_leg", "x37", 86, 51, 1.2F, 10.6F, -5.4F, 1.0F, 1.4F, 2.6F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "left_leg", "x54", 26, 72, -2.0F, 5.0F, -4.6F, 4.0F, 3.0F, 2.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "left_leg", "x55", 38, 72, -0.6F, 2.0F, -4.8F, 1.2F, 3.0F, 1.2F,
                0.0F, 0.0F, 0.0F, 0.25F, 0.0F, 0.0F);
        add(root, "left_leg", "x56", 46, 72, -3.0F, 6.6F, -3.0F, 6.0F, 1.4F, 6.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "left_leg", "x57", 70, 72, -2.2F, 10.6F, -5.4F, 1.0F, 1.4F, 2.6F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "left_leg", "x58", 78, 72, -0.5F, 10.6F, -5.4F, 1.0F, 1.4F, 2.6F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "left_leg", "x59", 86, 72, 1.2F, 10.6F, -5.4F, 1.0F, 1.4F, 2.6F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
    }
}
