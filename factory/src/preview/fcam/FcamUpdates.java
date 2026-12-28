package preview.fcam;

import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Looper;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.net.ssl.HttpsURLConnection;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** An explicit, read-only check of public GitHub releases. No APK is fetched here. */
class FcamUpdates {
    private static final String REPO = "HamzaETTH/Enhanced-Head-Unit-Backup-Camera";
    private static final String RELEASES = "https://api.github.com/repos/" + REPO + "/releases?per_page=100";
    private static final String DOWNLOAD = "https://github.com/" + REPO + "/releases/download/";
    private static final Pattern VERSION = Pattern.compile(
            "(\\d{1,6})\\.(\\d{1,6})(?:\\.(\\d{1,6}))?(?:-preview(\\d{1,6}))?");
    private static final int MAX_BYTES = 2 * 1024 * 1024;
    final String installed;

    static final class Result {
        final String message, url;
        Result(String message, String url) {
            this.message = message;
            this.url = url;
        }
    }
    static final Result CURRENT = new Result("No newer F-Cam APK on GitHub.", null);
    static final Result FAILED = new Result("Couldn’t check GitHub. Try again.", null);

    FcamUpdates(String installed) { this.installed = installed; }

    static FcamUpdates forApp(Context context) {
        try {
            return new FcamUpdates(context.getPackageManager().getPackageInfo(context.getPackageName(),
                    PackageManager.PackageInfoFlags.of(0)).versionName);
        } catch (PackageManager.NameNotFoundException missing) {
            return new FcamUpdates(null);
        }
    }

    void check(Consumer<Result> done) {
        Handler main = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            try {
                Result result = select(fetch());
                main.post(() -> done.accept(result));
            } catch (IOException | JSONException | RuntimeException unavailable) {
                main.post(() -> done.accept(FAILED));
            }
        }, "FCam-updates").start();
    }

    private static String fetch() throws IOException {
        HttpsURLConnection request = (HttpsURLConnection)new URL(RELEASES).openConnection();
        try {
            request.setInstanceFollowRedirects(false);
            request.setConnectTimeout(5000);
            request.setReadTimeout(7000);
            request.setUseCaches(false);
            request.setRequestProperty("Accept", "application/vnd.github+json");
            request.setRequestProperty("User-Agent", "F-Cam-Update-Check");
            if (request.getResponseCode() != 200) throw new IOException("GitHub unavailable");
            try (InputStream in = request.getInputStream()) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buffer = new byte[8192];
                for (int n; (n = in.read(buffer)) != -1;) {
                    if (out.size() + n > MAX_BYTES) throw new IOException("Release list too large");
                    out.write(buffer,0,n);
                }
                return out.toString("UTF-8");
            }
        } finally {
            request.disconnect();
        }
    }

    // The companion and original factory app share this repository. Only a versioned
    // FCam APK at this repository's exact asset URL can be offered to the user.
    Result select(String json) throws JSONException {
        int[] best = version(installed);
        if (best == null) return FAILED;
        boolean preview = installed.contains("-preview");
        Result result = CURRENT;
        JSONArray releases = new JSONArray(json);
        for (int i = 0; i < releases.length(); i++) {
            JSONObject release = releases.getJSONObject(i);
            if (release.optBoolean("draft") || (!preview && release.optBoolean("prerelease"))) continue;
            String tag = release.getString("tag_name");
            if (!tag.matches("[A-Za-z0-9][A-Za-z0-9._-]*")) continue;
            JSONArray assets = release.getJSONArray("assets");
            for (int j = 0; j < assets.length(); j++) {
                JSONObject asset = assets.getJSONObject(j);
                String name = asset.getString("name");
                if (!name.startsWith("FCam-") || !name.endsWith(".apk")
                        || !"uploaded".equals(asset.optString("state"))) continue;
                String label = name.substring(5,name.length()-4);
                int[] candidate = version(label);
                if (candidate == null || (!preview && label.contains("-preview"))
                        || !newer(candidate,best)) continue;
                String url = DOWNLOAD + tag + "/" + name;
                if (!url.equals(asset.optString("browser_download_url"))) continue;
                best = candidate;
                result = new Result("F-Cam " + label + " is available.", url);
            }
        }
        return result;
    }

    private static int[] version(String text) {
        if (text == null) return null;
        Matcher m = VERSION.matcher(text);
        if (!m.matches()) return null;
        // A final release follows all previews of that same version.
        return new int[]{Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)),
                m.group(3) == null ? 0 : Integer.parseInt(m.group(3)),
                m.group(4) == null ? Integer.MAX_VALUE : Integer.parseInt(m.group(4))};
    }

    private static boolean newer(int[] candidate, int[] best) {
        for (int i = 0; i < best.length; i++) {
            if (candidate[i] != best[i]) return candidate[i] > best[i];
        }
        return false;
    }
}
