package littlejlib.javabuildhelper;

/** Which operating system: the toolchain (MSVC on Windows only), the floor and the free-RAM reading differ by it. */
public final class Os {

    private Os() { }

    static final String NAME = System.getProperty("os.name", "").toLowerCase();

    public static boolean windows() { return NAME.contains("win"); }

    public static boolean mac() { return NAME.contains("mac"); }

    public static String name() { return windows() ? "windows" : mac() ? "macos" : "linux"; }
}
