package vn.casevault.records;

/**
 * Form Doi tuong (script.js: CFG.sub). Cac truong la chuoi nhu frontend gui; ngay dang yyyy-MM-dd hoac de trong.
 * confirmDuplicate: frontend bam Luu lan hai sau canh bao trung giay to.
 */
public record SubjectInput(String type, String name, String birth, String idn, String addr, String note,
                           boolean confirmDuplicate) {
}
