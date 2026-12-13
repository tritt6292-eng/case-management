package vn.casevault.common;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import org.springframework.http.HttpStatus;

/** Doc ngay ISO yyyy-MM-dd do frontend gui len (o trong de trong = khong co ngay). */
public final class Dates {

    private Dates() {
    }

    /** null hoac chuoi trong -> null; sai dinh dang -> 400 MSG-E10. */
    public static LocalDate parseOrNull(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(text.trim());
        } catch (DateTimeParseException e) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10);
        }
    }
}
