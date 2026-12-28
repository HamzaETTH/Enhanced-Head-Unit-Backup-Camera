package preview.fcam;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=33, manifest=Config.NONE)
public class FcamUpdatesTest {
    private static final String BASE =
            "https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera/releases/download/test/";
    private final FcamUpdates updates = new FcamUpdates("1.1-preview8");

    private JSONObject release(String name) throws JSONException {
        JSONObject asset = new JSONObject().put("name",name).put("state","uploaded")
                .put("browser_download_url",BASE+name);
        return new JSONObject().put("tag_name","test").put("assets",new JSONArray().put(asset));
    }

    @Test public void ignoreCompanionFactoryAndOlderBuilds() throws Exception {
        JSONArray list = new JSONArray();
        for (String name : new String[]{"HCTFrontView.apk","Enhanced-Head-Unit-Backup-Camera.apk",
                "backup-camera-1.1.1.aar","FCam-1.1-preview8.apk","FCam-1.1-preview7.apk",
                "FCam-1.0.apk","FCam-foo.apk","SHA256SUMS"}) list.put(release(name));
        assertSame(FcamUpdates.CURRENT,updates.select(list.toString()));
        assertSame(FcamUpdates.CURRENT,updates.select("[]"));
    }

    @Test public void newestVersionWinsRegardlessOfReleaseOrder() throws Exception {
        JSONArray list = new JSONArray().put(release("FCam-1.1-preview10.apk").put("prerelease",true))
                .put(release("FCam-1.1-preview9.apk"));
        assertEquals(BASE+"FCam-1.1-preview10.apk",updates.select(list.toString()).url);
        list.put(release("FCam-1.1.apk"));
        assertEquals(BASE+"FCam-1.1.apk",updates.select(list.toString()).url);
        list.put(release("FCam-1.1.1.apk"));
        assertEquals(BASE+"FCam-1.1.1.apk",updates.select(list.toString()).url);
    }

    @Test public void stableDoesNotOfferPreviewsOrDrafts() throws Exception {
        JSONArray list = new JSONArray().put(release("FCam-1.2-preview1.apk"))
                .put(release("FCam-1.2.1.apk").put("prerelease",true))
                .put(release("FCam-2.1.apk").put("draft",true));
        assertSame(FcamUpdates.CURRENT,new FcamUpdates("1.1").select(list.toString()));
    }

    @Test public void rejectForeignUrlsAndIncompleteUploads() throws Exception {
        JSONObject other = release("FCam-9.0.apk");
        other.getJSONArray("assets").getJSONObject(0).put("browser_download_url","https://example.org/FCam-9.0.apk");
        JSONObject pending = release("FCam-2.0.apk");
        pending.getJSONArray("assets").getJSONObject(0).put("state","starter");
        assertSame(FcamUpdates.CURRENT,updates.select(new JSONArray().put(other).put(pending).toString()));
    }

    @Test(expected=JSONException.class) public void githubErrorIsNotCurrent() throws Exception {
        updates.select("{\"message\":\"Rate limit exceeded\"}");
    }
}
