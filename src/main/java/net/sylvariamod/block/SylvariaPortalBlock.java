package net.sylvariamod.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.sylvariamod.dimension.ModDimensions;
import net.sylvariamod.portal.PortalRegistrySavedData;
import net.sylvariamod.portal.SylvariaPortalShape;
import net.sylvariamod.portal.SylvariaTeleporter;
import net.sylvariamod.prison.PrisonBuilder;
import net.sylvariamod.prison.PrisonManager;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SylvariaPortalBlock extends Block {

    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;

    private static final VoxelShape SHAPE_X = Block.box(0, 0, 6, 16, 16, 10);
    private static final VoxelShape SHAPE_Z = Block.box(6, 0, 0, 10, 16, 16);
    private static final Vector3f COLOR_MOSS = new Vector3f(0.31f, 0.78f, 0.36f);
    private static final Vector3f COLOR_GLOW = new Vector3f(0.56f, 0.36f, 0.85f);
    private static final int SURVIVAL_DELAY_TICKS = 60;

    /** UUID -> {последний тик внутри портала, сколько тиков подряд}. */
    private static final Map<UUID, long[]> WAITING = new HashMap<>();

    public SylvariaPortalBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X));
    }

    public static void clearState() {
        WAITING.clear();
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(AXIS) == Direction.Axis.X ? SHAPE_X : SHAPE_Z;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(100) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    SoundEvents.PORTAL_AMBIENT, SoundSource.BLOCKS,
                    0.25F, 0.9F + random.nextFloat() * 0.2F, false);
        }
        if (random.nextInt(3) == 0) {
            level.addParticle(new DustColorTransitionOptions(COLOR_MOSS, COLOR_GLOW, 1.2F),
                    pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble(),
                    pos.getZ() + random.nextDouble(), 0.0, 0.0, 0.0);
        }
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        // пока сущность стоит в портале, кулдаун продлевается: иначе её бросало бы туда-обратно
        if (entity.isOnPortalCooldown()) {
            entity.setPortalCooldown();
            return;
        }
        boolean inSylvaria = serverLevel.dimension().equals(ModDimensions.SYLVARIA_LEVEL);
        boolean inPrison = serverLevel.dimension().equals(PrisonManager.PRISON);
        boolean prisonExit = inPrison && pos.getZ() >= PrisonBuilder.EXIT_Z;
        // пока игрок не прошёл темницу, дорога в Сильварию ведёт через неё
        boolean toPrison = !inSylvaria && !inPrison && entity instanceof Player traveller && !PrisonManager.isCleared(traveller);
        ResourceKey<Level> target = toPrison ? PrisonManager.PRISON
                : inSylvaria || (inPrison && !prisonExit) ? Level.OVERWORLD : ModDimensions.SYLVARIA_LEVEL;
        ServerLevel destination = serverLevel.getServer().getLevel(target);
        if (destination == null || !entity.canChangeDimensions(serverLevel, destination)) {
            return;
        }
        if (entity instanceof Player player && !player.getAbilities().invulnerable) {
            long now = serverLevel.getGameTime();
            long[] wait = WAITING.computeIfAbsent(entity.getUUID(), id -> new long[]{now, 0});
            if (wait[0] != now) {
                wait[1] = now - wait[0] == 1 ? wait[1] + 1 : 0;
                wait[0] = now;
            }
            if (wait[1] < SURVIVAL_DELAY_TICKS) {
                return;
            }
            WAITING.remove(entity.getUUID());
        }

        SylvariaPortalShape.Shape shape = SylvariaPortalShape.measureIgnited(serverLevel, pos);
        if (shape == null) {
            return;
        }
        entity.setPortalCooldown();
        // запоминаем портал-источник, чтобы на обратном пути не строить второй поверх него
        if (!inPrison) {
            PortalRegistrySavedData.get(serverLevel)
                    .add(shape.interior(), shape.axis(), shape.width(), shape.height());
        }

        serverLevel.getServer().tell(new TickTask(serverLevel.getServer().getTickCount() + 1, () -> {
            if (!entity.isAlive() || entity.isRemoved()) {
                return;
            }
            Vec3 arrival;
            float yaw = entity.getYRot();
            if (toPrison) {
                PrisonManager.rememberEntry((Player) entity, pos);
                PrisonManager.ensureBuilt(destination);
                arrival = Vec3.atBottomCenterOf(PrisonBuilder.ARRIVAL);
                yaw = 0.0F; // лицом вглубь темницы
            } else {
                BlockPos from = inPrison && entity instanceof Player traveller ? PrisonManager.entry(traveller, pos) : pos;
                if (prisonExit && entity instanceof Player traveller) {
                    PrisonManager.setCleared(traveller);
                }
                arrival = SylvariaTeleporter.resolve(destination, from, shape.axis(), shape.width(), shape.height());
            }
            entity.changeDimension(new DimensionTransition(destination, arrival, Vec3.ZERO,
                    yaw, entity.getXRot(), false, DimensionTransition.PLAY_PORTAL_SOUND));
            if (toPrison && entity instanceof Player traveller) {
                traveller.displayClientMessage(Component.translatable("prison.sylvaria.arrive"), false);
            }
        }));
    }
}
