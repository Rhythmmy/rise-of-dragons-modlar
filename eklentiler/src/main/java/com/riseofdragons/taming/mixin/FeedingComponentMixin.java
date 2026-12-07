package com.riseofdragons.taming.mixin;

import com.riseofdragons.taming.TamingRules;
import net.magister.bookofdragons.entity.base.dragon.DragonBase;
import net.magister.liberanimalium.chassis.FaunaBase;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.magister.bookofdragons.entity.component.FeedingComponent", remap = false)
public abstract class FeedingComponentMixin {
    @Shadow(remap = false)
    protected FaunaBase dragon;
    @Shadow(remap = false)
    private ItemEntity eatingItem;

    @Inject(method = "consumeFood", at = @At("HEAD"), remap = false)
    private void rod$rememberPlayerWhoFedFromGround(CallbackInfo ci) {
        FaunaBase fauna = this.dragon;
        if (!(fauna instanceof DragonBase body) || fauna.level().isClientSide()) {
            return;
        }
        ItemEntity dropped = this.eatingItem;
        if (dropped == null || !dropped.isAlive()) {
            return;
        }
        if (!(dropped.getOwner() instanceof Player player)) {
            return;
        }
        ItemStack stack = dropped.getItem();
        if (stack.isEmpty() || body.isTame() || !body.isFood(stack) || body.isDislikedFood(stack)) {
            return;
        }
        TamingRules.groundMealEaten(body, player);
    }
}
