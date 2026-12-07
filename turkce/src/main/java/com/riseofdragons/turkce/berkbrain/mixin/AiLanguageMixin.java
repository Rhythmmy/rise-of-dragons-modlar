package com.riseofdragons.turkce.berkbrain.mixin;

import com.berkbrain.ai.AiLanguage;
import com.berkbrain.life.LifeStage;
import com.riseofdragons.turkce.berkbrain.Tr;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** BerkBrain "english" modundayken yapay zekaya Turkce konusmasini soyler ve ekrandaki etiketleri Turkcelestirir. */
@Mixin(value = AiLanguage.class, remap = false)
public abstract class AiLanguageMixin {
    @Unique
    private boolean tr$on() {
        return Tr.isEnglish(this);
    }

    @Inject(method = "systemPrompt", at = @At("RETURN"), cancellable = true, remap = false)
    private void tr$systemPrompt(boolean words, CallbackInfoReturnable<String> cir) {
        if (tr$on()) {
            cir.setReturnValue(Tr.prompt(cir.getReturnValue()));
        }
    }

    @Inject(method = "responseLanguageDirective", at = @At("HEAD"), cancellable = true, remap = false)
    private void tr$directive(CallbackInfoReturnable<String> cir) {
        if (tr$on()) {
            cir.setReturnValue(Tr.DIRECTIVE);
        }
    }

    @Inject(method = "strictOutputRule", at = @At("HEAD"), cancellable = true, remap = false)
    private void tr$strict(CallbackInfoReturnable<String> cir) {
        if (tr$on()) {
            cir.setReturnValue(Tr.STRICT);
        }
    }

    @Inject(method = "correctiveOutputRule", at = @At("HEAD"), cancellable = true, remap = false)
    private void tr$corrective(CallbackInfoReturnable<String> cir) {
        if (tr$on()) {
            cir.setReturnValue(Tr.CORRECTIVE);
        }
    }

    @Inject(method = "schemaTextDescription", at = @At("HEAD"), cancellable = true, remap = false)
    private void tr$schemaText(CallbackInfoReturnable<String> cir) {
        if (tr$on()) {
            cir.setReturnValue(Tr.SCHEMA_TEXT);
        }
    }

    @Inject(method = "schemaGestureDescription", at = @At("HEAD"), cancellable = true, remap = false)
    private void tr$schemaGesture(CallbackInfoReturnable<String> cir) {
        if (tr$on()) {
            cir.setReturnValue(Tr.SCHEMA_GESTURE);
        }
    }

    /** Turkce cevaplar "yanlis dil" sayilip silinmesin. */
    @Inject(method = "isWrongLanguage", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tr$wrongLanguage(String text, AiLanguage language, CallbackInfoReturnable<Boolean> cir) {
        if (Tr.isEnglish(language)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "emotionLabel(Ljava/lang/String;)Ljava/lang/String;", at = @At("HEAD"), cancellable = true, remap = false)
    private void tr$label(String key, CallbackInfoReturnable<String> cir) {
        if (tr$on()) {
            cir.setReturnValue(Tr.label(key));
        }
    }

    @Inject(method = "emotionLabel(Ljava/lang/String;Lcom/berkbrain/ai/AiLanguage;)Ljava/lang/String;", at = @At("HEAD"),
            cancellable = true, remap = false)
    private static void tr$labelStatic(String key, AiLanguage language, CallbackInfoReturnable<String> cir) {
        if (Tr.isEnglish(language)) {
            cir.setReturnValue(Tr.label(key));
        }
    }

    @Inject(method = "defaultGesture", at = @At("HEAD"), cancellable = true, remap = false)
    private void tr$defaultGesture(CallbackInfoReturnable<String> cir) {
        if (tr$on()) {
            cir.setReturnValue("sana bakıyor");
        }
    }

    @Inject(method = "fallbackGesture", at = @At("HEAD"), cancellable = true, remap = false)
    private void tr$fallbackGesture(String emotion, CallbackInfoReturnable<String> cir) {
        if (tr$on()) {
            cir.setReturnValue(Tr.gesture(emotion));
        }
    }

    @Inject(method = "uncertainLine", at = @At("HEAD"), cancellable = true, remap = false)
    private void tr$uncertain(CallbackInfoReturnable<String> cir) {
        if (tr$on()) {
            cir.setReturnValue("Ejderha sana kararsızca bakıyor.");
        }
    }

    @Inject(method = "emptyAiResponse", at = @At("HEAD"), cancellable = true, remap = false)
    private void tr$empty(CallbackInfoReturnable<String> cir) {
        if (tr$on()) {
            cir.setReturnValue("Yapay zekâ boş cevap verdi");
        }
    }

    @Inject(method = "apiErrorNoKey", at = @At("HEAD"), cancellable = true, remap = false)
    private void tr$noKey(String provider, CallbackInfoReturnable<String> cir) {
        if (tr$on()) {
            cir.setReturnValue(provider + " için API anahtarı ayarlanmamış");
        }
    }

    @Inject(method = "apiErrorNotJson", at = @At("HEAD"), cancellable = true, remap = false)
    private void tr$notJson(String detail, CallbackInfoReturnable<String> cir) {
        if (tr$on()) {
            cir.setReturnValue("Yapay zekâ cevabı JSON değil: " + detail);
        }
    }

    @Inject(method = "apiErrorEmpty", at = @At("HEAD"), cancellable = true, remap = false)
    private void tr$apiEmpty(String detail, CallbackInfoReturnable<String> cir) {
        if (tr$on()) {
            cir.setReturnValue("Yapay zekâ boş cevap verdi: " + detail);
        }
    }

    @Inject(method = "apiErrorUnrecognized", at = @At("HEAD"), cancellable = true, remap = false)
    private void tr$unrecognized(String detail, CallbackInfoReturnable<String> cir) {
        if (tr$on()) {
            cir.setReturnValue("Yapay zekâ cevabında kullanılabilir metin yok: " + detail);
        }
    }

    @Inject(method = "stageName", at = @At("HEAD"), cancellable = true, remap = false)
    private void tr$stage(LifeStage stage, CallbackInfoReturnable<String> cir) {
        if (tr$on()) {
            cir.setReturnValue(Tr.stage(stage));
        }
    }
}
