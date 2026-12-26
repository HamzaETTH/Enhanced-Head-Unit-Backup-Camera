package io.github.hamzaetth.backupcamera.app;

import java.lang.reflect.Method;

/** Read-only vendor API. Cache the connection, never a previous reading. */
enum ReverseState {
    CLEAR, ACTIVE, UNKNOWN;

    private static Object manager;
    private static Method read;

    static ReverseState current() {
        try {
            if (manager == null) {
                Class<?> type = Class.forName("android.microntek.CarManager");
                read = type.getMethod("getBooleanState", String.class);
                manager = type.getConstructor().newInstance();
            }
            Object value = read.invoke(manager, "backview");
            if (Boolean.TRUE.equals(value)) return ACTIVE;
            if (Boolean.FALSE.equals(value)) return CLEAR;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError unavailable) {
            manager = null;
        }
        return UNKNOWN;
    }
}
