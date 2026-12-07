package com.riseofdragons.taming.mixin;

import com.riseofdragons.taming.TamingRules;
import net.magister.bookofdragons.entity.base.dragon.DragonBase;
import net.magister.liberanimalium.chassis.FaunaBase;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.magister.bookofdragons.entity.component.interaction.FeedingInteractionHandler", remap = false)
public abstract class FeedingInteractionMixin {
    /**
     * beggingAt() private static bir metot; bu yüzden işleyici de static.
     * Yerdeki yemeği atan oyuncu, ejderha dilenmese de elden besleyebilir.
     */
    @Inject(method = "beggingAt", at = @At("HEAD"), cancellable = true, remap = false)
    private static void rod$allowHandFeedingAfterGroundMeal(FaunaBase fauna, Player player,
                                                            CallbackInfoReturnable<Boolean> cir) {
        if (fauna instanceof DragonBase dragon && TamingRules.mayHandFeed(dragon, player)) {
            cir.setReturnValue(true);
        }
    }

    /** Ejderha yemeği kabul edip yemeden hemen önce: kabul edilen beslemeyi say. handle() örnek metodu. */
    @Inject(method = "handle", at = @At(value = "INVOKE",
            target = "Lnet/magister/liberanimalium/chassis/component/simulation/FaunaNeedsSystem;eat(Lnet/minecraft/world/item/ItemStack;)Z",
            remap = false), remap = false)
    private void rod$countAcceptedHandFeed(FaunaBase fauna, Player player, InteractionHand hand,
                                           CallbackInfoReturnable<InteractionResult> cir) {
        if (!(fauna instanceof DragonBase dragon) || fauna.level().isClientSide()) {
            return;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (stack.isEmpty() || !dragon.isFood(stack) || dragon.isDislikedFood(stack)) {
            return;
        }
        TamingRules.handFeedAccepted(dragon, player);
    }
}
