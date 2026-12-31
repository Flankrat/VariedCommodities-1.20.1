package noppes.vc.items;

import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tier;
import net.minecraft.world.level.Level;
import noppes.vc.config.VCConfig;

/**
 * The chicken sword, a meme weapon (it was a plain item with no damage before): a wooden-tier sword whose hits
 * cluck, puff feathers and launch the mob into the air with Slow Falling. With the whole cow leather set on, a hit
 * may also make the mob drop an egg or a piece of leather. Numbers in the [set_weapons] config.
 */
public class ItemChickenSword extends ItemWeaponBasic {

   public ItemChickenSword(Tier tier, int hitCost, Properties props) {
      super(tier, hitCost, props);
   }

   @Override
   public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
      super.hurtEnemy(stack, target, attacker);   // durability
      Level level = target.level();
      if (level.isClientSide) {
         return true;
      }
      // launch it up and let it float down
      double launch = VCConfig.chickenSwordLaunch();
      if (launch > 0) {
         target.setDeltaMovement(target.getDeltaMovement().add(0.0D, launch, 0.0D));
         target.hurtMarked = true;   // send the new motion to clients (players especially)
      }
      int slowFall = VCConfig.chickenSwordSlowFallTicks();
      if (slowFall > 0) {
         target.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, slowFall, 0));
      }
      level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.CHICKEN_HURT, SoundSource.PLAYERS,
              1.0F, 0.8F + level.getRandom().nextFloat() * 0.4F);
      if (level instanceof ServerLevel server) {
         server.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.FEATHER)),
                 target.getX(), target.getY() + target.getBbHeight() * 0.6D, target.getZ(), 12, 0.3D, 0.3D, 0.3D, 0.05D);
      }
      // cow set: sometimes the mob drops an egg or leather
      if (SetWeapons.wearingCow(attacker) && level.getRandom().nextDouble() < VCConfig.chickenSwordCowDropChance()) {
         target.spawnAtLocation(new ItemStack(level.getRandom().nextBoolean() ? Items.EGG : Items.LEATHER));
      }
      return true;
   }
   // tooltip lines: SetWeapons.onTooltip
}
