package draylar.tiered.mixin.access;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.Optional;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

// Style.create(...) gained a new Optional<Integer> shadowColor param (2nd
// position) and its trailing font param changed from Optional<Identifier> to
// Optional<FontDescription> - this accessor's own parameter list must match
// the REAL 11-arg descriptor exactly, not just the method name (this was
// missed on the first pass and crashed Mixin's accessor-generation phase at
// boot: "No candidates were found matching create(...)10-arg signature...").
@Mixin(Style.class)
public interface StyleAccessor {

    @Invoker("create")
    static Style invokeOf(Optional<TextColor> color, Optional<Integer> shadowColor, Optional<Boolean> bold, Optional<Boolean> italic, Optional<Boolean> underlined, Optional<Boolean> strikethrough,
            Optional<Boolean> obfuscated, Optional<ClickEvent> optional, Optional<HoverEvent> optional2, Optional<String> optional3, Optional<FontDescription> optional4) {
        throw new AssertionError("This shouldn't happen!");
    }

}
