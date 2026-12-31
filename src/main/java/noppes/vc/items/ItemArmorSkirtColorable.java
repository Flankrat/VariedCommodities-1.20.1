package noppes.vc.items;

import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.DyeableLeatherItem;

/**
 * Dyeable skirt (the leather skirt).
 *
 * <p>In 1.12 the armor layer tinted every LEATHER-material armor piece with its dye colour
 * (default 10511680, leather brown), so the leather skirt drew the grey vanilla
 * {@code leather_layer_2} texture in brown without any extra code. Since 1.14 the armor layer
 * only tints items that implement {@link DyeableLeatherItem}, so a plain {@link ItemArmorSkirt}
 * renders that texture untinted (grey, like metal). Implementing the interface brings back the
 * brown default colour and the dyeing the original had; its default methods use the same
 * display/color NBT and default colour as the original {@code ItemArmor.getColor}.
 */
public class ItemArmorSkirtColorable extends ItemArmorSkirt implements DyeableLeatherItem {

   public ItemArmorSkirtColorable(ArmorMaterial material, String texture, Properties props) {
      super(material, texture, props);
   }
}
