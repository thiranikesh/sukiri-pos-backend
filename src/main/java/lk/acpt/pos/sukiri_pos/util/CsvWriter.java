package lk.acpt.pos.sukiri_pos.util;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;

/** Minimal RFC 4180 CSV builder. Output starts with a UTF-8 BOM so Excel reads it correctly. */
public final class CsvWriter {

    private final StringBuilder sb = new StringBuilder("﻿");

    public CsvWriter row(Object... values) {
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(escape(values[i]));
        }
        sb.append("\r\n");
        return this;
    }

    public CsvWriter blank() {
        sb.append("\r\n");
        return this;
    }

    public byte[] toBytes() {
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static String escape(Object value) {
        if (value == null) {
            return "";
        }
        String s = value instanceof BigDecimal d ? d.toPlainString() : value.toString();
        // Neutralise spreadsheet formulas in free text (CSV injection).
        if (!s.isEmpty() && "=+-@".indexOf(s.charAt(0)) >= 0 && !(value instanceof Number)) {
            s = "'" + s;
        }
        if (s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r")) {
            s = "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }
}
