package dev.spacepunk.prison.data;

import com.google.gson.JsonParser;

/** Version zero is the legacy, unwrapped JSON representation. V1 preserves its wire format. */
final class Schemas {
    static final int VERSION = 1;

    static void check(String key, int version) {
        if (version < 0 || version > VERSION)
            throw new IllegalStateException("Unsupported schema " + version + " for " + key);
    }

    static String upgrade(String key, int version, String json) {
        check(key, version);
        if (!JsonParser.parseString(json).isJsonObject())
            throw new IllegalArgumentException("Expected object in " + key);
        return json;
    }
}
