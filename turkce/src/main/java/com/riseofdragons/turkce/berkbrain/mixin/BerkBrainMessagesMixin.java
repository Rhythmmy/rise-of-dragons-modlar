package com.riseofdragons.turkce.berkbrain.mixin;

import com.riseofdragons.turkce.berkbrain.Tr;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.IllegalFormatException;
import java.util.Locale;

/** BerkBrain mesajlarini (sohbet, profil, kitaplar, hatalar) kendi Turkce listemizden verir. */
@Mixin(targets = "com.berkbrain.util.BerkBrainMessages", remap = false)
public abstract class BerkBrainMessagesMixin {
    @Shadow(remap = false)
    private static String render(Object value) {
        throw new AssertionError();
    }

    @Inject(method = "get", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tr$get(String key, Object[] args, CallbackInfoReturnable<MutableComponent> cir) {
        if (!Tr.active()) {
            return;
        }
        String pattern = Tr.MESSAGES.get(key);
        if (pattern == null) {
            return;
        }
        Object[] rendered = new Object[args == null ? 0 : args.length];
        for (int i = 0; i < rendered.length; i++) {
            rendered[i] = render(args[i]);
        }
        try {
            cir.setReturnValue(Component.literal(String.format(Locale.ROOT, pattern, rendered)));
        } catch (IllegalFormatException e) {
            // Turkce kalip uymazsa BerkBrain'in kendi metnine birak.
        }
    }
}
