package noppes.vc.compat.ebwizardry;

import java.util.List;

import javax.annotation.Nullable;

import com.binaris.wizardry.api.content.item.IManaItem;
import com.binaris.wizardry.api.content.spell.Element;
import com.binaris.wizardry.api.content.spell.Spell;
import com.binaris.wizardry.api.content.spell.SpellTier;
import com.binaris.wizardry.api.content.util.CastItemDataHelper;
import com.binaris.wizardry.content.item.ArcaneTomeItem;
import com.binaris.wizardry.content.item.WandItem;
import com.binaris.wizardry.core.config.EBServerConfig;
import com.binaris.wizardry.core.platform.Services;
import com.binaris.wizardry.setup.registries.Elements;
import com.binaris.wizardry.setup.registries.SpellTiers;
import com.binaris.wizardry.setup.registries.Spells;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * The Wooden Staff as an Electroblob's Wizardry wand: a plain (Magic) wand that counts as the element of whatever
 * spell is selected on it. Every spell it casts gets the "wand of the same element" potency and progression bonus, and
 * it keeps the plain wand's extra upgrade slots. It levels up from Novice to Master like a wand, but stays a staff:
 * each tier is its own item (wooden_staff, wooden_staff_apprentice, ...), the same way Wizardry has one item per wand
 * tier, and an Arcane Tome swaps it for the next tier's staff instead of a normal wand.
 * <p>
 * The element per stack works through {@code IElementValue.getElement(ItemStack)}, which Wizardry uses when it works
 * out a spell's modifiers. On a Wizardry build without that method the staff still works as a plain Magic wand.
 */
public class StaffWandItem extends WandItem {

   public StaffWandItem(SpellTier tier) {
      super(tier, Elements.MAGIC);
   }

   /** The element of the selected spell (Magic when nothing is selected). */
   @Override
   public Element getElement(ItemStack stack) {
      Spell spell = CastItemDataHelper.getCurrentSpell(stack);
      return spell == null || spell == Spells.NONE ? Elements.MAGIC : spell.getElement();
   }

   /** Every tier is called "Wooden Staff"; the tier shows in Wizardry's own tooltip. */
   @Override
   public String getDescriptionId() {
      return "item.variedcommodities.wooden_staff";
   }

   /** The name takes the colour of the selected spell's element. */
   @Override
   public Component getName(ItemStack stack) {
      return Component.translatable(getDescriptionId()).withStyle(getElement(stack).getColor());
   }

   /** What makes the staff different from a normal wand. */
   @Override
   public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
      super.appendHoverText(stack, level, tooltip, flag);
      float potency = (getTier(stack).getLevel() + 1) * EBServerConfig.POTENCY_INCREASE_PER_TIER.get();
      tooltip.add(Component.translatable("variedcommodities.tooltip.staff.title", getTier(stack).getDescriptionFormatted())
              .withStyle(ChatFormatting.GOLD));
      tooltip.add(Component.translatable("variedcommodities.tooltip.staff.element",
              getElement(stack).getDescriptionFormatted()).withStyle(ChatFormatting.GRAY));
      tooltip.add(Component.translatable("variedcommodities.tooltip.staff.potency", Math.round(potency * 100))
              .withStyle(ChatFormatting.GRAY));
      tooltip.add(Component.translatable("variedcommodities.tooltip.staff.upgrades",
              EBServerConfig.NON_ELEMENTAL_UPGRADE_BONUS.get()).withStyle(ChatFormatting.GRAY));
      if (getTier(stack) != SpellTiers.MASTER) {
         tooltip.add(Component.translatable("variedcommodities.tooltip.staff.levels").withStyle(ChatFormatting.GRAY));
      }
   }

   /**
    * Wizardry's own tier upgrade, but the result is the next tier's staff instead of a normal wand. Same rules: a
    * higher tier's Arcane Tome, and enough progression when a player does it.
    */
   @Override
   protected ItemStack applyTierUpgrade(@Nullable Player player, ItemStack wand, ItemStack tomeStack) {
      SpellTier tier = getTier(wand);
      if (tier == SpellTiers.MASTER || !(tomeStack.getItem() instanceof ArcaneTomeItem tome)) {
         return wand;
      }
      SpellTier next = tome.getTier(tomeStack);
      if (next.getLevel() <= tier.getLevel()) {
         return wand;
      }
      int progression = CastItemDataHelper.getProgression(wand);
      if (player != null && progression < next.getProgression()) {
         return wand;
      }
      CastItemDataHelper.setProgression(wand, Math.max(0, progression - next.getProgression()));
      if (player != null) {
         Services.OBJECT_DATA.getWizardData(player).setTierReached(tier);
      }
      ItemStack staff = new ItemStack(StaffWand.forTier(next));
      staff.setTag(wand.getTag());   // spells, upgrades, sockets and name come along
      ((IManaItem) staff.getItem()).setMana(staff, getMana(wand));
      tomeStack.shrink(1);
      return staff;
   }
}
