package com.riseofdragons;

import com.google.gson.Gson;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Gorevler jar icindeki riseofdragons_quests.json dosyasindan okunur. */
public final class QuestBook {
    public static final class Task {
        public String type;
        public int count = 1;
        public List<String> items = new ArrayList<>();
        public List<String> advs = new ArrayList<>();
        public String adv;
        public String stat;
        public String entity;
        public String near;
    }

    public static final class Quest {
        public String id;
        public String title;
        public String desc;
        public String goal;
        /** Kisa ipucu (en fazla iki satir). */
        public String hint;
        public String icon;
        public int xp;
        public String item;
        public int itemCount;
        public Task task;
        /** Sag panelde gosterilecek canli (bos olabilir). */
        public String show;
    }

    public static final class Section {
        public String title;
        public List<String> quests = new ArrayList<>();
    }

    public static final class Chapter {
        public String numeral;
        public String title;
        public List<Section> sections = new ArrayList<>();
    }

    private static final class Data {
        List<Chapter> chapters;
        List<Quest> quests;
    }

    public static List<Chapter> chapters = new ArrayList<>();
    public static List<Quest> quests = new ArrayList<>();
    private static final Map<String, Quest> BY_ID = new HashMap<>();
    private static final Map<String, Chapter> CHAPTER_OF = new HashMap<>();

    public static Quest get(String id) {
        return BY_ID.get(id);
    }

    /** Gorevin bulundugu bolum (bildirimde "VI. Bolum" yazmak icin). */
    public static Chapter chapterOf(String id) {
        return CHAPTER_OF.get(id);
    }

    public static void load() {
        try (InputStream in = QuestBook.class.getResourceAsStream("/riseofdragons_quests.json");
             Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            Data data = new Gson().fromJson(reader, Data.class);
            chapters = data.chapters;
            quests = data.quests;
            BY_ID.clear();
            for (Quest q : quests) {
                if (q.task.items == null) {
                    q.task.items = new ArrayList<>();
                }
                if (q.task.advs == null) {
                    q.task.advs = new ArrayList<>();
                }
                BY_ID.put(q.id, q);
            }
            CHAPTER_OF.clear();
            for (Chapter c : chapters) {
                for (Section sec : c.sections) {
                    for (String id : sec.quests) {
                        CHAPTER_OF.put(id, c);
                    }
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException("Rise of Dragons gorev dosyasi okunamadi", e);
        }
    }

    private QuestBook() {
    }
}
