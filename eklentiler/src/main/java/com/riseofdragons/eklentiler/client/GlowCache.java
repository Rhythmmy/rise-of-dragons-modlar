package com.riseofdragons.eklentiler.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import net.magister.liberanimalium.chassis.FaunaBase;
import net.magister.liberanimalium.genetics.Allele;
import net.magister.liberanimalium.genetics.GeneticsLayer;
import net.magister.liberanimalium.genetics.Genotype;
import net.magister.liberanimalium.genetics.Locus;
import net.magister.liberanimalium.genetics.PaletteDraws;
import net.magister.liberanimalium.genetics.PalettePoolRegistry;
import net.magister.liberanimalium.genetics.client.PaletteLayerResolver;
import net.magister.liberanimalium.genetics.config.SpeciesGeneticsConfig;
import net.magister.liberanimalium.genetics.config.SpeciesGeneticsConfigRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.Mth;
import org.slf4j.Logger;

/**
 * Her ejderha icin gece parlamasi dokusunu bir kez hazirlar ve saklar.
 *
 * Kurallar:
 * - Govde rengi parlamaz. Desen katmanlarindan biri secilir; kucuk desen daha sanslidir (agirlik 1/karekok(alan)).
 *   Secim ejderhanin kimligine bagli oldugu icin hep ayni kalir.
 * - Renk desenin kendi paletinden gelir ve fosforlu tona cevrilir; gri/koyu desenler buz mavisi yanar.
 * - Nadir renkli desen daha guclu parlar.
 * - Gozler her ejderhada hafifce parlar.
 * - Parlama tipi (sabit / nefes / titresim) genlerden turetilir; boylece yavruya gecer.
 */
public final class GlowCache {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final GeneticsLayer[] PATTERNS = {
            GeneticsLayer.DORSAL, GeneticsLayer.BODY_MARKINGS, GeneticsLayer.OVERWING,
            GeneticsLayer.UNDERWING, GeneticsLayer.FACE, GeneticsLayer.LIMB
    };
    private static final float PI = (float) Math.PI;
    private static final float TWO_PI = (float) (Math.PI * 2.0);
    public static final int STEADY = 0;
    public static final int BREATH = 1;
    public static final int FLICKER = 2;

    public static final class GlowData {
        ResourceLocation pattern;
        ResourceLocation eyes;
        int type;
        float strength = 0.8F;
        boolean rare;
        float phase;
        float period = 5.5F;
        int seed;
    }

    private static final class Entry {
        final String key;
        final GlowData data;
        long lastUsed;

        Entry(String key, GlowData data, long now) {
            this.key = key;
            this.data = data;
            this.lastUsed = now;
        }
    }

    private static final class Mask {
        final GeneticsLayer layer;
        final NativeImage image;
        final int area;

        Mask(GeneticsLayer layer, NativeImage image, int area) {
            this.layer = layer;
            this.image = image;
            this.area = area;
        }
    }

    private static final Map<Integer, Entry> ENTRIES = new HashMap<>();
    private static final Map<Integer, float[]> NIGHT = new HashMap<>();
    private static final Map<Integer, Long> HURT = new HashMap<>();
    private static final Map<ResourceLocation, int[]> PALETTES = new HashMap<>();
    private static PaletteLayerResolver resolver;
    private static int buildsThisTick;
    private static boolean warned;

    /** Parlama verisi; henuz hazir degilse ya da bu ejderha parlayamiyorsa null. */
    static GlowData get(FaunaBase dragon, long now) {
        if (!dragon.hasGenotype()) {
            return null;
        }
        Genotype genotype = dragon.getGenotype();
        PaletteDraws draws = dragon.getPaletteDraws();
        if (genotype == null) {
            return null;
        }
        String key = dragon.speciesId() + "|" + genotype.hashCode() + "|" + (draws == null ? 0 : draws.hashCode());
        Entry entry = ENTRIES.get(dragon.getId());
        if (entry != null && entry.key.equals(key)) {
            entry.lastUsed = now;
            return entry.data;
        }
        if (buildsThisTick >= 2) {
            return null; // Bir tikte en fazla iki ejderha hazirlanir, takilma olmasin.
        }
        buildsThisTick++;
        if (entry != null) {
            release(entry);
        }
        GlowData data = null;
        try {
            data = build(dragon, genotype, draws);
        } catch (Throwable t) {
            if (!warned) {
                warned = true;
                LOGGER.warn("[Rise of Dragons Eklentiler] Gece parlamasi hazirlanamadi: {}", t.toString());
            }
        }
        ENTRIES.put(dragon.getId(), new Entry(key, data, now));
        return data;
    }

    static void tick(long now) {
        buildsThisTick = 0;
        if (now % 200 != 0) {
            return;
        }
        Iterator<Map.Entry<Integer, Entry>> it = ENTRIES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Entry> e = it.next();
            if (now - e.getValue().lastUsed > 600) {
                release(e.getValue());
                NIGHT.remove(e.getKey());
                HURT.remove(e.getKey());
                it.remove();
            }
        }
    }

    static void clear() {
        if (ENTRIES.isEmpty() && NIGHT.isEmpty()) {
            return;
        }
        for (Entry e : ENTRIES.values()) {
            release(e);
        }
        ENTRIES.clear();
        NIGHT.clear();
        HURT.clear();
        PALETTES.clear();
    }

    /** 0 = gunduz/aydinlik, 1 = gece/karanlik. Aksam ve sabah yavasca degisir. */
    static float night(FaunaBase dragon, float time) {
        int light = dragon.level().getMaxLocalRawBrightness(dragon.blockPosition().above());
        float target = Mth.clamp((11.0F - light) / 7.0F, 0.0F, 1.0F);
        float[] state = NIGHT.get(dragon.getId());
        if (state == null) {
            NIGHT.put(dragon.getId(), new float[] {target, time});
            return target;
        }
        float dt = Mth.clamp(time - state[1], 0.0F, 20.0F);
        state[1] = time;
        float step = 0.03F * dt;
        state[0] += Mth.clamp(target - state[0], -step, step);
        return state[0];
    }

    /** Ejderha savasiyor mu: saldirgan ya da son 5 saniyede hasar aldi. */
    static boolean rage(FaunaBase dragon, long now) {
        if (dragon.hurtTime > 0) {
            HURT.put(dragon.getId(), now);
        }
        Long last = HURT.get(dragon.getId());
        return dragon.isAggressive() || (last != null && now - last < 100);
    }

    /** Parlama tipine gore anlik parlaklik carpani (0..1). */
    static float pulse(GlowData glow, float seconds, boolean rage) {
        if (glow.type == BREATH) {
            float period = rage ? glow.period * 0.5F : glow.period;
            return 0.25F + 0.75F * (0.5F + 0.5F * Mth.sin(seconds * TWO_PI / period + glow.phase));
        }
        if (glow.type == FLICKER) {
            float slotLength = 0.3F;
            float pos = seconds / slotLength;
            int slot = Mth.floor(pos);
            float within = pos - slot;
            int hash = mix(slot * 31 + glow.seed);
            int chance = rage ? 40 : 20;
            float flash = Math.floorMod(hash, 100) < chance ? Mth.sin(within * PI) : 0.0F;
            return 0.22F + 0.78F * flash;
        }
        return 1.0F;
    }

    private static GlowData build(FaunaBase dragon, Genotype genotype, PaletteDraws draws) {
        String species = dragon.speciesId();
        SpeciesGeneticsConfig config = SpeciesGeneticsConfigRegistry.getConfig(species);
        if (config == null) {
            return null;
        }
        PaletteLayerResolver res = resolver();
        Random random = new Random(dragon.getUUID().getLeastSignificantBits() ^ dragon.getUUID().getMostSignificantBits());

        int width = 0;
        int height = 0;
        NativeImage base = load(grayscale(res, GeneticsLayer.BASE, genotype, config, species, draws));
        if (base == null) {
            base = load(nativeTexture(res, GeneticsLayer.BASE, genotype, config, species, draws));
        }
        if (base != null) {
            width = base.getWidth();
            height = base.getHeight();
            base.close();
        }

        GlowData glow = new GlowData();
        glow.seed = random.nextInt();
        glow.phase = random.nextFloat() * TWO_PI;
        glow.period = 4.5F + random.nextFloat() * 2.5F;
        glow.type = glowType(dragon, genotype, config);

        List<Mask> masks = new ArrayList<>();
        try {
            for (GeneticsLayer layer : PATTERNS) {
                if (!safeShould(res, layer, config)) {
                    continue;
                }
                ResourceLocation loc = grayscale(res, layer, genotype, config, species, draws);
                if (loc == null || loc.getPath().contains("blank")) {
                    continue;
                }
                NativeImage image = load(loc);
                if (image == null) {
                    continue;
                }
                int area = count(image);
                if (area < 4) {
                    image.close();
                    continue;
                }
                if (width > 0) {
                    area = (int) ((long) area * width * height / ((long) image.getWidth() * image.getHeight()));
                }
                masks.add(new Mask(layer, image, Math.max(1, area)));
            }

            Mask pick = pickWeighted(masks, random);
            if (pick != null) {
                if (width == 0) {
                    width = pick.image.getWidth();
                    height = pick.image.getHeight();
                }
                PaletteLayerResolver.PaletteBlendResult blend = safeBlend(res, pick.layer, genotype, config, species, draws);
                float[] color = neon(paletteColor(blend, 4));
                String tier = tier(species, pick.layer, blend, config);
                glow.rare = tier.equals("RARE") || tier.equals("VERY_RARE");
                glow.strength = glow.rare ? 1.0F : tier.equals("UNCOMMON") ? 0.88F : 0.8F;
                if (glow.rare) {
                    color = new float[] {lerp(color[0], 1.0F, 0.25F), lerp(color[1], 1.0F, 0.25F), lerp(color[2], 1.0F, 0.25F)};
                }
                glow.pattern = register(paint(pick.image, width, height, color), dragon.getId(), "p");
            }
        } finally {
            for (Mask m : masks) {
                m.image.close();
            }
        }

        NativeImage eyes = load(grayscale(res, GeneticsLayer.EYES, genotype, config, species, draws));
        if (eyes != null) {
            try {
                if (count(eyes) > 0) {
                    if (width == 0) {
                        width = eyes.getWidth();
                        height = eyes.getHeight();
                    }
                    float[] color = neon(paletteColor(safeBlend(res, GeneticsLayer.EYES, genotype, config, species, draws), 5));
                    glow.eyes = register(paint(eyes, width, height, color), dragon.getId(), "e");
                }
            } finally {
                eyes.close();
            }
        }
        return glow;
    }

    /** Parlama tipi genlerden: goz ve govde lokuslarinin baskin alelleri. Yavru bunlari anne-babadan alir. */
    private static int glowType(FaunaBase dragon, Genotype genotype, SpeciesGeneticsConfig config) {
        int hash = 0;
        boolean found = false;
        for (Locus locus : new Locus[] {Locus.e, Locus.b}) {
            try {
                if (config.getExpressionCount(locus) <= 0) {
                    continue;
                }
                int index = config.getPairIndexOffset(locus);
                if (index < 0 || index >= genotype.getPairCount()) {
                    continue;
                }
                Allele[] pair = genotype.getAllelePair(index);
                Allele winner = dominant(pair);
                if (winner != null && winner.getId() != null) {
                    hash = hash * 31 + winner.getId().hashCode();
                    found = true;
                }
            } catch (RuntimeException ignored) {
                // Bu lokus yoksa digerine bak.
            }
        }
        if (!found) {
            hash = dragon.getUUID().hashCode();
        }
        int roll = Math.floorMod(mix(hash), 100);
        return roll < 50 ? STEADY : roll < 85 ? BREATH : FLICKER;
    }

    private static Allele dominant(Allele[] pair) {
        if (pair == null || pair.length == 0) {
            return null;
        }
        Allele best = null;
        for (Allele a : pair) {
            if (a == null || a.getId() == null) {
                continue;
            }
            if (best == null || a.getDominance() > best.getDominance()
                    || (a.getDominance() == best.getDominance() && a.getId().compareTo(best.getId()) < 0)) {
                best = a;
            }
        }
        return best;
    }

    private static Mask pickWeighted(List<Mask> masks, Random random) {
        if (masks.isEmpty()) {
            return null;
        }
        double total = 0;
        double[] weights = new double[masks.size()];
        for (int i = 0; i < masks.size(); i++) {
            weights[i] = 1.0 / Math.sqrt(masks.get(i).area);
            total += weights[i];
        }
        double r = random.nextDouble() * total;
        for (int i = 0; i < masks.size(); i++) {
            r -= weights[i];
            if (r <= 0) {
                return masks.get(i);
            }
        }
        return masks.get(masks.size() - 1);
    }

    /** Desenin nadirligi: paletin, turun renk havuzunda hangi kademede oldugu. */
    private static String tier(String species, GeneticsLayer layer, PaletteLayerResolver.PaletteBlendResult blend,
                               SpeciesGeneticsConfig config) {
        if (blend == null || blend.palette1 == null) {
            return "COMMON";
        }
        try {
            Locus locus = layer.getColorLocus();
            if (locus == null) {
                return "COMMON";
            }
            Map<String, List<ResourceLocation>> pools = PalettePoolRegistry.getPoolMap(species, locus.name());
            if (pools == null || pools.isEmpty()) {
                String group = config.getLinkGroup(locus.name());
                if (group != null) {
                    pools = PalettePoolRegistry.getPoolMap(species, group);
                }
            }
            if (pools == null) {
                return "COMMON";
            }
            String name = baseName(blend.palette1.getPath());
            for (Map.Entry<String, List<ResourceLocation>> e : pools.entrySet()) {
                if (e.getValue() == null) {
                    continue;
                }
                for (ResourceLocation r : e.getValue()) {
                    if (r != null && (r.equals(blend.palette1) || baseName(r.getPath()).equals(name))) {
                        return e.getKey().toUpperCase(Locale.ROOT);
                    }
                }
            }
        } catch (RuntimeException ignored) {
            // Havuz bilgisi yoksa yaygin say.
        }
        return "COMMON";
    }

    private static String baseName(String path) {
        String name = path.substring(path.lastIndexOf('/') + 1);
        return name.endsWith(".png") ? name.substring(0, name.length() - 4) : name;
    }

    /** Paletten renk (0..255, r g b). Iki palet karisimiysa yuzdelere gore karistirir. */
    private static int[] paletteColor(PaletteLayerResolver.PaletteBlendResult blend, int index) {
        if (blend == null || blend.palette1 == null) {
            return new int[] {200, 220, 255};
        }
        int[] a = palette(blend.palette1, index);
        if (blend.isSinglePalette || blend.palette2 == null) {
            return a;
        }
        int[] b = palette(blend.palette2, index);
        float total = Math.max(1, blend.percent1 + blend.percent2);
        float t = blend.percent2 / total;
        return new int[] {
                Math.round(lerp(a[0], b[0], t)), Math.round(lerp(a[1], b[1], t)), Math.round(lerp(a[2], b[2], t))
        };
    }

    private static int[] palette(ResourceLocation loc, int index) {
        int[] cached = PALETTES.get(loc);
        if (cached == null) {
            cached = new int[] {200, 220, 255};
            NativeImage img = load(loc);
            if (img != null) {
                try {
                    int x = Math.min(index, img.getWidth() - 1);
                    int c = img.getPixelRGBA(x, 0); // NativeImage: ABGR
                    cached = new int[] {c & 0xFF, (c >> 8) & 0xFF, (c >> 16) & 0xFF};
                } finally {
                    img.close();
                }
            }
            PALETTES.put(loc, cached);
        }
        return cached;
    }

    /** Fosforlu ton: tam parlak, doygun. Neredeyse gri renkler buz mavisi olur. */
    private static float[] neon(int[] rgb) {
        float r = rgb[0] / 255.0F;
        float g = rgb[1] / 255.0F;
        float b = rgb[2] / 255.0F;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float sat = max <= 0 ? 0 : (max - min) / max;
        float hue;
        if (sat < 0.25F) {
            hue = 0.53F;
            sat = 0.5F;
        } else {
            float d = max - min;
            if (max == r) {
                hue = ((g - b) / d) / 6.0F;
            } else if (max == g) {
                hue = ((b - r) / d + 2.0F) / 6.0F;
            } else {
                hue = ((r - g) / d + 4.0F) / 6.0F;
            }
            if (hue < 0) {
                hue += 1.0F;
            }
            sat = Math.max(sat, 0.8F);
        }
        return hsvToRgb(hue, sat, 1.0F);
    }

    private static float[] hsvToRgb(float h, float s, float v) {
        float i = (float) Math.floor(h * 6.0F);
        float f = h * 6.0F - i;
        float p = v * (1 - s);
        float q = v * (1 - f * s);
        float t = v * (1 - (1 - f) * s);
        switch (Math.floorMod((int) i, 6)) {
            case 0: return new float[] {v, t, p};
            case 1: return new float[] {q, v, p};
            case 2: return new float[] {p, v, t};
            case 3: return new float[] {p, q, v};
            case 4: return new float[] {t, p, v};
            default: return new float[] {v, p, q};
        }
    }

    /** Maskedeki dolu pikselleri verilen renge boyar; gerisi saydam. */
    private static NativeImage paint(NativeImage mask, int width, int height, float[] color) {
        NativeImage out = new NativeImage(width, height, true);
        int mw = mask.getWidth();
        int mh = mask.getHeight();
        int r = Math.round(color[0] * 255);
        int g = Math.round(color[1] * 255);
        int b = Math.round(color[2] * 255);
        for (int y = 0; y < height; y++) {
            int sy = Math.min(mh - 1, y * mh / height);
            for (int x = 0; x < width; x++) {
                int sx = Math.min(mw - 1, x * mw / width);
                int alpha = (mask.getPixelRGBA(sx, sy) >>> 24) & 0xFF;
                if (alpha > 8) {
                    int a = Math.min(255, Math.round(alpha * 1.4F));
                    out.setPixelRGBA(x, y, (a << 24) | (b << 16) | (g << 8) | r);
                } else {
                    out.setPixelRGBA(x, y, 0);
                }
            }
        }
        return out;
    }

    private static int count(NativeImage image) {
        int n = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if (((image.getPixelRGBA(x, y) >>> 24) & 0xFF) > 8) {
                    n++;
                }
            }
        }
        return n;
    }

    private static ResourceLocation register(NativeImage image, int entityId, String suffix) {
        return Minecraft.getInstance().getTextureManager().register(
                "rod_glow_" + entityId + "_" + suffix, new DynamicTexture(image));
    }

    private static void release(Entry entry) {
        if (entry.data == null) {
            return;
        }
        TextureManager textures = Minecraft.getInstance().getTextureManager();
        if (entry.data.pattern != null) {
            textures.release(entry.data.pattern);
        }
        if (entry.data.eyes != null) {
            textures.release(entry.data.eyes);
        }
    }

    private static NativeImage load(ResourceLocation loc) {
        if (loc == null) {
            return null;
        }
        try {
            Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(loc);
            if (resource.isEmpty()) {
                return null;
            }
            try (InputStream in = resource.get().open()) {
                return NativeImage.read(in);
            }
        } catch (Exception e) {
            return null;
        }
    }

    private static PaletteLayerResolver resolver() {
        if (resolver == null) {
            resolver = new PaletteLayerResolver();
        }
        return resolver;
    }

    private static boolean safeShould(PaletteLayerResolver res, GeneticsLayer layer, SpeciesGeneticsConfig config) {
        try {
            return res.shouldRenderLayer(layer, config);
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static ResourceLocation grayscale(PaletteLayerResolver res, GeneticsLayer layer, Genotype genotype,
                                              SpeciesGeneticsConfig config, String species, PaletteDraws draws) {
        try {
            return res.getGrayscaleTexture(layer, genotype, config, species, draws);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static ResourceLocation nativeTexture(PaletteLayerResolver res, GeneticsLayer layer, Genotype genotype,
                                                  SpeciesGeneticsConfig config, String species, PaletteDraws draws) {
        try {
            return res.getNativeTexture(layer, genotype, config, species, draws);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static PaletteLayerResolver.PaletteBlendResult safeBlend(PaletteLayerResolver res, GeneticsLayer layer,
            Genotype genotype, SpeciesGeneticsConfig config, String species, PaletteDraws draws) {
        try {
            return res.getPaletteBlend(layer, genotype, config, species, draws);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static int mix(int h) {
        h ^= h >>> 16;
        h *= 0x85EBCA6B;
        h ^= h >>> 13;
        h *= 0xC2B2AE35;
        h ^= h >>> 16;
        return h;
    }

    private GlowCache() {
    }
}
