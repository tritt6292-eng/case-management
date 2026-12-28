package vn.casevault.attachment;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Kho tep tren o dia may chu, tach khoi co so du lieu (FR-ATT-03). Ten luu la UUID + duoi tep do he thong sinh,
 * nen khong the ghi de tep cu (FR-ATT-07) va khong the di chuyen ra ngoai thu muc kho (path traversal).
 * Thiet ke de doi sang cloud sau (SRS 2.4): chi can thay lop nay.
 */
@Component
public class LocalFileStorage {

    private static final Pattern STORED_NAME =
            Pattern.compile("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.[a-z0-9]{1,5}$");

    /** Ket qua luu tep: ten luu, dung luong that va SHA-256 (hex viet thuong) tinh trong luc ghi. */
    public record Stored(String storedName, long size, String sha256) {
    }

    /** Tep vuot qua dung luong toi da trong luc doc luong du lieu. */
    public static final class TooLargeException extends IOException {
        public TooLargeException(long maxBytes) {
            super("File exceeds " + maxBytes + " bytes");
        }
    }

    private final Path root;

    public LocalFileStorage(@Value("${casevault.attachments.storage-dir:./data/attachments}") String dir) {
        this.root = Path.of(dir).toAbsolutePath().normalize();
    }

    public Path root() {
        return root;
    }

    /** Ghi luong du lieu vao tep tam roi doi ten nguyen tu; tinh SHA-256 trong luc ghi (FR-ATT-04). */
    public Stored store(InputStream in, String extension, long maxBytes) throws IOException {
        Files.createDirectories(root);
        String storedName = UUID.randomUUID() + "." + extension;
        Path target = resolve(storedName);
        Path tmp = Files.createTempFile(root, "upload-", ".part");
        try {
            MessageDigest md = newDigest();
            long total = 0;
            try (OutputStream out = Files.newOutputStream(tmp)) {
                byte[] buffer = new byte[8192];
                int n;
                while ((n = in.read(buffer)) != -1) {
                    total += n;
                    if (total > maxBytes) {
                        throw new TooLargeException(maxBytes);
                    }
                    md.update(buffer, 0, n);
                    out.write(buffer, 0, n);
                }
            }
            Files.move(tmp, target, StandardCopyOption.ATOMIC_MOVE);
            return new Stored(storedName, total, HexFormat.of().formatHex(md.digest()));
        } finally {
            Files.deleteIfExists(tmp);   // sau khi doi ten thanh cong thi khong con tep tam
        }
    }

    /** Duong dan that cua tep da luu; tu choi ten khong do he thong sinh. */
    public Path resolve(String storedName) {
        if (storedName == null || !STORED_NAME.matcher(storedName).matches()) {
            throw new IllegalArgumentException("Ten tep luu tru khong hop le");
        }
        Path p = root.resolve(storedName).normalize();
        if (!p.startsWith(root)) {
            throw new IllegalArgumentException("Ten tep luu tru khong hop le");
        }
        return p;
    }

    public void deleteQuietly(String storedName) {
        try {
            Files.deleteIfExists(resolve(storedName));
        } catch (IOException | RuntimeException ignored) {
            // don dep co gang toi da; tep mo coi khong anh huong du lieu
        }
    }

    /** SHA-256 hex viet thuong cua tep dang luu, dung de so voi ma bam luc tai len (FR-ATT-08). */
    public String sha256Of(Path file) throws IOException {
        MessageDigest md = newDigest();
        try (InputStream in = Files.newInputStream(file)) {
            byte[] buffer = new byte[8192];
            int n;
            while ((n = in.read(buffer)) != -1) {
                md.update(buffer, 0, n);
            }
        }
        return HexFormat.of().formatHex(md.digest());
    }

    private static MessageDigest newDigest() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 khong kha dung", e);
        }
    }
}
