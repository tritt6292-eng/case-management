package vn.casevault.attachment;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Random;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Kho tep (FR-ATT-03, 04, 07): ma bam SHA-256, ten luu do he thong sinh, khong ghi de, chong path traversal. */
class LocalFileStorageTest {

    @TempDir
    Path dir;

    LocalFileStorage storage;
    byte[] data;

    @BeforeEach
    void setUp() {
        storage = new LocalFileStorage(dir.toString());
        data = new byte[100_000];
        new Random(1).nextBytes(data);
    }

    private static String sha256(byte[] bytes) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }

    @Test
    void store_writesFileAndReturnsSizeAndHash() throws Exception {
        LocalFileStorage.Stored s = storage.store(new ByteArrayInputStream(data), "pdf", 1_000_000);

        assertEquals(100_000, s.size());
        assertEquals(sha256(data), s.sha256());
        assertTrue(s.storedName().matches("[0-9a-f-]{36}\\.pdf"));
        assertArrayEquals(data, Files.readAllBytes(storage.resolve(s.storedName())));
        assertEquals(s.sha256(), storage.sha256Of(storage.resolve(s.storedName())));
    }

    @Test
    void store_sameContentTwice_neverOverwrites() throws Exception {
        LocalFileStorage.Stored a = storage.store(new ByteArrayInputStream(data), "pdf", 1_000_000);
        LocalFileStorage.Stored b = storage.store(new ByteArrayInputStream(data), "pdf", 1_000_000);

        assertNotEquals(a.storedName(), b.storedName());
        assertTrue(Files.exists(storage.resolve(a.storedName())));
        assertTrue(Files.exists(storage.resolve(b.storedName())));
    }

    @Test
    void modifiedFile_hashNoLongerMatches() throws Exception {
        LocalFileStorage.Stored s = storage.store(new ByteArrayInputStream(data), "pdf", 1_000_000);
        Files.write(storage.resolve(s.storedName()), "hong".getBytes());

        assertNotEquals(s.sha256(), storage.sha256Of(storage.resolve(s.storedName())));
    }

    @Test
    void store_overLimit_failsAndLeavesNoTempFile() throws Exception {
        assertThrows(LocalFileStorage.TooLargeException.class,
                () -> storage.store(new ByteArrayInputStream(data), "pdf", 50_000));

        try (Stream<Path> files = Files.list(dir)) {
            assertEquals(0, files.count());
        }
    }

    @Test
    void resolve_rejectsNamesNotGeneratedBySystem() {
        for (String name : new String[]{"../x.pdf", "/etc/passwd", "a.pdf", "..\\x.pdf", null}) {
            assertThrows(IllegalArgumentException.class, () -> storage.resolve(name));
        }
    }

    @Test
    void deleteQuietly_removesFileAndIgnoresInvalidNames() throws Exception {
        LocalFileStorage.Stored s = storage.store(new ByteArrayInputStream(data), "png", 1_000_000);
        storage.deleteQuietly(s.storedName());
        assertFalse(Files.exists(storage.resolve(s.storedName())));

        storage.deleteQuietly("../khong-hop-le");   // khong nem loi
    }
}
