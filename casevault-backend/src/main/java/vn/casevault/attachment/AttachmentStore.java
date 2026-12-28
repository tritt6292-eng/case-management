package vn.casevault.attachment;

import java.util.List;
import java.util.Optional;

/** Truy cap bang attachments. Khong co thao tac xoa cung (BR-06). */
public interface AttachmentStore {

    long insert(NewAttachment attachment);

    /** Tai lieu chua xoa cua ho so, moi nhat truoc. */
    List<AttachmentItem> listByCase(Long caseId);

    /** Chi tra ve khi ca tai lieu va ho so deu chua xoa mem. */
    Optional<AttachmentRecord> findById(Long id);

    boolean existsInCase(Long attachmentId, Long caseId);
}
