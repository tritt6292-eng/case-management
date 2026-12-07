package vn.casevault.common;

import org.springframework.http.HttpStatus;

/** Loi nghiep vu: mang ma HTTP va ma thong bao de GlobalExceptionHandler hien thi. */
public class BusinessException extends RuntimeException {

    private final HttpStatus status;
    private final MessageCode code;

    public BusinessException(HttpStatus status, MessageCode code) {
        super(code.key());
        this.status = status;
        this.code = code;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public MessageCode getCode() {
        return code;
    }
}
