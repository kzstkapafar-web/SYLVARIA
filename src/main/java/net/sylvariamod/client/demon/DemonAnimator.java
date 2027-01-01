package net.sylvariamod.client.demon;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * Процедурная анимация скелета демона. Не зависит от игрока и рендера, поэтому
 * этот же класс запускается в стенде tools/demon.py для проверки поз.
 * Знаки: xRot > 0 наклоняет позвоночник вперёд, а свисающую конечность уводит назад.
 */
public final class DemonAnimator {

    /** Всё, что нужно для одного кадра. Значения способностей 0..1, отрицательные - не идут. */
    public static final class State {
        public float walk;
        public float amount;
        public float time;
        public float flight;          // 0 на земле, 1 в горизонтальном полёте
        public float flap = -1.0F;    // отдельный сильный взмах
        public float swing;
        public boolean swingRight = true;
        public float roar = -1.0F;
        public float dash = -1.0F;
        public float spikes = -1.0F;
        public float transform = -1.0F;
        public float headYaw;
        public float headPitch;
        public boolean crouch;
    }

    private static final float STRIDE = 0.45F; // редкий тяжёлый шаг крупного хищника

    private DemonAnimator() {
    }

    public static void animate(ModelPart root, State s) {
        root.getAllParts().forEach(ModelPart::resetPose);
        ModelPart hips = root.getChild("hips");
        ModelPart spine = hips.getChild("spine");
        ModelPart chest = spine.getChild("chest");
        ModelPart neck = chest.getChild("neck");
        ModelPart head = neck.getChild("head");
        ModelPart jaw = head.getChild("jaw");

        float breath = Mth.sin(s.time * 0.08F);
        float cycle = s.walk * STRIDE;
        float ground = 1.0F - s.flight;
        float move = s.amount * ground;

        // ---------------- дыхание и покой
        spine.xRot += breath * 0.02F;
        chest.xRot += breath * 0.03F;
        neck.xRot -= breath * 0.025F;
        jaw.xRot += 0.04F + breath * 0.04F;
        neck.yRot += s.headYaw * 0.4F;
        head.yRot += s.headYaw * 0.6F;
        head.xRot += s.headPitch * 0.7F;
        neck.xRot += s.headPitch * 0.3F;

        // ---------------- походка тираннозавра
        hips.y += move * (1.1F - 2.2F * Mth.abs(Mth.sin(cycle)));   // грузно приседает на каждом шаге
        hips.yRot += move * 0.09F * Mth.cos(cycle);
        hips.zRot += move * 0.08F * Mth.sin(cycle);
        spine.xRot += move * 0.22F;                                  // корпус вперёд, хвост - противовес
        chest.zRot -= move * 0.05F * Mth.sin(cycle);
        neck.xRot += move * (0.12F + 0.10F * Mth.cos(cycle * 2.0F));
        head.xRot -= move * (0.22F + 0.12F * Mth.cos(cycle * 2.0F));

        for (int side = -1; side <= 1; side += 2) {
            String n = side < 0 ? "right" : "left";
            float q = cycle + (side < 0 ? 0.0F : Mth.PI);
            float lift = Math.max(0.0F, Mth.sin(q));                 // фаза переноса лапы
            ModelPart leg = hips.getChild(n + "_leg");
            ModelPart shin = leg.getChild(n + "_shin");
            ModelPart meta = shin.getChild(n + "_meta");
            ModelPart paw = meta.getChild(n + "_paw");

            leg.xRot += move * (0.62F * Mth.cos(q) - 0.25F * lift);
            shin.xRot += move * 0.75F * lift;
            meta.xRot -= move * 0.85F * lift;
            paw.xRot += move * (0.75F * lift - 0.45F * Mth.cos(q));
            leg.zRot -= hips.zRot;

            ModelPart arm = chest.getChild(n + "_arm");
            ModelPart forearm = arm.getChild(n + "_forearm");
            ModelPart hand = forearm.getChild(n + "_hand");
            arm.xRot += move * 0.22F * Mth.sin(q) + breath * 0.04F;
            arm.zRot -= side * (breath * 0.03F);
            forearm.xRot -= move * 0.18F * Mth.cos(q) + breath * 0.06F;
            hand.xRot += Mth.sin(s.time * 0.11F + side) * 0.08F;
            curl(hand, n, Mth.sin(s.time * 0.13F + side * 2.0F) * 0.10F);

            ModelPart wing = chest.getChild(n + "_wing");
            wing.zRot -= side * (breath * 0.05F + move * 0.06F * Mth.sin(cycle * 2.0F));
        }

        ModelPart tail = hips;
        for (int i = 0; i < 8; i++) {
            tail = tail.getChild("tail" + i);
            tail.yRot += Mth.sin(s.time * 0.07F - i * 0.55F) * 0.07F * ground - move * 0.13F * Mth.cos(cycle - i * 0.45F);
            tail.xRot += move * 0.05F * Mth.sin(cycle * 2.0F - i * 0.6F);
        }

        if (s.crouch) {
            spine.xRot += 0.3F * ground;
            head.xRot -= 0.25F * ground;
            hips.y += 2.0F * ground;
        }
        if (s.flight > 0.0F) {
            fly(hips, spine, neck, head, chest, s);
        }
        if (s.flap >= 0.0F) {
            beat(chest, Mth.sin(s.flap * Mth.PI), 1.0F);
        }
        attack(chest, spine, s);
        abilities(hips, spine, chest, neck, head, jaw, s);
        if (s.transform >= 0.0F && s.transform < 1.0F) {
            unfold(hips, spine, chest, neck, head, jaw, s.transform);
        }
    }

    private static void curl(ModelPart hand, String side, float amount) {
        for (int f = 0; f < 3; f++) {
            ModelPart finger = hand.getChild(side + "_finger" + f);
            finger.xRot += amount;
            finger.getChild(side + "_knuckle" + f).xRot += amount;
        }
    }

    /** Горизонтальный полёт: тело ложится вперёд, ноги и хвост вытягиваются, крылья раскрыты и машут. */
    private static void fly(ModelPart hips, ModelPart spine, ModelPart neck, ModelPart head, ModelPart chest, State s) {
        float f = s.flight;
        float wingbeat = Mth.sin(s.time * 0.32F);
        hips.xRot += 1.05F * f;
        hips.y += (-3.0F + wingbeat * 1.2F) * f;
        spine.xRot -= 0.30F * f;
        neck.xRot -= 0.55F * f;
        head.xRot -= 0.40F * f;

        for (int side = -1; side <= 1; side += 2) {
            String n = side < 0 ? "right" : "left";
            ModelPart leg = hips.getChild(n + "_leg");
            ModelPart shin = leg.getChild(n + "_shin");
            ModelPart meta = shin.getChild(n + "_meta");
            leg.xRot = Mth.lerp(f, leg.xRot, -0.15F + wingbeat * 0.07F);
            shin.xRot = Mth.lerp(f, shin.xRot, 0.75F);
            meta.xRot = Mth.lerp(f, meta.xRot, 0.20F);
            ModelPart arm = chest.getChild(n + "_arm");
            arm.xRot = Mth.lerp(f, arm.xRot, -0.15F);
            arm.getChild(n + "_forearm").xRot = Mth.lerp(f, arm.getChild(n + "_forearm").xRot, -1.35F);

            ModelPart wing = chest.getChild(n + "_wing");
            ModelPart wing2 = wing.getChild(n + "_wing2");
            wing.yRot = Mth.lerp(f, wing.yRot, -side * 0.08F);
            wing.zRot = Mth.lerp(f, wing.zRot, -side * (0.10F + wingbeat * 0.42F));
            wing.xRot += -0.75F * f;                    // плоскость крыла ложится горизонтально
            wing2.yRot = Mth.lerp(f, wing2.yRot, side * 0.10F);
            wing2.zRot = Mth.lerp(f, wing2.zRot, side * (0.12F - Mth.sin(s.time * 0.32F - 0.9F) * 0.35F));
        }
        ModelPart tail = hips;
        for (int i = 0; i < 8; i++) {
            tail = tail.getChild("tail" + i);
            tail.xRot += (i == 0 ? -0.25F : Mth.sin(s.time * 0.32F - i * 0.7F) * 0.09F) * f;
        }
    }

    /** Мощный взмах крыльями вниз. */
    private static void beat(ModelPart chest, float power, float strength) {
        for (int side = -1; side <= 1; side += 2) {
            String n = side < 0 ? "right" : "left";
            ModelPart wing = chest.getChild(n + "_wing");
            ModelPart wing2 = wing.getChild(n + "_wing2");
            wing.yRot = Mth.lerp(power, wing.yRot, -side * 0.1F);
            wing.zRot += side * 1.0F * power * strength;
            wing2.zRot = Mth.lerp(power, wing2.zRot, side * 0.45F);
        }
    }

    private static void attack(ModelPart chest, ModelPart spine, State s) {
        if (s.swing <= 0.0F) return;
        String n = s.swingRight ? "right" : "left";
        float side = s.swingRight ? -1.0F : 1.0F;
        float windup = Mth.sin(Mth.clamp(s.swing / 0.3F, 0.0F, 1.0F) * Mth.HALF_PI);
        float strike = Mth.clamp((s.swing - 0.3F) / 0.35F, 0.0F, 1.0F);
        float fade = 1.0F - Mth.clamp((s.swing - 0.75F) / 0.25F, 0.0F, 1.0F);

        ModelPart arm = chest.getChild(n + "_arm");
        ModelPart forearm = arm.getChild(n + "_forearm");
        ModelPart hand = forearm.getChild(n + "_hand");
        arm.xRot += (-2.0F * windup + 1.9F * strike) * fade;
        arm.zRot += side * (0.8F * windup - 1.1F * strike) * fade;
        forearm.xRot += (-0.6F * windup + 1.2F * strike) * fade;
        hand.xRot += (-0.5F * windup + 0.9F * strike) * fade;
        curl(hand, n, (-0.5F * windup + 1.0F * strike) * fade);
        spine.yRot += side * (-0.35F * windup + 0.7F * strike) * fade;
        chest.xRot += 0.25F * strike * fade;
    }

    private static void abilities(ModelPart hips, ModelPart spine, ModelPart chest, ModelPart neck, ModelPart head,
                                  ModelPart jaw, State s) {
        if (s.roar >= 0.0F) {
            float p = Mth.sin(Mth.clamp(s.roar * 1.4F, 0.0F, 1.0F) * Mth.HALF_PI) * (1.0F - Mth.clamp((s.roar - 0.75F) * 4.0F, 0.0F, 1.0F));
            float shake = Mth.sin(s.time * 2.4F) * 0.07F * p;
            jaw.xRot += 0.95F * p;
            spine.xRot -= 0.35F * p;
            neck.xRot += 0.35F * p;
            head.xRot -= 0.55F * p;
            head.zRot += shake;
            chest.yRot += shake;
            arms(chest, -0.3F * p, 1.0F * p, -0.2F * p, -0.35F * p);
            beat(chest, p, -0.45F);
        }
        if (s.dash >= 0.0F) {
            float p = Mth.sin(s.dash * Mth.PI);
            spine.xRot += 0.7F * p;
            neck.xRot -= 0.3F * p;
            head.xRot -= 0.4F * p;
            jaw.xRot += 0.4F * p;
            arms(chest, 1.3F * p, 0.4F * p, 0.9F * p, -0.3F * p);
        }
        if (s.spikes >= 0.0F) {
            float lift = Mth.sin(Mth.clamp(s.spikes / 0.4F, 0.0F, 1.0F) * Mth.HALF_PI);
            float slam = Mth.clamp((s.spikes - 0.4F) / 0.15F, 0.0F, 1.0F);
            float fade = 1.0F - Mth.clamp((s.spikes - 0.8F) * 5.0F, 0.0F, 1.0F);
            arms(chest, (-2.4F * lift + 2.0F * slam) * fade, 0.25F * lift * fade, (0.2F * lift + 0.7F * slam) * fade, -0.4F * lift * fade);
            spine.xRot += (-0.35F * lift + 1.0F * slam) * fade;
            hips.y += 3.0F * slam * fade;
            head.xRot -= 0.6F * slam * fade;
            jaw.xRot += 0.5F * fade * lift;
            legsBend(hips, 0.45F * slam * fade);
        }
    }

    private static void arms(ModelPart chest, float shoulder, float spread, float elbow, float fingers) {
        for (int side = -1; side <= 1; side += 2) {
            String n = side < 0 ? "right" : "left";
            ModelPart arm = chest.getChild(n + "_arm");
            ModelPart forearm = arm.getChild(n + "_forearm");
            arm.xRot += shoulder;
            arm.zRot -= side * spread;
            forearm.xRot += elbow;
            curl(forearm.getChild(n + "_hand"), n, fingers);
        }
    }

    private static void legsBend(ModelPart hips, float amount) {
        for (String n : new String[]{"right", "left"}) {
            ModelPart leg = hips.getChild(n + "_leg");
            ModelPart shin = leg.getChild(n + "_shin");
            leg.xRot -= amount;
            shin.xRot += amount * 1.7F;
            shin.getChild(n + "_meta").xRot -= amount * 0.9F;
        }
    }

    /** Превращение: демон поднимается из свёрнутой позы, расправляет крылья и ревёт. */
    private static void unfold(ModelPart hips, ModelPart spine, ModelPart chest, ModelPart neck, ModelPart head,
                               ModelPart jaw, float t) {
        float curled = 1.0F - Mth.sin(Mth.clamp((t - 0.25F) / 0.45F, 0.0F, 1.0F) * Mth.HALF_PI);
        float roar = Mth.sin(Mth.clamp((t - 0.65F) / 0.35F, 0.0F, 1.0F) * Mth.PI);
        float shake = Mth.sin(t * 90.0F) * 0.09F * curled;

        hips.y += 4.0F * curled;
        legsBend(hips, 0.8F * curled);
        spine.xRot += 0.8F * curled;
        chest.xRot += 0.45F * curled;
        neck.xRot += 0.5F * curled;
        head.xRot += 0.35F * curled - 0.5F * roar;
        chest.zRot += shake;
        head.zRot -= shake * 2.0F;
        jaw.xRot += 0.9F * roar;
        arms(chest, -0.9F * curled - 0.4F * roar, -0.5F * curled + 1.0F * roar, -0.8F * curled, 0.5F * curled - 0.4F * roar);

        for (int side = -1; side <= 1; side += 2) {
            String n = side < 0 ? "right" : "left";
            ModelPart wing = chest.getChild(n + "_wing");
            ModelPart wing2 = wing.getChild(n + "_wing2");
            // свёрнутые крылья обнимают тело, затем раскрываются во всю ширь
            wing.yRot = Mth.lerp(curled, wing.yRot, side * 0.9F);
            wing2.yRot = Mth.lerp(curled, wing2.yRot, side * 1.7F);
            wing2.zRot = Mth.lerp(curled, wing2.zRot, side * 1.6F) - side * 0.6F * roar;
        }
        ModelPart tail = hips;
        for (int i = 0; i < 8; i++) {
            tail = tail.getChild("tail" + i);
            tail.yRot += 0.42F * curled;
        }
    }
}
