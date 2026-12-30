package com.example.forcedmulticore;

import java.io.IOException;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.logging.Logger;

/** Server thread only. One counter per player per installation, shared across saves. */
final class PlayClock {
    static final int TARGET = 12 * 60 * 60;
    private static final Path DIR = Paths.get("config", "forcedmulticore-playtime");
    private static final Map<UUID, PlayClock> online = new HashMap<>();
    private static final Logger LOG = Logger.getLogger("forcedmulticore");
    private final Path file;
    private int seconds;
    private int saved;
    boolean notified;
    private boolean finished;
    private static int clientTicks;

    static boolean checkLocalNight() {
        return ++clientTicks % 200 == 0 && night(java.time.LocalTime.now().getHour());
    }

    static boolean ready(UUID id) {
        return eligible(id) && !online.get(id).finished;
    }

    static void finish(UUID id) {
        online.get(id).finished = true;
    }

    private PlayClock(UUID id) {
        file = DIR.resolve(id + ".txt");
        try {
            long value = Long.parseLong(new String(Files.readAllBytes(file), StandardCharsets.US_ASCII).trim());
            if (value >= 0 && value <= TARGET) seconds = saved = (int) value;
        } catch (NoSuchFileException firstVisit) {
            // Start at zero.
        } catch (IOException | NumberFormatException error) {
            LOG.warning("Cannot read play time: " + error);
            saved = -1; // Do not overwrite an unreadable counter.
        }
    }

    static boolean night(int hour) {
        return hour >= 22 || hour < 5;
    }

    static boolean eligible(UUID id) {
        PlayClock clock = online.get(id);
        return clock != null && clock.seconds >= TARGET;
    }

    static PlayClock second(UUID id) {
        PlayClock c = online.get(id);
        if (c == null) {
            c = new PlayClock(id);
            online.put(id, c);
        }
        if (c.seconds < TARGET) {
            c.seconds++;
            if (c.seconds == TARGET || c.seconds % 300 == 0) c.save();
        }
        return c;
    }

    static void retain(Set<UUID> present) {
        Iterator<Map.Entry<UUID, PlayClock>> it = online.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, PlayClock> e = it.next();
            if (!present.contains(e.getKey())) {
                e.getValue().save();
                it.remove();
            }
        }
    }

    static void stop() {
        retain(Collections.<UUID>emptySet());
    }

    private void save() {
        if (saved < 0 || saved == seconds) return;
        try {
            Files.createDirectories(DIR);
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.write(tmp, Integer.toString(seconds).getBytes(StandardCharsets.US_ASCII));
            try {
                Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
            saved = seconds;
        } catch (IOException error) {
            LOG.warning("Cannot save play time: " + error);
        }
    }
}
