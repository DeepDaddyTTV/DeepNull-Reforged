package dev.deepdaddyttv.deepnullreforged.block;

import net.minecraft.server.level.ServerLevel;
import com.mojang.serialization.MapCodec;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity;
import dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlockEntities;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

public class NullWorkbenchBlock extends BaseEntityBlock {
    public static final MapCodec<NullWorkbenchBlock> CODEC = simpleCodec(NullWorkbenchBlock::new);
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<NullWorkbenchPart> PART = EnumProperty.create("part", NullWorkbenchPart.class);
    // Hug null_workbench.json / null_workbench_extension.json element for element (Ryan 12-14).
    private static final VoxelShape MAIN_NORTH_SHAPE = Shapes.or(
            Shapes.empty(),
            box(0.5D, 0.0D, 1.5D, 7.5D, 1.0D, 14.5D), // Plinth-L
            box(1.0D, 1.0D, 2.0D, 7.0D, 11.0D, 14.0D), // Cabinet-L
            box(2.5D, 3.0D, 1.5D, 5.5D, 9.0D, 2.0D), // Window-N-L
            box(2.5D, 3.0D, 14.0D, 5.5D, 9.0D, 14.5D), // Window-S-L
            box(2.0D, 9.0D, 1.25D, 6.0D, 9.5D, 2.0D), // Lip-N-T-L
            box(2.0D, 2.5D, 1.25D, 6.0D, 3.0D, 2.0D), // Lip-N-B-L
            box(2.0D, 3.0D, 1.25D, 2.5D, 9.0D, 2.0D), // Lip-N-L-L
            box(5.5D, 3.0D, 1.25D, 6.0D, 9.0D, 2.0D), // Lip-N-R-L
            box(2.0D, 9.0D, 14.0D, 6.0D, 9.5D, 14.75D), // Lip-S-T-L
            box(2.0D, 2.5D, 14.0D, 6.0D, 3.0D, 14.75D), // Lip-S-B-L
            box(2.0D, 3.0D, 14.0D, 2.5D, 9.0D, 14.75D), // Lip-S-L-L
            box(5.5D, 3.0D, 14.0D, 6.0D, 9.0D, 14.75D), // Lip-S-R-L
            box(0.75D, 11.0D, 1.75D, 7.25D, 12.0D, 14.25D), // Cap-L
            box(7.0D, 2.0D, 3.0D, 16.0D, 3.0D, 13.0D), // Shelf
            box(7.0D, 8.0D, 7.0D, 16.0D, 9.0D, 9.0D), // Stretcher
            box(0.0D, 12.0D, 1.0D, 16.0D, 13.5D, 15.0D), // Top
            box(0.0D, 13.5D, 1.0D, 16.0D, 14.0D, 2.0D), // Top-Edge-N
            box(0.0D, 13.5D, 14.0D, 16.0D, 14.0D, 15.0D), // Top-Edge-S
            box(0.0D, 13.5D, 2.0D, 1.0D, 14.0D, 14.0D), // Top-Edge-W
            box(1.0D, 13.5D, 2.0D, 16.0D, 13.75D, 14.0D), // Top-Rim
            box(2.0D, 13.75D, 2.5D, 16.0D, 14.5D, 3.5D), // Bezel-N-Surface
            box(2.0D, 13.75D, 12.5D, 16.0D, 14.5D, 13.5D), // Bezel-S-Surface
            box(2.0D, 13.75D, 3.5D, 3.0D, 14.5D, 12.5D), // Bezel-W-Surface
            box(3.0D, 13.75D, 3.5D, 16.0D, 14.0D, 12.5D) // Work-Surface
    ).optimize();
    private static final VoxelShape EXTENSION_NORTH_SHAPE = Shapes.or(
            Shapes.empty(),
            box(8.5D, 0.0D, 1.5D, 15.5D, 1.0D, 14.5D), // Plinth-R
            box(9.0D, 1.0D, 2.0D, 15.0D, 11.0D, 14.0D), // Cabinet-R
            box(10.5D, 3.0D, 1.5D, 13.5D, 9.0D, 2.0D), // Window-N-R
            box(10.5D, 3.0D, 14.0D, 13.5D, 9.0D, 14.5D), // Window-S-R
            box(10.0D, 9.0D, 1.25D, 14.0D, 9.5D, 2.0D), // Lip-N-T-R
            box(10.0D, 2.5D, 1.25D, 14.0D, 3.0D, 2.0D), // Lip-N-B-R
            box(10.0D, 3.0D, 1.25D, 10.5D, 9.0D, 2.0D), // Lip-N-L-R
            box(13.5D, 3.0D, 1.25D, 14.0D, 9.0D, 2.0D), // Lip-N-R-R
            box(10.0D, 9.0D, 14.0D, 14.0D, 9.5D, 14.75D), // Lip-S-T-R
            box(10.0D, 2.5D, 14.0D, 14.0D, 3.0D, 14.75D), // Lip-S-B-R
            box(10.0D, 3.0D, 14.0D, 10.5D, 9.0D, 14.75D), // Lip-S-L-R
            box(13.5D, 3.0D, 14.0D, 14.0D, 9.0D, 14.75D), // Lip-S-R-R
            box(8.75D, 11.0D, 1.75D, 15.25D, 12.0D, 14.25D), // Cap-R
            box(0.0D, 2.0D, 3.0D, 9.0D, 3.0D, 13.0D), // Shelf
            box(0.0D, 8.0D, 7.0D, 9.0D, 9.0D, 9.0D), // Stretcher
            box(0.0D, 12.0D, 1.0D, 16.0D, 13.5D, 15.0D), // Top
            box(0.0D, 13.5D, 1.0D, 16.0D, 14.0D, 2.0D), // Top-Edge-N
            box(0.0D, 13.5D, 14.0D, 16.0D, 14.0D, 15.0D), // Top-Edge-S
            box(15.0D, 13.5D, 2.0D, 16.0D, 14.0D, 14.0D), // Top-Edge-E
            box(0.0D, 13.5D, 2.0D, 15.0D, 13.75D, 14.0D), // Top-Rim
            box(0.0D, 13.75D, 2.5D, 6.0D, 14.5D, 3.5D), // Bezel-N-Surface
            box(0.0D, 13.75D, 12.5D, 6.0D, 14.5D, 13.5D), // Bezel-S-Surface
            box(5.0D, 13.75D, 3.5D, 6.0D, 14.5D, 12.5D), // Bezel-E-Surface
            box(0.0D, 13.75D, 3.5D, 5.0D, 14.0D, 12.5D), // Work-Surface
            box(6.5D, 13.75D, 2.5D, 14.5D, 14.5D, 4.0D), // Panel-N
            box(6.5D, 13.75D, 9.0D, 14.5D, 14.5D, 10.5D), // Panel-S
            box(6.5D, 13.75D, 4.0D, 8.0D, 14.5D, 9.0D), // Panel-W
            box(13.0D, 13.75D, 4.0D, 14.5D, 14.5D, 9.0D), // Panel-E
            box(8.0D, 13.75D, 4.0D, 13.0D, 14.25D, 9.0D), // Pane
            box(13.75D, 14.0D, 12.0D, 15.25D, 14.5D, 13.5D), // Emitter-Base
            box(14.1D, 14.5D, 12.35D, 14.9D, 16.0D, 13.15D) // Emitter
    ).optimize();
    private static final Map<Direction, VoxelShape> MAIN_SHAPES = createShapes(MAIN_NORTH_SHAPE);
    private static final Map<Direction, VoxelShape> EXTENSION_SHAPES = createShapes(EXTENSION_NORTH_SHAPE);
    // replaceBlocksWithLegacy: the original (pre-4.4.0) table, wooden top on steel legs.
    private static final VoxelShape LEGACY_MAIN_NORTH_SHAPE = Shapes.or(
            box(0.0D, 11.0D, 1.0D, 16.0D, 12.0D, 13.0D),
            box(1.0D, 0.0D, 2.0D, 3.0D, 12.0D, 4.0D),
            box(1.0D, 0.0D, 10.0D, 3.0D, 12.0D, 12.0D),
            box(1.0D, 12.0D, 3.0D, 9.0D, 13.0D, 11.0D)
    );
    private static final VoxelShape LEGACY_EXTENSION_NORTH_SHAPE = Shapes.or(
            box(0.0D, 11.0D, 1.0D, 16.0D, 12.0D, 13.0D),
            box(13.0D, 0.0D, 2.0D, 15.0D, 12.0D, 4.0D),
            box(13.0D, 0.0D, 10.0D, 15.0D, 12.0D, 12.0D)
    );
    private static final Map<Direction, VoxelShape> LEGACY_MAIN_SHAPES = createShapes(LEGACY_MAIN_NORTH_SHAPE);
    private static final Map<Direction, VoxelShape> LEGACY_EXTENSION_SHAPES = createShapes(LEGACY_EXTENSION_NORTH_SHAPE);

    public NullWorkbenchBlock() {
        this(BlockBehaviour.Properties.of()
                .setId(ResourceKey.create(Registries.BLOCK, DeepNullReforged.id("null_workbench")))
                .mapColor(MapColor.WOOD)
                .requiresCorrectToolForDrops()
                .strength(5.0F, 6.0F)
                .noOcclusion());
    }

    private NullWorkbenchBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(PART, NullWorkbenchPart.MAIN));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        // Facing follows the player's look, so the designed front faces them. The clicked block becomes the left
        // half (the extension, with the corner Null panel) and the main half is added on the player's right
        // (Ryan 12-14: primary on the left, secondary on the right, front facing you).
        if (dev.deepdaddyttv.deepnullreforged.DeepNullConfig.replaceBlocksWithLegacy()) {
            // Original placement: the clicked block is the main half, facing the player, extension on its left.
            Direction legacyFacing = context.getHorizontalDirection().getOpposite();
            BlockPos extensionPos = context.getClickedPos().relative(extensionDirection(legacyFacing));
            return context.getLevel().getBlockState(extensionPos).canBeReplaced(context)
                    ? defaultBlockState().setValue(FACING, legacyFacing).setValue(PART, NullWorkbenchPart.MAIN)
                    : null;
        }
        Direction facing = context.getHorizontalDirection();
        BlockPos mainPos = context.getClickedPos().relative(extensionDirection(facing).getOpposite());
        Level level = context.getLevel();
        return level.getBlockState(mainPos).canBeReplaced(context)
                ? defaultBlockState().setValue(FACING, facing).setValue(PART, NullWorkbenchPart.EXTENSION)
                : null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable net.minecraft.world.entity.LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide()) {
            return;
        }
        Direction facing = state.getValue(FACING);
        if (state.getValue(PART) == NullWorkbenchPart.EXTENSION) {
            level.setBlock(pos.relative(extensionDirection(facing).getOpposite()), state.setValue(PART, NullWorkbenchPart.MAIN), 3);
        } else {
            level.setBlock(pos.relative(extensionDirection(facing)), state.setValue(PART, NullWorkbenchPart.EXTENSION), 3);
        }
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction facing = state.getValue(FACING).getOpposite();
        if (dev.deepdaddyttv.deepnullreforged.DeepNullConfig.replaceBlocksWithLegacy()) {
            return state.getValue(PART) == NullWorkbenchPart.MAIN
                    ? LEGACY_MAIN_SHAPES.getOrDefault(facing, LEGACY_MAIN_NORTH_SHAPE)
                    : LEGACY_EXTENSION_SHAPES.getOrDefault(facing, LEGACY_EXTENSION_NORTH_SHAPE);
        }
        return state.getValue(PART) == NullWorkbenchPart.MAIN
                ? MAIN_SHAPES.getOrDefault(facing, MAIN_NORTH_SHAPE)
                : EXTENSION_SHAPES.getOrDefault(facing, EXTENSION_NORTH_SHAPE);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return getShape(state, level, pos, context);
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        float hardness = state.getDestroySpeed(level, pos);
        if (hardness == -1.0F) {
            return 0.0F;
        }
        float destroySpeed = player.getDestroySpeed(state);
        boolean pickaxeLikeTool = player.hasCorrectToolForDrops(state);
        if (pickaxeLikeTool && destroySpeed > 1.0F) {
            return destroySpeed / hardness / 15.0F;
        }
        return super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
            return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER;
        }
        BlockPos mainPos = resolveMainPos(state, pos);
        if (!(level.getBlockEntity(mainPos) instanceof NullWorkbenchBlockEntity workbench)) {
            return InteractionResult.PASS;
        }
        serverPlayer.openMenu(new ExtendedMenuProvider<BlockPos>() {
            @Override
            public Component getDisplayName() {
                return Component.translatable("container.deepnullreforged.null_workbench");
            }

            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
                return new NullWorkbenchMenu(containerId, inventory, workbench);
            }

            @Override
            public BlockPos getScreenOpeningData(ServerPlayer player) {
                return mainPos;
            }
        });
        return InteractionResult.CONSUME;
    }

    private static boolean converting;

    public static boolean isConverting() {
        return converting;
    }

    /**
     * Turns a bench placed under the other placement so it keeps facing the way it did: the facing flips and the two
     * halves swap roles (the main half's contents move to the other block). Both placements put the extension on the
     * main half's {@code facing.getCounterClockWise()} side, so a flipped facing needs the halves swapped.
     */
    public static void convertLayout(Level level, BlockPos mainPos, BlockState state, NullWorkbenchBlockEntity workbench, int layout) {
        Direction facing = state.getValue(FACING);
        BlockPos extensionPos = mainPos.relative(extensionDirection(facing));
        BlockState extension = level.getBlockState(extensionPos);
        if (!extension.is(state.getBlock()) || extension.getValue(PART) != NullWorkbenchPart.EXTENSION || extension.getValue(FACING) != facing) {
            workbench.setLayout(layout);
            return;
        }
        var data = workbench.saveWithoutMetadata(level.registryAccess());
        workbench.clearForMove();
        Direction flipped = facing.getOpposite();
        converting = true;
        try {
            level.setBlock(extensionPos, state.setValue(FACING, flipped).setValue(PART, NullWorkbenchPart.MAIN), 3);
            level.setBlock(mainPos, state.setValue(FACING, flipped).setValue(PART, NullWorkbenchPart.EXTENSION), 3);
        } finally {
            converting = false;
        }
        // Same block, so the chunk keeps the old main half's block entity: drop it (already emptied) so the new
        // extension has none.
        level.removeBlockEntity(mainPos);
        if (level.getBlockEntity(extensionPos) instanceof NullWorkbenchBlockEntity moved) {
            moved.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(
                    net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), data));
            moved.setLayout(layout);
            level.sendBlockUpdated(extensionPos, level.getBlockState(extensionPos), level.getBlockState(extensionPos), 3);
        }
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        // Only the main half has loot. Breaking the extension takes the main half down the same way,
        // so the Workbench drops once and nothing drops in creative.
        if (!level.isClientSide() && !converting && state.getValue(PART) == NullWorkbenchPart.EXTENSION) {
            BlockPos mainPos = resolveMainPos(state, pos);
            BlockState mainState = level.getBlockState(mainPos);
            if (mainState.is(this) && mainState.getValue(PART) == NullWorkbenchPart.MAIN) {
                level.destroyBlock(mainPos, !player.preventsBlockDrops() && player.hasCorrectToolForDrops(mainState), player);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        if (converting) {
            return;
        }
        BlockPos mainPos = resolveMainPos(state, pos);
        BlockPos extensionPos = mainPos.relative(extensionDirection(state.getValue(FACING)));
        if (pos.equals(mainPos)) {
            if (!extensionPos.equals(pos) && level.getBlockState(extensionPos).is(this)) {
                level.removeBlock(extensionPos, false);
            }
        } else if (!mainPos.equals(pos) && level.getBlockState(mainPos).is(this)) {
            level.removeBlock(mainPos, false);
        }
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == NullWorkbenchPart.MAIN ? new NullWorkbenchBlockEntity(pos, state) : null;
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> blockEntityType) {
        if (level.isClientSide() && state.getValue(PART) != NullWorkbenchPart.MAIN) {
            return null;
        }
        // The extension's ticker only runs while a stray block entity sits there (see NullWorkbenchBlockEntity#serverTick).
        return createTickerHelper(blockEntityType, ModBlockEntities.NULL_WORKBENCH.get(), NullWorkbenchBlockEntity::serverTick);
    }

    private static Direction extensionDirection(Direction facing) {
        return facing.getCounterClockWise();
    }

    private boolean hasCounterpart(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos counterpartPos = counterpartPos(state, pos);
        BlockState counterpartState = level.getBlockState(counterpartPos);
        return counterpartState.is(this)
                && counterpartState.getValue(FACING) == state.getValue(FACING)
                && counterpartState.getValue(PART) != state.getValue(PART);
    }

    @Override
    protected BlockState updateShape(
            BlockState state,
            LevelReader level,
            ScheduledTickAccess scheduledTickAccess,
            BlockPos pos,
            Direction direction,
            BlockPos neighborPos,
            BlockState neighborState,
            RandomSource random
    ) {
        if (!converting && neighborPos.equals(counterpartPos(state, pos)) && !hasCounterpart(state, level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, level, scheduledTickAccess, pos, direction, neighborPos, neighborState, random);
    }

    private static Map<Direction, VoxelShape> createShapes(VoxelShape northShape) {
        Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);
        shapes.put(Direction.NORTH, northShape);
        shapes.put(Direction.EAST, rotateShape(northShape, 1));
        shapes.put(Direction.SOUTH, rotateShape(northShape, 2));
        shapes.put(Direction.WEST, rotateShape(northShape, 3));
        return shapes;
    }

    private static VoxelShape rotateShape(VoxelShape shape, int turns) {
        VoxelShape rotated = shape;
        for (int i = 0; i < turns; i++) {
            VoxelShape source = rotated;
            final VoxelShape[] buffer = new VoxelShape[]{Shapes.empty()};
            source.forAllBoxes((minX, minY, minZ, maxX, maxY, maxZ) ->
                    buffer[0] = Shapes.or(buffer[0], box(
                            16.0D - (maxZ * 16.0D),
                            minY * 16.0D,
                            minX * 16.0D,
                            16.0D - (minZ * 16.0D),
                            maxY * 16.0D,
                            maxX * 16.0D
                    )));
            rotated = buffer[0];
        }
        return rotated;
    }

    public static BlockPos mainPosOf(BlockState state, BlockPos pos) {
        return resolveMainPos(state, pos);
    }

    private static BlockPos resolveMainPos(BlockState state, BlockPos pos) {
        return state.getValue(PART) == NullWorkbenchPart.MAIN
                ? pos
                : pos.relative(extensionDirection(state.getValue(FACING)).getOpposite());
    }

    private static BlockPos counterpartPos(BlockState state, BlockPos pos) {
        return state.getValue(PART) == NullWorkbenchPart.MAIN
                ? pos.relative(extensionDirection(state.getValue(FACING)))
                : resolveMainPos(state, pos);
    }
}
