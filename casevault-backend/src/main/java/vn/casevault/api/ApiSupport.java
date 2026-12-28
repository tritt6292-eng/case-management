package vn.casevault.api;

import java.util.Locale;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;
import vn.casevault.common.MessageCode;

/** Dung chung cho controller: tao ApiMessage tu ma thong bao. */
@Component
public class ApiSupport {

    private final MessageSource messages;

    public ApiSupport(MessageSource messages) {
        this.messages = messages;
    }

    public ApiMessage message(MessageCode code) {
        String key = code.key();
        return new ApiMessage(key, messages.getMessage(key, null, key, Locale.getDefault()));
    }

    /** Thong bao co tham so, vi du MSG-S03 "Da tai len {0} tai lieu". */
    public ApiMessage message(MessageCode code, Object... args) {
        String key = code.key();
        return new ApiMessage(key, messages.getMessage(key, args, key, Locale.getDefault()));
    }
}
