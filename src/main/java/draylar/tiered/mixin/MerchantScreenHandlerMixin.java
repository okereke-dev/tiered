package draylar.tiered.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import draylar.tiered.api.ModifierUtils;
import draylar.tiered.config.ConfigInit;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;

@Mixin(MerchantMenu.class)
public abstract class MerchantScreenHandlerMixin extends AbstractContainerMenu {

    public MerchantScreenHandlerMixin(MenuType<?> type, int syncId) {
        super(type, syncId);
    }

    // 1.21.1 -> 26.2: MerchantScreenHandler.quickMove(PlayerEntity, int) was renamed to
    // quickMoveStack(Player, int); ScreenHandler.insertItem(ItemStack, int, int, boolean) was
    // renamed to moveItemStackTo(ItemStack, int, int, boolean). Verified via javap -c -l that
    // quickMoveStack still has the same 4-branch structure with 4 moveItemStackTo calls and the
    // same two ItemStack locals in scope ("clicked" then "stack"), so at.ordinal = 0 (first
    // moveItemStackTo call) and the outer ordinal = 1 (second ItemStack-typed local, i.e. "stack")
    // still select the exact same variable as before.
    @ModifyVariable(method = "quickMoveStack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/MerchantMenu;moveItemStackTo(Lnet/minecraft/world/item/ItemStack;IIZ)Z", ordinal = 0), ordinal = 1)
    private ItemStack quickMoveMixin(ItemStack original) {
        if (ConfigInit.CONFIG.merchantModifier) {
            ModifierUtils.setItemStackAttribute(null, original, false);
        }
        return original;
    }
}
