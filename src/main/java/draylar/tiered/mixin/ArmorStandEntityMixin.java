package draylar.tiered.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import draylar.tiered.access.ArmorStandAccess;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

// writeCustomDataToNbt/readCustomDataFromNbt -> addAdditionalSaveData(ValueOutput)/
// readAdditionalSaveData(ValueInput); CompoundTag.getBoolean -> ValueInput.getBooleanOr(key,default).
// interactAt(Player,Vec3,InteractionHand) -> interact(Player,InteractionHand,Vec3) - renamed AND
// reordered, but ArmorStand still overrides it directly, confirmed via javap. setItemSlot is
// NOT overridden by ArmorStand itself (only inherited from LivingEntity) - Mixin requires the
// method to exist in the exact target class's own bytecode, so that hook moved to a separate
// mixin on LivingEntity guarded by an instanceof check (see ArmorStandEquipMixin). This class
// implements ArmorStandAccess so that other mixin can read/write isGenerated/isClient.
@Mixin(ArmorStand.class)
public abstract class ArmorStandEntityMixin implements ArmorStandAccess {

    @Unique
    private boolean isGenerated = true;
    @Unique
    private boolean isClient = true;

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void writeCustomDataToNbtMixin(ValueOutput output, CallbackInfo info) {
        output.putBoolean("IsGenerated", this.isGenerated);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void readCustomDataFromNbtMixin(ValueInput input, CallbackInfo info) {
        this.isGenerated = input.getBooleanOr("IsGenerated", true);
    }

    @Inject(method = "interact", at = @At("HEAD"))
    private void interactMixin(Player player, InteractionHand hand, Vec3 hitPos, CallbackInfoReturnable<InteractionResult> info) {
        this.isGenerated = false;
        this.isClient = player.level().isClientSide();
    }

    @Override
    public boolean tieredIsGenerated() {
        return this.isGenerated;
    }

    @Override
    public boolean tieredIsClient() {
        return this.isClient;
    }

}
