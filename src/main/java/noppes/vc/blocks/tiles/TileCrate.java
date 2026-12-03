package noppes.vc.blocks.tiles;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.network.NetworkHooks;
import noppes.vc.blocks.BlockCrate;
import noppes.vc.blocks.storage.StorageTier;
import noppes.vc.containers.StorageMenu;
import noppes.vc.init.VCBlockEntities;

/**
 * 箱子类容器的方块实体，槽位数随方块的 {@link StorageTier} 而定。
 *
 * <p><b>木桶与箱子共用本类。</b>原作 {@code TileCrate} 与 {@code TileBarrel} 的唯一差别是
 * {@code getName()} 返回不同的 lang 键；而 1.20.1 的界面标题直接取自方块的 descriptionId，
 * 这点差别自然消失，没必要留两个一模一样的类。
 *
 * <p>54 格的木质档仍用 {@link ChestMenu#sixRows}（即 {@code MenuType.GENERIC_9x6}）：
 * 原作的 {@code GuiCrate} 绑的就是原版贴图 {@code generic_54.png}，逐行抄的原版双箱界面。
 * 原版 MenuType 最大只到 9×6，更大的升级档位才走自建的 {@link StorageMenu}。
 */
public class TileCrate extends TileBasicContainer implements MenuProvider {

   /** How many item types a crystal crate shows inside it (Iron Chests' crystal chest shows 8 too). */
   public static final int DISPLAY_COUNT = 8;
   private static final String TAG_DISPLAY = "Display";

   private final StorageTier tier;
   /**
    * Crystal crates only: the most plentiful item types inside, one of each, for the renderer.
    * On the server it's what clients were last sent; on the client it's what to draw.
    */
   private List<ItemStack> display = List.of();

   public TileCrate(BlockPos pos, BlockState state) {
      this(pos, state, tierOf(state));
   }

   private TileCrate(BlockPos pos, BlockState state, StorageTier tier) {
      super(VCBlockEntities.CRATE.get(), pos, state, tier.size());
      this.tier = tier;
   }

   /** 构造期 state 已确定，按方块取档位是安全的（不涉及虚调子类方法）。 */
   private static StorageTier tierOf(BlockState state) {
      return state.getBlock() instanceof BlockCrate crate ? crate.tier() : StorageTier.WOOD;
   }

   /** 标题取方块自己的译名，箱子与木桶因此各显其名。 */
   @Override
   public Component getDisplayName() {
      return Component.translatable(getBlockState().getBlock().getDescriptionId());
   }

   /** 自建菜单的客户端要先知道档位才能摆出同样多的槽位，故随开界面的包一起下发。 */
   public void openFor(ServerPlayer player) {
      if (this.tier.usesVanillaMenu()) {
         player.openMenu(this);
      } else {
         NetworkHooks.openScreen(player, this, buf -> buf.writeByte(this.tier.ordinal()));
      }
   }

   @Override
   public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
      return this.tier.usesVanillaMenu()
              ? ChestMenu.sixRows(containerId, playerInventory, this)
              : new StorageMenu(containerId, playerInventory, this, this.tier);
   }

   // ── Crystal crate: show the contents ──────────────────────────────────

   /** The item types a crystal crate shows (client side), empty for every other tier. */
   public List<ItemStack> display() {
      return this.display;
   }

   /**
    * The top {@link #DISPLAY_COUNT} item types by total count, one item each. Same items with the
    * same NBT count as one type, so a crate of 20 stacks of cobblestone shows one cobblestone.
    */
   private List<ItemStack> topItems() {
      List<ItemStack> types = new ArrayList<>();   // one copy per type, count = total of that type
      for (ItemStack stack : items()) {
         if (stack.isEmpty()) {
            continue;
         }
         ItemStack same = null;
         for (ItemStack type : types) {
            if (ItemStack.isSameItemSameTags(type, stack)) {
               same = type;
               break;
            }
         }
         if (same == null) {
            types.add(stack.copy());
         } else {
            same.grow(stack.getCount());   // a copy, so it may go past 64; only used for sorting
         }
      }
      types.sort(Comparator.comparingInt(ItemStack::getCount).reversed());
      List<ItemStack> top = new ArrayList<>();
      for (int i = 0; i < Math.min(DISPLAY_COUNT, types.size()); i++) {
         top.add(types.get(i).copyWithCount(1));
      }
      return top;
   }

   /** True if both lists show the same item types in the same order. */
   private static boolean sameDisplay(List<ItemStack> a, List<ItemStack> b) {
      if (a.size() != b.size()) {
         return false;
      }
      for (int i = 0; i < a.size(); i++) {
         if (!ItemStack.isSameItemSameTags(a.get(i), b.get(i))) {
            return false;
         }
      }
      return true;
   }

   /**
    * Every change to the contents comes through here. A crystal crate sends its new top items to
    * players nearby, but only when they really changed: hoppers call this many times a second,
    * and moving items around without changing which types lead sends nothing.
    */
   @Override
   public void setChanged() {
      super.setChanged();
      if (this.tier != StorageTier.CRYSTAL || this.level == null || this.level.isClientSide) {
         return;
      }
      List<ItemStack> top = topItems();
      if (!sameDisplay(top, this.display)) {
         this.display = top;
         BlockState state = getBlockState();
         this.level.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_CLIENTS);
      }
   }

   /** Chunk load and block updates send this tag; a crystal crate adds its top items to it. */
   @Override
   public CompoundTag getUpdateTag() {
      CompoundTag tag = super.getUpdateTag();
      if (this.tier == StorageTier.CRYSTAL) {
         this.display = topItems();   // what the client gets now is what it was last sent
         ListTag list = new ListTag();
         for (ItemStack stack : this.display) {
            list.add(stack.save(new CompoundTag()));
         }
         tag.put(TAG_DISPLAY, list);
      }
      return tag;
   }

   /** Reads the top items on the client; on the server the tag (from disk) has none. */
   @Override
   public void load(CompoundTag tag) {
      super.load(tag);
      if (tag.contains(TAG_DISPLAY, Tag.TAG_LIST)) {
         List<ItemStack> shown = new ArrayList<>();
         for (Tag entry : tag.getList(TAG_DISPLAY, Tag.TAG_COMPOUND)) {
            ItemStack stack = ItemStack.of((CompoundTag) entry);
            if (!stack.isEmpty()) {
               shown.add(stack);
            }
         }
         this.display = shown;
      }
   }

   // ── 升级搬运 ─────────────────────────────────────────────────────────

   /**
    * 摘出全部内容并清空自身。必须在替换方块<b>之前</b>调用：
    * 否则 {@code BlockCrate#onRemove} 会把内容物全撒到地上。
    */
   public List<ItemStack> takeAll() {
      List<ItemStack> taken = new ArrayList<>(items());
      clearContent();
      return taken;
   }

   /**
    * 按原槽位写回，返回放不下的部分交给调用方处理。
    * 升级只会变大，正常不会有剩余；留这条出口是为了永远不吞物品。
    */
   public List<ItemStack> restore(List<ItemStack> contents) {
      List<ItemStack> overflow = new ArrayList<>();
      for (int i = 0; i < contents.size(); i++) {
         ItemStack stack = contents.get(i);
         if (stack.isEmpty()) {
            continue;
         }
         if (i < getContainerSize()) {
            items().set(i, stack);
         } else {
            overflow.add(stack);
         }
      }
      setChanged();
      return overflow;
   }
}
