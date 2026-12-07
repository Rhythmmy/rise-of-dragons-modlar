package com.riseofdragons.client.jei;

import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

/** JEI kuruluysa esyanin tarifini acar. JEI yoksa hicbir sey yapmaz. */
public final class JeiBridge {
    public static boolean show(ItemStack stack) {
        if (stack.isEmpty() || !ModList.get().isLoaded("jei")) {
            return false;
        }
        try {
            return RiseJeiPlugin.show(stack);
        } catch (Throwable t) {
            return false;
        }
    }

    private JeiBridge() {
    }
}
