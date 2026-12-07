package com.riseofdragons;

import net.minecraft.nbt.CompoundTag;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Istemcinin gordugu son ilerleme. Istemciye ozel sinif icermez. */
public final class ClientState {
    public static volatile CompoundTag data = new CompoundTag();
    /** Yeni tamamlanan gorevler icin istemci tarafinda bildirim gosterir. */
    public static Consumer<List<String>> onNewlyDone = ids -> { };
    private static boolean primed = false;

    public static boolean done(String id) {
        return data.getCompound("done").getBoolean(id);
    }

    public static int count(String id) {
        return data.getCompound("count").getInt(id);
    }

    public static void update(CompoundTag next) {
        CompoundTag before = data.getCompound("done");
        List<String> fresh = new ArrayList<>();
        for (String id : next.getCompound("done").getAllKeys()) {
            if (!before.getBoolean(id)) {
                fresh.add(id);
            }
        }
        data = next;
        if (primed && !fresh.isEmpty()) {
            onNewlyDone.accept(fresh);
        }
        primed = true;
    }

    public static void reset() {
        data = new CompoundTag();
        primed = false;
    }

    private ClientState() {
    }
}
