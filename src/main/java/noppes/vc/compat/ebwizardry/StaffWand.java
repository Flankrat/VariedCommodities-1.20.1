package noppes.vc.compat.ebwizardry;

import java.util.Map;

import com.binaris.wizardry.api.content.spell.SpellTier;
import com.binaris.wizardry.setup.registries.SpellTiers;

import net.minecraft.world.item.Item;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.RegistryObject;
import noppes.vc.init.VCItems;
import noppes.vc.init.VCWeapons;

/**
 * Registers the Wooden Staff's Electroblob's Wizardry wand form (see {@link StaffWandItem}). Only touched when
 * Electroblob's Wizardry is loaded, so Varied Commodities still runs without it (then the staff is the old
 * charge-and-shoot staff).
 * <p>
 * The Novice staff keeps the id {@code wooden_staff}; the higher tiers are {@code wooden_staff_apprentice},
 * {@code wooden_staff_advanced} and {@code wooden_staff_master}. They're not in the creative tab: you get them by
 * levelling a staff up.
 */
public final class StaffWand {

   public static final String MODID = "ebwizardry";

   private static RegistryObject<Item> apprentice;
   private static RegistryObject<Item> advanced;
   private static RegistryObject<Item> master;

   private StaffWand() {
   }

   /** Whether Electroblob's Wizardry is loaded, i.e. the staff is a wand. */
   public static boolean active() {
      return ModList.get().isLoaded(MODID);
   }

   /** The Novice staff (registered as wooden_staff by VCWeapons). */
   public static Item novice() {
      return new StaffWandItem(SpellTiers.NOVICE);
   }

   /** Registers the higher-tier staffs. Called once while items are being set up, only when active(). */
   public static void registerTiers() {
      apprentice = VCItems.ITEMS.register("wooden_staff_apprentice", () -> new StaffWandItem(SpellTiers.APPRENTICE));
      advanced = VCItems.ITEMS.register("wooden_staff_advanced", () -> new StaffWandItem(SpellTiers.ADVANCED));
      master = VCItems.ITEMS.register("wooden_staff_master", () -> new StaffWandItem(SpellTiers.MASTER));
   }

   /** The staff item of a tier. */
   public static Item forTier(SpellTier tier) {
      Map<SpellTier, RegistryObject<Item>> tiers = Map.of(SpellTiers.APPRENTICE, apprentice,
              SpellTiers.ADVANCED, advanced, SpellTiers.MASTER, master);
      RegistryObject<Item> item = tiers.get(tier);
      return item == null ? VCWeapons.WOODEN_STAFF.get() : item.get();
   }
}
