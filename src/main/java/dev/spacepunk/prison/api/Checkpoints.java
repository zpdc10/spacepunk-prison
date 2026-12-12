package dev.spacepunk.prison.api;

import java.io.File;
import java.util.function.Supplier;

/** Main-thread state participants. Capture is deferred until the gameplay operation has finished. */
public interface Checkpoints {
    static Checkpoints get() { return Services.get(Checkpoints.class); }
    String read(String key, File legacy);
    void dirty(String key, Supplier<String> snapshot);
    void beforeSave(Runnable hook);
    void trade(long id, String payload);
}
