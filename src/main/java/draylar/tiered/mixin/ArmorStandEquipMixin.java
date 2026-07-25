package draylar.tiered.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import draylar.tiered.api.ModifierUtils;
import draylar.tiered.config.ConfigInit;
import draylar.tiered.access.ArmorStandAccess;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;

// setItemSlot(EquipmentSlot,ItemStack) is declared on LivingEntity, not overridden by ArmorStand
// itself (confirmed via javap - ArmorStand's own bytecode has no such method), so this can't be
// a @Mixin(ArmorStand.class) hook the way the original 1.21.1 mod had it (Mixin requires the
// target method to exist in the exact class being transformed). Hooked on LivingEntity instead,
// restricted to ArmorStand instances via instanceof, reading the isGenerated/isClient state
// through ArmorStandAccess (implemented by ArmorStandEntityMixin).
@Mixin(LivingEntity.class)
public class ArmorStandEquipMixin {

    @Inject(method = "setItemSlot", at = @At("HEAD"))
    private void equipStackMixin(EquipmentSlot slot, ItemStack stack, CallbackInfo info) {
        if ((Object) this instanceof ArmorStand armorStand) {
            ArmorStandAccess access = (ArmorStandAccess) armorStand;
            if (!access.tieredIsClient() && access.tieredIsGenerated() && ConfigInit.CONFIG.lootContainerModifier) {
                ModifierUtils.setItemStackAttribute(null, stack, false);
            }
        }
    }

}
