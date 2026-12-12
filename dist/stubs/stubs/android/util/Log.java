package android.util;
public class Log {
    public static int i(String t, String m) { System.out.println("I/" + t + ": " + m); return 0; }
    public static int e(String tag, String msg) { System.err.println(tag + ": " + msg); return 0; }
    public static int e(String tag, String msg, Throwable t) { System.err.println(tag + ": " + msg + " / " + t); return 0; }
    public static int d(String tag, String msg) { return 0; }
}
