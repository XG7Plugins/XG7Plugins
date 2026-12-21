package com.xg7plugins.api.utils.time;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TimeFormatTest {

    @AfterEach
    void reset() {
        TimeFormat.resetTimePlaceholders();
    }

    @Test
    void formatsWithDefaultPlaceholders() {
        assertEquals("1h 2m 3s", TimeFormat.HOURS_MINUTES_SECONDS.format(3_723_000L));
    }

    @Test
    void formatsWithConfiguredPlaceholders() {
        Map<TimeFormat, String> placeholders = new EnumMap<>(TimeFormat.class);
        placeholders.put(TimeFormat.HOURS, "hrs");
        placeholders.put(TimeFormat.MINUTES, "mins");
        placeholders.put(TimeFormat.SECONDS, "secs");
        TimeFormat.setTimePlaceholders(placeholders);

        assertEquals("1hrs 2mins 3secs", TimeFormat.HOURS_MINUTES_SECONDS.format(3_723_000L));
        assertEquals("3secs", TimeFormat.SECONDS.format(3_000L));
    }

}
