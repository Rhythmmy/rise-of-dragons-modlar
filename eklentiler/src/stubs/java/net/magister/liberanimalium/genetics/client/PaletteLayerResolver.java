package net.magister.liberanimalium.genetics.client;

import net.magister.liberanimalium.genetics.GeneticsLayer;
import net.magister.liberanimalium.genetics.Genotype;
import net.magister.liberanimalium.genetics.PaletteDraws;
import net.magister.liberanimalium.genetics.config.SpeciesGeneticsConfig;
import net.minecraft.resources.ResourceLocation;

public class PaletteLayerResolver {
    public PaletteLayerResolver() { }

    public ResourceLocation getGrayscaleTexture(GeneticsLayer layer, Genotype genotype, SpeciesGeneticsConfig config,
            String species, PaletteDraws draws) { return null; }

    public PaletteBlendResult getPaletteBlend(GeneticsLayer layer, Genotype genotype, SpeciesGeneticsConfig config,
            String species, PaletteDraws draws) { return null; }

    public ResourceLocation getNativeTexture(GeneticsLayer layer, Genotype genotype, SpeciesGeneticsConfig config,
            String species, PaletteDraws draws) { return null; }

    public boolean shouldRenderLayer(GeneticsLayer layer, SpeciesGeneticsConfig config) { return false; }

    public static class PaletteBlendResult {
        public final ResourceLocation palette1 = null;
        public final ResourceLocation palette2 = null;
        public final int percent1 = 0;
        public final int percent2 = 0;
        public final boolean isSinglePalette = false;
    }
}
