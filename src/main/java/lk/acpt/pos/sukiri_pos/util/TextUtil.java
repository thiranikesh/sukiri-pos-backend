package lk.acpt.pos.sukiri_pos.util;

public final class TextUtil {

    private TextUtil() {
    }

    /** Trims; an empty or blank string becomes null. */
    public static String clean(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
