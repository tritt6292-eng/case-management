package vn.casevault.common;

/** Ma thong bao theo SRS muc 9.2; key khop voi messages.properties. */
public enum MessageCode {
    MSG_S02("MSG-S02"),
    MSG_S04("MSG-S04"),
    MSG_E04("MSG-E04"),
    MSG_E05("MSG-E05"),
    MSG_E06("MSG-E06"),
    MSG_E07("MSG-E07"),
    MSG_E10("MSG-E10"),
    MSG_E11("MSG-E11"),
    MSG_E12("MSG-E12"),
    /** Tam thoi: gui duyet khi chua co ghi chu xu ly (GD-08), chua co trong SRS. */
    MSG_X01("MSG-X01"),
    ERR_404("ERR-404");

    private final String key;

    MessageCode(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }
}
