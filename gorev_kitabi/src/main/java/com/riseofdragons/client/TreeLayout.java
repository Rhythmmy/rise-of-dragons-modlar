package com.riseofdragons.client;

import com.riseofdragons.QuestBook;

import java.util.ArrayList;
import java.util.List;

/**
 * Onayli dallanma: ortada ana gorev ve etrafinda tac (yukari, sol, sag),
 * asagi dogru 3-2-3 capraz dallanma. Son satir eksikse ortalanir.
 * Koordinatlar kitap tasariminin (1658x949) orta panelindeki icerik koordinatlaridir.
 */
public final class TreeLayout {
    public static final float S = 1F;
    public static final int HEADER_TO_TOP = 92;
    public static final int SECTION_GAP = 52;

    public record Node(QuestBook.Quest quest, float x, float y, boolean hub) {
    }

    public record Link(int a, int b) {
    }

    public record Header(String title, float y) {
    }

    public final List<Node> nodes = new ArrayList<>();
    public final List<Link> links = new ArrayList<>();
    public final List<Header> headers = new ArrayList<>();
    public float height;

    private static final float[][] CROWN = {{0, 0}, {0, -124}, {-118, -4}, {-184, -72}, {118, -4}, {184, -72}};
    private static final int[][] CROWN_LINKS = {{0, 1}, {0, 2}, {2, 3}, {0, 4}, {4, 5}};

    public static TreeLayout build(QuestBook.Chapter chapter, float cx) {
        TreeLayout out = new TreeLayout();
        float y = 7;
        for (QuestBook.Section section : chapter.sections) {
            List<QuestBook.Quest> quests = new ArrayList<>();
            for (String id : section.quests) {
                QuestBook.Quest q = QuestBook.get(id);
                if (q != null) {
                    quests.add(q);
                }
            }
            if (quests.isEmpty()) {
                continue;
            }
            out.headers.add(new Header(section.title, y));
            int n = quests.size();
            List<float[]> pos = new ArrayList<>();
            List<int[]> links = new ArrayList<>();
            for (int i = 0; i < Math.min(n, 6); i++) {
                pos.add(CROWN[i].clone());
            }
            for (int[] l : CROWN_LINKS) {
                if (l[1] < n) {
                    links.add(l);
                }
            }
            List<Integer> prev = new ArrayList<>();
            prev.add(0);
            int k = pos.size();
            int rest = n - k;
            int row = 0;
            while (rest > 0) {
                int cap = row % 2 == 0 ? 3 : 2;
                int m = Math.min(cap, rest);
                float[] xs;
                if (m == cap) {
                    xs = cap == 3 ? new float[]{-152, 0, 152} : new float[]{-78, 78};
                } else {
                    xs = m == 1 ? new float[]{0} : new float[]{-78, 78};
                }
                float ry = 114 + row * 112;
                int[] ids = new int[xs.length];
                Integer[] order = new Integer[xs.length];
                for (int i = 0; i < xs.length; i++) {
                    order[i] = i;
                }
                if (row == 0) {
                    final float[] fx = xs;
                    java.util.Arrays.sort(order, (p, q) -> {
                        int c = Float.compare(Math.abs(fx[p]), Math.abs(fx[q]));
                        return c != 0 ? c : Float.compare(fx[p], fx[q]);
                    });
                }
                for (int i : order) {
                    pos.add(new float[]{xs[i], ry});
                    ids[i] = k++;
                }
                List<Integer> cur = new ArrayList<>();
                for (int i = 0; i < xs.length; i++) {
                    int nid = ids[i];
                    float x = pos.get(nid)[0];
                    List<Integer> near = new ArrayList<>(prev);
                    near.sort((p, q) -> Float.compare(Math.abs(pos.get(p)[0] - x), Math.abs(pos.get(q)[0] - x)));
                    links.add(new int[]{near.get(0), nid});
                    if (row > 0 && near.size() > 1) {
                        float d = Math.abs(pos.get(near.get(1))[0] - x);
                        if (d > 0 && d <= 90) {
                            links.add(new int[]{near.get(1), nid});
                        }
                    }
                    cur.add(nid);
                }
                prev = cur;
                rest -= m;
                row++;
            }
            float minY = Float.MAX_VALUE;
            float maxY = -Float.MAX_VALUE;
            for (float[] p : pos) {
                minY = Math.min(minY, p[1]);
                maxY = Math.max(maxY, p[1]);
            }
            int base = out.nodes.size();
            float top = y + HEADER_TO_TOP;
            for (int i = 0; i < n; i++) {
                float[] p = pos.get(i);
                out.nodes.add(new Node(quests.get(i), cx + p[0] * S, top + (p[1] - minY) * S, i == 0));
            }
            for (int[] l : links) {
                out.links.add(new Link(base + l[0], base + l[1]));
            }
            y = top + (maxY - minY) * S + 36 + SECTION_GAP;
        }
        out.height = y;
        return out;
    }
}
