package noppes.vc.compat.ironchest;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import noppes.vc.VariedCommodities;
import noppes.vc.blocks.BlockCrate;
import noppes.vc.blocks.storage.StorageTier;
import noppes.vc.blocks.storage.StorageUpgrades;
import noppes.vc.config.VCConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;

/**
 * Iron Chests' upgrade items (Wood to Iron, Iron to Gold, Diamond to Obsidian...) upgrade crates too, tier for tier.
 * Crates have the same tiers as Iron Chests' chests, with the same names (WOOD, COPPER, IRON, GOLD, DIAMOND, CRYSTAL,
 * OBSIDIAN), so an upgrade's source and target chest types map to crate tiers by name. Like on a chest: the crate has
 * to be exactly the upgrade's "from" tier (any wood crate counts as WOOD), keeps its contents and facing, and the item
 * is used up unless the player is in creative. A wrong tier does nothing (the click goes on, so the crate opens).
 * <p>
 * Called from {@code StorageUpgradeHandler}'s right-click event, which runs before Iron Chests' own
 * {@code onItemUseFirst}, so a crate is handled here and Iron Chests never sees the click. Iron Chests isn't a
 * dependency: its item is recognised by class name and its upgrade type is read by reflection (its field names, not
 * obfuscated), so nothing here loads unless Iron Chests is installed.
 */
public final class IronChestsUpgrades {

   private static final Logger LOGGER = LoggerFactory.getLogger(VariedCommodities.MODID);
   private static final String UPGRADE_ITEM = "com.progwml6.ironchest.common.item.ChestUpgradeItem";

   // looked up once, the first time an Iron Chests upgrade item is used; null after a failed lookup
   private static Field typeField, sourceField, targetField;
   private static boolean lookedUp;

   private IronChestsUpgrades() {
   }

   /**
    * @return {@code PASS} when this isn't an Iron Chests upgrade used on a crate of its "from" tier (the click goes
    *         on as usual); otherwise the click's result (the crate was upgraded on the server)
    */
   public static InteractionResult tryUpgrade(Level level, BlockPos pos, Player player, InteractionHand hand) {
      ItemStack held = player.getItemInHand(hand);
      if (held.isEmpty() || !held.getItem().getClass().getName().equals(UPGRADE_ITEM)
              || !VCConfig.ironChestsUpgradesEnabled() || !(level.getBlockState(pos).getBlock() instanceof BlockCrate crate)) {
         return InteractionResult.PASS;
      }
      StorageTier[] fromTo = tiers(held);
      // a wrong tier (or a chest tier crates don't have, like Iron Chests' DIRT) does nothing: the crate just opens
      if (fromTo == null || crate.tier() != fromTo[0] || !player.mayBuild() || player.isSpectator()) {
         return InteractionResult.PASS;
      }
      // both sides agree it's an upgrade, so the client swings and doesn't open the crate; the server does the work
      if (level.isClientSide) {
         return InteractionResult.SUCCESS;
      }
      if (!StorageUpgrades.upgradeInPlace(level, pos, fromTo[0], fromTo[1])) {
         return InteractionResult.PASS;
      }
      if (!player.getAbilities().instabuild) {
         held.shrink(1);   // used up, like the chest upgrade (kept in creative)
      }
      return InteractionResult.CONSUME;
   }

   /** The upgrade item's {source, target} as crate tiers, or null when it can't be read or crates lack a tier. */
   private static StorageTier[] tiers(ItemStack upgrade) {
      if (!lookedUp) lookUp(upgrade.getItem().getClass());
      if (typeField == null) return null;
      try {
         Object type = typeField.get(upgrade.getItem());
         StorageTier from = tier(((Enum<?>) sourceField.get(type)).name());
         StorageTier to = tier(((Enum<?>) targetField.get(type)).name());
         return from == null || to == null ? null : new StorageTier[]{from, to};
      } catch (ReflectiveOperationException | ClassCastException e) {
         return null;
      }
   }

   /** ChestUpgradeItem.type (IronChestsUpgradeType) and its source / target (IronChestsTypes). */
   private static synchronized void lookUp(Class<?> itemClass) {
      if (lookedUp) return;
      lookedUp = true;
      try {
         Field type = itemClass.getDeclaredField("type");
         type.setAccessible(true);
         Field source = type.getType().getField("source");
         Field target = type.getType().getField("target");
         typeField = type;
         sourceField = source;
         targetField = target;
      } catch (ReflectiveOperationException | RuntimeException e) {
         // a different Iron Chests version: say so once, and the upgrade items just don't work on crates
         LOGGER.warn("Iron Chests' upgrade items can't upgrade crates: {} has no upgrade type where expected",
                 itemClass.getName(), e);
      }
   }

   /** The crate tier with this name, or null if crates have no such tier. */
   private static StorageTier tier(String name) {
      try {
         return StorageTier.valueOf(name);
      } catch (IllegalArgumentException e) {
         return null;
      }
   }
}
