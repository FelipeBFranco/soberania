package io.github.felipebfranco.soberania.companheiros.temple;

import com.mojang.serialization.MapCodec;
import io.github.felipebfranco.soberania.companheiros.CompanionContent;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** The altar in the middle of the arena. Touching it wakes the Okami; its look tells how things are. */
public class SunAltar extends BaseEntityBlock {
    public enum Status implements StringRepresentable {
        ASLEEP("dormindo", 7), FIGHTING("em_luta", 15), BEATEN("vencido", 10);

        private final String id;
        private final int light;

        Status(String id, int light) {
            this.id = id;
            this.light = light;
        }

        public int light() {
            return light;
        }

        @Override
        public String getSerializedName() {
            return id;
        }
    }

    public static final EnumProperty<Status> STATUS = EnumProperty.create("estado", Status.class);
    private static final MapCodec<SunAltar> CODEC = simpleCodec(SunAltar::new);
    private static final VoxelShape SHAPE = Shapes.or(box(0, 0, 0, 16, 5, 16), box(3, 5, 3, 13, 11, 13), box(1, 11, 1, 15, 15, 15));

    public SunAltar(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(STATUS, Status.ASLEEP));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STATUS);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer who && level.getBlockEntity(pos) instanceof SunAltarEntity altar) altar.touch(who);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SunAltarEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, CompanionContent.ALTAR_ENTITY.get(), (where, pos, now, altar) -> altar.tick((ServerLevel) where));
    }
}
