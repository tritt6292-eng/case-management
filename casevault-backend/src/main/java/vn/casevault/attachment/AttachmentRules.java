package vn.casevault.attachment;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Quy tac kiem tra tep tai len (FR-ATT-02, NFR-SEC-03). Khong phu thuoc Spring de de kiem thu.
 * Khong tin ten tep va loai noi dung do trinh duyet gui: kiem tra duoi tep va chu ky (magic bytes) cua noi dung.
 */
public final class AttachmentRules {

    /** So byte dau tep can doc de kiem tra chu ky. */
    public static final int SIGNATURE_BYTES = 16;

    private static final int MAX_NAME_LENGTH = 255;

    private AttachmentRules() {
    }

    /** Tach csv (vi du "jpg,jpeg,png") thanh tap duoi tep viet thuong. */
    public static Set<String> parseTypes(String csv) {
        if (csv == null) {
            return Set.of();
        }
        return Arrays.stream(csv.split(","))
                .map(s -> s.trim().toLowerCase(Locale.ROOT))
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
    }

    /**
     * Ten tep an toan de hien thi: bo duong dan (ca / va \), bo ky tu dieu khien, cat con toi da 255 ky tu
     * nhung giu duoi tep. Tra ve null neu khong con gi.
     */
    public static String sanitizeName(String original) {
        if (original == null) {
            return null;
        }
        String name = original.replace('\\', '/');
        int slash = name.lastIndexOf('/');
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        StringBuilder sb = new StringBuilder(name.length());
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (c >= 0x20 && c != 0x7f) {
                sb.append(c);
            }
        }
        String cleaned = sb.toString().strip();
        if (cleaned.isEmpty() || cleaned.equals(".") || cleaned.equals("..")) {
            return null;
        }
        if (cleaned.length() > MAX_NAME_LENGTH) {
            String ext = extensionOf(cleaned);
            String suffix = ext == null ? "" : "." + ext;
            cleaned = cleaned.substring(0, MAX_NAME_LENGTH - suffix.length()) + suffix;
        }
        return cleaned;
    }

    /** Duoi tep viet thuong (1 den 5 ky tu chu so), null neu khong co. Ten bat dau bang dau cham khong tinh la co duoi. */
    public static String extensionOf(String name) {
        if (name == null) {
            return null;
        }
        int dot = name.lastIndexOf('.');
        if (dot <= 0 || dot == name.length() - 1) {
            return null;
        }
        String ext = name.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (ext.length() > 5) {
            return null;
        }
        for (int i = 0; i < ext.length(); i++) {
            char c = ext.charAt(i);
            if (!((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9'))) {
                return null;
            }
        }
        return ext;
    }

    /** Noi dung dau tep co dung chu ky cua duoi tep khong. */
    public static boolean signatureMatches(String ext, byte[] head, int length) {
        if (ext == null || head == null) {
            return false;
        }
        switch (ext) {
            case "jpg":
            case "jpeg":
                return length >= 3 && (head[0] & 0xFF) == 0xFF && (head[1] & 0xFF) == 0xD8 && (head[2] & 0xFF) == 0xFF;
            case "png":
                return length >= 8
                        && (head[0] & 0xFF) == 0x89 && head[1] == 'P' && head[2] == 'N' && head[3] == 'G'
                        && head[4] == 0x0D && head[5] == 0x0A && head[6] == 0x1A && head[7] == 0x0A;
            case "pdf":
                return length >= 5 && head[0] == '%' && head[1] == 'P' && head[2] == 'D' && head[3] == 'F' && head[4] == '-';
            case "docx":
            case "xlsx":
                // tep Office hien dai la goi ZIP
                return length >= 4 && head[0] == 'P' && head[1] == 'K' && head[2] == 0x03 && head[3] == 0x04;
            case "mp4":
                return length >= 12 && head[4] == 'f' && head[5] == 't' && head[6] == 'y' && head[7] == 'p';
            default:
                return false;
        }
    }

    public static boolean isImage(String ext) {
        return "jpg".equals(ext) || "jpeg".equals(ext) || "png".equals(ext);
    }

    public static String contentTypeOf(String ext) {
        if (ext == null) {
            return "application/octet-stream";
        }
        switch (ext) {
            case "jpg":
            case "jpeg":
                return "image/jpeg";
            case "png":
                return "image/png";
            case "pdf":
                return "application/pdf";
            case "docx":
                return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case "xlsx":
                return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            case "mp4":
                return "video/mp4";
            default:
                return "application/octet-stream";
        }
    }
}
