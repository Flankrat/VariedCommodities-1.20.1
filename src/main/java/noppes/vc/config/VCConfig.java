package noppes.vc.config;

import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraftforge.common.ForgeConfigSpec;
import noppes.vc.blocks.storage.StorageTier;
import org.apache.commons.lang3.tuple.Pair;

/**
 * 1.12 的自定义 @ConfigProp + ConfigLoader 在 1.20.1 由 ForgeConfigSpec 取代：
 * 配置值是惰性的 ConfigValue，必须在配置加载后再取，不能在静态初始化期读。
 * 数值类配置项与取值范围与 1.12 原版保持一致。
 *
 * <p><b>两条与时机有关的注意事项：</b>
 * <ol>
 * <li>附魔要不要注册这件事<b>读不到这里</b>——注册事件早于 Forge 加载配置。
 *     那一项由 {@link VCEarlyConfig} 在 mod 构造期直接读同一个 toml 文件，
 *     两者指向同一个键 {@code general.registerEnchantments}，不是两份真相。</li>
 * <li>配方开关<b>可以</b>读这里：数据包加载远晚于配置加载，
 *     Forge 的配方条件（{@code RecipeEnabledCondition}）在那时才求值。</li>
 * </ol>
 */
public final class VCConfig {

   public static final ForgeConfigSpec SPEC;
   private static final int DEFAULT_UPGRADE_COST = 4;
   private static final Common COMMON;

   public static final class Common {
      public final ForgeConfigSpec.BooleanValue registerEnchantments;
      public final ForgeConfigSpec.BooleanValue disableRecipes;
      public final ForgeConfigSpec.IntValue machineGunDamage;
      public final ForgeConfigSpec.IntValue musketDamage;
      public final ForgeConfigSpec.IntValue musketKnockback;
      public final ForgeConfigSpec.DoubleValue holyHandGrenadeStrength;
      public final ForgeConfigSpec.BooleanValue staffUsesXatMana;
      public final ForgeConfigSpec.DoubleValue staffXatManaCost;
      public final ForgeConfigSpec.DoubleValue wizardSetSpellCost;
      public final ForgeConfigSpec.DoubleValue wizardSetCooldown;
      public final ForgeConfigSpec.IntValue musketX407Pierce;
      public final ForgeConfigSpec.IntValue musketX407ReloadTicks;
      public final ForgeConfigSpec.IntValue machineGunX407SlowTicks;
      public final ForgeConfigSpec.IntValue machineGunX407SlowLevel;
      public final ForgeConfigSpec.DoubleValue machineGunX407Spread;
      public final ForgeConfigSpec.DoubleValue katanaNinjaAttackSpeed;
      public final ForgeConfigSpec.IntValue katanaNinjaKillSpeedTicks;
      public final ForgeConfigSpec.DoubleValue chickenSwordLaunch;
      public final ForgeConfigSpec.IntValue chickenSwordSlowFallTicks;
      public final ForgeConfigSpec.DoubleValue chickenSwordCowDropChance;
      public final ForgeConfigSpec.BooleanValue crateUpgrades;
      public final ForgeConfigSpec.BooleanValue ironChestsUpgrades;
      /** 升级到各档所需的材料数；木质档不是升级目标，不在表中。 */
      public final Map<StorageTier, ForgeConfigSpec.IntValue> crateUpgradeCosts;
      /** 配方名 → 开关，逐条对应 {@link VCRecipeNames#ALL}。 */
      public final Map<String, ForgeConfigSpec.BooleanValue> recipes;

      Common(ForgeConfigSpec.Builder b) {
         b.push("general");
         this.registerEnchantments = b
                 .comment("Register Varied Commodities' four enchantments (damage/poison/confusion/infinite).",
                         "Default off: they only apply to VC guns and staffs and would otherwise",
                         "dilute the enchanting table for everyone else.",
                         "Takes effect on restart -- registration happens once at startup.")
                 .define("registerEnchantments", false);
         this.disableRecipes = b
                 .comment("Master switch: disables every Varied Commodities recipe,",
                         "regardless of the per-recipe toggles below.")
                 .define("disableRecipes", false);
         this.machineGunDamage = b.comment("Damage from Machine Gun")
                 .defineInRange("machineGunDamage", 4, 0, 1000);
         this.musketDamage = b.comment("Damage from Musket")
                 .defineInRange("musketDamage", 16, 0, 1000);
         this.musketKnockback = b.comment("Bonus knockback from Musket")
                 .defineInRange("musketKnockback", 0, 0, 100);
         this.holyHandGrenadeStrength = b.comment("Holy Hand Grenade Explosion Strength")
                 .defineInRange("holyHandGrenadeStrength", 10.0D, 0.0D, 100.0D);
         b.pop();

         b.comment("Magic (additions of this port): links to Trinkets and Baubles (XAT) mana",
                         "and Electroblob's Wizardry. Each part only does something when that mod is installed.")
                 .push("magic");
         this.staffUsesXatMana = b.comment("With Trinkets and Baubles (XAT) installed, staffs pay for each shot from the",
                         "player's XAT mana bar (like Electroblob's Wizardry wands in this pack) instead of",
                         "using up a Mana item. Without XAT, staffs always use Mana items.")
                 .define("staffUsesXatMana", true);
         this.staffXatManaCost = b.comment("XAT mana a staff shot costs.")
                 .defineInRange("staffXatManaCost", 10.0D, 0.0D, 10000.0D);
         this.wizardSetSpellCost = b.comment("With Electroblob's Wizardry installed, wearing the whole wizard set (hat, robe and",
                         "pants) makes every spell this much cheaper (0.05 = 5%), whatever its element.")
                 .defineInRange("wizardSetSpellCostReduction", 0.05D, 0.0D, 1.0D);
         this.wizardSetCooldown = b.comment("Same, for spell cooldowns (0.05 = 5% shorter).")
                 .defineInRange("wizardSetCooldownReduction", 0.05D, 0.0D, 1.0D);
         b.pop();

         b.comment("Set weapons (additions of this port): weapons that do more with their armour set.")
                 .push("set_weapons");
         this.musketX407Pierce = b.comment("With the whole X407 set on, musket shots go through this many extra targets.")
                 .defineInRange("musketX407Pierce", 2, 0, 100);
         this.musketX407ReloadTicks = b.comment("With the whole X407 set on, ticks the musket takes to reload (normally 60).")
                 .defineInRange("musketX407ReloadTicks", 30, 1, 60);
         this.machineGunX407SlowTicks = b.comment("With the whole X407 set on, ticks of Slowness each machine gun hit gives (0 disables).")
                 .defineInRange("machineGunX407SlowTicks", 40, 0, 6000);
         this.machineGunX407SlowLevel = b.comment("Level of that Slowness (2 = Slowness II).")
                 .defineInRange("machineGunX407SlowLevel", 2, 1, 10);
         this.machineGunX407Spread = b.comment("With the whole X407 set on, the machine gun's spread (normally 2.0; lower is more accurate, 0 = dead straight).")
                 .defineInRange("machineGunX407Spread", 0.5D, 0.0D, 2.0D);
         this.katanaNinjaAttackSpeed = b.comment("With the ninja set on, the katana in the main hand attacks this much faster (0.3 = +30%).")
                 .defineInRange("katanaNinjaAttackSpeed", 0.3D, 0.0D, 10.0D);
         this.katanaNinjaKillSpeedTicks = b.comment("With the ninja set on, a katana kill gives Speed III for this many ticks. 0 disables.")
                 .defineInRange("katanaNinjaKillSpeedTicks", 60, 0, 6000);
         this.chickenSwordLaunch = b.comment("Upward push the chicken sword gives the mob it hits (0 disables).")
                 .defineInRange("chickenSwordLaunch", 0.6D, 0.0D, 5.0D);
         this.chickenSwordSlowFallTicks = b.comment("Ticks of Slow Falling the chicken sword gives the mob it hits (0 disables).")
                 .defineInRange("chickenSwordSlowFallTicks", 60, 0, 6000);
         this.chickenSwordCowDropChance = b.comment("With the cow leather set on, chance a chicken sword hit makes the mob drop an egg or leather.")
                 .defineInRange("chickenSwordCowDropChance", 0.1D, 0.0D, 1.0D);
         b.pop();

         b.comment("Crate upgrades (an addition of this port, not in the original mod):",
                         "sneak + right-click a crate while holding the material of a higher tier",
                         "to upgrade it in place. Contents are kept and tiers may be skipped.",
                         "Capacities are fixed on purpose -- they are part of the save data.")
                 .push("crateUpgrades");
         this.crateUpgrades = b.comment("Allow upgrading crates.")
                 .define("enabled", true);
         this.ironChestsUpgrades = b.comment("With Iron Chests installed, its upgrade items (Wood to Iron, Iron to Gold...)",
                         "also upgrade crates, tier for tier, like they upgrade its chests. Separate from \"enabled\"",
                         "(the material upgrades above), so either can be used without the other.")
                 .define("ironChestsUpgrades", true);
         Map<StorageTier, ForgeConfigSpec.IntValue> costs = new EnumMap<>(StorageTier.class);
         for (StorageTier tier : StorageTier.values()) {
            if (tier.material() != null) {
               costs.put(tier, b.comment("Materials consumed when upgrading a crate to the "
                               + tier.getSerializedName() + " tier (" + tier.size() + " slots).")
                       .defineInRange(tier.getSerializedName() + "Cost", DEFAULT_UPGRADE_COST, 1, 64));
            }
         }
         this.crateUpgradeCosts = Collections.unmodifiableMap(costs);
         b.pop();

         b.comment("One switch per recipe. Turning one off means that recipe is never loaded",
                         "at all -- it does not show up in JEI or the recipe book either.",
                         "Takes effect on the next datapack reload (/reload or rejoining the world).",
                         "",
                         "NOTE: everything defaults to OFF except the carpentry bench and the",
                         "crates. Varied Commodities is mostly a decoration mod, so recipes are",
                         "opt-in -- turn on whatever you want.",
                         "Most VC recipes are larger than 3x3 and can only be made at the carpentry",
                         "bench; the bench itself is 3x3 and works on a normal crafting table.")
                 .push("recipes");
         Map<String, ForgeConfigSpec.BooleanValue> map = new LinkedHashMap<>();
         for (String name : VCRecipeNames.ALL) {
            map.put(name, b.define(name, VCRecipeNames.DEFAULT_ON.contains(name)));
         }
         this.recipes = Collections.unmodifiableMap(map);
         b.pop();
      }
   }

   static {
      Pair<Common, ForgeConfigSpec> pair = new ForgeConfigSpec.Builder().configure(Common::new);
      COMMON = pair.getLeft();
      SPEC = pair.getRight();
   }

   private VCConfig() {
   }

   /**
    * 这条配方要不要装进配方表。
    *
    * <p>配置没加载时一律放行：那说明求值时机比预期早了，宁可多给配方也不要凭空少东西。
    */
   public static boolean recipeEnabled(String name) {
      if (!SPEC.isLoaded()) {
         return true;
      }
      if (COMMON.disableRecipes.get()) {
         return false;
      }
      ForgeConfigSpec.BooleanValue value = COMMON.recipes.get(name);
      return value == null || value.get();
   }

   public static int machineGunDamage() {
      return COMMON.machineGunDamage.get();
   }

   public static int musketDamage() {
      return COMMON.musketDamage.get();
   }

   public static int musketKnockback() {
      return COMMON.musketKnockback.get();
   }

   public static float holyHandGrenadeStrength() {
      return COMMON.holyHandGrenadeStrength.get().floatValue();
   }

   /** Staffs use XAT mana (when XAT is installed); on when the config isn't loaded yet. */
   public static boolean staffUsesXatMana() {
      return !SPEC.isLoaded() || COMMON.staffUsesXatMana.get();
   }

   public static float staffXatManaCost() {
      return SPEC.isLoaded() ? COMMON.staffXatManaCost.get().floatValue() : 10.0F;
   }

   /** Wizard set reductions as fractions (0.05 = 5%). */
   public static double wizardSetSpellCost() {
      return SPEC.isLoaded() ? COMMON.wizardSetSpellCost.get() : 0.05D;
   }

   public static double wizardSetCooldown() {
      return SPEC.isLoaded() ? COMMON.wizardSetCooldown.get() : 0.05D;
   }

   // set weapons; the fallbacks are the defaults
   public static int musketX407Pierce() {
      return SPEC.isLoaded() ? COMMON.musketX407Pierce.get() : 2;
   }

   public static int musketX407ReloadTicks() {
      return SPEC.isLoaded() ? COMMON.musketX407ReloadTicks.get() : 30;
   }

   public static int machineGunX407SlowTicks() {
      return SPEC.isLoaded() ? COMMON.machineGunX407SlowTicks.get() : 40;
   }

   public static int machineGunX407SlowLevel() {
      return SPEC.isLoaded() ? COMMON.machineGunX407SlowLevel.get() : 2;
   }

   public static float machineGunX407Spread() {
      return SPEC.isLoaded() ? COMMON.machineGunX407Spread.get().floatValue() : 0.5F;
   }

   public static double katanaNinjaAttackSpeed() {
      return SPEC.isLoaded() ? COMMON.katanaNinjaAttackSpeed.get() : 0.3D;
   }

   public static int katanaNinjaKillSpeedTicks() {
      return SPEC.isLoaded() ? COMMON.katanaNinjaKillSpeedTicks.get() : 60;
   }

   public static double chickenSwordLaunch() {
      return SPEC.isLoaded() ? COMMON.chickenSwordLaunch.get() : 0.6D;
   }

   public static int chickenSwordSlowFallTicks() {
      return SPEC.isLoaded() ? COMMON.chickenSwordSlowFallTicks.get() : 60;
   }

   public static double chickenSwordCowDropChance() {
      return SPEC.isLoaded() ? COMMON.chickenSwordCowDropChance.get() : 0.1D;
   }

   /** 升级只发生在进世界之后，那时配置早已加载；未加载时按默认值（开启）处理。 */
   public static boolean crateUpgradesEnabled() {
      return !SPEC.isLoaded() || COMMON.crateUpgrades.get();
   }

   /** Iron Chests' upgrade items on crates; on when the config isn't loaded yet. */
   public static boolean ironChestsUpgradesEnabled() {
      return !SPEC.isLoaded() || COMMON.ironChestsUpgrades.get();
   }

   public static int crateUpgradeCost(StorageTier tier) {
      ForgeConfigSpec.IntValue cost = COMMON.crateUpgradeCosts.get(tier);
      return cost == null || !SPEC.isLoaded() ? DEFAULT_UPGRADE_COST : cost.get();
   }
}
