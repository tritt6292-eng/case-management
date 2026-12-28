package vn.casevault.common;

/** Ma thong bao theo SRS muc 9.2; key khop voi messages.properties. */
public enum MessageCode {
    MSG_S02("MSG-S02"),
    MSG_S03("MSG-S03"),   // da tai len {0} tai lieu
    MSG_S04("MSG-S04"),
    MSG_E04("MSG-E04"),
    MSG_E05("MSG-E05"),
    MSG_E06("MSG-E06"),
    MSG_E07("MSG-E07"),
    MSG_E08("MSG-E08"),   // loai tep khong duoc ho tro
    MSG_E09("MSG-E09"),   // tep vuot qua dung luong
    MSG_E10("MSG-E10"),
    MSG_E11("MSG-E11"),
    MSG_E12("MSG-E12"),
    MSG_W01("MSG-W01"),   // ma bam khong khop khi tai xuong
    /** Tam thoi: gui duyet khi chua co ghi chu xu ly (GD-08), chua co trong SRS. */
    MSG_X01("MSG-X01"),
    /** Tam thoi (cac MSG-X02..X10 phuc vu frontend, chua co trong SRS 9.2): noi dung khop chu tren giao dien. */
    MSG_X02("MSG-X02"),   // da doi mat khau
    MSG_X03("MSG-X03"),   // dang ky thanh cong
    MSG_X04("MSG-X04"),   // da cap nhat vai tro tai khoan
    MSG_X05("MSG-X05"),   // da khoa tai khoan
    MSG_X06("MSG-X06"),   // da mo khoa tai khoan
    MSG_X07("MSG-X07"),   // da luu phan quyen
    MSG_X08("MSG-X08"),   // dang nhap that bai
    MSG_X09("MSG-X09"),   // ban ghi tuong tu da ton tai (canh bao, gui lai voi confirmDuplicate)
    MSG_X10("MSG-X10"),   // email da duoc dang ky
    MSG_E99("MSG-E99"),   // loi he thong (SRS 9.2), vi du loi ghi tep
    ERR_404("ERR-404");

    private final String key;

    MessageCode(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }
}
