package model;

import java.time.LocalDateTime;

/**
 * Utilitas kecil untuk menyusun JSON secara manual (tanpa library eksternal).
 * Dipakai oleh setiap kelas domain pada method toJson().
 */
public final class Json {
    private Json() { }

    /** Meloloskan karakter khusus agar string aman di dalam JSON. */
    public static String esc(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder(s.length() + 8);
        for (char c : s.toCharArray()) {
            switch (c) {
                case '\\': sb.append("\\\\"); break;
                case '"': sb.append("\\\""); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
            }
        }
        return sb.toString();
    }

    /** String JSON lengkap dengan tanda kutip. */
    public static String str(String s) {
        return "\"" + esc(s) + "\"";
    }

    /** Waktu ISO-8601 atau null. */
    public static String waktu(LocalDateTime t) {
        return t == null ? "null" : str(t.toString());
    }
}
