package draylar.tiered.access;

// Plain (non-mixin) bridge interface: ArmorStandEntityMixin implements this to expose its
// @Unique isGenerated/isClient state to ArmorStandEquipMixin, which is mixed into a different
// class (LivingEntity) and therefore can't share @Unique fields with it directly. Must live
// outside the draylar.tiered.mixin package tree - Mixin's config claims that whole package for
// itself and refuses to let other code reference classes inside it directly.
public interface ArmorStandAccess {

    boolean tieredIsGenerated();

    boolean tieredIsClient();
}
