package com.lincoln.chitieu;

/** Một dòng trong sổ chi tiêu. */
public class GiaoDich {
    // Loại: chỉ CHI mới được cộng vào tổng chi
    public static final String CHI = "CHI", THU = "THU", CHUYEN = "CHUYEN", BO = "BO";
    // Trạng thái
    public static final String XONG = "XONG", CHO = "CHO";
    // Lý do phải chờ bạn xem
    public static final String CHUA_NHOM = "CHUA_NHOM", MAU_MOMO = "MAU_MOMO", MOMO_TREO = "MOMO_TREO",
            NOI_BO = "NOI_BO", NGHI_TRUNG = "NGHI_TRUNG", NHIEU_SO = "NHIEU_SO";

    public long id;
    public long thoiGian;
    public String nguon = "";
    public boolean tienRa;
    public String loai = CHI;
    public long soTien;
    public String noiDung = "";
    public String nhom = "";
    public String trangThai = XONG;
    public String lyDo = "";
    /** id của dòng được ghép cặp, 0 là chưa ghép. */
    public long ghep;
    /** true khi bạn đã tự sửa hoặc xác nhận; máy không tự đổi nữa. */
    public boolean daXem;
    /** Mã nhận diện nội dung để phát hiện trùng. */
    public String ma = "";

    /** Chỉ dùng khi đọc: nội dung có ghi giờ, giờ có tới giây, có nhiều số tiền khác nhau. */
    transient boolean coGio, coGiay, nhieuSo;

    GiaoDich ban() {
        GiaoDich g = new GiaoDich();
        g.id = id;
        g.thoiGian = thoiGian;
        g.nguon = nguon;
        g.tienRa = tienRa;
        g.loai = loai;
        g.soTien = soTien;
        g.noiDung = noiDung;
        g.nhom = nhom;
        g.trangThai = trangThai;
        g.lyDo = lyDo;
        g.ghep = ghep;
        g.daXem = daXem;
        g.ma = ma;
        return g;
    }
}
