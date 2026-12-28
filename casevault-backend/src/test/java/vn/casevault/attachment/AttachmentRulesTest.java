package vn.casevault.attachment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;

/** Quy tac kiem tra tep tai len (FR-ATT-02, NFR-SEC-03): ten tep, duoi tep, chu ky noi dung. */
class AttachmentRulesTest {

    private static byte[] bytes(int... v) {
        byte[] r = new byte[v.length];
        for (int i = 0; i < v.length; i++) {
            r[i] = (byte) v[i];
        }
        return r;
    }

    @Test
    void sanitizeName_stripsPathsAndControlCharacters() {
        assertEquals("a.pdf", AttachmentRules.sanitizeName("a.pdf"));
        assertEquals("passwd", AttachmentRules.sanitizeName("../../etc/passwd"));
        assertEquals("evil.pdf", AttachmentRules.sanitizeName("C:\\Users\\x\\evil.pdf"));
        assertEquals("Báo cáo.pdf", AttachmentRules.sanitizeName("  Báo cáo.pdf "));
        assertEquals("ab.pdf", AttachmentRules.sanitizeName("a\u0000b.pdf"));
    }

    @Test
    void sanitizeName_emptyOrDotNamesAreRejected() {
        assertNull(AttachmentRules.sanitizeName(null));
        assertNull(AttachmentRules.sanitizeName("   "));
        assertNull(AttachmentRules.sanitizeName(".."));
        assertNull(AttachmentRules.sanitizeName("."));
    }

    @Test
    void sanitizeName_longNameIsCutButKeepsExtension() {
        String cut = AttachmentRules.sanitizeName("x".repeat(300) + ".pdf");
        assertEquals(255, cut.length());
        assertTrue(cut.endsWith(".pdf"));
    }

    @Test
    void extensionOf_isLowerCaseAndTakesTheLastOne() {
        assertEquals("pdf", AttachmentRules.extensionOf("A.PDF"));
        assertEquals("pdf", AttachmentRules.extensionOf("evil.php.pdf"));
        assertNull(AttachmentRules.extensionOf("noext"));
        assertNull(AttachmentRules.extensionOf(".pdf"));
        assertNull(AttachmentRules.extensionOf("a."));
        assertNull(AttachmentRules.extensionOf("a.toolongext"));
        assertNull(AttachmentRules.extensionOf("a.p d"));
    }

    @Test
    void parseTypes_trimsAndLowerCases() {
        Set<String> types = AttachmentRules.parseTypes("jpg, JPEG ,png,,pdf,docx,xlsx");
        assertEquals(Set.of("jpg", "jpeg", "png", "pdf", "docx", "xlsx"), types);
        assertFalse(types.contains("exe"));
        assertFalse(types.contains("mp4"));   // mp4 la muc Nen co, chi bat khi OTS xac nhan
    }

    @Test
    void signature_acceptsRealContent() {
        byte[] jpg = bytes(0xFF, 0xD8, 0xFF, 0xE0, 0, 0x10);
        byte[] png = bytes(0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0);
        byte[] pdf = "%PDF-1.7\n".getBytes();
        byte[] zip = bytes('P', 'K', 3, 4, 0, 0);
        byte[] mp4 = bytes(0, 0, 0, 0x18, 'f', 't', 'y', 'p', 'm', 'p', '4', '2');
        assertTrue(AttachmentRules.signatureMatches("jpg", jpg, jpg.length));
        assertTrue(AttachmentRules.signatureMatches("jpeg", jpg, jpg.length));
        assertTrue(AttachmentRules.signatureMatches("png", png, png.length));
        assertTrue(AttachmentRules.signatureMatches("pdf", pdf, pdf.length));
        assertTrue(AttachmentRules.signatureMatches("docx", zip, zip.length));
        assertTrue(AttachmentRules.signatureMatches("xlsx", zip, zip.length));
        assertTrue(AttachmentRules.signatureMatches("mp4", mp4, mp4.length));
    }

    @Test
    void signature_rejectsRenamedFiles() {
        byte[] exe = bytes('M', 'Z', 0x90, 0);
        byte[] php = "<?php echo 1;".getBytes();
        byte[] jpg = bytes(0xFF, 0xD8, 0xFF, 0xE0);
        assertFalse(AttachmentRules.signatureMatches("pdf", exe, exe.length));
        assertFalse(AttachmentRules.signatureMatches("jpg", php, php.length));
        assertFalse(AttachmentRules.signatureMatches("png", jpg, jpg.length));
        assertFalse(AttachmentRules.signatureMatches("pdf", bytes(), 0));
        assertFalse(AttachmentRules.signatureMatches("txt", "%PDF-".getBytes(), 5));
        assertFalse(AttachmentRules.signatureMatches(null, "%PDF-".getBytes(), 5));
    }

    @Test
    void onlyImagesArePreviewable() {
        assertTrue(AttachmentRules.isImage("png"));
        assertTrue(AttachmentRules.isImage("jpg"));
        assertTrue(AttachmentRules.isImage("jpeg"));
        assertFalse(AttachmentRules.isImage("pdf"));
        assertEquals("application/pdf", AttachmentRules.contentTypeOf("pdf"));
        assertEquals("application/octet-stream", AttachmentRules.contentTypeOf("zzz"));
    }
}
