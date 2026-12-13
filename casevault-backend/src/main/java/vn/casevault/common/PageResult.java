package vn.casevault.common;

import java.util.List;
import org.springframework.http.HttpStatus;

/** Ket qua phan trang (openapi: PageMeta). page bat dau tu 0, size toi da 100 (GD-01). */
public record PageResult<T>(List<T> items, int page, int size, long totalElements, int totalPages) {

    public static final int DEFAULT_SIZE = 20;   // FR-CASE-04
    public static final int MAX_SIZE = 100;

    /** 400 MSG-E10 neu page, size ngoai khoang cho phep. */
    public static void requireValid(int page, int size) {
        if (page < 0 || size < 1 || size > MAX_SIZE) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10);
        }
    }
}
