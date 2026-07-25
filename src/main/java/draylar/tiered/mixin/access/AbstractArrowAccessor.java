package draylar.tiered.mixin.access;

import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

// AbstractArrow.getBaseDamage() was removed in 26.2 (only setBaseDamage(double)
// remains) - the base damage field itself is unchanged, just no longer
// publicly readable, so shadow it directly.
@Mixin(AbstractArrow.class)
public interface AbstractArrowAccessor {

    @Accessor("baseDamage")
    double getBaseDamage();
}
