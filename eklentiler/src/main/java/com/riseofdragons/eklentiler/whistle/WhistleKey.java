package com.riseofdragons.eklentiler.whistle;

import com.riseofdragons.escort.EscortEvents;
import com.riseofdragons.escort.EscortManager;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Duduk kisayol tusu: duduk elde olmasa da envanterden calinir. */
public final class WhistleKey {
    public static void blow(ServerPlayer player) {
        if (player.isSpectator() || player.isShiftKeyDown()) {
            return;
        }
        // Once elindekiler, sonra envanter.
        InteractionHand hand = null;
        if (isWhistle(player.getMainHandItem())) {
            hand = InteractionHand.MAIN_HAND;
        } else if (isWhistle(player.getOffhandItem())) {
            hand = InteractionHand.OFF_HAND;
        }
        if (hand != null) {
            blowFromHand(player, hand);
            return;
        }
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (isWhistle(stack) && EscortEvents.boundDragon(stack) != null) {
                blowFromSlot(player, inventory, slot);
                return;
            }
        }
    }

    private static void blowFromHand(ServerPlayer player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack.getItem())) {
            return;
        }
        if (catchInTheAir(player, stack)) {
            return;
        }
        stack.use(player.level(), player, hand);
        player.stopUsingItem();
    }

    /** Duduk envanterdeyse bir anlik sol ele alinip calinir, sonra yerine konur. */
    private static void blowFromSlot(ServerPlayer player, Inventory inventory, int slot) {
        ItemStack whistle = inventory.getItem(slot);
        if (player.getCooldowns().isOnCooldown(whistle.getItem())) {
            return;
        }
        if (catchInTheAir(player, whistle)) {
            return;
        }
        ItemStack offhand = player.getOffhandItem();
        inventory.setItem(slot, offhand);
        player.setItemInHand(InteractionHand.OFF_HAND, whistle);
        try {
            whistle.use(player.level(), player, InteractionHand.OFF_HAND);
        } finally {
            player.stopUsingItem();
            ItemStack used = player.getOffhandItem();
            player.setItemInHand(InteractionHand.OFF_HAND, inventory.getItem(slot));
            inventory.setItem(slot, used);
        }
    }

    /** Havadaysa ve Rider's Gear kosullari tutuyorsa yakalama baslatir. */
    private static boolean catchInTheAir(ServerPlayer player, ItemStack whistle) {
        if (!EscortManager.inTheAir(player)) {
            return false;
        }
        UUID dragon = EscortEvents.boundDragon(whistle);
        if (dragon == null) {
            return false;
        }
        if (EscortManager.whistleInTheAir(player, dragon)) {
            player.getCooldowns().addCooldown(whistle.getItem(), 40);
            return true;
        }
        return false;
    }

    static boolean isWhistle(ItemStack stack) {
        return !stack.isEmpty() && EscortEvents.WHISTLE.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    private WhistleKey() {
    }
}
