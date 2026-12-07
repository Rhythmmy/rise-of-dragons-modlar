package com.riseofdragons.taming;

import net.magister.bookofdragons.entity.base.dragon.DragonBase;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/** Rise of Dragons evcilleştirme kuralı: yerdeki yemek + elden 3 besleme. */
public final class TamingRules {
    public static final int HAND_FEEDS_TO_TAME = 3;

    /** Yerdeki yemeği yiyen ejderha, yemeği atan oyuncuyu hatırlar. */
    public static void groundMealEaten(DragonBase dragon, Player player) {
        TamingProgressAccess progress = (TamingProgressAccess) dragon;
        if (!player.getUUID().equals(progress.rod$getGroundMealOwner())) {
            progress.rod$setGroundMealOwner(player.getUUID());
            progress.rod$setHandFeedCount(0);
        }
        player.displayClientMessage(Component.literal("Ejderha yemeğini yedi. Şimdi elinden besle (0/"
                + HAND_FEEDS_TO_TAME + ")"), true);
    }

    /** Elden beslemeye izin var mı: ejderhanın kendi dilenmesi ya da yerdeki yemeği atan oyuncu. */
    public static boolean mayHandFeed(DragonBase dragon, Player player) {
        TamingProgressAccess progress = (TamingProgressAccess) dragon;
        return !dragon.isTame() && player.getUUID().equals(progress.rod$getGroundMealOwner());
    }

    /** Kabul edilen elden beslemeyi sayar; üçüncüde ejderhayı oyuncuya bağlar. */
    public static void handFeedAccepted(DragonBase dragon, Player player) {
        if (dragon.isTame()) {
            return;
        }
        TamingProgressAccess progress = (TamingProgressAccess) dragon;
        if (!player.getUUID().equals(progress.rod$getGroundMealOwner())) {
            return;
        }
        int count = progress.rod$getHandFeedCount() + 1;
        if (count >= HAND_FEEDS_TO_TAME) {
            progress.rod$clearTamingProgress();
            dragon.setAwaitingTamingRitual(false);
            dragon.setTamingRitualTimer(0);
            dragon.adopt(player.getUUID());
            player.displayClientMessage(Component.literal("Ejderha sana bağlandı!"), true);
        } else {
            progress.rod$setHandFeedCount(count);
            player.displayClientMessage(Component.literal("Ejderha elinden yedi (" + count + "/"
                    + HAND_FEEDS_TO_TAME + ")"), true);
        }
    }

    private TamingRules() {
    }
}
