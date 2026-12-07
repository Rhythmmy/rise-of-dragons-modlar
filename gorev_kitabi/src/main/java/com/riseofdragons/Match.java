package com.riseofdragons;

import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.function.Predicate;

/**
 * Esya/blok/yaratik/biyom kaliplari.
 * "*" her sey, "ns:*" bir modun tamami, "ns:on_ek_*" on ek, "#ns:etiket" etiket, "a|b" ikisinden biri.
 */
public final class Match {
    public static boolean any(List<String> specs, String id, Predicate<ResourceLocation> tag) {
        for (String spec : specs) {
            if (one(spec, id, tag)) {
                return true;
            }
        }
        return false;
    }

    public static boolean one(String spec, String id, Predicate<ResourceLocation> tag) {
        for (String alt : spec.split("\\|")) {
            if (single(alt.trim(), id, tag)) {
                return true;
            }
        }
        return false;
    }

    private static boolean single(String p, String id, Predicate<ResourceLocation> tag) {
        if (p.isEmpty()) {
            return false;
        }
        if (p.equals("*")) {
            return true;
        }
        if (p.startsWith("#")) {
            ResourceLocation rl = ResourceLocation.tryParse(p.substring(1));
            return rl != null && tag != null && tag.test(rl);
        }
        if (p.indexOf('*') >= 0) {
            return glob(p, id);
        }
        return id.equals(p);
    }

    /** '*' herhangi bir metin anlamina gelir (ornek: "irons_spellbooks:*_spell_book"). */
    private static boolean glob(String pattern, String id) {
        String[] parts = pattern.split("\\*", -1);
        if (!id.startsWith(parts[0])) {
            return false;
        }
        int pos = parts[0].length();
        for (int i = 1; i < parts.length - 1; i++) {
            int at = id.indexOf(parts[i], pos);
            if (at < 0) {
                return false;
            }
            pos = at + parts[i].length();
        }
        String last = parts[parts.length - 1];
        return id.length() - pos >= last.length() && id.endsWith(last);
    }

    private Match() {
    }
}
