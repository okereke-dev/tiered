package draylar.tiered.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import draylar.tiered.Tiered;
import draylar.tiered.api.ModifierUtils;
import draylar.tiered.config.ConfigInit;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

@Mixin(Item.class)
public class ItemMixin {

    // onCraftedBy in ItemStack class does get called too and get called in CraftingResultSlot
    // but is air at onTakeItem in CraftingResultSlot when quick crafting is used
    //
    // 1.21.1 -> 26.2: Item.onCraftByPlayer(ItemStack, World, PlayerEntity) was renamed to
    // onCraftedBy(ItemStack, Player) - it no longer takes a Level parameter. World access is
    // obtained through the player instead. Verified via javap against Item.class in the 26.2
    // merged-deobf jar.
    @Inject(method = "onCraftedBy", at = @At("TAIL"))
    private void onCraftByPlayerMixin(ItemStack stack, Player player, CallbackInfo info) {
        if (!player.level().isClientSide() && !stack.isEmpty() && ConfigInit.CONFIG.craftingModifier) {
            ModifierUtils.setItemStackAttribute(player, stack, false);
        }
    }

    // 1.21.1 -> 26.2: Item.onCraft(ItemStack, World) was renamed to onCraftedPostProcess(ItemStack, Level).
    @Inject(method = "onCraftedPostProcess", at = @At("TAIL"))
    private void onCraftMixin(ItemStack stack, Level world, CallbackInfo info) {
        if (!world.isClientSide() && !stack.isEmpty() && ConfigInit.CONFIG.craftingModifier) {
            ModifierUtils.setItemStackAttribute(null, stack, false);
        }
    }

    // 1.21.1 -> 26.2: Item.getItemBarStep(ItemStack) was renamed to getBarWidth(ItemStack).
    @Inject(method = "getBarWidth", at = @At("HEAD"), cancellable = true)
    private void getItemBarStepMixin(ItemStack stack, CallbackInfoReturnable<Integer> info) {
        if (stack.get(Tiered.TIER) != null && stack.get(Tiered.TIER).durable() > 0f) {
            info.setReturnValue(Math.round(13.0f - (float) stack.getDamageValue() * 13.0f / (float) stack.getMaxDamage()));
        }
    }

    // 1.21.1 -> 26.2: Item.getItemBarColor(ItemStack) was renamed to getBarColor(ItemStack).
    @Inject(method = "getBarColor", at = @At("HEAD"), cancellable = true)
    private void getItemBarColorMixin(ItemStack stack, CallbackInfoReturnable<Integer> info) {
        if (stack.get(Tiered.TIER) != null && stack.get(Tiered.TIER).durable() > 0f) {
            float f = Math.max(0.0f, ((float) stack.getMaxDamage() - (float) stack.getDamageValue()) / (float) stack.getMaxDamage());
            info.setReturnValue(Mth.hsvToRgb(f / 3.0f, 1.0f, 1.0f));
        }
    }

}
