package noppes.vc.client.renderer;

import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import noppes.vc.blocks.tiles.TileCrate;

/**
 * Draws the crystal crate's contents: its most plentiful item types (see {@link TileCrate#display()}),
 * each slowly spinning in its own spot inside the glass, like Iron Chests' crystal chest.
 * Every other crate has an empty list, so this returns at once for them.
 */
public class CrateRenderer implements BlockEntityRenderer<TileCrate> {

   /** Where each shown item floats, in block coordinates: two layers of four, top layer first. */
   private static final double[][] SPOTS = {
           {0.3, 0.6, 0.3}, {0.7, 0.6, 0.3}, {0.3, 0.6, 0.7}, {0.7, 0.6, 0.7},
           {0.3, 0.2, 0.3}, {0.7, 0.2, 0.3}, {0.3, 0.2, 0.7}, {0.7, 0.2, 0.7},
   };
   /** Item size: a quarter of a block for blocks, flat items look right a little bigger. */
   private static final float BLOCK_SCALE = 0.25F;
   private static final float ITEM_SCALE = 0.35F;
   /** Degrees per tick; every item turns at the same speed, offset so they don't move in lockstep. */
   private static final float SPIN = 2.0F;

   private final ItemRenderer items;

   public CrateRenderer(BlockEntityRendererProvider.Context context) {
      this.items = context.getItemRenderer();
   }

   @Override
   public void render(TileCrate tile, float partial, PoseStack pose, MultiBufferSource buffer,
                      int light, int overlay) {
      List<ItemStack> shown = tile.display();
      if (shown.isEmpty() || tile.getLevel() == null) {
         return;
      }
      float time = tile.getLevel().getGameTime() + partial;
      for (int i = 0; i < shown.size() && i < SPOTS.length; i++) {
         ItemStack stack = shown.get(i);
         float scale = this.items.getModel(stack, tile.getLevel(), null, 0).isGui3d() ? BLOCK_SCALE : ITEM_SCALE;
         pose.pushPose();
         pose.translate(SPOTS[i][0], SPOTS[i][1], SPOTS[i][2]);
         pose.mulPose(Axis.YP.rotationDegrees(time * SPIN + i * 45.0F));
         pose.scale(scale, scale, scale);
         // FIXED is the item-frame transform: the item stands upright, centred on the spot
         this.items.renderStatic(stack, ItemDisplayContext.FIXED, light, overlay, pose, buffer,
                 tile.getLevel(), (int) tile.getBlockPos().asLong() + i);
         pose.popPose();
      }
   }
}
