package com.riseofdragons.eklentiler.mixin;

import com.riseofdragons.eklentiler.whistle.SafeArrival;
import net.magister.bookofdragons.entity.base.dragon.DragonBase;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Uzaktaki ejderha duduge cagrilinca Book of Dragons onu oyuncunun arkasina indirir.
 * Oyuncu ic mekanda ya da yerin altindaysa bu nokta duvarin/kayanin icine dusebilir;
 * o zaman ejderha en yakin acik alana iner ve oradan gelir.
 */
@Mixin(targets = "net.magister.bookofdragons.item.custom.WhistleStable", remap = false)
public abstract class WhistleStableMixin {
    @Inject(method = "behind", at = @At("RETURN"), cancellable = true, remap = false)
    private static void rod$safeArrival(DragonBase dragon, ServerPlayer player, ServerLevel level,
                                        CallbackInfoReturnable<Vec3> cir) {
        Vec3 safe = SafeArrival.adjust(dragon, level, cir.getReturnValue());
        if (safe != null) {
            cir.setReturnValue(safe);
        }
    }
}
