package noppes.vc.compat.xat;

import java.lang.reflect.Method;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.fml.ModList;
import noppes.vc.VariedCommodities;
import noppes.vc.config.VCConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Staff shots paid from Trinkets and Baubles' (XAT) mana bar, the same pool this pack's Electroblob's Wizardry wands
 * use (through XAT Wizardry Mana Bridge), instead of a Mana item. XAT isn't a dependency: its
 * {@code xzeroair.trinkets.capabilities.magic.MagicStats} is reached by reflection (its names aren't obfuscated), so
 * nothing here loads it unless XAT is installed.
 */
public final class XatMana {

   private static final Logger LOGGER = LoggerFactory.getLogger(VariedCommodities.MODID);
   private static final String MAGIC_STATS = "xzeroair.trinkets.capabilities.magic.MagicStats";

   // looked up once, the first time a staff asks; all null after a failed lookup
   private static Method get, canSpend, spend;
   private static boolean lookedUp;

   private XatMana() {
   }

   /** True when staffs should use XAT mana: XAT is installed, the lookup worked and the config allows it. */
   public static boolean active() {
      return VCConfig.staffUsesXatMana() && ModList.get().isLoaded("xat") && lookup();
   }

   /**
    * Takes {@code cost} XAT mana from the player. Returns false (and takes nothing) when the bar doesn't hold enough,
    * so the staff just doesn't fire, like running out of Mana items.
    */
   public static boolean trySpend(Player player, float cost) {
      if (cost <= 0) {
         return true;
      }
      try {
         Object stats = get.invoke(null, player);
         if (stats == null || !(Boolean) canSpend.invoke(stats, cost)) {
            return false;
         }
         spend.invoke(stats, cost);
         return true;
      } catch (ReflectiveOperationException | RuntimeException e) {
         LOGGER.warn("Couldn't take XAT mana for a staff shot", e);
         return false;
      }
   }

   private static synchronized boolean lookup() {
      if (!lookedUp) {
         lookedUp = true;
         try {
            Class<?> cls = Class.forName(MAGIC_STATS);
            get = cls.getMethod("get", LivingEntity.class);
            canSpend = cls.getMethod("canSpendMana", float.class);
            spend = cls.getMethod("spendMana", float.class);
         } catch (ReflectiveOperationException e) {
            get = canSpend = spend = null;
            LOGGER.warn("Trinkets and Baubles is installed but its MagicStats wasn't found; staffs use Mana items", e);
         }
      }
      return spend != null;
   }
}
