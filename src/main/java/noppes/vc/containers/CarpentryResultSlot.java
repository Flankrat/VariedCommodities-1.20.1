package noppes.vc.containers;

import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ForgeHooks;

/**
 * Result slot of the carpentry bench (1.2).
 *
 * <p>Vanilla's {@link ResultSlot} only looks up crafting-table recipes for the leftovers it puts back
 * into the grid (empty buckets, bottles...). For a 4x4 carpentry recipe it found none, so those
 * leftovers were lost. This takes the leftovers from the same recipe the bench showed
 * ({@link CarpentryMenu#findRecipe}), then uses up the grid exactly like vanilla does.
 */
public class CarpentryResultSlot extends ResultSlot {

   private final CraftingContainer craftSlots;
   private final Player player;

   public CarpentryResultSlot(Player player, CraftingContainer craftSlots, Container result, int slot, int x, int y) {
      super(player, craftSlots, result, slot, x, y);
      this.craftSlots = craftSlots;
      this.player = player;
   }

   @Override
   public void onTake(Player taker, ItemStack stack) {
      checkTakeAchievements(stack);
      // the crafting player is set while leftovers are worked out, like vanilla, for mods that read it
      ForgeHooks.setCraftingPlayer(taker);
      NonNullList<ItemStack> remaining;
      try {
         remaining = CarpentryMenu.findRecipe(taker.level(), this.craftSlots)
                 .map(recipe -> recipe.getRemainingItems(this.craftSlots))
                 .orElseGet(() -> NonNullList.withSize(this.craftSlots.getContainerSize(), ItemStack.EMPTY));
      } finally {
         ForgeHooks.setCraftingPlayer(null);
      }

      // same as vanilla ResultSlot.onTake: use one of each ingredient, put leftovers back or give them
      for (int i = 0; i < remaining.size(); i++) {
         ItemStack current = this.craftSlots.getItem(i);
         ItemStack leftover = remaining.get(i);
         if (!current.isEmpty()) {
            this.craftSlots.removeItem(i, 1);
            current = this.craftSlots.getItem(i);
         }
         if (!leftover.isEmpty()) {
            if (current.isEmpty()) {
               this.craftSlots.setItem(i, leftover);
            } else if (ItemStack.isSameItemSameTags(current, leftover)) {
               leftover.grow(current.getCount());
               this.craftSlots.setItem(i, leftover);
            } else if (!this.player.getInventory().add(leftover)) {
               this.player.drop(leftover, false);
            }
         }
      }
   }
}
