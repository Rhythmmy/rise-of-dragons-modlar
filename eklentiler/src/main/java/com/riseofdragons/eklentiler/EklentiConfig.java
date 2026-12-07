package com.riseofdragons.eklentiler;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Ayarlar. Oyun icinde Mods menusunden de degistirilebilir. */
public final class EklentiConfig {
    private static final String KEY = RiseOfDragonsEklentiler.ID + ".configuration.";

    public static final ModConfigSpec COMMON_SPEC;
    public static final ModConfigSpec CLIENT_SPEC;

    private static final ModConfigSpec.BooleanValue WHISTLE_ANYWHERE;
    private static final ModConfigSpec.BooleanValue GLOW;
    private static final ModConfigSpec.DoubleValue GLOW_BRIGHTNESS;
    private static final ModConfigSpec.BooleanValue GLOW_EYES;
    private static final ModConfigSpec.BooleanValue RAGE_GLOW;

    static {
        ModConfigSpec.Builder common = new ModConfigSpec.Builder();
        WHISTLE_ANYWHERE = common.comment("Ejderha dudugu her yerde calisir (cati, magara, su). Kapaliysa Book of Dragons'un kendi kurali gecerli olur.")
                .translation(KEY + "whistleAnywhere")
                .define("whistleAnywhere", true);
        COMMON_SPEC = common.build();

        ModConfigSpec.Builder client = new ModConfigSpec.Builder();
        GLOW = client.comment("Ejderhalarin gece parlamasi.")
                .translation(KEY + "glow")
                .define("glow", true);
        GLOW_BRIGHTNESS = client.comment("Parlama gucu (0.2 - 1.5).")
                .translation(KEY + "glowBrightness")
                .defineInRange("glowBrightness", 1.0D, 0.2D, 1.5D);
        GLOW_EYES = client.comment("Gozler de parlasin.")
                .translation(KEY + "glowEyes")
                .define("glowEyes", true);
        RAGE_GLOW = client.comment("Ejderha savasirken parlamasi guclensin.")
                .translation(KEY + "rageGlow")
                .define("rageGlow", true);
        CLIENT_SPEC = client.build();
    }

    public static boolean whistleAnywhere() {
        return get(WHISTLE_ANYWHERE, true);
    }

    public static boolean glow() {
        return get(GLOW, true);
    }

    public static float glowBrightness() {
        try {
            return GLOW_BRIGHTNESS.get().floatValue();
        } catch (RuntimeException e) {
            return 1.0F;
        }
    }

    public static boolean glowEyes() {
        return get(GLOW_EYES, true);
    }

    public static boolean rageGlow() {
        return get(RAGE_GLOW, true);
    }

    private static boolean get(ModConfigSpec.BooleanValue value, boolean fallback) {
        try {
            return value.get();
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private EklentiConfig() {
    }
}
