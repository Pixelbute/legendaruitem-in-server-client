package legendaru.item.mixin;

import legendaru.item.item.QuantumManager;
import legendaru.item.world.QuantumSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

@Mixin(AbstractContainerMenu.class)
public abstract class AbstractContainerMenuQuantumMixin {

    @Shadow
    public abstract Slot getSlot(int slotId);

    // 1. Перехватываем нажатие клавиш 1-9 (ClickType.SWAP) по пустому слоту хранилища рядом с сапрессором
    @Inject(method = "doClick", at = @At("HEAD"), cancellable = true)
    private void legendaruitem$onQuantumSwap(
            int slotId,
            int button,
            ClickType clickType,
            Player player,
            CallbackInfo ci
    ) {
        if (!(player instanceof ServerPlayer serverPlayer)) return;
        if (clickType != ClickType.SWAP || slotId < 0 || button < 0 || button > 8) return;

        Slot targetSlot = this.getSlot(slotId);
        // Слот должен принадлежать внешнему хранилищу (сундук/бочка), а не инвентарю игрока, и быть пустым
        if (targetSlot.container == player.getInventory() || targetSlot.hasItem()) return;

        ItemStack hotbarStack = player.getInventory().getItem(button);
        // Не дублируем уже запутанный предмет или пустой слот
        if (hotbarStack.isEmpty() || QuantumManager.getLinkId(hotbarStack) != null) return;

        BlockPos containerPos = QuantumManager.getContainerPos(targetSlot.container);
        if (containerPos == null) return;

        ServerLevel level = serverPlayer.level();
        if (QuantumManager.isSuppressorBuiltNear(level, containerPos)) {
            // Имитируем Update Suppression: создаём квантовый канал из одной стопки!
            UUID quantumId = UUID.randomUUID();
            QuantumManager.setLinkId(hotbarStack, quantumId);

            ItemStack shadowCopy = hotbarStack.copy();
            targetSlot.set(shadowCopy);
            // В хотбаре остаётся оригинал с тем же quantumId!
            player.getInventory().setItem(button, hotbarStack);

            QuantumSavedData.Companion.get(level.getServer()).createChannel(quantumId, hotbarStack);

            // Звук редстоун-сбоя и сообщение в actionbar
            level.playSound(null, containerPos, SoundEvents.REDSTONE_TORCH_BURNOUT, SoundSource.BLOCKS, 0.7f, 0.6f);
            serverPlayer.displayClientMessage(Component.literal("§5[Update Suppression] §dОбнаружена квантовая аномалия!"), true);

            AbstractContainerMenu self = (AbstractContainerMenu) (Object) this;
            self.broadcastChanges();
            ci.cancel();
        }
    }

    // 2. После любого обычного клика в инвентаре обновляем эталон и подтягиваем остальные слоты
    @Inject(method = "doClick", at = @At("TAIL"))
    private void legendaruitem$afterClickSync(
            int slotId,
            int button,
            ClickType clickType,
            Player player,
            CallbackInfo ci
    ) {
        if (!(player instanceof ServerPlayer serverPlayer)) return;
        MinecraftServer server = serverPlayer.level().getServer();

        AbstractContainerMenu self = (AbstractContainerMenu) (Object) this;

        if (slotId >= 0) {
            Slot clicked = this.getSlot(slotId);
            QuantumManager.onSlotModified(server, clicked.getItem());
        }
        QuantumManager.onSlotModified(server, self.getCarried());
        QuantumManager.syncMenu(server, self);
    }
}
