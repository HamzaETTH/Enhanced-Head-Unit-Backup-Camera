package android.microntek;

/** Test-only stand-in for the vendor framework. */
public final class CarManager {
    public static Boolean reverse;
    public static boolean fail;

    public Boolean getBooleanState(String name) {
        if (!"backview".equals(name)) throw new AssertionError(name);
        if (fail) throw new IllegalStateException("offline");
        return reverse;
    }
}
