package draylar.tiered.client;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

/**
 * Plain (non-mixin) holder used to thread Tiered's attribute-tooltip state across a class
 * boundary that vanilla 26.2 introduced.
 * <p>
 * In 1.21.1, all of the tooltip formatting for attribute modifiers lived on {@code ItemStack}
 * itself, so a single mixin could stash state in {@code @Unique} instance fields and read it back
 * later in the same mixin class.
 * <p>
 * In 26.2, {@code ItemStack.addAttributeTooltips(...)} still starts the process with {@code this}
 * bound to the ItemStack, but the per-modifier line formatting was extracted into
 * {@code ItemAttributeModifiers.Display.Default.apply(Consumer, Player, Holder, AttributeModifier)}
 * - an entirely different (and stateless) class that has no reference back to the ItemStack being
 * rendered. Two separate mixin classes now need to cooperate: {@code ItemStackClientMixin}
 * (mixed into {@code ItemStack}) populates this holder while the tooltip is being built, and
 * {@code ItemAttributeModifiersDisplayMixin} (mixed into {@code Display.Default}) reads it back
 * while formatting each modifier line.
 * <p>
 * This relies on attribute tooltip construction being synchronous and non-reentrant for a given
 * stack (true both for the client tooltip renderer and for any server-side usage), so a single
 * static holder - reset at the start of each {@code addAttributeTooltips} call and cleared at the
 * end - is sufficient without needing a ThreadLocal.
 */
public final class TieredAttributeTooltipContext {

    private static boolean tiered = false;
    private static boolean slotInfo = false;
    private static final Map<Holder<Attribute>, List<AttributeModifier>> TIERED_MAP = new HashMap<>();

    private TieredAttributeTooltipContext() {
    }

    /**
     * Resets all state. Must be called at the start of every {@code addAttributeTooltips}
     * invocation, before anything else touches this holder.
     */
    public static void reset() {
        tiered = false;
        slotInfo = false;
        TIERED_MAP.clear();
    }

    public static boolean isTiered() {
        return tiered;
    }

    public static void setTiered(boolean value) {
        tiered = value;
    }

    public static boolean isSlotInfo() {
        return slotInfo;
    }

    public static void setSlotInfo(boolean value) {
        slotInfo = value;
    }

    public static Map<Holder<Attribute>, List<AttributeModifier>> tieredMap() {
        return TIERED_MAP;
    }
}
