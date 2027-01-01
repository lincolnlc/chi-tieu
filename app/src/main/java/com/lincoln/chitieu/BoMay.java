package com.lincoln.chitieu;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

/** Quyết định ghi, ghép cặp hay chờ bạn xem. Không phụ thuộc Android nên chạy thử được trên máy tính. */
public final class BoMay {
    /** Mức thử: hai thông báo cách nhau tối đa 10 phút mới được xem là một cặp. */
    static final long KHOANG_GHEP = 10 * 60_000L;
    /** Mức thử: trả bằng MoMo liên kết ngân hàng thì hai thông báo đến gần như cùng lúc, nên khoảng này hẹp hơn. */
    static final long KHOANG_TRA = 3 * 60_000L;
    /** Mức thử: nội dung giống hệt mà không ghi giờ, cách nhau dưới 2 phút thì hỏi lại. */
    static final long KHOANG_TRUNG = 2 * 60_000L;

    public static final String DA_GHI = "DA_GHI", DA_XU_LY = "DA_XU_LY", TRUNG = "TRUNG", CO_OTP = "CO_OTP",
            BI_AN = "BI_AN", CHUA_DOC_DUOC = "CHUA_DOC_DUOC", KHONG_PHAI = "KHONG_PHAI", THAT_BAI = "THAT_BAI";

    public static final class KetQua {
        public final String ma;
        public final GiaoDich giaoDich;

        KetQua(String ma, GiaoDich g) {
            this.ma = ma;
            this.giaoDich = g;
        }
    }

    private BoMay() {
    }

    public static KetQua xuLy(Kho kho, String nguon, String tho, String khoa, long lucDang) {
        if (!kho.danhDauMoi(khoa, lucDang)) return new KetQua(DA_XU_LY, null);
        String goc = DocThongBao.chuan(tho);
        String t = DocThongBao.boSoDu(goc);
        GiaoDich g = DocThongBao.doc(nguon, t, lucDang);
        // Mẫu ngân hàng rất chặt nên đọc được là giao dịch thật, kể cả khi có câu nhắc về OTP
        if ((g == null || DocThongBao.MOMO.equals(nguon)) && DocThongBao.coOtp(nguon, t)) return ghiLai(kho, lucDang, nguon, CO_OTP, "");
        if (g == null) return ghiLai(kho, lucDang, nguon, DocThongBao.lyDoBo(t), t);
        boolean coThamChieu = DocThongBao.coMaThamChieu(g.noiDung);
        // Chỉ lấy phần không đổi của giao dịch. Tiêu đề và số dư có thể khác đi khi app ngân hàng đăng lại thông báo
        g.ma = bam(nguon + "|" + (g.coGio ? g.tienRa + "|" + g.soTien + "|" + g.thoiGian + "|" + g.noiDung : t));
        g.noiDung = DocThongBao.che(g.noiDung);
        GiaoDich cu = kho.timTheoMa(g.ma);
        if (cu != null && (g.coGio || Math.abs(g.thoiGian - cu.thoiGian) <= KHOANG_TRUNG)) {
            // Chỉ tự bỏ khi chắc chắn là một giao dịch; còn lại thì hỏi, để không mất khoản thật
            if (g.coGiay && coThamChieu) return ghiLai(kho, lucDang, nguon, TRUNG, t);
            g.loai = GiaoDich.BO;
            cho(g, GiaoDich.NGHI_TRUNG);
            g.id = kho.them(g);
            return new KetQua(DA_GHI, g);
        }

        if (GiaoDich.CHI.equals(g.loai)) {
            g.nhom = doanNhom(kho.tuKhoa(), g.noiDung);
            if (g.nhieuSo) cho(g, GiaoDich.NHIEU_SO);
            else if (g.nhom.isEmpty()) cho(g, GiaoDich.CHUA_NHOM);
            else if (DocThongBao.MOMO.equals(nguon) && !kho.tinMauMomo()) cho(g, GiaoDich.MAU_MOMO);
        }
        g.id = kho.them(g);
        ghep(kho, g);
        kho.sua(g);
        return new KetQua(DA_GHI, g);
    }

    private static KetQua ghiLai(Kho kho, long luc, String nguon, String lyDo, String t) {
        kho.nhatKy(luc, nguon, lyDo, DocThongBao.che(t));
        return new KetQua(lyDo, null);
    }

    private static void cho(GiaoDich g, String lyDo) {
        g.trangThai = GiaoDich.CHO;
        g.lyDo = lyDo;
    }

    private static boolean nganHang(String n) {
        return DocThongBao.VCB.equals(n) || DocThongBao.VIETIN.equals(n);
    }

    private static boolean nhacMomo(GiaoDich g) {
        return DocThongBao.khongDau(g.noiDung).contains("momo");
    }

    private interface Loc {
        boolean hop(GiaoDich x);
    }

    /** Dòng cùng số tiền, chưa ghép, gần giờ nhất. Cùng số tiền nên ghép dòng nào thì tổng cũng như nhau. */
    private static GiaoDich ganNhat(Kho kho, GiaoDich g, long khoang, boolean caDaXem, Loc loc) {
        GiaoDich tot = null;
        List<GiaoDich> ds = kho.trongKhoang(g.thoiGian - khoang, g.thoiGian + khoang);
        for (GiaoDich x : ds) {
            if (x.id == g.id || x.ghep != 0 || (x.daXem && !caDaXem) || x.soTien != g.soTien || GiaoDich.BO.equals(x.loai) || !loc.hop(x)) continue;
            if (tot == null || Math.abs(x.thoiGian - g.thoiGian) < Math.abs(tot.thoiGian - g.thoiGian)) tot = x;
        }
        return tot;
    }

    private static void noi(Kho kho, GiaoDich a, GiaoDich b) {
        a.ghep = b.id;
        b.ghep = a.id;
        kho.sua(b);
    }

    private static void thanhChuyen(GiaoDich g) {
        g.loai = GiaoDich.CHUYEN;
        g.nhom = "";
        g.trangThai = GiaoDich.XONG;
        g.lyDo = "";
    }

    private static void ghep(Kho kho, GiaoDich g) {
        boolean bank = nganHang(g.nguon);

        // 1) Ngân hàng trừ tiền sang MoMo: không tính là chi, khoản chi thật nằm ở MoMo
        if (bank && g.tienRa && nhacMomo(g)) {
            thanhChuyen(g);
            // Ưu tiên đúng nghiệp vụ nạp ví, rồi mới tới khoản trả bằng nguồn ngân hàng
            GiaoDich m = ganNhat(kho, g, KHOANG_GHEP, true, x -> DocThongBao.MOMO.equals(x.nguon) && GiaoDich.CHUYEN.equals(x.loai) && !x.tienRa);
            if (m == null) m = ganNhat(kho, g, KHOANG_TRA, true, x -> DocThongBao.MOMO.equals(x.nguon) && GiaoDich.CHI.equals(x.loai));
            if (m != null) noi(kho, g, m);
            else cho(g, GiaoDich.MOMO_TREO);
            return;
        }
        // 2) Rút từ MoMo về ngân hàng
        if (bank && !g.tienRa && nhacMomo(g)) {
            GiaoDich m = ganNhat(kho, g, KHOANG_GHEP, true, x -> DocThongBao.MOMO.equals(x.nguon) && GiaoDich.CHUYEN.equals(x.loai) && x.tienRa);
            if (m != null) {
                thanhChuyen(g);
                noi(kho, g, m);
            }
            return;
        }
        // 3) Thông báo MoMo đến sau ngân hàng
        if (DocThongBao.MOMO.equals(g.nguon)) {
            boolean rut = GiaoDich.CHUYEN.equals(g.loai) && g.tienRa;
            if (GiaoDich.THU.equals(g.loai)) return;
            // Bạn đã tự tính khoản ngân hàng này là chi trước khi MoMo báo: giữ quyết định đó, không cộng thêm lần nữa
            if (GiaoDich.CHI.equals(g.loai) && ganNhat(kho, g, KHOANG_TRA, true, x -> nganHang(x.nguon) && x.daXem
                    && GiaoDich.CHI.equals(x.loai) && nhacMomo(x)) != null) {
                g.loai = GiaoDich.BO;
                cho(g, GiaoDich.NGHI_TRUNG);
                return;
            }
            GiaoDich b = rut
                    ? ganNhat(kho, g, KHOANG_GHEP, false, x -> nganHang(x.nguon) && !x.tienRa && nhacMomo(x))
                    : ganNhat(kho, g, GiaoDich.CHUYEN.equals(g.loai) ? KHOANG_GHEP : KHOANG_TRA, false, x -> nganHang(x.nguon) && GiaoDich.MOMO_TREO.equals(x.lyDo));
            if (b != null) {
                thanhChuyen(b);
                noi(kho, g, b);
            }
            return;
        }
        // 4) VCB <-> VietinBank: chỉ gợi ý, vì có thể là hai giao dịch không liên quan
        if (bank) {
            GiaoDich b = ganNhat(kho, g, KHOANG_GHEP, false, x -> nganHang(x.nguon) && !x.nguon.equals(g.nguon) && x.tienRa != g.tienRa
                    && (GiaoDich.CHI.equals(x.loai) || GiaoDich.THU.equals(x.loai)));
            if (b != null) {
                cho(g, GiaoDich.NOI_BO);
                cho(b, GiaoDich.NOI_BO);
                noi(kho, g, b);
            }
        }
    }

    /** Bạn trả lời gợi ý "chuyển giữa hai tài khoản". */
    public static void traLoiNoiBo(Kho kho, long id, boolean dung) {
        GiaoDich a = kho.timTheoId(id);
        if (a == null || !GiaoDich.NOI_BO.equals(a.lyDo) || a.ghep == 0) return;
        GiaoDich b = kho.timTheoId(a.ghep);
        if (b == null || b.ghep != a.id || b.soTien != a.soTien || b.tienRa == a.tienRa) return;
        for (GiaoDich x : new GiaoDich[]{a, b}) {
            if (dung) {
                thanhChuyen(x);
                x.daXem = true;
            } else {
                x.ghep = 0;
                veMotMinh(x);
                x.daXem = GiaoDich.XONG.equals(x.trangThai);
            }
            kho.sua(x);
        }
    }

    /** Một dòng không còn cặp: tính lại theo chiều tiền của chính nó. */
    private static void veMotMinh(GiaoDich x) {
        if (nganHang(x.nguon) && x.tienRa && nhacMomo(x)) {
            x.loai = GiaoDich.CHUYEN;
            cho(x, GiaoDich.MOMO_TREO);
            return;
        }
        if (!DocThongBao.MOMO.equals(x.nguon)) x.loai = x.tienRa ? GiaoDich.CHI : GiaoDich.THU;
        x.trangThai = GiaoDich.XONG;
        x.lyDo = "";
        if (GiaoDich.CHI.equals(x.loai) && x.nhom.isEmpty()) cho(x, GiaoDich.CHUA_NHOM);
    }

    private static void thaCap(Kho kho, GiaoDich g) {
        GiaoDich b = g.ghep == 0 ? null : kho.timTheoId(g.ghep);
        if (b == null || b.ghep != g.id) return;
        b.ghep = 0;
        // Dòng MoMo tự nó đã đúng, chỉ dòng ngân hàng mới cần xét lại
        if (nganHang(b.nguon)) {
            b.daXem = false;
            veMotMinh(b);
        }
        kho.sua(b);
    }

    /** Lưu dòng bạn vừa sửa. Nếu đổi phần cốt lõi thì gỡ cặp cũ, để dòng kia không kéo dòng này đi sai. */
    public static void luuTay(Kho kho, GiaoDich cu, GiaoDich moi) {
        boolean doi = cu.soTien != moi.soTien || !cu.nguon.equals(moi.nguon)
                || !cu.loai.equals(moi.loai) || GiaoDich.NOI_BO.equals(cu.lyDo);
        if (cu.ghep != 0 && doi) {
            thaCap(kho, cu);
            moi.ghep = 0;
        }
        moi.daXem = true;
        kho.sua(moi);
    }

    public static void xoa(Kho kho, long id) {
        GiaoDich g = kho.timTheoId(id);
        if (g == null) return;
        thaCap(kho, g);
        kho.xoaDong(id);
    }

    /** Bạn chạm nút nhóm trên thông báo. Thông báo cũ không được ghi đè điều bạn đã quyết trong app. */
    public static boolean chonNhom(Kho kho, long id, String nhom) {
        GiaoDich g = kho.timTheoId(id);
        if (g == null || !GiaoDich.CHO.equals(g.trangThai)
                || !(GiaoDich.CHUA_NHOM.equals(g.lyDo) || GiaoDich.MAU_MOMO.equals(g.lyDo))) return false;
        g.nhom = nhom;
        g.trangThai = GiaoDich.XONG;
        g.lyDo = "";
        g.daXem = true;
        kho.sua(g);
        return true;
    }

    /** Từ khóa khớp dài nhất thắng: "grabfood" thắng "grab". */
    static String doanNhom(List<String[]> tuKhoa, String noiDung) {
        String t = " " + gon(noiDung) + " ";
        String nhom = "";
        int dai = 0;
        for (String[] k : tuKhoa) {
            String tu = gon(k[0]);
            if (tu.length() > dai && t.contains(" " + tu + " ")) {
                dai = tu.length();
                nhom = k[1];
            }
        }
        return nhom;
    }

    private static String gon(String s) {
        return DocThongBao.khongDau(s).replaceAll("[^a-z0-9]+", " ").trim();
    }

    static String bam(String s) {
        try {
            byte[] b = MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
            StringBuilder r = new StringBuilder();
            for (int i = 0; i < 12; i++) r.append(String.format("%02x", b[i]));
            return r.toString();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
