package draylar.tiered.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CraftingMenu.class)
public class CraftingScreenHandlerMixin {

    // quickMove -> quickMoveStack (confirmed via ReforgeScreenHandler's own
    // override of this exact AbstractContainerMenu method elsewhere in this
    // mod). The old @At(INVOKE) target (a stale Yarn-mapped
    // ScreenHandlerContext.run descriptor) doesn't capture any locals and
    // isn't needed for this check - HEAD is simpler and just as correct here.
    // Inventory.items is now private; getNonEquipmentItems() returns the same
    // NonNullList<ItemStack>.
    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    public void quickMoveMixin(Player player, int slot, CallbackInfoReturnable<ItemStack> info) {
        if (!player.getInventory().getNonEquipmentItems().stream().anyMatch((entry) -> entry.isEmpty())) {
            info.setReturnValue(ItemStack.EMPTY);
        }

    }

}
