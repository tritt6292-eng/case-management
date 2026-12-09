package vn.casevault.common;

import java.util.Locale;
import org.springframework.context.MessageSource;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;

/** Anh xa BusinessException sang trang loi (ma HTTP theo openapi.yaml). Khong lo chi tiet ky thuat (NFR-DATA-01). */
@ControllerAdvice
public class GlobalExceptionHandler {

    private final MessageSource messages;

    public GlobalExceptionHandler(MessageSource messages) {
        this.messages = messages;
    }

    @ExceptionHandler(BusinessException.class)
    public ModelAndView handleBusiness(BusinessException ex, Locale locale) {
        String key = ex.getCode().key();
        ModelAndView mv = new ModelAndView("error/message");
        mv.setStatus(ex.getStatus());
        mv.addObject("status", ex.getStatus().value());
        mv.addObject("code", key);
        mv.addObject("message", messages.getMessage(key, null, key, locale));
        return mv;
    }
}
