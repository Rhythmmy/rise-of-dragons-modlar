package net.magister.liberanimalium.chassis;

import net.magister.liberanimalium.chassis.component.GripComponent;
import net.magister.liberanimalium.fauna.api.MoveIntent;
import net.magister.liberanimalium.genetics.Genotype;
import net.magister.liberanimalium.genetics.PaletteDraws;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.Level;

/** FAUNA FaunaBase imzalari (yalnizca derleme icin, jar'a girmez). */
public abstract class FaunaBase extends TamableAnimal {
    protected FaunaBase(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
    }

    public boolean isSaddled() {
        return false;
    }

    public GripComponent grip() {
        return null;
    }

    public void applyMove(MoveIntent intent) {
    }

    public Genotype getGenotype() {
        return null;
    }

    public boolean hasGenotype() {
        return false;
    }

    public PaletteDraws getPaletteDraws() {
        return null;
    }

    public abstract String speciesId();
}
