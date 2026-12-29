package net.sylvariamod.demon;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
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
import net.sylvariamod.particle.ModParticles;
import net.sylvariamod.network.DemonStatePacket;
import net.sylvariamod.network.ModNetworking;

/** Демонический облик: превращение, способности и ауры. Вся логика на сервере. */
public final class DemonForm {

    public static final int TOGGLE = 0;
    public static final int ROAR = 1;
    public static final int DASH = 2;
    public static final int FANGS = 3;
    public static final int FLAP = 4;
    private static final int WING_CHARGES = 3;
    private static final String CHARGES = "sylvaria_demon_wings";
    private static final String SPIKE_STEP = "sylvaria_demon_spike";

    private static final String FLAG = "sylvaria_demon";
    private static final String READY = "sylvaria_demon_ready_";
    private static final String DASHING = "sylvaria_demon_dash";
    private static final int[] COOLDOWNS = {60, 300, 100, 160, 8};

    private DemonForm() {
    }

    public static boolean isDemon(ServerPlayer player) {
        return player.getPersistentData().getBoolean(FLAG);
    }

    // ------------------------------------------------------------ действия игрока

    public static void handle(ServerPlayer player, int action) {
        if (action < TOGGLE || action > FLAP || !player.isAlive() || player.isSpectator()) return;
        boolean demon = isDemon(player);
        if (action != TOGGLE && !demon) return;
        if (action == TOGGLE && !demon && !GearBonus.hasFullCursedSet(player)) {
            player.displayClientMessage(Component.translatable("demon.sylvaria.need_set")
                    .withStyle(ChatFormatting.DARK_RED), true);
            return;
        }

        if (action == FLAP && (player.onGround() || player.getAbilities().flying
                || player.getPersistentData().getInt(CHARGES) <= 0)) {
            return;
        }
        long now = player.level().getGameTime();
        long ready = player.getPersistentData().getLong(READY + action);
        // сравнение с запасом: в другом мире игровое время могло быть меньше
        if (now < ready && ready - now <= COOLDOWNS[action]) {
            if (action != FLAP) {
                player.displayClientMessage(Component.translatable("demon.sylvaria.cooldown", (ready - now + 19) / 20), true);
            }
            return;
        }
        player.getPersistentData().putLong(READY + action, now + COOLDOWNS[action]);

        switch (action) {
            case TOGGLE -> setDemon(player, !demon, true);
            case ROAR -> roar(player);
            case DASH -> dash(player);
            case FLAP -> flap(player);
            default -> fangs(player);
        }
    }

    public static void setDemon(ServerPlayer player, boolean demon, boolean withShow) {
        player.getPersistentData().putBoolean(FLAG, demon);
        applyAttributes(player, demon);
        // без шоу (вход, смена мира) время старта 0: клиент не проигрывает превращение заново
        ModNetworking.sendToTracking(player, new DemonStatePacket(player.getId(), demon, TOGGLE,
                withShow ? player.level().getGameTime() : 0L));
        if (!demon) {
            player.removeEffect(MobEffects.NIGHT_VISION);
            player.setHealth(Math.min(player.getHealth(), player.getMaxHealth()));
        } else if (withShow) {
            player.heal(20.0F);
        }
        if (!withShow) return;

        ServerLevel level = player.serverLevel();
        // двойная спираль углей и рун вокруг превращающегося
        for (int i = 0; i < 90; i++) {
            double a = i * 0.35D;
            double r = 2.0D - i * 0.015D;
            particle(level, i % 3 == 0 ? ModParticles.DEMON_RUNE.get() : ModParticles.DEMON_EMBER.get(),
                    player.getX() + Math.cos(a) * r, player.getY() + i * 0.045D, player.getZ() + Math.sin(a) * r, 1, 0.03D);
        }
        particle(level, ModParticles.DEMON_ASH.get(), player.getX(), player.getY() + 1.0D, player.getZ(), 70, 0.9D);
        sound(player, demon ? ModSounds.TRANSFORM.get() : ModSounds.REVERT.get(), 1.4F, 1.0F);
    }

    private static void flap(ServerPlayer player) {
        player.getPersistentData().putInt(CHARGES, player.getPersistentData().getInt(CHARGES) - 1);
        Vec3 look = player.getLookAngle();
        Vec3 motion = player.getDeltaMovement();
        // взмах подбрасывает вверх и немного вперёд
        player.setDeltaMovement(motion.x + look.x * 0.45D, 0.72D, motion.z + look.z * 0.45D);
        player.hurtMarked = true;
        particle(player.serverLevel(), ModParticles.DEMON_ASH.get(), player.getX(), player.getY() + 0.5D, player.getZ(), 14, 1.2D);
        sound(player, ModSounds.FLAP.get(), 1.0F, 0.9F + player.getRandom().nextFloat() * 0.2F);
        broadcast(player, true, FLAP);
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
                particle(level, ring % 2 == 0 ? ModParticles.DEMON_RUNE.get() : ModParticles.DEMON_EMBER.get(),
                        player.getX() + Math.cos(a) * ring * 2.0D, player.getY() + 0.2D,
                        player.getZ() + Math.sin(a) * ring * 2.0D, 1, 0.05D);
            }
        }
        sound(player, ModSounds.ROAR.get(), 2.0F, 1.0F);
        broadcast(player, true, ROAR);
    }

    private static void dash(ServerPlayer player) {
        Vec3 look = player.getLookAngle();
        player.setDeltaMovement(look.x * 2.2D, Math.max(0.25D, look.y * 1.2D), look.z * 2.2D);
        player.hurtMarked = true; // иначе клиент не узнает о новой скорости
        player.getPersistentData().putInt(DASHING, 10);
        sound(player, ModSounds.DASH.get(), 1.2F, 1.0F);
        broadcast(player, true, DASH);
    }

    private static void fangs(ServerPlayer player) {
        // волна шипов идёт по три ряда, по одному шагу за тик (см. spikeWave)
        player.getPersistentData().putInt(SPIKE_STEP, 1);
        player.getPersistentData().putFloat(SPIKE_STEP + "_yaw", player.getYRot());
        player.getPersistentData().putDouble(SPIKE_STEP + "_x", player.getX());
        player.getPersistentData().putDouble(SPIKE_STEP + "_y", player.getY());
        player.getPersistentData().putDouble(SPIKE_STEP + "_z", player.getZ());
        sound(player, ModSounds.SPIKES.get(), 1.6F, 1.0F);
        broadcast(player, true, FANGS);
    }

    private static void spikeWave(ServerPlayer player, ServerLevel level) {
        var data = player.getPersistentData();
        int step = data.getInt(SPIKE_STEP);
        if (step <= 0) return;
        data.putInt(SPIKE_STEP, step < 16 ? step + 1 : 0);
        int i = step - 6; // первые тики уходят на замах
        if (i < 1) return;
        float yaw = data.getFloat(SPIKE_STEP + "_yaw") * Mth.DEG_TO_RAD;
        for (int side = -1; side <= 1; side++) {
            float a = yaw + side * 0.35F;
            double x = data.getDouble(SPIKE_STEP + "_x") - Mth.sin(a) * (i * 1.25D);
            double z = data.getDouble(SPIKE_STEP + "_z") + Mth.cos(a) * (i * 1.25D);
            Double y = ground(level, x, data.getDouble(SPIKE_STEP + "_y"), z);
            if (y == null) continue;
            particle(level, ModParticles.DEMON_SPIKE.get(), x, y, z, 1, 0.0D);
            particle(level, ModParticles.DEMON_EMBER.get(), x, y + 0.2D, z, 5, 0.3D);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(x - 0.8D, y, z - 0.8D, x + 0.8D, y + 2.0D, z + 0.8D), e -> e != player && e instanceof Enemy)) {
                target.hurt(level.damageSources().indirectMagic(player, player), 12.0F);
                target.push(0.0D, 0.45D, 0.0D);
            }
        }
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
        player.resetFallDistance(); // крылья гасят любое падение
        if (player.onGround() && player.getPersistentData().getInt(CHARGES) < WING_CHARGES) {
            player.getPersistentData().putInt(CHARGES, WING_CHARGES);
        }
        spikeWave(player, level);
        int dash = player.getPersistentData().getInt(DASHING);
        if (dash > 0) {
            player.getPersistentData().putInt(DASHING, dash - 1);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(0.8D),
                    e -> e != player && e instanceof Enemy)) {
                target.hurt(level.damageSources().playerAttack(player), 10.0F);
            }
            particle(level, ModParticles.DEMON_EMBER.get(), player.getX(), player.getY() + 1.0D, player.getZ(), 14, 0.5D);
        }
        if (player.tickCount % 3 == 0) {
            particle(level, ModParticles.DEMON_ASH.get(), player.getX(), player.getY() + 0.4D, player.getZ(), 2, 0.5D);
            particle(level, ModParticles.DEMON_EMBER.get(), player.getX(), player.getY() + 1.2D, player.getZ(), 1, 0.6D);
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
            sound(player, ModSounds.HEARTBEAT.get(), 0.7F, 1.0F);
        }
    }

    @SubscribeEvent
    public static void onClawHit(LivingHurtEvent event) {
        Entity direct = event.getSource().getDirectEntity();
        if (direct instanceof ServerPlayer player && isDemon(player) && event.getEntity() != player) {
            player.heal(1.5F);
            sound(player, ModSounds.CLAW.get(), 0.9F, 0.9F + player.getRandom().nextFloat() * 0.2F);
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
