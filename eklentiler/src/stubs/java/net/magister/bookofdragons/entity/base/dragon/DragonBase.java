package net.magister.bookofdragons.entity.base.dragon;

import java.util.UUID;
import net.magister.liberanimalium.chassis.FaunaBase;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Book of Dragons DragonBase imzalari (yalnizca derleme icin). */
public abstract class DragonBase extends FaunaBase {
    protected DragonBase(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    public boolean isDislikedFood(ItemStack stack) {
        return false;
    }

    public void adopt(UUID owner) {
    }

    public void setAwaitingTamingRitual(boolean awaiting) {
    }

    public void setTamingRitualTimer(int timer) {
    }

    public boolean canFly() {
        return false;
    }
}
