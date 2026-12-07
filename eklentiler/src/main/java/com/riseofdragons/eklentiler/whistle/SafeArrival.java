package com.riseofdragons.eklentiler.whistle;

import com.riseofdragons.eklentiler.EklentiConfig;
import net.magister.bookofdragons.entity.base.dragon.DragonBase;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Duduge gelen ejderhanin inis noktasi bir bloga carpiyorsa ustteki acik alana tasir. */
public final class SafeArrival {
    /** null: nokta zaten guvenli, dokunma. */
    public static Vec3 adjust(DragonBase dragon, ServerLevel level, Vec3 point) {
        if (point == null || !EklentiConfig.whistleAnywhere()) {
            return null;
        }
        try {
            if (fits(dragon, level, point)) {
                return null;
            }
            int x = Mth.floor(point.x);
            int z = Mth.floor(point.z);
            int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            Vec3 candidate = new Vec3(point.x, top + 1.0, point.z);
            for (int i = 0; i < 16; i++) {
                if (fits(dragon, level, candidate)) {
                    return dragon.canFly() ? candidate.add(0, 4.0, 0) : candidate;
                }
                candidate = candidate.add(0, 1.0, 0);
            }
        } catch (RuntimeException ignored) {
            // Bir sey ters giderse Book of Dragons'un kendi noktasi kalsin.
        }
        return null;
    }

    private static boolean fits(DragonBase dragon, ServerLevel level, Vec3 at) {
        AABB box = dragon.getBoundingBox().move(at.subtract(dragon.position()));
        return level.noCollision(dragon, box);
    }

    private SafeArrival() {
    }
}
