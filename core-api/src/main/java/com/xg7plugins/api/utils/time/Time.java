package com.xg7plugins.api.utils.time;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;

import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.time.*;
import java.util.Calendar;
import java.util.Date;
import java.util.concurrent.TimeUnit;

/**
 * A utility class for handling time-related operations and conversions.
 * Provides methods to create, manipulate and format time values in various units.
 */
@Data
@AllArgsConstructor
public class Time {

    public static final Time ZERO = new Time(0);

    /**
     * The time value stored in milliseconds
     */
    @Getter(AccessLevel.NONE)
    private long milliseconds;

    /**
     * Creates a Time instance from nullable milliseconds value
     */
    public static Time of(Long milliseconds) {
        if (milliseconds == null) return null;
        return new Time(milliseconds);
    }

    /**
     * Creates a Time instance from milliseconds
     */
    public static Time of(long milliseconds) {
        return new Time(milliseconds);
    }

    /**
     * Creates a Time instance from seconds
     */
    public static Time of(int seconds) {
        return new Time(seconds * 1000L);
    }

    /**
     * Creates a Time instance from minutes and seconds
     */
    public static Time of(int minutes, int seconds) {
        return new Time(minutes * 60000L + seconds * 1000L);
    }

    /**
     * Creates a Time instance from hours, minutes and seconds
     */
    public static Time of(int hours, int minutes, int seconds) {
        return new Time(hours * 3600000L + minutes * 60000L + seconds * 1000L);
    }

    /**
     * Creates a Time instance from days, hours, minutes and seconds
     */
    public static Time of(int days, int hours, int minutes, int seconds) {
        return new Time(days * 86400000L + hours * 3600000L + minutes * 60000L + seconds * 1000L);
    }

    public static Time milliseconds(int milliseconds) {
        return new Time(milliseconds);
    }

    public static Time seconds(int seconds) {
        return new Time(seconds * 1000L);
    }

    public static Time minutes(int minutes) {
        return new Time(minutes * 60000L);
    }

    public static Time hours(int hours) {
        return new Time(hours * 3600000L);
    }

    public static Time days(int days) {
        return new Time(days * 86400000L);
    }

    public static Time weeks(int weeks) {
        return new Time(weeks * 604800000L);
    }


    /**
     * Creates a Time instance from a time pattern string
     */
    public static Time fromString(String timePattern) {
        return new Time(TimeParser.convertToMilliseconds(timePattern));
    }

    /**
     * Creates a Time instance from a Date object
     */
    public static Time ofDate(Date date) {
        return new Time(date.getTime());
    }

    /**
     * Creates a Time instance from a Timestamp
     */
    public static Time ofTimeStamp(Timestamp timestamp) {
        return new Time(timestamp.getTime());
    }

    public static Time ofDuration(Duration duration) {
        return new Time(duration.toMillis());
    }

    public static Time ofInstant(Instant instant) {
        return new Time(instant.toEpochMilli());
    }

    public static Time ofLocalDateTime(LocalDateTime dateTime) {
        return new Time(dateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli());
    }

    public static Time ofLocalDate(LocalDate date) {
        return new Time(date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli());
    }

    public static Time ofZonedDateTime(ZonedDateTime dateTime) {
        return new Time(dateTime.toInstant().toEpochMilli());
    }

    public static Time ofCalendar(Calendar calendar) {
        return new Time(calendar.getTimeInMillis());
    }

    public static Time ofUnit(long amount, TimeUnit unit) {
        return new Time(unit.toMillis(amount));
    }

    /**
     * Creates a Time instance with current system time
     */
    public static Time now() {
        return new Time(System.currentTimeMillis());
    }

    /**
     * Adds another Time value to this one
     */
    public Time add(Time time) {
        this.milliseconds += time.milliseconds;
        return this;
    }

    public Time add(long milliseconds) {
        this.milliseconds += milliseconds;
        return this;
    }

    /**
     * Subtracts another Time value from this one
     */
    public Time subtract(Time time) {
        this.milliseconds -= time.milliseconds;
        return this;
    }

    /**
     * Subtracts milliseconds from this Time value
     */
    public Time subtract(long milliseconds) {
        this.milliseconds -= milliseconds;
        return this;
    }

    /**
     * Multiplies this Time value by a factor
     */
    public Time multiply(int factor) {
        this.milliseconds *= factor;
        return this;
    }

    /**
     * Multiplies this Time value by a factor
     */
    public Time multiply(double factor) {
        this.milliseconds = (long) (this.milliseconds * factor);
        return this;
    }

    /**
     * Divides this Time value by a factor
     */
    public Time divide(int factor) {
        this.milliseconds /= factor;
        return this;
    }

    /**
     * Divides this Time value by a factor
     */
    public Time divide(double factor) {
        this.milliseconds = (long) (this.milliseconds / factor);
        return this;
    }

    /**
     * Returns a copy of this Time value
     */
    public Time copy() {
        return new Time(this.milliseconds);
    }

    /**
     * Checks if this Time is before another Time
     */
    public boolean isBefore(Time time) {
        return milliseconds < time.milliseconds;
    }

    /**
     * Checks if this Time is after another Time
     */
    public boolean isAfter(Time time) {
        return milliseconds > time.milliseconds;
    }

    /**
     * Checks if this Time equals another Time
     */
    public boolean isEqual(Time time) {
        return milliseconds == time.milliseconds;
    }

    /**
     * Checks if this Time is equal to or before another Time
     */
    public boolean isEqualOrBefore(Time time) {
        return milliseconds <= time.milliseconds;
    }

    /**
     * Checks if this Time is equal to or after another Time
     */
    public boolean isEqualOrAfter(Time time) {
        return milliseconds >= time.milliseconds;
    }

    /**
     * Checks if this Time represents zero duration
     */
    public boolean isZero() {
        return milliseconds == 0;
    }

    public boolean isExpired() {
        return this.milliseconds <= 0;
    }

    /**
     * Converts this Time to a Date object
     */
    public Date toDate() {
        return new Date(milliseconds);
    }

    /**
     * Converts this Time to a Timestamp
     */
    public Timestamp toTimestamp() {
        return new Timestamp(milliseconds);
    }

    public Duration toDuration() {
        return Duration.ofMillis(milliseconds);
    }

    public Instant toInstant() {
        return Instant.ofEpochMilli(milliseconds);
    }

    public LocalDateTime toLocalDateTime() {
        return LocalDateTime.ofInstant(toInstant(), ZoneId.systemDefault());
    }

    // Conversion methods
    public long toMilliseconds() {
        return milliseconds;
    }
    public long toSeconds() {
        return milliseconds / 1000;
    }
    public long toMinutes() {
        return milliseconds / 60000;
    }
    public long toHours() {
        return milliseconds / 3600000;
    }
    public long toDays() {
        return milliseconds / 86400000;
    }

    @Override
    public String toString() {
        return TimeFormat.DAYS_HOURS_MINUTES_SECONDS_MILLISECONDS.format(milliseconds);
    }

    public Time getRemainingTime() {
        return getRemainingTime(milliseconds);
    }

    /**
     * Gets remaining time from a future timestamp
     */
    public static Time getRemainingTime(long time) {
        return new Time(time - System.currentTimeMillis());
    }

    /**
     * Gets remaining time from a future Time
     */
    public static Time getRemainingTime(Time time) {
        return getRemainingTime(time.toMilliseconds());
    }

    /**
     * Formats remaining time using a specified format
     */
    public String formatReamingTime(TimeFormat format) {
        return format.format(milliseconds);
    }

    /**
     * Formats this Time as a date string using a specified format
     */
    public String formatDate(String format) {
        return new SimpleDateFormat(format).format(new Date(milliseconds));
    }

    private Time() {
    }
}
