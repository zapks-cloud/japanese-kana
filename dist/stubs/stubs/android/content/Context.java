package android.content;
import android.content.res.AssetManager;
public class Context {
    public static final int MODE_PRIVATE = 0;
    private final String assetDir;
    private final SharedPreferences prefs = new SharedPreferences.Mem();
    public Context(String assetDir) { this.assetDir = assetDir; }
    public AssetManager getAssets() { return new AssetManager(assetDir); }
    public SharedPreferences getSharedPreferences(String n, int mode) { return prefs; }
    public Context getApplicationContext() { return this; }
    public void startActivity(Intent i) { }
    private final android.content.res.Resources res = new android.content.res.Resources();
    public android.content.res.Resources getResources() { return res; }
    public java.io.File getFilesDir() {
        java.io.File f = new java.io.File(System.getProperty("java.io.tmpdir"), "nihongo-test-files");
        f.mkdirs();
        return f;
    }
}
