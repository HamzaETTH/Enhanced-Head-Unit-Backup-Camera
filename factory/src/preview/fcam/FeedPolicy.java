package preview.fcam;

/** Tracks frame arrival times only. Times are monotonic milliseconds. */
final class FeedPolicy {
    enum Mode { AUTO, REAR, FRONT }
    enum Result { WAIT, LIVE, TRY_FRONT, UNAVAILABLE }

    static final long SETTLE = 400, PROBE = 3200, MAX_GAP = 500;
    private long start, first, last;
    private int count;
    private boolean active, front, canTryFront, signalLost, wasLive;

    synchronized boolean begin(Mode mode, long now) {
        canTryFront = mode == Mode.AUTO;
        select(mode == Mode.FRONT, now);
        return front;
    }

    private void select(boolean newFront, long now) {
        active = true;
        front = newFront;
        signalLost = wasLive = false;
        start = now;
        clearFrames();
    }

    synchronized void manual(boolean nextFront, long now) {
        if (!active) return;
        canTryFront = false;
        select(nextFront, now);
    }

    synchronized void surfaceReady(long now) {
        // Delay probing until the decoder has somewhere to draw, without dropping a
        // genuine early VideoSignal event or rereading the next-launch preference.
        if (!wasLive) start = now;
        clearFrames();
    }

    synchronized void stop() {
        active = canTryFront = false;
        clearFrames();
    }

    synchronized void clearFrames() {
        first = last = count = 0;
    }

    // The vendor's explicit loss event names only the rear channel.
    synchronized void rearSignal(boolean present, long now) {
        if (!active || front || now < start) return;
        signalLost = !present;
        if (signalLost) clearFrames();
    }

    synchronized void frame(long now, int width, int height) {
        if (!active || now - start < SETTLE || signalLost || width <= 0 || height <= 0) return;
        if (count == 0 || now - last > MAX_GAP) {
            first = now;
            count = 0;
        }
        last = now;
        if (count < 100) count++;
    }

    synchronized boolean live(long now) {
        return active && !signalLost && count >= 8 && last - first >= 350 && now - last <= MAX_GAP;
    }

    synchronized Result evaluate(long now) {
        if (!active) return Result.WAIT;
        if (live(now)) {
            // Once a source has worked, a later dropout must never change the view.
            canTryFront = false;
            wasLive = true;
            return Result.LIVE;
        }
        if (wasLive) return Result.UNAVAILABLE;
        if (now - start < PROBE) return Result.WAIT;
        // Give a slow decoder a short, bounded grace period when frames just began.
        if (count != 0 && now - last <= MAX_GAP && now - start < PROBE + 800) return Result.WAIT;
        if (canTryFront && !front) {
            canTryFront = false;
            select(true, now);
            return Result.TRY_FRONT;
        }
        return Result.UNAVAILABLE;
    }
}
