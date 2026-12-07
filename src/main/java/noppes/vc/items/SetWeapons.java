package noppes.vc.items;

import java.util.List;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import noppes.vc.VariedCommodities;
import noppes.vc.config.VCConfig;
import noppes.vc.init.VCArmors;
import noppes.vc.init.VCItems;
import noppes.vc.init.VCWeapons;

/**
 * Set weapons: Varied Commodities weapons that do more while their armour set is worn (numbers in the [set_weapons]
 * config).
 * <ul>
 *    <li>Musket + whole X407 set: Power Shot, shots go through extra targets and it reloads faster ({@link ItemMusket}).</li>
 *    <li>Machine gun + whole X407 set: Suppressing Fire, hits slow the target and the shots spread less
 *    ({@link ItemMachineGun}).</li>
 *    <li>Katana + ninja set: Swift Strikes, faster attacks with the katana in the main hand and Speed III on a kill.</li>
 *    <li>Chicken sword (+ cow leather set): see {@link ItemChickenSword}.</li>
 * </ul>
 * The set checks look at the worn armour directly, so they work without any other mod. Each weapon's tooltip
 * explains its bonus and lights it up while the set is worn.
 */
@Mod.EventBusSubscriber(modid = VariedCommodities.MODID)
public final class SetWeapons {

   // fixed id, so the katana modifier is replaced rather than stacked
   private static final UUID KATANA_SPEED_ID = UUID.fromString("6b1f6c1e-3a4e-4d0b-9f7e-0c5d2a9e7b21");

   private SetWeapons() {
   }

   /** Head, chest, legs and boots all X407. */
   public static boolean wearingX407(LivingEntity entity) {
      return entity.getItemBySlot(EquipmentSlot.HEAD).is(VCArmors.X407_HEAD.get())
              && entity.getItemBySlot(EquipmentSlot.CHEST).is(VCArmors.X407_CHEST.get())
              && entity.getItemBySlot(EquipmentSlot.LEGS).is(VCArmors.X407_LEGS.get())
              && entity.getItemBySlot(EquipmentSlot.FEET).is(VCArmors.X407_BOOTS.get());
   }

   /** Ninja head, chest and legs (the set has no boots). */
   public static boolean wearingNinja(LivingEntity entity) {
      return entity.getItemBySlot(EquipmentSlot.HEAD).is(VCArmors.NINJA_HEAD.get())
              && entity.getItemBySlot(EquipmentSlot.CHEST).is(VCArmors.NINJA_CHEST.get())
              && entity.getItemBySlot(EquipmentSlot.LEGS).is(VCArmors.NINJA_LEGS.get());
   }

   /** The whole cow leather set. */
   public static boolean wearingCow(LivingEntity entity) {
      return entity.getItemBySlot(EquipmentSlot.HEAD).is(VCArmors.COW_LEATHER_HEAD.get())
              && entity.getItemBySlot(EquipmentSlot.CHEST).is(VCArmors.COW_LEATHER_CHEST.get())
              && entity.getItemBySlot(EquipmentSlot.LEGS).is(VCArmors.COW_LEATHER_LEGS.get())
              && entity.getItemBySlot(EquipmentSlot.FEET).is(VCArmors.COW_LEATHER_BOOTS.get());
   }

   /** Armour or main hand changed: katana attack speed on while the katana is held with the ninja set. Server only. */
   @SubscribeEvent
   public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
      if (!(event.getEntity() instanceof Player player) || player.level().isClientSide
              || (!event.getSlot().isArmor() && event.getSlot() != EquipmentSlot.MAINHAND)) {
         return;
      }
      AttributeInstance speed = player.getAttribute(Attributes.ATTACK_SPEED);
      if (speed == null) {
         return;
      }
      speed.removeModifier(KATANA_SPEED_ID);
      double bonus = VCConfig.katanaNinjaAttackSpeed();
      if (bonus > 0 && player.getMainHandItem().is(VCWeapons.KATANA.get()) && wearingNinja(player)) {
         speed.addTransientModifier(new AttributeModifier(KATANA_SPEED_ID, "VC ninja katana", bonus,
                 AttributeModifier.Operation.MULTIPLY_BASE));
      }
   }

   /**
    * Katana kill with the ninja set on: Speed III for a moment (one level above the Speed II a ninja set bonus may
    * already give, so it's noticeable).
    */
   @SubscribeEvent
   public static void onKill(LivingDeathEvent event) {
      int ticks = VCConfig.katanaNinjaKillSpeedTicks();
      if (ticks > 0 && event.getSource().getDirectEntity() instanceof Player player && !player.level().isClientSide
              && player.getMainHandItem().is(VCWeapons.KATANA.get()) && wearingNinja(player)) {
         player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, ticks, 2));
      }
   }

   /** Tooltip lines for the musket, katana and chicken sword. */
   @SubscribeEvent
   public static void onTooltip(ItemTooltipEvent event) {
      Item item = event.getItemStack().getItem();
      Player player = event.getEntity();
      List<Component> tip = event.getToolTip();
      if (item == VCWeapons.MUSKET.get()) {
         add(tip, "musket", player != null && wearingX407(player), VCConfig.musketX407Pierce(), VCConfig.musketX407ReloadTicks() / 20.0F);
      } else if (item == VCWeapons.MACHINE_GUN.get()) {
         // X407 set too, but its own bonus: Suppressing Fire
         add(tip, "machine_gun", player != null && wearingX407(player),
                 VCConfig.machineGunX407SlowLevel(), VCConfig.machineGunX407SlowTicks() / 20.0F);
      } else if (item == VCWeapons.KATANA.get()) {
         add(tip, "katana", player != null && wearingNinja(player),
                 Math.round(VCConfig.katanaNinjaAttackSpeed() * 100), VCConfig.katanaNinjaKillSpeedTicks() / 20.0F);
      } else if (item == VCItems.CHICKEN_SWORD.get()) {
         tip.add(Component.translatable("variedcommodities.tooltip.chicken_sword").withStyle(ChatFormatting.GRAY));
         add(tip, "chicken_sword", player != null && wearingCow(player), Math.round(VCConfig.chickenSwordCowDropChance() * 100));
      }
   }

   /** Header naming the set, then the bonus line; the bonus is lit up while the set is worn. */
   static void add(List<Component> tip, String key, boolean active, Object... args) {
      tip.add(Component.translatable("variedcommodities.tooltip.set_weapon." + key).withStyle(ChatFormatting.GOLD));
      tip.add(Component.translatable("variedcommodities.tooltip.set_weapon." + key + ".bonus", args)
              .withStyle(active ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GRAY));
   }
}
