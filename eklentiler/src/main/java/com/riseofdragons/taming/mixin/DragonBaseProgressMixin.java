package com.riseofdragons.taming.mixin;

import com.riseofdragons.taming.TamingProgressAccess;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.magister.bookofdragons.entity.base.dragon.DragonBase", remap = false)
public abstract class DragonBaseProgressMixin implements TamingProgressAccess {
    @Unique
    private UUID rod$groundMealOwner;
    @Unique
    private int rod$handFeedCount;

    @Override
    public UUID rod$getGroundMealOwner() {
        return this.rod$groundMealOwner;
    }

    @Override
    public int rod$getHandFeedCount() {
        return this.rod$handFeedCount;
    }

    @Override
    public void rod$setGroundMealOwner(UUID owner) {
        this.rod$groundMealOwner = owner;
    }

    @Override
    public void rod$setHandFeedCount(int count) {
        this.rod$handFeedCount = Math.max(0, count);
    }

    @Override
    public void rod$clearTamingProgress() {
        this.rod$groundMealOwner = null;
        this.rod$handFeedCount = 0;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"), remap = false)
    private void rod$saveTamingProgress(CompoundTag tag, CallbackInfo ci) {
        if (this.rod$groundMealOwner != null) {
            tag.putUUID("ROD_GroundMealOwner", this.rod$groundMealOwner);
            tag.putInt("ROD_HandFeedCount", this.rod$handFeedCount);
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"), remap = false)
    private void rod$loadTamingProgress(CompoundTag tag, CallbackInfo ci) {
        if (tag.hasUUID("ROD_GroundMealOwner")) {
            this.rod$groundMealOwner = tag.getUUID("ROD_GroundMealOwner");
            this.rod$handFeedCount = Math.max(0, Math.min(2, tag.getInt("ROD_HandFeedCount")));
        } else {
            this.rod$groundMealOwner = null;
            this.rod$handFeedCount = 0;
        }
    }
}
