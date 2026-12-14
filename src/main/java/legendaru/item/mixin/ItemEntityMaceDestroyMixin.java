package legendaru.item.mixin;

import legendaru.item.world.MaceLimitSavedData;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemEntity.class)
public abstract class ItemEntityMaceDestroyMixin {

    @Shadow
    public abstract ItemStack getItem();

    @Unique
    private boolean legendaruitem$freed = false;

    @Inject(method = "tick", at = @At("HEAD"))
    private void legendaruitem$checkVoidAndDespawn(CallbackInfo ci) {
        ItemEntity self = (ItemEntity) (Object) this;
        if (self.level().isClientSide() || legendaruitem$freed) return;

        if (self.getY() < self.level().getMinY() || self.getAge() >= 5999) {
            legendaruitem$tryReleaseMace(self);
        }
    }

    @Inject(
            method = "hurtServer",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/item/ItemEntity;discard()V"
            )
    )
    private void legendaruitem$onMaceBurnedOrDestroyed(
            ServerLevel level,
            DamageSource source,
            float amount,
            CallbackInfoReturnable<Boolean> cir
    ) {
        ItemEntity self = (ItemEntity) (Object) this;
        legendaruitem$tryReleaseMace(self);
    }

    @Unique
    private void legendaruitem$tryReleaseMace(ItemEntity self) {
        if (legendaruitem$freed) return;

        ItemStack stack = this.getItem();
        if (!stack.is(Items.MACE)) return;

        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        CompoundTag tag = customData != null ? customData.copyTag() : null;
        boolean isRegistered = tag != null && tag.getBooleanOr("MaceRegistered", false);

        if (isRegistered && self.level() instanceof ServerLevel serverLevel) {
            legendaruitem$freed = true;
            MinecraftServer server = serverLevel.getServer();
            MaceLimitSavedData.Companion.unregisterMace(server);

            CustomData.update(DataComponents.CUSTOM_DATA, stack, t -> t.putBoolean("MaceRegistered", false));
        }
    }
}
