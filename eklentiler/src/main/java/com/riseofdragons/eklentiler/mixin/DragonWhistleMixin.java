package com.riseofdragons.eklentiler.mixin;

import com.riseofdragons.eklentiler.EklentiConfig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Book of Dragons dudugu normalde yalnizca Overworld'de ve gokyuzunu goren bir yerde calisir
 * (suda bile reddeder). Burada her yerde calisir; ejderha gelebildigi yere kadar gelir.
 */
@Mixin(targets = "net.magister.bookofdragons.item.custom.DragonWhistleItem", remap = false)
public abstract class DragonWhistleMixin {
    @Inject(method = "isValidSummonLocation", at = @At("HEAD"), cancellable = true, remap = false)
    private void rod$whistleAnywhere(Level level, Player player, CallbackInfoReturnable<Boolean> cir) {
        if (EklentiConfig.whistleAnywhere()) {
            cir.setReturnValue(true);
        }
    }
}
