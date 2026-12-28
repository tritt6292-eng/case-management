package vn.casevault.attachment;

import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Cau hinh tai lieu (FR-ATT-02): loai tep va dung luong toi da; gia tri thuc do OTS xac nhan. */
@Component
public class AttachmentSettings {

    private final long maxSizeBytes;
    private final Set<String> allowedTypes;

    public AttachmentSettings(@Value("${casevault.attachments.max-size-bytes:20971520}") long maxSizeBytes,
                              @Value("${casevault.attachments.allowed-types:jpg,jpeg,png,pdf,docx,xlsx}") String allowedTypes) {
        this.maxSizeBytes = maxSizeBytes;
        this.allowedTypes = AttachmentRules.parseTypes(allowedTypes);
    }

    public long maxSizeBytes() {
        return maxSizeBytes;
    }

    public Set<String> allowedTypes() {
        return allowedTypes;
    }
}
