package draylar.tiered.mixin;

import draylar.tiered.api.CustomEntityAttributes;
import draylar.tiered.util.AttributeHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerEntityMixin extends LivingEntity {

    private PlayerEntityMixin(EntityType<? extends LivingEntity> type, Level world) {
        super(type, world);
    }

    // 1.21.1 -> 26.2: Player.createPlayerAttributes() was renamed to createAttributes().
    @Inject(method = "createAttributes", at = @At("RETURN"))
    private static void createPlayerAttributesMixin(CallbackInfoReturnable<AttributeSupplier.Builder> info) {
        info.getReturnValue().add(CustomEntityAttributes.CRIT_CHANCE);
        info.getReturnValue().add(CustomEntityAttributes.DIG_SPEED);
        info.getReturnValue().add(CustomEntityAttributes.DURABLE);
        info.getReturnValue().add(CustomEntityAttributes.RANGE_ATTACK_DAMAGE);
    }

    // 1.21.1 -> 26.2: Player.getBlockBreakingSpeed(BlockState) was renamed to
    // getDestroySpeed(BlockState); StatusEffectUtil.hasHaste(LivingEntity) was renamed to
    // MobEffectUtil.hasDigSpeed(LivingEntity) and moved package. Verified via javap -c that the
    // float local at slot 2 (the running destroy-speed accumulator) is still live at the point
    // hasDigSpeed(...) is invoked, so index = 2 still selects the correct local.
    @ModifyVariable(method = "getDestroySpeed", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/effect/MobEffectUtil;hasDigSpeed(Lnet/minecraft/world/entity/LivingEntity;)Z"), index = 2)
    private float getBlockBreakingSpeedMixin(float f) {
        return AttributeHelper.getExtraDigSpeed((Player) (Object) this, f);
    }

    // 1.21.1 -> 26.2: Player.attack(Entity) used to be one large monolithic method, and the old
    // mixin used a fragile @ModifyVariable(at = @At("JUMP", ...), slice = ...) hack to reach a
    // boolean crit flag buried inside it by bytecode-shape alone. In 26.2 the crit condition has
    // been extracted into its own dedicated method, private boolean canCriticalAttack(Entity),
    // called from attack()'s (now much smaller) body. Hooking that method directly by name is far
    // more robust than replicating a JUMP-ordinal/slice match against a method body that gets
    // restructured freely between versions.
    @Inject(method = "canCriticalAttack", at = @At("RETURN"), cancellable = true)
    private void canCriticalAttackMixin(Entity target, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue() && AttributeHelper.shouldMeeleCrit((Player) (Object) this)) {
            cir.setReturnValue(true);
        }
    }
}