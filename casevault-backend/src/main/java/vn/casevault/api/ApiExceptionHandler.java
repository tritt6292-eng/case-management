package vn.casevault.api;

import java.util.Locale;
import org.springframework.context.MessageSource;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import vn.casevault.common.BusinessException;
import vn.casevault.common.MessageCode;

/** Loi cua /api/** tra JSON {status, code, message}; ma HTTP theo BusinessException. Khong lo chi tiet ky thuat (NFR-DATA-01). */
@RestControllerAdvice(basePackages = "vn.casevault.api")
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ApiExceptionHandler {

    public record ApiError(int status, String code, String message) {
    }

    private final MessageSource messages;

    public ApiExceptionHandler(MessageSource messages) {
        this.messages = messages;
    }

    @ExceptionHandler(BusinessException.class)
    ResponseEntity<ApiError> business(BusinessException ex, Locale locale) {
        return build(ex.getStatus(), ex.getCode(), locale);
    }

    /** Tep qua dung luong khi loi duoc nem trong luc xu ly yeu cau (truong hop nem truoc controller xem UploadExceptionAdvice). */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<ApiError> tooLarge(MaxUploadSizeExceededException ex, Locale locale) {
        return build(HttpStatus.PAYLOAD_TOO_LARGE, MessageCode.MSG_E09, locale);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class, MissingServletRequestPartException.class,
            MultipartException.class})
    ResponseEntity<ApiError> malformed(Exception ex, Locale locale) {
        return build(HttpStatus.BAD_REQUEST, MessageCode.MSG_E10, locale);
    }

    private ResponseEntity<ApiError> build(HttpStatus status, MessageCode code, Locale locale) {
        String key = code.key();
        return ResponseEntity.status(status)
                .body(new ApiError(status.value(), key, messages.getMessage(key, null, key, locale)));
    }
}
