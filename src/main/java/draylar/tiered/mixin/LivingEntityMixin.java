package draylar.tiered.mixin;

import draylar.tiered.mixin.access.ServerPlayerEntityAccessor;
import draylar.tiered.network.TieredServerPacket;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin extends Entity {

    @Mutable
    @Shadow
    @Final
    private static EntityDataAccessor<Float> DATA_HEALTH_ID;

    public LivingEntityMixin(EntityType<?> type, Level world) {
        super(type, world);
    }

    /**
     * Item attributes aren't applied until the player first ticks, which means any attributes such as bonus health are reset. This is annoying with health boosting armor.
     * <p>
     * 1.21.1 -> 26.2: LivingEntity.readCustomDataFromNbt(NbtCompound) was renamed to
     * readAdditionalSaveData(ValueInput). The setHealth(F)V call inside it still exists and is
     * still invoked on `this` (verified via javap -c against LivingEntity.class in the 26.2
     * merged-deobf jar), so only the enclosing method name and the target's package path needed
     * fixing here.
     * <p>
     * require = 0: LevelZ ships its own compat.TieredCompatMixin doing the exact same
     * setHealth(F)V redirect specifically for when TieredZ is present (same author lineage,
     * confirmed - it's designed to supersede this exact hack). With both mods installed, Mixin's
     * conflict resolution correctly skips one of the two identical redirects, but the default
     * require=1 (from this config's injectors.defaultRequire) then treats "my redirect didn't
     * apply because another mod's identical one already claimed the call site" as a fatal error
     * instead of the harmless no-op it actually is - confirmed via production boot logs showing
     * "Skipping tiered.mixins.json:LivingEntityMixin ... already redirected by
     * levelz.mixins.json:compat.TieredCompatMixin" immediately followed by a hard crash.
     */
    @Redirect(method = "readAdditionalSaveData", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;setHealth(F)V"), require = 0)
    private void readCustomDataFromNbtMixin(LivingEntity livingEntity, float health) {
        this.entityData.set(DATA_HEALTH_ID, health);
    }

    // 1.21.1 -> 26.2: LivingEntity.getEquipmentChanges() was renamed to
    // collectEquipmentChanges(Map<EquipmentSlot, ItemStack>) and now takes the destination map as
    // a parameter instead of building/returning one implicitly with no args.
    @Inject(method = "collectEquipmentChanges", at = @At(value = "TAIL"))
    private void getEquipmentChangesMixin(Map<EquipmentSlot, ItemStack> changes, CallbackInfoReturnable<Map<EquipmentSlot, ItemStack>> cir) {
        if (cir.getReturnValue() != null && (Object) this instanceof ServerPlayer serverPlayerEntity) {
            this.setHealth(this.getHealth() > this.getMaxHealth() ? this.getMaxHealth() : this.getHealth());
            TieredServerPacket.writeS2CHealthPacket(serverPlayerEntity);
            ((ServerPlayerEntityAccessor) serverPlayerEntity).setSyncedHealth(serverPlayerEntity.getHealth());
        }
    }

    @Shadow
    public float getHealth() {
        return 0f;
    }

    @Shadow
    public final float getMaxHealth() {
        return 0;
    }

    @Shadow
    public void setHealth(float health) {
    }

}
