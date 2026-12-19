package dev.mythicmaces.client;

/**
 * A tiny keyframe track: values at times 0..1, smoothly eased between keys.
 * Each key is {time, v0, v1, ...}.
 */
public final class Keyframes {

    private final float[][] keys;

    public Keyframes(float[]... keys) {
        this.keys = keys;
    }

    public int size() {
        return keys[0].length - 1;
    }

    /** Values at time {@code t} (0..1). */
    public float[] at(float t) {
        int n = size();
        float[] out = new float[n];
        if (t <= keys[0][0]) {
            System.arraycopy(keys[0], 1, out, 0, n);
            return out;
        }
        for (int i = 0; i < keys.length - 1; i++) {
            float[] a = keys[i], b = keys[i + 1];
            if (t >= a[0] && t <= b[0]) {
                float f = b[0] - a[0] < 1e-5f ? 1f : (t - a[0]) / (b[0] - a[0]);
                f = f * f * (3 - 2 * f);
                for (int k = 0; k < n; k++) out[k] = a[k + 1] + (b[k + 1] - a[k + 1]) * f;
                return out;
            }
        }
        System.arraycopy(keys[keys.length - 1], 1, out, 0, n);
        return out;
    }

    /** How strongly the animation overrides the normal pose: fades in at the start and out at the end. */
    public static float envelope(float t, float in, float out) {
        if (t < 0 || t > 1) return 0;
        float w = 1f;
        if (t < in) w = t / in;
        if (t > 1 - out) w = Math.min(w, (1 - t) / out);
        return w * w * (3 - 2 * w);
    }

    public static float lerp(float a, float b, float f) {
        return a + (b - a) * f;
    }
}
