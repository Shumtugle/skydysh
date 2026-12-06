package com.shumtugle.skydysh;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * For the desktop stand: every line of the screen's messages (briefings, reports, the messages
 * on the way) in both languages measured in the screen's own letters; those wider than the glass
 * are told. Run with the widest a line may be, frame pixels (236 fits the glass with a margin).
 */
public class WidthCheck {
    public static void main(String[] a) throws Exception {
        String root = a.length > 1 ? a[1] : ".";
        TubeFont font = TubeFont.read(Files.readAllBytes(Paths.get(root, "assets", "tube.bin")));
        int limit = Integer.parseInt(a[0]), over = 0;
        Map<String, String> first = new LinkedHashMap<>();
        for (String l : Files.readAllLines(Paths.get(root, "assets", "lang", "ru.txt"))) {
            int i = l.indexOf('=');
            if (i > 0 && !l.startsWith("#")) first.put(l.substring(0, i), l.substring(i + 1));
        }
        java.lang.reflect.Field f = Lang.class.getDeclaredField("EN");
        f.setAccessible(true);
        @SuppressWarnings("unchecked") Map<String, String> en = (Map<String, String>) f.get(null);
        for (Map<String, String> m : List.of(first, en))
            for (Map.Entry<String, String> e : m.entrySet()) {
                String k = e.getKey(), v = e.getValue();
                if (!v.startsWith("{kind}") && !k.startsWith("brief.") && !k.startsWith("report.")) continue;
                for (String line : v.replace("{kind}", "MMMMMMMMMMMMMM").replace("{time}", "12:34").replace("{knots}", "5").split("\\|")) {
                    int w = font.width(line);
                    if (w > limit) {
                        System.out.println((m == en ? "en " : "first ") + k + " [" + w + "]: " + line);
                        over++;
                    }
                }
            }
        System.out.println(over == 0 ? "every line fits" : over + " lines too wide");
    }
}
