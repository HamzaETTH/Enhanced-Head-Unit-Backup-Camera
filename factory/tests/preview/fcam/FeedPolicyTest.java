package preview.fcam;

import org.junit.Test;
import static org.junit.Assert.*;
import static preview.fcam.FeedPolicy.Mode.*;
import static preview.fcam.FeedPolicy.Result.*;

public class FeedPolicyTest {
    final FeedPolicy policy = new FeedPolicy();

    void frames(long from) {
        for (int i = 0; i < 25; i++) policy.frame(from + i * 40, 1280, 720);
    }

    @Test public void rearOnlyStaysRear() {
        assertFalse(policy.begin(AUTO, 0));
        frames(520);
        assertEquals(LIVE, policy.evaluate(1500));
        assertEquals(UNAVAILABLE, policy.evaluate(5000));
        frames(6000);
        assertEquals(LIVE, policy.evaluate(7100));
    }

    @Test public void bothLiveKeepPreferredInput() {
        for (FeedPolicy.Mode mode : FeedPolicy.Mode.values()) {
            assertEquals(mode == FRONT, policy.begin(mode, 0));
            frames(3100);
            assertEquals(LIVE, policy.evaluate(4100));
        }
    }

    @Test public void frontOnlyTriesOnce() {
        policy.begin(AUTO, 0);
        policy.rearSignal(false, 700);
        assertEquals(WAIT, policy.evaluate(3000));
        assertEquals(TRY_FRONT, policy.evaluate(3300));
        policy.rearSignal(false, 3800);
        frames(3900);
        assertEquals(LIVE, policy.evaluate(4900));
        assertEquals(UNAVAILABLE, policy.evaluate(9000));
    }

    @Test public void disconnectedInputsNeverLoop() {
        policy.begin(AUTO, 0);
        assertEquals(TRY_FRONT, policy.evaluate(3300));
        assertEquals(WAIT, policy.evaluate(4300));
        assertEquals(UNAVAILABLE, policy.evaluate(6800));
        assertEquals(UNAVAILABLE, policy.evaluate(40000));
    }

    @Test public void fixedInputsNeverSwitch() {
        for (FeedPolicy.Mode mode : new FeedPolicy.Mode[]{FRONT, REAR}) {
            policy.begin(mode, 0);
            assertEquals(UNAVAILABLE, policy.evaluate(10000));
        }
    }

    @Test public void manualTapCancelsAutomaticSwitchEvenWhenReturningToRear() {
        policy.begin(AUTO, 0);
        policy.manual(true, 500);
        policy.manual(false, 1100);
        assertEquals(UNAVAILABLE, policy.evaluate(5000));
    }

    @Test public void signalFlagAndShortBurstsAreInsufficient() {
        policy.begin(AUTO, 0);
        policy.rearSignal(true, 0);
        for (int i=0;i<100;i++) policy.frame(i*3, 1280, 720);
        assertFalse(policy.live(400));
        policy.frame(3010, 1280, 720);
        policy.frame(3100, 0, 0);
        assertEquals(WAIT, policy.evaluate(3250));
        assertEquals(TRY_FRONT, policy.evaluate(4010));
    }

    @Test public void rearLossOverridesDecoderFillerFrames() {
        policy.begin(AUTO, 0);
        policy.rearSignal(false, 450);
        frames(2400);
        assertEquals(TRY_FRONT, policy.evaluate(3400));
    }

    @Test public void closedSessionIgnoresCallbacks() {
        policy.begin(AUTO, 0);
        policy.stop();
        frames(1000);
        assertFalse(policy.live(2040));
        assertEquals(WAIT, policy.evaluate(5000));
    }
}
