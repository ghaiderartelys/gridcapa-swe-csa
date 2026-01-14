package com.farao_community.farao.swe_csa.app.utils;

import java.time.Duration;
import java.time.Instant;

public final class TimeUtils {

    private TimeUtils() {
      //empty
    }

    public static StopClock stopClock() {
        return new StopClock();
    }

    public static class StopClock {

        private final Instant startedAt = Instant.now();

        public StopClock() {
            //empty
        }

        @Override
        public String toString() {
            return TimeUtils.format(elapsed());
        }

        public Duration elapsed() {
            return Duration.between(startedAt, Instant.now());
        }
    }

    public static String format(Duration duration) {
        long hours = duration.toHours();
        long minutes = duration.toMinutes() % 60;
        if (hours > 0) {
            minutes += hours * 60;
        }
        long seconds = duration.getSeconds() % 60;
        long millis = duration.toMillis() % 1000;

        var s = new StringBuilder();
        if (minutes > 0) {
            s.append(minutes + "m ");
        }
        if (seconds > 0) {
            s.append(seconds + "s ");
        }
        s.append(millis + "ms");
        return s.toString();
    }
}
