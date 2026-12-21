package dev.pewienkot.powerDrills.util;

import java.util.Locale;

/**
 * Small number helpers
 */
public final class Numbers {

    private Numbers() {}

    /** @return <code>5</code> for 5.0 and <code>2.50</code> for 2.5, used in lore and messages **/
    public static String format(double value) {
        if (value == Math.rint(value)) return String.valueOf((long) value);
        return String.format(Locale.ROOT, "%.2f", value);
    }
}
