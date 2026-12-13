package vn.casevault.records;

/** Vu viec lien quan. relation/relationCode chi co khi la vu viec cua doi tuong (vai tro trong vu viec). */
public record CaseLink(Long id, String code, String title, String relation, String relationCode) {
}
