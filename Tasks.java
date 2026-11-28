package pl.visualsy.plus.core;

import java.util.ArrayList;
import java.util.List;

/** Tiny tick scheduler: Tasks.later(ticks, runnable). */
public final class Tasks {
    private Tasks() {}

    private record T(int due, Runnable r) {}

    private static final List<T> LIST = new ArrayList<>();
    private static int now;

    public static void later(int ticks, Runnable r) {
        LIST.add(new T(now + Math.max(0, ticks), r));
    }

    public static void tick() {
        now++;
        for (int i = 0; i < LIST.size(); ) {
            T t = LIST.get(i);
            if (t.due() <= now) {
                LIST.remove(i);
                try { t.r().run(); } catch (Exception ignored) { }
            } else {
                i++;
            }
        }
    }

    public static void clear() { LIST.clear(); }
}
