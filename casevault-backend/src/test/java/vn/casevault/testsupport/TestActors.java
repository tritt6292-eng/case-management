package vn.casevault.testsupport;

import java.util.Set;
import vn.casevault.security.Actor;

/** Nguoi dung mau theo ma tran phan quyen muc 7 (dung chung cho cac test module quan tri). */
public final class TestActors {

    /** Admin: chi quan tri he thong (V3), khong xu ly nghiep vu ho so. */
    public static final Actor ADMIN = new Actor(1L,
            Set.of("USER_MANAGE", "ROLE_VIEW", "AUDIT_VIEW", "CASE_REOPEN"), Set.of());

    public static final Actor MANAGER = new Actor(10L,
            Set.of("CASE_ASSIGN", "CASE_PROCESS", "CASE_REVIEW", "CASE_EDIT"), Set.of());

    public static final Actor VIEWER = new Actor(13L, Set.of(), Set.of());

    private TestActors() {
    }
}
