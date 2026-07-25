package draylar.tiered.mixin.client;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import draylar.tiered.client.TieredAttributeTooltipContext;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.component.ItemAttributeModifiers;

// 1.21.1 -> 26.2: the old ItemStack.appendAttributeModifierTooltip(Consumer, Player, Holder,
// AttributeModifier) - which had 3 mutually-exclusive branches, each ending in its own
// textConsumer.accept(...) call, previously targeted via ordinal 0/1/2 with fragile
// LocalCapture.CAPTURE_FAILSOFT to read back vanilla's computed display value - no longer exists
// on ItemStack at all. Vanilla moved all per-modifier tooltip line formatting into
// ItemAttributeModifiers.Display.Default.apply(Consumer, Player, Holder, AttributeModifier), a
// completely different, stateless record class with no reference back to the ItemStack being
// rendered. See draylar.tiered.client.TieredAttributeTooltipContext for how Tiered's tooltip state
// is threaded across that class boundary from ItemStackClientMixin.
//
// Rather than replicate the old 3-branch, locals-capturing approach against a method body that
// could easily be restructured again by Mojang, this hooks the Consumer.accept(Object) call
// (textually there's one call site per branch, but only one branch - and therefore one accept()
// call - ever executes per invocation of apply()) and appends Tiered's own modifier bonuses onto
// whatever Component vanilla already built for that line, instead of discarding and rebuilding it
// from scratch. This needs none of vanilla's internal "d"/"bl"/"e" locals - only the `attribute`
// and `modifier` method parameters, fetched safely via MixinExtras' @Local(argsOnly = true)
// instead of raw stack-frame local capture.
@Environment(EnvType.CLIENT)
@Mixin(ItemAttributeModifiers.Display.Default.class)
public abstract class ItemAttributeModifiersDisplayMixin {

    @WrapOperation(method = "apply", at = @At(value = "INVOKE", target = "Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V"))
    private void appendTieredAttributeModifierMixin(Consumer<Component> instance, Object componentObj, Operation<Void> original,
            @Local(argsOnly = true) Holder<Attribute> attribute, @Local(argsOnly = true) AttributeModifier modifier) {
        Map<Holder<Attribute>, List<AttributeModifier>> tieredMap = TieredAttributeTooltipContext.tieredMap();
        if (TieredAttributeTooltipContext.isTiered() && tieredMap.containsKey(attribute)) {
            List<AttributeModifier> tieredModifiers = tieredMap.get(attribute);
            for (AttributeModifier tieredModifier : tieredModifiers) {
                if (tieredModifier.is(modifier.id())) {
                    // this line IS one of Tiered's own injected modifiers - vanilla would
                    // otherwise print it a second time on its own, so suppress it entirely.
                    return;
                }
            }
            if (componentObj instanceof MutableComponent text) {
                for (AttributeModifier tieredModifier : tieredModifiers) {
                    double tieredValue;
                    if (tieredModifier.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_BASE
                            || tieredModifier.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL) {
                        tieredValue = tieredModifier.amount() * 100.0;
                    } else if (attribute.is(Attributes.KNOCKBACK_RESISTANCE)) {
                        tieredValue = tieredModifier.amount() * 10.0;
                    } else {
                        tieredValue = tieredModifier.amount();
                    }
                    boolean addition = tieredValue > 0;
                    text.append(CommonComponents.space());
                    text.append(Component.translatable("tiered.attribute.modifier", "(" + (addition ? "+" : "") + ItemAttributeModifiers.ATTRIBUTE_MODIFIER_FORMAT.format(tieredValue) + (tieredModifier.operation().id() > 0 ? "%" : "") + ")").withStyle(addition ? ChatFormatting.DARK_GREEN : ChatFormatting.RED));
                }
            }
        }
        original.call(instance, componentObj);
    }
}
