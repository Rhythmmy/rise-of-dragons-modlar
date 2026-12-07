package com.riseofdragons.eklentiler.mixin;

import com.riseofdragons.eklentiler.client.GlowLayer;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** FAUNA ejderha cizicisinin katman listesine gece parlamasi katmanini ekler (yalnizca istemci). */
@Mixin(targets = "net.magister.liberanimalium.render.FaunaRenderer", remap = false)
public abstract class FaunaRendererMixin {
    @SuppressWarnings({"unchecked", "rawtypes"})
    @Inject(method = "layersFor", at = @At("RETURN"), remap = false)
    private static void rod$addGlowLayer(List given, CallbackInfoReturnable<List> cir) {
        List layers = cir.getReturnValue();
        if (layers != null) {
            try {
                layers.add(new GlowLayer());
            } catch (UnsupportedOperationException ignored) {
                // Liste degistirilemiyorsa parlama olmadan devam.
            }
        }
    }
}
