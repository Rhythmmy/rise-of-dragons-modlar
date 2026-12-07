package com.riseofdragons.escort.mixin;

import com.riseofdragons.escort.EscortManager;
import net.magister.liberanimalium.fauna.api.MoveIntent;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** FAUNA'nin kendi hareket istegini, eslik/yakalama sirasinda bizim yonumuzle degistirir. */
@Mixin(targets = "net.magister.liberanimalium.chassis.FaunaBase", remap = false)
public abstract class FaunaBaseMixin {
    @ModifyVariable(method = "applyMove", at = @At("HEAD"), argsOnly = true, remap = false)
    private MoveIntent rod$escortSteer(MoveIntent intent) {
        return EscortManager.override((Entity) (Object) this, intent);
    }
}
