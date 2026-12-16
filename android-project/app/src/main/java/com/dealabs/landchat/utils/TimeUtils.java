package com.dealabs.landchat.utils;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class TimeUtils {

    public static String formatTime(long timestampMs) {
        SimpleDateFormat sdf = new SimpleDateFormat("h:mm a", Locale.getDefault());
        return sdf.format(new Date(timestampMs));
    }

    public static String getDateSeparatorLabel(long timestampMs) {
        Calendar msgCal = Calendar.getInstance();
        msgCal.setTimeInMillis(timestampMs);

        Calendar today = Calendar.getInstance();
        if (isSameDay(msgCal, today)) {
            return "Today";
        }

        Calendar yesterday = Calendar.getInstance();
        yesterday.add(Calendar.DAY_OF_YEAR, -1);
        if (isSameDay(msgCal, yesterday)) {
            return "Yesterday";
        }

        SimpleDateFormat sdf = new SimpleDateFormat("MMMM d, yyyy", Locale.getDefault());
        return sdf.format(new Date(timestampMs));
    }

    public static boolean isSameDay(long ts1, long ts2) {
        Calendar c1 = Calendar.getInstance();
        c1.setTimeInMillis(ts1);
        Calendar c2 = Calendar.getInstance();
        c2.setTimeInMillis(ts2);
        return isSameDay(c1, c2);
    }

    private static boolean isSameDay(Calendar c1, Calendar c2) {
        return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR)
                && c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR);
    }

    public static String formatDuration(long durationMs) {
        long seconds = Math.max(1, durationMs / 1000);
        long mins = seconds / 60;
        long secs = seconds % 60;
        return String.format(Locale.getDefault(), "%d:%02d", mins, secs);
    }
}
