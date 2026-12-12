package android.content;
public class Intent {
    public static final String ACTION_VIEW = "android.intent.action.VIEW";
    public static final int FLAG_ACTIVITY_NEW_TASK = 268435456;
    public String action;
    public android.net.Uri data;
    public int flags;
    public Intent() { }
    public Intent(String a, android.net.Uri u) { action = a; data = u; }
    public Intent addFlags(int f) { flags |= f; return this; }
}
