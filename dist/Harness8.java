import com.zaid.nihongo.Update;

/** Version comparison and the update notes trimming, without touching the network. */
public class Harness8 {

    static int fails = 0;

    static void check(boolean c, String msg) {
        if (!c) { fails++; System.out.println("FAIL: " + msg); }
    }

    public static void main(String[] args) throws Exception {
        check(Update.compare("1.4.1", "1.4.0") > 0, "1.4.1 newer than 1.4.0");
        check(Update.compare("1.4.10", "1.4.9") > 0, "1.4.10 newer than 1.4.9");
        check(Update.compare("1.4.0", "1.4.0") == 0, "same version equal");
        check(Update.compare("2.0", "1.9.9") > 0, "2.0 newer than 1.9.9");
        check(Update.compare("1.4", "1.4.1") < 0, "shorter version older");
        check(Update.compare("1.4.1", "") > 0, "empty is older");
        check(Update.TAG_PREFIX.equals("japanese-kana-v"), "tag prefix");
        check(Update.OWNER.equals("zapks-cloud") && Update.REPO.equals("japanese-kana"), "repo coordinates");
        System.out.println("installed version " + Update.VERSION);
        check(Update.VERSION.equals("1.4.1"), "installed version is the one being shipped");
        System.out.println(Update.size(1310337));
        check(Update.size(1310337).contains("1.2"), "size shown in MB: " + Update.size(1310337));
        check(Update.size(0).isEmpty(), "no size when unknown");
        if (fails == 0) System.out.println("ALL CHECKS PASSED (updater)");
        else System.out.println(fails + " FAILURES");
    }
}
