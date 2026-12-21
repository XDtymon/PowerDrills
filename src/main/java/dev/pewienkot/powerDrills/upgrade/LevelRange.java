package dev.pewienkot.powerDrills.upgrade;

/**
 * Range of levels, in which a price tier / value tier is used.
 * <p>
 * Levels always mean the level the item <b>has right now</b> [0 = not upgraded yet],
 * so a tier <code>0-9</code> is used for the 10 upgrades from level 0 to level 10.
 * <p>
 * Accepted formats: <code>5</code> [single level], <code>0-9</code> [range], <code>10+</code> [10 and above]
 *
 * @param from First level of the range
 * @param to   Last level of the range, {@link #OPEN} if there is none
 */
public record LevelRange(int from, int to) {

    /** Marks a range without an upper bound **/
    public static final int OPEN = Integer.MAX_VALUE;

    /** @return <code>true</code>, if the level is inside of the range **/
    public boolean contains(int level) {
        return level >= from && level <= to;
    }

    /** @return How many levels after the start of the range the level is, <code>0</code> for the first one **/
    public int offset(int level) {
        return level - from;
    }

    /**
     * @param raw Text from the config, ex. <code>0-9</code>
     * @throws IllegalArgumentException if the text is not a valid range
     */
    public static LevelRange parse(String raw) {
        String text = raw.trim();

        try {
            if (text.endsWith("+")) {
                int from = Integer.parseInt(text.substring(0, text.length() - 1).trim());
                return check(from, OPEN);
            }

            // Start searching from index 1, so a leading '-' can never be mistaken for the separator
            int dash = text.indexOf('-', 1);
            if (dash > 0) {
                int from = Integer.parseInt(text.substring(0, dash).trim());
                int to = Integer.parseInt(text.substring(dash + 1).trim());
                return check(from, to);
            }

            int single = Integer.parseInt(text);
            return check(single, single);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Not a number: " + raw);
        }
    }

    private static LevelRange check(int from, int to) {
        if (from < 0 || to < from) throw new IllegalArgumentException("Invalid range");
        return new LevelRange(from, to);
    }

}
