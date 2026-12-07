package com.riseofdragons.turkce.berkbrain.mixin;

import com.riseofdragons.turkce.berkbrain.Tr;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Yapay zeka hata cozum metinleri (Player2, Gemini, Ollama...) Turkce. */
@Mixin(targets = "com.berkbrain.ai.AiErrorHelp", remap = false)
public abstract class AiErrorHelpMixin {
    @Inject(method = "pick", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tr$pick(String italian, String english, CallbackInfoReturnable<String> cir) {
        if (Tr.active()) {
            String t = Tr.SENTENCES.get(english);
            if (t != null) {
                cir.setReturnValue(t);
            }
        }
    }
}
