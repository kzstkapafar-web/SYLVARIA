package net.sylvariamod.demon;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.Holder;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.sylvariamod.SylvariaMod;
import net.sylvariamod.item.GearBonus;
import net.sylvariamod.network.DemonStatePacket;
import net.sylvariamod.network.ModNetworking;

/** Демонический облик: превращение, способности и ауры. Вся логика на сервере. */
public final class DemonForm {

    public static final int TOGGLE = 0;
    public static final int ROAR = 1;
    public static final int DASH = 2;
    public static final int FANGS = 3;

    private static final String FLAG = "sylvaria_demon";
    private static final String READY = "sylvaria_demon_ready_";
    private static final String DASHING = "sylvaria_demon_dash";
    private static final int[] COOLDOWNS = {60, 300, 100, 160};

    private DemonForm() {
    }

    public static boolean isDemon(ServerPlayer player) {
        return player.getPersistentData().getBoolean(FLAG);
    }

    // ------------------------------------------------------------ действия игрока

    public static void handle(ServerPlayer player, int action) {
        if (action < TOGGLE || action > FANGS || !player.isAlive() || player.isSpectator()) return;
        boolean demon = isDemon(player);
        if (action != TOGGLE && !demon) return;
        if (action == TOGGLE && !demon && !GearBonus.hasFullCursedSet(player)) {
            player.displayClientMessage(Component.translatable("demon.sylvaria.need_set")
                    .withStyle(ChatFormatting.DARK_RED), true);
            return;
        }

        long now = player.level().getGameTime();
        long ready = player.getPersistentData().getLong(READY + action);
        // сравнение с запасом: в другом мире игровое время могло быть меньше
        if (now < ready && ready - now <= COOLDOWNS[action]) {
            player.displayClientMessage(Component.translatable("demon.sylvaria.cooldown", (ready - now + 19) / 20), true);
            return;
        }
        player.getPersistentData().putLong(READY + action, now + COOLDOWNS[action]);

        switch (action) {
            case TOGGLE -> setDemon(player, !demon, true);
            case ROAR -> roar(player);
            case DASH -> dash(player);
            default -> fangs(player);
        }
    }

    public static void setDemon(ServerPlayer player, boolean demon, boolean withShow) {
        player.getPersistentData().putBoolean(FLAG, demon);
        applyAttributes(player, demon);
        broadcast(player, demon, TOGGLE);
        if (!demon) {
            player.removeEffect(MobEffects.NIGHT_VISION);
            player.setHealth(Math.min(player.getHealth(), player.getMaxHealth()));
        } else if (withShow) {
            player.heal(20.0F);
        }
        if (!withShow) return;

        ServerLevel level = player.serverLevel();
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null && demon) {
            bolt.moveTo(player.getX(), player.getY(), player.getZ());
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
        // двойная спираль огня вокруг превращающегося
        for (int i = 0; i < 80; i++) {
            double a = i * 0.35D;
            double r = 1.6D - i * 0.012D;
            particle(level, i % 2 == 0 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME,
                    player.getX() + Math.cos(a) * r, player.getY() + i * 0.045D, player.getZ() + Math.sin(a) * r, 1, 0.02D);
        }
        particle(level, ParticleTypes.LARGE_SMOKE, player.getX(), player.getY() + 1.0D, player.getZ(), 90, 0.9D);
        sound(player, demon ? SoundEvents.WARDEN_EMERGE : SoundEvents.WARDEN_DIG, demon ? 1.2F : 0.8F, 0.9F);
    }

    private static void roar(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(12.0D),
                m -> m instanceof Enemy)) {
            mob.hurt(level.damageSources().indirectMagic(player, player), 6.0F);
            mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2));
            mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 1));
            Vec3 away = mob.position().subtract(player.position()).normalize();
            mob.knockback(1.6D, -away.x, -away.z);
            mob.setTarget(null);
        }
        for (int ring = 1; ring <= 5; ring++) {
            for (int i = 0; i < 24; i++) {
                double a = i * Math.PI / 12.0D;
                particle(level, ParticleTypes.SCULK_SOUL, player.getX() + Math.cos(a) * ring * 2.0D,
                        player.getY() + 0.3D, player.getZ() + Math.sin(a) * ring * 2.0D, 1, 0.05D);
            }
        }
        particle(level, ParticleTypes.SONIC_BOOM, player.getX(), player.getY() + 2.0D, player.getZ(), 1, 0.0D);
        sound(player, SoundEvents.WARDEN_ROAR, 1.6F, 0.7F);
        broadcast(player, true, ROAR);
    }

    private static void dash(ServerPlayer player) {
        Vec3 look = player.getLookAngle();
        player.setDeltaMovement(look.x * 2.2D, Math.max(0.25D, look.y * 1.2D), look.z * 2.2D);
        player.hurtMarked = true; // иначе клиент не узнает о новой скорости
        player.getPersistentData().putInt(DASHING, 10);
        sound(player, SoundEvents.RAVAGER_ROAR, 1.0F, 1.3F);
        broadcast(player, true, DASH);
    }

    private static void fangs(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        float yaw = player.getYRot() * Mth.DEG_TO_RAD;
        for (int side = -1; side <= 1; side++) {
            float a = yaw + side * 0.35F;
            for (int i = 1; i <= 10; i++) {
                double x = player.getX() - Mth.sin(a) * (i * 1.25D);
                double z = player.getZ() + Mth.cos(a) * (i * 1.25D);
                Double y = ground(level, x, player.getY(), z);
                if (y == null) continue;
                level.addFreshEntity(new EvokerFangs(level, x, y, z, a + Mth.HALF_PI, i, player));
                particle(level, ParticleTypes.FLAME, x, y + 0.2D, z, 3, 0.2D);
            }
        }
        sound(player, SoundEvents.ENDER_DRAGON_GROWL, 0.8F, 0.6F);
        broadcast(player, true, FANGS);
    }

    private static Double ground(ServerLevel level, double x, double from, double z) {
        BlockPos pos = BlockPos.containing(x, from + 1.0D, z);
        for (int i = 0; i < 5; i++) {
            if (level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP)) {
                return (double) pos.getY();
            }
            pos = pos.below();
        }
        return null;
    }

    // ------------------------------------------------------------ постоянные свойства

    private static void applyAttributes(ServerPlayer player, boolean demon) {
        modifier(player, Attributes.SCALE, "scale", 0.2D, AttributeModifier.Operation.ADD_MULTIPLIED_BASE, demon);
        modifier(player, Attributes.MAX_HEALTH, "health", 20.0D, AttributeModifier.Operation.ADD_VALUE, demon);
        modifier(player, Attributes.ATTACK_DAMAGE, "claws", 9.0D, AttributeModifier.Operation.ADD_VALUE, demon);
        modifier(player, Attributes.MOVEMENT_SPEED, "speed", 0.2D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, demon);
        modifier(player, Attributes.JUMP_STRENGTH, "jump", 0.22D, AttributeModifier.Operation.ADD_VALUE, demon);
        modifier(player, Attributes.SAFE_FALL_DISTANCE, "fall", 24.0D, AttributeModifier.Operation.ADD_VALUE, demon);
        modifier(player, Attributes.STEP_HEIGHT, "step", 0.6D, AttributeModifier.Operation.ADD_VALUE, demon);
        modifier(player, Attributes.ENTITY_INTERACTION_RANGE, "reach", 1.0D, AttributeModifier.Operation.ADD_VALUE, demon);
    }

    private static void modifier(ServerPlayer player, Holder<Attribute> attribute, String name, double amount,
                                 AttributeModifier.Operation operation, boolean active) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(SylvariaMod.MODID, "demon_" + name);
        instance.removeModifier(id);
        if (active) {
            instance.addTransientModifier(new AttributeModifier(id, amount, operation));
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || !isDemon(player)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        if (!GearBonus.hasFullCursedSet(player)) {   // сняли часть брони - облик спадает
            setDemon(player, false, true);
            return;
        }
        int dash = player.getPersistentData().getInt(DASHING);
        if (dash > 0) {
            player.getPersistentData().putInt(DASHING, dash - 1);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(0.8D),
                    e -> e != player && e instanceof Enemy)) {
                target.hurt(level.damageSources().playerAttack(player), 10.0F);
            }
            particle(level, ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + 1.0D, player.getZ(), 12, 0.4D);
        }
        // крылья: присев в падении, демон планирует
        if (player.isShiftKeyDown() && !player.onGround() && player.getDeltaMovement().y < -0.2D) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 10, 0, true, false));
        }
        if (player.tickCount % 3 == 0) {
            particle(level, ParticleTypes.SMOKE, player.getX(), player.getY() + 0.4D, player.getZ(), 3, 0.5D);
            particle(level, ParticleTypes.LAVA, player.getX(), player.getY() + 0.1D, player.getZ(),
                    level.random.nextInt(12) == 0 ? 1 : 0, 0.3D);
        }
        if (player.tickCount % 20 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 60, 0, true, false));
            // аура ужаса
            for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(7.0D),
                    m -> m instanceof Enemy)) {
                mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 0));
                mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0));
            }
        }
        if (player.tickCount % 40 == 0) {
            sound(player, SoundEvents.WARDEN_HEARTBEAT, 0.6F, 0.8F);
        }
    }

    @SubscribeEvent
    public static void onClawHit(LivingHurtEvent event) {
        Entity direct = event.getSource().getDirectEntity();
        if (direct instanceof ServerPlayer player && isDemon(player) && event.getEntity() != player) {
            player.heal(1.5F);
            event.getEntity().igniteForSeconds(3.0F);
        }
    }

    // в облике демона лапами не пользуются предметами
    @SubscribeEvent
    public static void onUseItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getEntity() instanceof ServerPlayer player && isDemon(player)) {
            event.setCanceled(true);
        }
    }

    // ------------------------------------------------------------ смерть, вход, видимость для других

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isDemon(player)) {
            player.getPersistentData().putBoolean(FLAG, false);
            applyAttributes(player, false);
            broadcast(player, false, TOGGLE);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isDemon(player)) {
            setDemon(player, true, false);
        }
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isDemon(player)) {
            setDemon(player, true, false);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && isDemon(target)
                && event.getEntity() instanceof ServerPlayer watcher) {
            ModNetworking.sendTo(watcher, new DemonStatePacket(target.getId(), true, TOGGLE, 0L));
        }
    }

    // ------------------------------------------------------------ мелочи

    private static void broadcast(ServerPlayer player, boolean demon, int animation) {
        ModNetworking.sendToTracking(player,
                new DemonStatePacket(player.getId(), demon, animation, player.level().getGameTime()));
    }

    private static void particle(ServerLevel level, ParticleOptions type, double x, double y, double z, int count,
                                 double spread) {
        if (count > 0) {
            level.sendParticles(type, x, y, z, count, spread, spread, spread, 0.01D);
        }
    }

    private static void sound(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        player.level().playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, volume, pitch);
    }
}
