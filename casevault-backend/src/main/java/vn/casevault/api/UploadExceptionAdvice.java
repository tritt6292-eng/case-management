package vn.casevault.api;

import java.util.Locale;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import vn.casevault.common.MessageCode;

/**
 * Tep vuot gioi han cua Spring (spring.servlet.multipart.max-file-size) bi bao loi TRUOC khi tim duoc controller,
 * luc do ApiExceptionHandler (gioi han theo package) khong ap dung. Lop nay khong gioi han package nen bat duoc,
 * tra JSON MSG-E09 thay vi trang loi mac dinh.
 */
@RestControllerAdvice
public class UploadExceptionAdvice {

    private final MessageSource messages;

    public UploadExceptionAdvice(MessageSource messages) {
        this.messages = messages;
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<ApiExceptionHandler.ApiError> tooLarge(MaxUploadSizeExceededException ex, Locale locale) {
        String key = MessageCode.MSG_E09.key();
        HttpStatus status = HttpStatus.PAYLOAD_TOO_LARGE;
        return ResponseEntity.status(status)
                .body(new ApiExceptionHandler.ApiError(status.value(), key, messages.getMessage(key, null, key, locale)));
    }
}
