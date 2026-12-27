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
        return new HumanoidModel<>(LayerDefinition.create(mesh, 64, 64).bakeRoot());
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
        add(root, "head", "x6", 0, 32, 0.0F, -1.5F, -1.5F, 4.0F, 3.0F, 3.0F,
                4.4F, -6.0F, 0.0F, 0.0F, 0.0F, -0.35F);
        add(root, "head", "x7", 14, 32, 0.0F, -1.0F, -1.0F, 4.0F, 2.0F, 2.0F,
                7.8F, -7.2F, 0.0F, 0.0F, 0.0F, -1.0F);
        add(root, "head", "x12", 40, 32, -1.5F, -7.6F, -5.8F, 3.0F, 3.0F, 1.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "head", "x13", 56, 32, -0.5F, -13.0F, -4.8F, 1.0F, 4.0F, 1.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
    }

    private static void umbriteChestplate(PartDefinition root) {
        add(root, "right_arm", "x2", 0, 40, -5.2F, -4.6F, -3.5F, 7.0F, 4.0F, 7.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.12F);
        add(root, "right_arm", "x3", 28, 40, -5.8F, -1.2F, -3.2F, 5.0F, 2.0F, 6.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.2F);
        add(root, "left_arm", "x8", 0, 40, -1.8F, -4.6F, -3.5F, 7.0F, 4.0F, 7.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.12F);
        add(root, "left_arm", "x9", 28, 40, 0.8F, -1.2F, -3.2F, 5.0F, 2.0F, 6.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.2F);
        add(root, "body", "x14", 40, 52, -2.0F, 2.4F, -4.2F, 4.0F, 4.0F, 1.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "body", "x15", 50, 52, -3.0F, -0.8F, -3.6F, 6.0F, 2.0F, 1.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
    }

    private static void umbriteBoots(PartDefinition root) {
        add(root, "right_leg", "x4", 0, 52, -3.0F, 6.2F, -3.0F, 6.0F, 2.0F, 6.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "right_leg", "x5", 24, 52, -2.0F, 10.0F, -4.4F, 4.0F, 3.0F, 2.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "left_leg", "x10", 0, 52, -3.0F, 6.2F, -3.0F, 6.0F, 2.0F, 6.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "left_leg", "x11", 24, 52, -2.0F, 10.0F, -4.4F, 4.0F, 3.0F, 2.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
    }

    private static void cursedHelmet(PartDefinition root) {
        add(root, "head", "x0", 0, 32, -4.0F, -1.5F, -1.5F, 4.0F, 3.0F, 3.0F,
                -4.4F, -6.0F, 0.0F, 0.0F, 0.0F, 0.35F);
        add(root, "head", "x1", 14, 32, -4.0F, -1.0F, -1.0F, 4.0F, 2.0F, 2.0F,
                -7.8F, -7.2F, 0.0F, 0.0F, 0.0F, 1.0F);
        add(root, "head", "x2", 26, 32, -4.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F,
                -9.6F, -10.2F, 0.0F, 0.0F, 0.0F, 1.5F);
        add(root, "head", "x10", 0, 32, 0.0F, -1.5F, -1.5F, 4.0F, 3.0F, 3.0F,
                4.4F, -6.0F, 0.0F, 0.0F, 0.0F, -0.35F);
        add(root, "head", "x11", 14, 32, 0.0F, -1.0F, -1.0F, 4.0F, 2.0F, 2.0F,
                7.8F, -7.2F, 0.0F, 0.0F, 0.0F, -1.0F);
        add(root, "head", "x12", 26, 32, 0.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F,
                9.6F, -10.2F, 0.0F, 0.0F, 0.0F, -1.5F);
        add(root, "head", "x20", 40, 32, -1.5F, -7.6F, -5.8F, 3.0F, 3.0F, 1.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "head", "x21", 48, 32, -4.0F, -11.0F, -4.8F, 1.0F, 2.0F, 1.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "head", "x22", 52, 32, -2.2F, -12.0F, -4.8F, 1.0F, 3.0F, 1.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "head", "x23", 56, 32, -0.5F, -13.0F, -4.8F, 1.0F, 4.0F, 1.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "head", "x24", 48, 32, 1.2F, -12.0F, -4.8F, 1.0F, 3.0F, 1.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "head", "x25", 52, 32, 3.0F, -11.0F, -4.8F, 1.0F, 2.0F, 1.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
    }

    private static void cursedChestplate(PartDefinition root) {
        add(root, "right_arm", "x3", 0, 40, -5.2F, -4.6F, -3.5F, 7.0F, 4.0F, 7.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.12F);
        add(root, "right_arm", "x4", 28, 40, -5.8F, -1.2F, -3.2F, 5.0F, 2.0F, 6.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.2F);
        add(root, "right_arm", "x5", 50, 40, -1.5F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F,
                -3.0F, -4.4F, 0.0F, 0.0F, 0.0F, -0.55F);
        add(root, "right_arm", "x6", 58, 40, -0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F,
                -0.6F, -4.6F, 1.5F, 0.0F, 0.0F, -0.25F);
        add(root, "left_arm", "x13", 0, 40, -1.8F, -4.6F, -3.5F, 7.0F, 4.0F, 7.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.12F);
        add(root, "left_arm", "x14", 28, 40, 0.8F, -1.2F, -3.2F, 5.0F, 2.0F, 6.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.2F);
        add(root, "left_arm", "x15", 50, 40, -0.5F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F,
                3.0F, -4.4F, 0.0F, 0.0F, 0.0F, 0.55F);
        add(root, "left_arm", "x16", 58, 40, -0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F,
                0.6F, -4.6F, 1.5F, 0.0F, 0.0F, 0.25F);
        add(root, "body", "x26", 40, 52, -2.0F, 2.4F, -4.2F, 4.0F, 4.0F, 1.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "body", "x27", 50, 52, -3.0F, -0.8F, -3.6F, 6.0F, 2.0F, 1.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "body", "x28", 30, 56, -0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 4.0F,
                0.0F, 2.0F, 2.8F, 0.5F, 0.0F, 0.0F);
        add(root, "body", "x29", 30, 56, -0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 4.0F,
                0.0F, 5.0F, 2.8F, 0.5F, 0.0F, 0.0F);
        add(root, "body", "x30", 30, 56, -0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 4.0F,
                0.0F, 8.0F, 2.8F, 0.5F, 0.0F, 0.0F);
    }

    private static void cursedBoots(PartDefinition root) {
        add(root, "right_leg", "x7", 0, 52, -3.0F, 6.2F, -3.0F, 6.0F, 2.0F, 6.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "right_leg", "x8", 24, 52, -2.0F, 10.0F, -4.4F, 4.0F, 3.0F, 2.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "right_leg", "x9", 36, 52, -2.0F, -1.0F, -0.5F, 2.0F, 1.0F, 1.0F,
                -3.0F, 7.0F, 0.0F, 0.0F, 0.0F, 0.5F);
        add(root, "left_leg", "x17", 0, 52, -3.0F, 6.2F, -3.0F, 6.0F, 2.0F, 6.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "left_leg", "x18", 24, 52, -2.0F, 10.0F, -4.4F, 4.0F, 3.0F, 2.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        add(root, "left_leg", "x19", 36, 52, 0.0F, -1.0F, -0.5F, 2.0F, 1.0F, 1.0F,
                3.0F, 7.0F, 0.0F, 0.0F, 0.0F, -0.5F);
    }
}
