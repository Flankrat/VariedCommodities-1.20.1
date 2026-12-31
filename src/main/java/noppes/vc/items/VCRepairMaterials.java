package noppes.vc.items;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.Tags;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * What repairs each material, by name: the {@link VCTier} and {@link VCArmorMaterial} constants, and the first word
 * of a shield's or armor piece's id. Each one is the material its recipes use: planks for wood, cobblestone-type stone,
 * iron/gold ingots, diamonds, emeralds, bronze ingots (the forge tag), the mod's demonic and mithril ingots, and packed
 * ice for frost. The original mod set no repair items at all, so nothing from it could be repaired in an anvil (or
 * reforged by mods that use the repair item, like Quality Equipment).
 */
public final class VCRepairMaterials {

   private static final Map<String, Supplier<Ingredient>> BY_MATERIAL = Map.ofEntries(
           Map.entry("wood", () -> Ingredient.of(ItemTags.PLANKS)),
           Map.entry("wooden", () -> Ingredient.of(ItemTags.PLANKS)),
           Map.entry("stone", () -> Ingredient.of(ItemTags.STONE_TOOL_MATERIALS)),
           Map.entry("iron", () -> Ingredient.of(Tags.Items.INGOTS_IRON)),
           Map.entry("gold", () -> Ingredient.of(Tags.Items.INGOTS_GOLD)),
           Map.entry("golden", () -> Ingredient.of(Tags.Items.INGOTS_GOLD)),
           Map.entry("diamond", () -> Ingredient.of(Tags.Items.GEMS_DIAMOND)),
           Map.entry("emerald", () -> Ingredient.of(Tags.Items.GEMS_EMERALD)),
           Map.entry("bronze", () -> Ingredient.of(TagKey.create(Registries.ITEM, new ResourceLocation("forge", "ingots/bronze")))),
           Map.entry("demonic", () -> item("variedcommodities:ingot_demonic")),
           Map.entry("mithril", () -> item("variedcommodities:ingot_mithril")),
           Map.entry("frost", () -> Ingredient.of(Items.PACKED_ICE)));

   /** Built once per material, the first time it's asked for (tags are read when tested, so this is safe early). */
   private static final Map<String, Ingredient> CACHE = new ConcurrentHashMap<>();

   private VCRepairMaterials() {
   }

   /** The repair ingredient for a material name (case doesn't matter), or {@link Ingredient#EMPTY} when it has none. */
   public static Ingredient forMaterial(String name) {
      String key = name.toLowerCase(Locale.ROOT);
      Supplier<Ingredient> supplier = BY_MATERIAL.get(key);
      return supplier == null ? Ingredient.EMPTY : CACHE.computeIfAbsent(key, k -> supplier.get());
   }

   /** A shield repairs with the material its id starts with (iron_shield_round -> iron); the NPC-only shields have none. */
   public static boolean shieldRepairs(ItemStack shield, ItemStack repair) {
      Ingredient ingredient = byIdPrefix(shield, false);
      return ingredient != null && ingredient.test(repair);
   }

   /**
    * Armor repairs with the material its id names, after an optional "full_" (demonic_chest, full_wooden_head).
    * Returns null when the id names no material (costumes, crowns), so the armor material's own rule applies.
    */
   public static Boolean armorRepairs(ItemStack armor, ItemStack repair) {
      Ingredient ingredient = byIdPrefix(armor, true);
      return ingredient == null ? null : ingredient.test(repair);
   }

   /** The ingredient for the first word of the item's id, or null when that word isn't a material. */
   private static Ingredient byIdPrefix(ItemStack stack, boolean skipFull) {
      ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
      if (id == null) return null;
      String path = id.getPath();
      if (skipFull && path.startsWith("full_")) path = path.substring(5);   // full_iron_chest -> iron_chest
      int underscore = path.indexOf('_');
      if (underscore < 0) return null;
      Ingredient ingredient = forMaterial(path.substring(0, underscore));
      return ingredient.isEmpty() ? null : ingredient;
   }

   private static Ingredient item(String id) {
      Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
      return item == null || item == Items.AIR ? Ingredient.EMPTY : Ingredient.of(item);
   }
}
