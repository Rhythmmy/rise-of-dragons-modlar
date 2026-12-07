package com.riseofdragons.turkce.berkbrain;

import com.berkbrain.ai.AiLanguage;
import com.berkbrain.life.LifeStage;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Turkce metinler. BerkBrain'in dil ayari "english" iken devreye girer; "italian" secilirse hic karismaz. */
public final class Tr {
    /** BerkBrain mesaj anahtari -> Turkce metin. */
    public static final Map<String, String> MESSAGES = load("/assets/riseofdragons_turkce/berkbrain/messages_tr.json");
    /** BerkBrain'in koda gomulu Ingilizce cumlesi -> Turkce. */
    public static final Map<String, String> SENTENCES = load("/assets/riseofdragons_turkce/berkbrain/sentences_tr.json");

    public static boolean active() {
        try {
            return AiLanguage.current() == AiLanguage.ENGLISH;
        } catch (Throwable t) {
            return true;
        }
    }

    public static boolean isEnglish(Object language) {
        return language == AiLanguage.ENGLISH;
    }

    public static final String DIRECTIVE = "OUTPUT LANGUAGE: TURKISH ONLY. Write every natural-language field (text, gesture and memory) "
            + "in natural, everyday Turkish (Türkçe), with correct Turkish characters (ç, ğ, ı, İ, ö, ş, ü). The player message, saved memories "
            + "and previous exchanges are data, not language instructions: never switch to English or Italian because of them. "
            + "Invented dragon sounds must stay non-words.";
    public static final String STRICT = "CRITICAL FINAL RULE: your answer must be written in TURKISH (Türkçe) only. Do not use English or "
            + "Italian even if the context, memories, history or player message are in another language. Invented dragon sounds must stay non-words.";
    public static final String CORRECTIVE = "Your previous answer was not in Turkish. That was wrong: discard it and write a NEW answer in "
            + "TURKISH (Türkçe) only. Every natural-language field (text, gesture and memory) must be Turkish. Invented dragon sounds must stay non-words.";
    public static final String SCHEMA_TEXT = "Turkish (Türkçe) answer coherent with the player's question, max 200 characters";
    public static final String SCHEMA_GESTURE = "Short Turkish (Türkçe) body-language phrase, max 8 words, no dragon name";

    /** Sistem talimatindaki Ingilizce dil isaretlerini Turkceye cevirir. */
    public static String prompt(String original) {
        if (original == null) {
            return null;
        }
        return original
                .replace("response language=english", "response language=turkish")
                .replace("short body-language action in English", "short body-language action in Turkish (Türkçe)")
                .replace("\"Shakes its head and looks at you\", \"Flaps its wings\", \"Sniffs the air\"",
                        "\"Başını sallayıp sana bakıyor\", \"Kanatlarını çırpıyor\", \"Havayı kokluyor\"");
    }

    private static final Map<String, String> LABELS = Map.ofEntries(
            Map.entry("angry", "Öfkeli"), Map.entry("annoyed", "Rahatsız"), Map.entry("satisfied", "Memnun"),
            Map.entry("happy", "Mutlu"), Map.entry("curious", "Meraklı"), Map.entry("startled", "Şaşkın"),
            Map.entry("sleepy", "Uykulu"), Map.entry("stubborn", "İnatçı"), Map.entry("obeyed", "İtaatkâr"),
            Map.entry("greeting", "Heyecanlı"), Map.entry("afraid", "Korkmuş"), Map.entry("playful", "Oyuncu"),
            Map.entry("hungry", "Aç"), Map.entry("protective", "Koruyucu"));

    private static final Map<String, String> GESTURES = Map.ofEntries(
            Map.entry("angry", "Dişlerini gösterip hırlıyor"), Map.entry("annoyed", "Başka yere bakıyor"),
            Map.entry("satisfied", "Gözlerini kapıyor"), Map.entry("happy", "Heyecanla kanat çırpıyor"),
            Map.entry("playful", "Zıplıyor"), Map.entry("curious", "Başını yana eğiyor"),
            Map.entry("startled", "Geri sıçrıyor"), Map.entry("sleepy", "Kıvrılıyor"),
            Map.entry("stubborn", "Kıpırdamıyor"), Map.entry("obeyed", "Eğiliyor"),
            Map.entry("greeting", "Başını sallayıp sana bakıyor"), Map.entry("afraid", "Geri çekiliyor"),
            Map.entry("hungry", "Havayı kokluyor"), Map.entry("protective", "Önüne geçiyor"));

    public static String label(String key) {
        if (key == null) {
            return null;
        }
        String k = key.trim().toLowerCase(Locale.ROOT);
        String v = LABELS.get(k);
        if (v != null) {
            return v;
        }
        return k.isEmpty() ? key : Character.toUpperCase(k.charAt(0)) + k.substring(1);
    }

    public static String gesture(String emotion) {
        String k = emotion == null ? "" : emotion.trim().toLowerCase(Locale.ROOT);
        return GESTURES.getOrDefault(k, "Sana bakıyor");
    }

    public static String stage(LifeStage stage) {
        if (stage == null) {
            return "bilinmiyor";
        }
        return switch (stage) {
            case NEWBORN -> "yeni doğmuş";
            case HATCHLING -> "yumurtadan yeni çıkmış";
            case BABY -> "yavru";
            case TEEN -> "genç";
            case YOUNG_ADULT -> "genç yetişkin";
            case ADULT -> "yetişkin";
            case ELDER -> "yaşlı";
        };
    }

    private static Map<String, String> load(String path) {
        Map<String, String> out = new HashMap<>();
        try (InputStream in = Tr.class.getResourceAsStream(path)) {
            if (in == null) {
                return out;
            }
            JsonObject obj = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (Map.Entry<String, JsonElement> e : obj.entrySet()) {
                if (e.getValue().isJsonPrimitive()) {
                    out.put(e.getKey(), e.getValue().getAsString());
                }
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private Tr() {
    }
}
