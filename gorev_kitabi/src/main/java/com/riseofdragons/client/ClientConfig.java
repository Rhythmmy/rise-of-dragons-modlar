package com.riseofdragons.client;

import net.neoforged.fml.loading.FMLPaths;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/** Takip edilen gorevler (en fazla 3). Dosya: config/riseofdragons-takip.properties (eski dosya okunmaz). */
public final class ClientConfig {
    public static final int MAX_PINNED = 3;
    public static final List<String> pinned = new ArrayList<>();

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("riseofdragons-takip.properties");
    }

    public static boolean isPinned(String id) {
        return pinned.contains(id);
    }

    /** Takibe alir ya da birakir. Liste doluysa false doner. */
    public static boolean toggle(String id) {
        if (pinned.remove(id)) {
            save();
            return true;
        }
        if (pinned.size() >= MAX_PINNED) {
            return false;
        }
        pinned.add(id);
        save();
        return true;
    }

    public static void load() {
        pinned.clear();
        try {
            Path f = file();
            if (Files.exists(f)) {
                Properties p = new Properties();
                try (var r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
                    p.load(r);
                }
                for (String id : p.getProperty("takip", "").split(",")) {
                    String t = id.trim();
                    if (!t.isEmpty() && !pinned.contains(t) && pinned.size() < MAX_PINNED) {
                        pinned.add(t);
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    public static void save() {
        try {
            Properties p = new Properties();
            p.setProperty("takip", String.join(",", pinned));
            try (var w = Files.newBufferedWriter(file(), StandardCharsets.UTF_8)) {
                p.store(w, "Rise of Dragons");
            }
        } catch (Exception ignored) {
        }
    }

    private ClientConfig() {
    }
}
