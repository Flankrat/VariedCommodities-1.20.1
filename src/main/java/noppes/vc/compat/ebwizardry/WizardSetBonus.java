package noppes.vc.compat.ebwizardry;

import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import noppes.vc.VariedCommodities;
import noppes.vc.config.VCConfig;
import noppes.vc.init.VCArmors;

/**
 * Wizard set bonus with Electroblob's Wizardry: wearing the whole Varied Commodities wizard set (hat, robe and pants)
 * makes every spell cheaper and its cooldown shorter, whatever the element (5% each by default, see the [magic] config).
 * <p>
 * Electroblob's Wizardry Redux reads two player attributes when a spell is cast, {@code ebwizardry:cast.cost} and
 * {@code ebwizardry:cast.cooldown}, and turns every modifier on them into a spell modifier (a MULTIPLY_TOTAL modifier
 * of -0.05 makes the spell cost 0.95 times as much). So the set bonus is just two attribute modifiers, added while the
 * set is worn. The attributes are found by name, so this needs nothing from Electroblob's Wizardry and does nothing
 * without it. The modifiers are transient (not saved): they're worked out again from the worn armour every time it
 * changes, including when the player joins.
 */
@Mod.EventBusSubscriber(modid = VariedCommodities.MODID)
public final class WizardSetBonus {

   private static final ResourceLocation COST = new ResourceLocation("ebwizardry", "cast.cost");
   private static final ResourceLocation COOLDOWN = new ResourceLocation("ebwizardry", "cast.cooldown");
   // fixed ids, so the modifier is replaced rather than stacked
   private static final UUID COST_ID = UUID.fromString("6b1f6c1e-3a4e-4d0b-9f7e-0c5d2a9e7a11");
   private static final UUID COOLDOWN_ID = UUID.fromString("6b1f6c1e-3a4e-4d0b-9f7e-0c5d2a9e7a12");

   private WizardSetBonus() {
   }

   /** Armour changed: add the modifiers when the whole set is on, take them off otherwise. Server side only. */
   @SubscribeEvent
   public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
      if (!(event.getEntity() instanceof Player player) || player.level().isClientSide
              || !event.getSlot().isArmor()) {
         return;
      }
      boolean full = wearingFullSet(player);
      apply(player, COST, COST_ID, "VC wizard set spell cost", full ? VCConfig.wizardSetSpellCost() : 0);
      apply(player, COOLDOWN, COOLDOWN_ID, "VC wizard set spell cooldown", full ? VCConfig.wizardSetCooldown() : 0);
   }

   /**
    * The set lines on each wizard piece, only when Electroblob's Wizardry is installed: how many pieces the player
    * wears, what the full set does (lit up while it's active) and that the Wooden Staff belongs to the set.
    */
   @SubscribeEvent
   public static void onTooltip(ItemTooltipEvent event) {
      Item item = event.getItemStack().getItem();
      if (!isWizardPiece(item) || !ModList.get().isLoaded("ebwizardry")) {
         return;
      }
      int worn = event.getEntity() == null ? 0 : piecesWorn(event.getEntity());
      boolean full = worn == 3;
      event.getToolTip().add(Component.translatable("variedcommodities.tooltip.wizard_set", worn)
              .withStyle(ChatFormatting.DARK_PURPLE));
      event.getToolTip().add(Component.translatable("variedcommodities.tooltip.wizard_set_bonus",
              Math.round(VCConfig.wizardSetSpellCost() * 100), Math.round(VCConfig.wizardSetCooldown() * 100))
              .withStyle(full ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GRAY));
      event.getToolTip().add(Component.translatable("variedcommodities.tooltip.wizard_set_staff")
              .withStyle(ChatFormatting.GRAY));
   }

   /** How many wizard set pieces the entity has on (0-3). */
   private static int piecesWorn(LivingEntity entity) {
      int worn = 0;
      if (entity.getItemBySlot(EquipmentSlot.HEAD).is(VCArmors.WIZARD_HEAD.get())) worn++;
      if (entity.getItemBySlot(EquipmentSlot.CHEST).is(VCArmors.WIZARD_CHEST.get())) worn++;
      if (entity.getItemBySlot(EquipmentSlot.LEGS).is(VCArmors.WIZARD_PANTS.get())) worn++;
      return worn;
   }

   public static boolean wearingFullSet(LivingEntity entity) {
      return entity.getItemBySlot(EquipmentSlot.HEAD).is(VCArmors.WIZARD_HEAD.get())
              && entity.getItemBySlot(EquipmentSlot.CHEST).is(VCArmors.WIZARD_CHEST.get())
              && entity.getItemBySlot(EquipmentSlot.LEGS).is(VCArmors.WIZARD_PANTS.get());
   }

   private static boolean isWizardPiece(Item item) {
      return item == VCArmors.WIZARD_HEAD.get() || item == VCArmors.WIZARD_CHEST.get() || item == VCArmors.WIZARD_PANTS.get();
   }

   /** Puts a -reduction MULTIPLY_TOTAL modifier on the attribute, or removes it when reduction is 0. */
   private static void apply(Player player, ResourceLocation id, UUID uuid, String name, double reduction) {
      Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(id);
      AttributeInstance instance = attribute == null ? null : player.getAttribute(attribute);
      if (instance == null) {
         return;   // Electroblob's Wizardry isn't installed (or doesn't give players this attribute)
      }
      instance.removeModifier(uuid);
      if (reduction > 0) {
         instance.addTransientModifier(new AttributeModifier(uuid, name, -reduction, AttributeModifier.Operation.MULTIPLY_TOTAL));
      }
   }
}
