package com.lincoln.chitieu;

import java.text.Normalizer;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Đọc câu chữ trong thông báo. Khi ngân hàng đổi mẫu, chỉ cần sửa tệp này.
 */
public final class DocThongBao {
    public static final String VCB = "VCB", VIETIN = "VIETIN", MOMO = "MOMO", TIEN_MAT = "TIEN_MAT";
    static final ZoneId GIO_VN = ZoneId.of("Asia/Ho_Chi_Minh");

    private static final int F = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;

    // Số dư TK VCB ... -1,120,000 VND lúc 24-04-2025 12:34:04. Số dư ... Ref ...
    private static final Pattern P_VCB = Pattern.compile(
            "([+-])\\s*(\\d[\\d.,]*)\\s*VN[DĐ]\\s*l[úu]c\\s*(\\d{2})-(\\d{2})-(\\d{4})\\s+(\\d{2}):(\\d{2}):(\\d{2})\\.?\\s*(.*)$", F);
    // TK 12xxx345|GD: -30,000VND 09/10/26 17:04 |SD: ...|DEN: ...|ND: ...
    private static final Pattern P_VIETIN = Pattern.compile("GD\\s*:\\s*([+-])\\s*(\\d[\\d.,]*)\\s*VN[DĐ](.*)$", F);
    private static final Pattern P_GIO_VIETIN = Pattern.compile(
            "(\\d{2})/(\\d{2})/(\\d{4}|\\d{2})\\s+(\\d{2}):(\\d{2})(?::(\\d{2}))?");
    // Sau chữ đ không được là chữ cái, để tên "Đỗ", "Đặng" không biến số đứng trước thành số tiền
    private static final Pattern P_TIEN = Pattern.compile(
            "(?<![\\d.,])([1-9]\\d{0,2}(?:[.,]\\d{3})+(?:[.,]0{1,2})?|[1-9]\\d{3,})\\s*(?:đồng|đ|₫|vnd|vnđ)(?!\\p{L})", F);
    // 1.000.000 | 1,000,000.00 | 1000000
    private static final Pattern P_SO = Pattern.compile("(\\d{1,3}(?:([.,])\\d{3}(?:\\2\\d{3})*)?|\\d+)(?:[.,]0{1,2})?");

    // Các mẫu dưới đây so với chữ thường không dấu
    private static final String MA_BI_MAT = "\\botp\\b|\\bma pin\\b|passcode|password|mat khau|verification code"
            + "|\\bma (?:xac thuc|xac nhan|bao mat|kich hoat|dang nhap)";
    private static final Pattern P_OTP = Pattern.compile(MA_BI_MAT);
    private static final Pattern P_MA_SO = Pattern.compile("(?:" + MA_BI_MAT + ")[^\\d]{0,30}(\\d{4,8})(?![\\d.,])");
    private static final Pattern P_DA_XAY_RA = Pattern.compile(
            "thanh cong|da thanh toan|da chuyen|da nhan|\\bvua (?:thanh toan|chuyen|nhan|nap|rut|tra|mua)");
    private static final Pattern P_THAT_BAI = Pattern.compile("that bai|khong thanh cong|chua thanh cong|khong thuc hien duoc|bi tu choi|bi huy|da huy");
    private static final Pattern P_CHUA_XONG = Pattern.compile("dang xu ly|dang cho|het han|nhac ban|den han");
    private static final Pattern P_QUANG_CAO = Pattern.compile(
            "uu dai|voucher|khuyen mai|giam den|giam ngay|giam gia|hoan den|tang ban|san qua|nhan ngay|qua tang");
    private static final Pattern P_AN = Pattern.compile(
            "sensitive notification|(?:th[ôo]ng b[áa]o|n[ộo]i dung)[^.]{0,20}nh[ạa]y c[ảa]m", F);
    private static final Pattern P_SO_DU = Pattern.compile(
            "S[ốo] d[ưu](?:\\s+(?:v[íi]|momo|tk|t[àa]i kho[ảa]n|kh[ảa] d[ụu]ng|hi[ệe]n t[ạa]i|c[ủu]a b[ạa]n|m[ớo]i|l[àa]))*\\s*:?\\s*\\d[\\d.,]*\\s*(?:VN[DĐ]|đ|₫)?\\.?", F);
    private static final Pattern P_SO_DU_VIETIN = Pattern.compile("\\|\\s*SDC?\\s*:[^|]*", F);
    private static final Pattern P_SO_DAI = Pattern.compile("\\d{9,}|(?<!\\d)\\d{3,4}(?:[ -]\\d{2,4}){2,}(?!\\d)");

    private DocThongBao() {
    }

    /** Tên gói đúng như trên Google Play. Dùng so khớp tuyệt đối để app khác không giả được. */
    public static String nguonTuGoi(String goi) {
        switch (goi) {
            case "com.VCB":
                return VCB;
            case "com.vietinbank.ipay":
                return VIETIN;
            case "com.mservice.momotransfer":
                return MOMO;
            default:
                return null;
        }
    }

    /** Thông báo gửi mã bí mật. Giao dịch MoMo đã thành công thì vẫn ghi, phần mã được che khi lưu. */
    public static boolean coOtp(String nguon, String s) {
        String k = khongDau(s);
        return P_OTP.matcher(k).find() && !(MOMO.equals(nguon) && P_DA_XAY_RA.matcher(k).find() && coSoTien(s));
    }

    private static boolean chuaThanh(String k) {
        return P_THAT_BAI.matcher(k).find() || (P_CHUA_XONG.matcher(k).find() && !P_DA_XAY_RA.matcher(k).find());
    }

    /** Vì sao một thông báo không đọc ra giao dịch. */
    public static String lyDoBo(String s) {
        String k = khongDau(s);
        if (biAn(s)) return BoMay.BI_AN;
        if (chuaThanh(k)) return BoMay.THAT_BAI;
        if (P_QUANG_CAO.matcher(k).find() || !coSoTien(s)) return BoMay.KHONG_PHAI;
        return BoMay.CHUA_DOC_DUOC;
    }

    public static boolean biAn(String s) {
        return P_AN.matcher(s).find();
    }

    public static boolean coSoTien(String s) {
        return P_TIEN.matcher(s).find();
    }

    /** Chuẩn hóa chữ và khoảng trắng, chưa bỏ gì. */
    public static String chuan(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFC).replaceAll("\\s+", " ").trim();
    }

    public static String boSoDu(String t) {
        return P_SO_DU_VIETIN.matcher(P_SO_DU.matcher(t).replaceAll(" ")).replaceAll("").replaceAll("\\s+", " ").trim();
    }

    /** Che mã bí mật, số tài khoản, số điện thoại. Chỉ gọi sau khi đã đọc xong số tiền. */
    public static String che(String t) {
        String k = khongDau(t);
        if (k.length() == t.length()) {
            StringBuilder b = new StringBuilder(t);
            Matcher m = P_MA_SO.matcher(k);
            while (m.find()) for (int i = m.start(1); i < m.end(1); i++) b.setCharAt(i, '•');
            t = b.toString();
        }
        return P_SO_DAI.matcher(t).replaceAll("…").trim();
    }

    /** Có mã tham chiếu của ngân hàng, nên trùng mã nghĩa là cùng một giao dịch. */
    static boolean coMaThamChieu(String noiDung) {
        return noiDung.matches(".*\\d{8,}.*");
    }

    /** Trả về null nếu không phải giao dịch đọc được. */
    public static GiaoDich doc(String nguon, String t, long lucDang) {
        if (VCB.equals(nguon)) {
            Matcher m = P_VCB.matcher(t);
            if (!m.find()) return null;
            Long luc = gio(m.group(3), m.group(4), m.group(5), m.group(6), m.group(7), m.group(8));
            GiaoDich g = tao(nguon, m.group(1), m.group(2), luc == null ? lucDang : luc,
                    m.group(9).replaceFirst("(?i)^Ref\\s*", ""));
            if (g != null) g.coGio = g.coGiay = luc != null;
            return g;
        }
        if (VIETIN.equals(nguon)) {
            Matcher m = P_VIETIN.matcher(t);
            if (!m.find()) return null;
            Long luc = null;
            boolean giay = false;
            Matcher h = P_GIO_VIETIN.matcher(t);
            if (h.find()) {
                String nam = h.group(3).length() == 2 ? "20" + h.group(3) : h.group(3);
                giay = h.group(6) != null;
                luc = gio(h.group(1), h.group(2), nam, h.group(4), h.group(5), giay ? h.group(6) : "00");
            }
            String nd = (phan(m.group(3), "DEN") + " " + phan(m.group(3), "ND")).trim();
            GiaoDich g = tao(nguon, m.group(1), m.group(2), luc == null ? lucDang : luc, nd.isEmpty() ? m.group(3).trim() : nd);
            if (g != null) {
                g.coGio = luc != null;
                g.coGiay = giay && g.coGio;
            }
            return g;
        }
        if (MOMO.equals(nguon)) return docMomo(t, lucDang);
        return null;
    }

    private static GiaoDich docMomo(String t, long lucDang) {
        String k = khongDau(t); // cùng độ dài với t, nên vị trí trong k dùng được cho t
        if (k.length() != t.length() || chuaThanh(k)) return null;
        if (!P_DA_XAY_RA.matcher(k).find() && P_QUANG_CAO.matcher(k).find()) return null;

        // Từ nào xuất hiện trước thì quyết định chiều tiền. Không dùng chữ "giao dịch" vì nó không nói tiền vào hay ra
        int chuyen = viTri(k, "nap tien", "nap vao vi", "rut tien", "rut ve");
        int vao = viTri(k, "nhan duoc", "nhan tien", "da nhan", "hoan tien", "cong tien");
        int ra = viTri(k, "thanh toan", "chuyen tien", "da chuyen", "da tra", "mua ");
        int dau = Math.min(chuyen, Math.min(vao, ra));
        if (dau == Integer.MAX_VALUE) return null;

        // Lấy số tiền đứng sau từ đó; không có thì lấy số gần nhất phía trước
        String so = null;
        int viTriSo = -1;
        long dauTien = 0;
        boolean nhieu = false;
        Matcher m = P_TIEN.matcher(t);
        while (m.find()) {
            long v = soTien(m.group(1));
            if (dauTien == 0) dauTien = v;
            else if (v != dauTien) nhieu = true;
            if (so == null || viTriSo < dau) {
                so = m.group(1);
                viTriSo = m.start();
            }
        }
        if (so == null) return null;
        if (dau == vao && viTriSo > dau && P_QUANG_CAO.matcher(k.substring(dau, viTriSo)).find()) return null; // "nhận được voucher 50.000đ"

        boolean rut = dau == chuyen && k.startsWith("rut", chuyen);
        boolean tienRa = dau == ra || rut;
        GiaoDich g = tao(MOMO, tienRa ? "-" : "+", so, lucDang, t);
        if (g == null) return null;
        if (dau == chuyen) g.loai = GiaoDich.CHUYEN;
        g.nhieuSo = nhieu;
        return g;
    }

    /** Trả về 0 nếu cách viết số không rõ ràng, để không ghi sai số tiền. */
    static long soTien(String s) {
        Matcher m = P_SO.matcher(s.replaceAll("[.,]+$", ""));
        if (!m.matches()) return 0;
        String chuSo = m.group(1).replaceAll("[.,]", "");
        return chuSo.length() > 13 ? 0 : Long.parseLong(chuSo);
    }

    private static int viTri(String s, String... tu) {
        int min = Integer.MAX_VALUE;
        for (String x : tu) {
            int i = s.indexOf(x);
            if (i >= 0) min = Math.min(min, i);
        }
        return min;
    }

    private static String phan(String s, String ten) {
        Matcher m = Pattern.compile("\\|\\s*" + ten + "\\s*:\\s*([^|]*)", F).matcher(s);
        return m.find() ? m.group(1).trim() : "";
    }

    private static Long gio(String d, String th, String n, String h, String p, String s) {
        try {
            return LocalDateTime.of(Integer.parseInt(n), Integer.parseInt(th), Integer.parseInt(d),
                    Integer.parseInt(h), Integer.parseInt(p), Integer.parseInt(s)).atZone(GIO_VN).toInstant().toEpochMilli();
        } catch (RuntimeException e) {
            return null; // ngày giờ không hợp lệ thì dùng giờ nhận thông báo
        }
    }

    private static GiaoDich tao(String nguon, String dau, String so, long luc, String noiDung) {
        long v = soTien(so);
        if (v == 0) return null;
        GiaoDich g = new GiaoDich();
        g.nguon = nguon;
        g.tienRa = dau.equals("-");
        g.loai = g.tienRa ? GiaoDich.CHI : GiaoDich.THU;
        g.soTien = v;
        g.thoiGian = luc;
        g.noiDung = noiDung.trim();
        return g;
    }

    public static String khongDau(String s) {
        return Normalizer.normalize(s.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").replace('đ', 'd');
    }
}
