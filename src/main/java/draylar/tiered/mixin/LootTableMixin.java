package draylar.tiered.mixin;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import draylar.tiered.api.ModifierUtils;
import draylar.tiered.config.ConfigInit;

@Mixin(LootTable.class)
public class LootTableMixin {

    // 1.21.1 -> 26.2: the anonymous lambda inside LootTable.createStackSplitter(ServerLevel, Consumer)
    // used to be exposed under the synthetic intermediary name "method_331". After full
    // deobfuscation in the 26.2 merged-deobf jar it resolves to the ordinary synthetic lambda name
    // lambda$createStackSplitter$0(ServerLevel, Consumer, ItemStack), which still calls
    // lootConsumer.accept(...) once for stacks that already fit (previously targeted via ordinal 0)
    // and once per split chunk inside a loop (previously ordinal 1, which needed fragile
    // LocalCapture.CAPTURE_FAILSOFT just to read back the split ItemStack local). Both call sites
    // pass the exact stack about to be handed off as their only argument, so a single @ModifyArg
    // with no ordinal restriction (it fires for both accept() calls; only one of them executes per
    // invocation of the lambda) replaces both old @Inject methods and removes locals capture
    // entirely. ServerLevel.isClientSide() is always false for a ServerLevel, so the old
    // "!world.isClientSide()" guard was redundant and has been dropped.
    @ModifyArg(method = "lambda$createStackSplitter$0", at = @At(value = "INVOKE", target = "Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V"))
    private static Object processStacksMixin(Object stackObj) {
        if (stackObj instanceof ItemStack itemStack && ConfigInit.CONFIG.lootContainerModifier) {
            ModifierUtils.setItemStackAttribute(null, itemStack, false);
        }
        return stackObj;
    }

    // 1.21.1 -> 26.2: LootTable.supplyInventory(Container, LootParams, long) was renamed to
    // fill(Container, LootParams, long); Inventory.setStack(int, ItemStack) was renamed to
    // Container.setItem(int, ItemStack). The old CAPTURE_FAILSOFT inject captured 6 locals just to
    // reach the ItemStack about to be placed (ordinal 1 of the setItem calls - the "real stack"
    // branch, as opposed to ordinal 0's ItemStack.EMPTY branch for over-filled containers).
    // Replaced with a targeted @ModifyArg on that argument so no locals capture is needed at all.
    // fill() is only ever invoked with a server-side LootParams/LootContext, so the old
    // "!lootContext.getLevel().isClientSide()" guard was redundant and has been dropped.
    @ModifyArg(method = "fill", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/Container;setItem(ILnet/minecraft/world/item/ItemStack;)V", ordinal = 1), index = 1)
    private ItemStack supplyInventoryMixin(ItemStack itemStack) {
        if (ConfigInit.CONFIG.lootContainerModifier) {
            ModifierUtils.setItemStackAttribute(null, itemStack, false);
        }
        return itemStack;
    }
}
