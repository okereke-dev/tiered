package draylar.tiered.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import draylar.tiered.mixin.access.AbstractArrowAccessor;
import draylar.tiered.util.AttributeHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.level.Level;

// shootAll(...) -> shoot(...); the old locals-capture approach (recording every
// local variable slot of the 1.21.1 method body) is fragile across a heavily
// restructured method - retargeted to @WrapOperation on the specific
// createProjectile(...) call instead, which only needs its own arguments/
// return value, not the surrounding method's full local variable table.
@Mixin(ProjectileWeaponItem.class)
public class RangedWeaponItemMixin {

    @WrapOperation(method = "shoot", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ProjectileWeaponItem;createProjectile(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Z)Lnet/minecraft/world/entity/projectile/Projectile;"))
    private Projectile createProjectileMixin(ProjectileWeaponItem instance, Level world, LivingEntity shooter, ItemStack stack, ItemStack projectileStack, boolean critical, Operation<Projectile> original) {
        Projectile projectileEntity = original.call(instance, world, shooter, stack, projectileStack, critical);
        if (projectileEntity instanceof AbstractArrow persistentProjectileEntity && persistentProjectileEntity.getOwner() instanceof Player playerEntity) {
            persistentProjectileEntity.setBaseDamage(AttributeHelper.getExtraCritDamage(playerEntity, (float) ((AbstractArrowAccessor) persistentProjectileEntity).getBaseDamage()));
        }
        return projectileEntity;
    }

}
