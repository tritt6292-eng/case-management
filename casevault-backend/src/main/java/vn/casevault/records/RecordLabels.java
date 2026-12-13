package vn.casevault.records;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** Gia tri co dinh cua man hinh Doi tuong / Phuong tien (script.js: TY, VT, REL, CR) va che du lieu nhay cam. */
public final class RecordLabels {

    public static final Set<String> SUBJECT_TYPES = Set.of("INDIVIDUAL", "ORGANIZATION");

    public static final List<String> VEHICLE_TYPES = List.of("Xe máy", "Ô tô", "Xe tải", "Xe đạp điện");

    /** Vai tro cua doi tuong trong vu viec (frontend CR: Nguoi lien quan, Nguoi dai dien, Nguoi lam chung). */
    public static final Map<String, String> CASE_RELATION = Map.of(
            "RELATED", "Người liên quan",
            "REPRESENTATIVE", "Người đại diện",
            "WITNESS", "Người làm chứng");

    public static final String DEFAULT_CASE_RELATION = "RELATED";

    /** Quan he doi tuong - phuong tien (frontend REL: So huu, Su dung). */
    public static final Map<String, String> OWNERSHIP = Map.of("OWNER", "Sở hữu", "USER", "Sử dụng");

    /** Dang che hien thi khi vai tro khong co quyen xem truong nhay cam (frontend: ••••••••). */
    public static final String MASK = "••••••••";

    private RecordLabels() {
    }

    /** Co gia tri thi tra dang che neu khong duoc xem; khong co gia tri thi null (frontend hien "—"). */
    public static String mask(String value, boolean allowed) {
        if (allowed) {
            return value;
        }
        return (value == null || value.isEmpty()) ? null : MASK;
    }
}
