package noppes.vc.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 置物架：贴墙的架子，四个朝向各一套形状（取自原作 AABB0~AABB3）。
 *
 * 不需要方块实体——原作的 {@code TileShelf} 是不带任何字段的空类，
 * 五个嵌套子类只为让 TESR 认木材。
 *
 * <p>1.2: shelves side by side with the same facing join into one long shelf. {@link #LEFT}/{@link #RIGHT}
 * say whether there's a joining shelf on that side; the blockstate drops the support bracket there.
 */
public class BlockShelf extends BlockBasicRotated {

   public static final BooleanProperty LEFT = BooleanProperty.create("left");
   public static final BooleanProperty RIGHT = BooleanProperty.create("right");

   private static final VoxelShape[] SHAPES = {
           Block.box(0.0D, 7.04D, 4.8D, 16.0D, 16.0D, 16.0D),   // 朝向 0：南
           Block.box(0.0D, 7.04D, 0.0D, 11.2D, 16.0D, 16.0D),   // 朝向 1：西
           Block.box(0.0D, 7.04D, 0.0D, 16.0D, 16.0D, 11.2D),   // 朝向 2：北
           Block.box(4.8D, 7.04D, 0.0D, 16.0D, 16.0D, 16.0D),   // 朝向 3：东
   };

   public BlockShelf(Properties props) {
      super(props);
      registerDefaultState(defaultBlockState().setValue(LEFT, false).setValue(RIGHT, false));
   }

   @Override
   protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
      super.createBlockStateDefinition(builder);
      builder.add(LEFT, RIGHT);
   }

   @Override
   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
      return SHAPES[state.getValue(rotation()) & 3];
   }

   /** The side that is "left" for a shelf with this rotation (looking at its front). */
   private static Direction leftOf(int rotation) {
      return switch (rotation & 3) {
         case 0 -> Direction.EAST;
         case 1 -> Direction.NORTH;
         case 2 -> Direction.WEST;
         default -> Direction.SOUTH;
      };
   }

   private static Direction rightOf(int rotation) {
      return leftOf(rotation).getOpposite();
   }

   /** A neighbour joins this shelf if it's also a shelf facing the same way. */
   private static boolean connects(BlockState self, BlockState neighbor) {
      return neighbor.getBlock() instanceof BlockShelf
              && neighbor.getValue(ROTATION_4).intValue() == self.getValue(ROTATION_4).intValue();
   }

   @Override
   public BlockState getStateForPlacement(BlockPlaceContext ctx) {
      BlockState state = super.getStateForPlacement(ctx);
      if (state == null) {
         return null;
      }
      LevelReader level = ctx.getLevel();
      BlockPos pos = ctx.getClickedPos();
      int rot = state.getValue(rotation());
      return state.setValue(LEFT, connects(state, level.getBlockState(pos.relative(leftOf(rot)))))
              .setValue(RIGHT, connects(state, level.getBlockState(pos.relative(rightOf(rot)))));
   }

   @Override
   public BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level,
                                 BlockPos pos, BlockPos neighborPos) {
      // only the two side neighbours matter; re-check the one that changed
      int rot = state.getValue(rotation());
      if (dir == leftOf(rot)) {
         return state.setValue(LEFT, connects(state, neighbor));
      }
      return dir == rightOf(rot) ? state.setValue(RIGHT, connects(state, neighbor)) : state;
   }
}
