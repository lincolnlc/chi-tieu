package com.lincoln.chitieu;

import java.util.List;

/** Nơi lưu dữ liệu. Bản thật dùng SQLite, bản thử dùng bộ nhớ. */
public interface Kho {
    /** Trả về true nếu thông báo này chưa từng được xử lý. */
    boolean danhDauMoi(String khoa, long luc);

    /** Dòng mới nhất có cùng mã nội dung. */
    GiaoDich timTheoMa(String ma);

    GiaoDich timTheoId(long id);

    List<GiaoDich> trongKhoang(long tu, long den);

    long them(GiaoDich g);

    void sua(GiaoDich g);

    void xoaDong(long id);

    /** Mỗi phần tử: [từ khóa, mã nhóm]. */
    List<String[]> tuKhoa();

    boolean tinMauMomo();

    void nhatKy(long luc, String nguon, String lyDo, String noiDung);
}
