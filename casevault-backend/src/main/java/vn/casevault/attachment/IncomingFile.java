package vn.casevault.attachment;

import java.io.IOException;
import java.io.InputStream;

/** Mot tep nguoi dung gui len, tach khoi MultipartFile de service khong phu thuoc tang web. */
public record IncomingFile(String originalName, long size, Opener opener) {

    /** Mo luong doc noi dung tep; co the goi nhieu lan (kiem tra chu ky roi moi luu). */
    @FunctionalInterface
    public interface Opener {
        InputStream open() throws IOException;
    }
}
