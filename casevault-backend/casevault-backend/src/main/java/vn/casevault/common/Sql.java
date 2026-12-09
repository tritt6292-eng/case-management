package vn.casevault.common;

import java.util.Locale;

/** Tien ich SQL: mau LIKE an toan (thoat %, _, \) cho truy van tim kiem. Dung kem "LIKE ? ESCAPE '\'". */
public final class Sql {

    private Sql() {
    }

    /** null hoac trong -> null (khong loc); nguoc lai "%tu khoa%" viet thuong. */
    public static String containsPattern(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return null;
        }
        String escaped = keyword.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + escaped + "%";
    }
}
