package com.riseofdragons.turkce.berkbrain.mixin;

import com.berkbrain.capability.CapabilityHandler;
import com.berkbrain.capability.NestData;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/**
 * Yuva cokmesi duzeltmesi. BerkBrain eksik yuva verisini olustururken setData()'nin dondurdugu ESKI degeri
 * (yani null) kullaniyor ve Optional.of(null) ile cokuyor. Burada yeni olusturulan veri dogrudan dondurulur.
 */
@Mixin(targets = "com.berkbrain.capability.BreedingCapabilities", remap = false)
public abstract class BreedingCapabilitiesMixin {
    @Shadow(remap = false)
    public static boolean isNest(BlockEntity blockEntity) {
        throw new AssertionError();
    }

    @Inject(method = "nest", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tr$safeNest(BlockEntity blockEntity, CallbackInfoReturnable<Optional<NestData>> cir) {
        if (blockEntity == null || !isNest(blockEntity) || !(blockEntity instanceof IAttachmentHolder holder)) {
            cir.setReturnValue(Optional.empty());
            return;
        }
        NestData data = holder.getExistingDataOrNull(CapabilityHandler.NEST_ATTACHMENT);
        if (data == null) {
            data = new NestData();
            holder.setData(CapabilityHandler.NEST_ATTACHMENT, data);
        }
        cir.setReturnValue(Optional.of(data));
    }
}
