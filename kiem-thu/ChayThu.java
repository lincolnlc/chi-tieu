package com.lincoln.chitieu;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Chạy thử phần lõi, không cần điện thoại. Xem lệnh trong HUONG_DAN.md */
public class ChayThu {
    static class KhoThu implements Kho {
        final List<GiaoDich> ds = new ArrayList<>();
        final List<String> log = new ArrayList<>();
        final Set<String> khoa = new HashSet<>();
        final List<String[]> tu = new ArrayList<>();
        boolean tin;
        int dem;

        KhoThu() {
            tu.add(new String[]{"cafe", "an"});
            tu.add(new String[]{"highlands", "an"});
            tu.add(new String[]{"grabfood", "an"});
            tu.add(new String[]{"grab", "di"});
            tu.add(new String[]{"tiền điện", "hoadon"});
        }

        public boolean danhDauMoi(String k, long l) { return khoa.add(k); }
        public GiaoDich timTheoMa(String m) { GiaoDich r = null; for (GiaoDich g : ds) if (g.ma.equals(m)) r = g; return r; }
        public GiaoDich timTheoId(long i) { for (GiaoDich g : ds) if (g.id == i) return g; return null; }
        public List<GiaoDich> trongKhoang(long a, long b) { List<GiaoDich> r = new ArrayList<>(); for (GiaoDich g : ds) if (g.thoiGian >= a && g.thoiGian <= b) r.add(g); return r; }
        public long them(GiaoDich g) { g.id = ds.size() + 1; ds.add(g); return g.id; }
        public void sua(GiaoDich g) { for (int i = 0; i < ds.size(); i++) if (ds.get(i).id == g.id) ds.set(i, g); }
        public void xoaDong(long i) { ds.removeIf(g -> g.id == i); }
        public List<String[]> tuKhoa() { return tu; }
        public boolean tinMauMomo() { return tin; }
        public void nhatKy(long l, String n, String lyDo, String t) { log.add(lyDo + "|" + t); }

        String vao(String nguon, String t, long luc) { return BoMay.xuLy(this, nguon, t, nguon + (dem++), luc).ma; }
        long chi() { long s = 0; for (GiaoDich g : ds) if (g.loai.equals("CHI")) s += g.soTien; return s; }
    }

    static int dung, sai;

    static void kt(String ten, Object mong, Object thuc) {
        if (String.valueOf(mong).equals(String.valueOf(thuc))) dung++;
        else { sai++; System.out.println("SAI  " + ten + ": mong " + mong + ", ra " + thuc); }
    }

    static final long T = 1798776000000L; // 01/01/2027 11:00 giờ VN
    static String vcb(String tien, String gio, String nd) { return "Thông báo VCB. Số dư TK VCB 0123456789 " + tien + " VND lúc 01-01-2027 " + gio + ". Số dư 1,234,567 VND. Ref " + nd; }
    static String vt(String tien, String gio, String nd) { return "TK 12xxx345|GD: " + tien + "VND 01/01/27 " + gio + " |SD: 777VND|DEN: NGUYEN A - 111122223333|ND: " + nd; }

    public static void main(String[] a) {
        KhoThu k = new KhoThu();
        k.vao("VCB", "Số dư TK VCB 0123456789 -1,120,000 VND lúc 24-04-2025 12:34:04. Số dư 1,234,567 VND. Ref MBVCB.1234567890.TRAN chuyen tien.", T);
        GiaoDich g = k.ds.get(0);
        kt("VCB số tiền", 1120000, g.soTien);
        kt("VCB giờ", java.time.Instant.parse("2025-04-24T05:34:04Z").toEpochMilli(), g.thoiGian);
        kt("VCB chờ phân nhóm", "CHO CHUA_NHOM", g.trangThai + " " + g.lyDo);
        kt("VCB bỏ số dư, số TK", false, g.noiDung.matches(".*(1,234|0123456789|1234567890).*"));

        k = new KhoThu(); k.vao("VCB", vcb("+100,000", "10:00:00", "luong"), T);
        kt("VCB tiền vào", "THU 0", k.ds.get(0).loai + " " + k.chi());

        k = new KhoThu(); k.vao("VIETIN", vt("-30,000", "10:04", "mua cafe"), T);
        kt("Vietin", "30000 an XONG", k.ds.get(0).soTien + " " + k.ds.get(0).nhom + " " + k.ds.get(0).trangThai);
        kt("Vietin bỏ số dư", false, k.ds.get(0).noiDung.matches(".*(777|1111).*"));

        k = new KhoThu(); kt("OTP", "CO_OTP", k.vao("VCB", "Ma OTP 123456", T)); kt("Mã xác thực", "CO_OTP", k.vao("MOMO", "Mã xác thực của bạn là 998877", T));
        kt("OTP không lưu nội dung", "0 [CO_OTP|, CO_OTP|]", k.ds.size() + " " + k.log); k.log.clear();
        kt("Bị ẩn", "BI_AN", k.vao("VCB", "Sensitive notification content hidden", T));
        kt("Bị ẩn tiếng Việt", "BI_AN", k.vao("VCB", "Đã ẩn nội dung thông báo nhạy cảm", T));
        kt("Chưa đọc được", "CHUA_DOC_DUOC", k.vao("VCB", "The VCB chi tieu 500,000 VND tai X", T));
        kt("Quảng cáo", "KHONG_PHAI", k.vao("MOMO", "Voucher giảm 50.000đ khi thanh toán", T));
        kt("Không ghi sổ", 0, k.ds.size());

        // Một khoản chi, hai thông báo
        k = new KhoThu(); k.vao("VCB", vcb("-150,000", "11:00:02", "MOMO nap"), T); k.vao("MOMO", "Thanh toán thành công 150.000đ cho Highlands", T + 5000);
        kt("bank rồi momo", "150000 XONG", k.chi() + " " + k.ds.get(0).trangThai);
        k = new KhoThu(); k.vao("MOMO", "Thanh toán thành công 150.000đ cho Highlands. Số dư ví: 1.200.000đ", T); k.vao("VIETIN", vt("-150,000", "11:01", "MOMO"), T);
        kt("momo rồi bank", "150000 CHUYEN XONG", k.chi() + " " + k.ds.get(1).loai + " " + k.ds.get(1).trangThai);
        kt("momo chờ xác nhận mẫu", "MAU_MOMO", k.ds.get(0).lyDo);
        k = new KhoThu(); k.vao("MOMO", "Thanh toán 150.000đ cho A", T); k.vao("MOMO", "Thanh toán 150.000đ cho B", T + 5000); k.vao("VCB", vcb("-150,000", "11:00:08", "MOMO 1"), T); k.vao("VCB", vcb("-150,000", "11:00:12", "MOMO 2"), T);
        kt("2 khoản thật cùng tiền", "300000 1 1", k.chi() + " " + (k.ds.get(2).ghep != 0 ? 1 : 0) + " " + (k.ds.get(3).ghep != 0 && k.ds.get(3).ghep != k.ds.get(2).ghep ? 1 : 0));
        k = new KhoThu(); k.vao("VCB", vcb("-200,000", "11:00:00", "MOMO"), T);
        kt("thiếu thông báo momo", "0 MOMO_TREO", k.chi() + " " + k.ds.get(0).lyDo);
        k = new KhoThu(); k.vao("VCB", vcb("-2,000,000", "11:00:00", "MOMO"), T); k.vao("MOMO", "Nạp tiền thành công 2.000.000đ vào ví", T);
        kt("nạp ví không phải chi", "0 XONG", k.chi() + " " + k.ds.get(0).trangThai);
        k = new KhoThu(); k.vao("MOMO", "Rút tiền thành công 500.000đ về Vietcombank", T); k.vao("VCB", vcb("+500,000", "11:00:30", "MOMO rut vi"), T);
        kt("rút ví không phải thu", "CHUYEN CHUYEN", k.ds.get(0).loai + " " + k.ds.get(1).loai);
        k = new KhoThu(); k.vao("VCB", vcb("+500,000", "11:00:30", "MOMO rut vi"), T); k.vao("MOMO", "Rút tiền thành công 500.000đ về Vietcombank", T);
        kt("rút ví, bank tới trước", "CHUYEN", k.ds.get(0).loai);
        k = new KhoThu(); k.vao("MOMO", "Bạn đã nhận được 50.000đ từ B", T); k.vao("MOMO", "Thanh toán thành công 20.000đ. Bạn nhận được 200 xu", T + 1);
        kt("momo nhận / trả có thưởng", "THU CHI", k.ds.get(0).loai + " " + k.ds.get(1).loai);

        // Trùng
        k = new KhoThu(); String x = vcb("-5,000", "10:00:00", "MBVCB.1234567890.cafe"), y = vt("-7,000", "10:00", "cafe");
        k.vao("VCB", x, T); kt("trùng có giây", "TRUNG", k.vao("VCB", x, T)); k.vao("VIETIN", y, T); k.vao("VIETIN", y, T);
        kt("trùng theo phút thì hỏi", "3 NGHI_TRUNG 12000", k.ds.size() + " " + k.ds.get(2).lyDo + " " + k.chi());
        k = new KhoThu(); BoMay.xuLy(k, "VCB", x, "k1", T); kt("đọc lại khi kết nối lại", "DA_XU_LY", BoMay.xuLy(k, "VCB", x, "k1", T).ma);
        k = new KhoThu(); k.vao("MOMO", "Thanh toán thành công 20.000đ cho A", T); k.vao("MOMO", "Thanh toán thành công 20.000đ cho A", T + 3_600_000);
        kt("momo giống nhau cách 1 giờ là 2 khoản", 40000, k.chi());

        // Nội bộ
        k = new KhoThu(); k.vao("VCB", vcb("-500,000", "11:00:00", "chuyen tien"), T); k.vao("VIETIN", vt("+500,000", "11:01", "chuyen tien"), T);
        kt("gợi ý nội bộ", "NOI_BO NOI_BO 500000", k.ds.get(0).lyDo + " " + k.ds.get(1).lyDo + " " + k.chi());
        BoMay.traLoiNoiBo(k, 2, true); kt("đúng nội bộ", "0 CHUYEN CHUYEN", k.chi() + " " + k.ds.get(0).loai + " " + k.ds.get(1).loai);
        k = new KhoThu(); k.vao("VCB", vcb("-500,000", "11:00:00", "chuyen tien"), T); k.vao("VIETIN", vt("+500,000", "11:01", "x"), T); BoMay.traLoiNoiBo(k, 1, false);
        kt("không phải nội bộ", "500000 CHUA_NHOM XONG", k.chi() + " " + k.ds.get(0).lyDo + " " + k.ds.get(1).trangThai);

        k = new KhoThu(); k.vao("VCB", vcb("-50,000", "11:00:00", "Payment GrabFood Grab"), T); kt("từ khóa dài thắng", "an", k.ds.get(0).nhom);
        k = new KhoThu(); k.vao("VCB", vcb("-50,000", "11:00:00", "TIEN DIEN T12"), T); kt("từ khóa có dấu", "hoadon", k.ds.get(0).nhom);
        k = new KhoThu(); k.vao("VCB", vcb("-50,000", "99:00:00", "cafe"), T); kt("giờ sai dùng giờ nhận", T, k.ds.get(0).thoiGian);
        kt("gói", "VCB VIETIN MOMO null null", DocThongBao.nguonTuGoi("com.VCB") + " " + DocThongBao.nguonTuGoi("com.vietinbank.ipay") + " " + DocThongBao.nguonTuGoi("com.mservice.momotransfer") + " " + DocThongBao.nguonTuGoi("com.zing.zalo") + " " + DocThongBao.nguonTuGoi("com.fake.momo.game"));

        // Các lỗi GPT và Kai tìm ra khi soát chéo ngày 01/01/2027
        k = new KhoThu(); k.vao("VIETIN", "TK 59x|GD: -100,000.00 VND 01/01/27 10:00|ND: cafe", T); kt("số có phần thập phân", 100000, k.chi());
        kt("số viết lạ thì không đoán", "0 0 1000000 1234567", DocThongBao.soTien("1,50") + " " + DocThongBao.soTien("1.000,000") + " " + DocThongBao.soTien("1.000.000,00") + " " + DocThongBao.soTien("1234567"));
        k = new KhoThu(); k.vao("VIETIN", "TK 59x|GD: -100000000VND 01/01/27 10:00|ND: cafe", T); kt("100 triệu viết liền", 100000000, k.chi());
        k = new KhoThu(); kt("thất bại", "THAT_BAI", k.vao("MOMO", "Thanh toán Grab 50.000đ thất bại", T)); kt("nhắc nợ", "THAT_BAI", k.vao("MOMO", "Nhắc bạn thanh toán tiền điện 500.000đ", T));
        k.vao("MOMO", "Thanh toán thành công 50.000đ cho Grab. Ưu đãi hết hạn 30/01", T); kt("thành công kèm chữ hết hạn", 50000, k.chi());
        k = new KhoThu(); k.vao("MOMO", "Giao dịch hoàn tiền 50.000đ", T); k.vao("MOMO", "Giao dịch. Nạp tiền thành công 100.000đ", T); kt("hoàn tiền, nạp tiền", "THU CHUYEN 0", k.ds.get(0).loai + " " + k.ds.get(1).loai + " " + k.chi());
        kt("nhận voucher không phải thu", "KHONG_PHAI", k.vao("MOMO", "Bạn đã nhận được voucher 50.000đ", T));
        k = new KhoThu(); k.tin = true; k.vao("MOMO", "Giảm 20.000đ. Thanh toán thành công 150.000đ cho Highlands", T); kt("nhiều số tiền", "150000 NHIEU_SO", k.chi() + " " + k.ds.get(0).lyDo);
        k = new KhoThu(); k.vao("MOMO", "Chuyển tiền cho 0901 Đỗ 2501 Đặng An 50.000đ", T); k.vao("MOMO", "Thanh toán 70.000 đồng cho A", T); kt("tên họ Đ, chữ đồng", 120000, k.chi());
        k = new KhoThu(); k.vao("VCB", "Số dư TK VCB 1 -50,000 VND lúc 01-01-2027 10:00:00. Số dư 900,000 VND. Ref MBVCB.1234567890.cafe", T); k.vao("VCB", "Số dư TK VCB 1 -50,000 VND lúc 01-01-2027 10:00:00. Số dư 850,000 VND. Ref MBVCB.1234567891.cafe", T);
        kt("2 khoản VCB cùng giây", "100000 false", k.chi() + " " + k.ds.get(1).noiDung.contains("1234567891"));
        k = new KhoThu(); String nh = "GD: -7,000VND 01/01/27 10:00|ND: cafe"; k.vao("VIETIN", nh, T); k.vao("VIETIN", nh, T); kt("giống hệt, không số dư, chỉ có phút", "BO NGHI_TRUNG 7000", k.ds.get(1).loai + " " + k.ds.get(1).lyDo + " " + k.chi());
        k = new KhoThu(); k.vao("MOMO", "Thanh toán thành công 50.000đ cho A", T + 119_000); k.vao("MOMO", "Thanh toán thành công 50.000đ cho A", T + 121_000); kt("momo đăng lại sau 2 giây", "50000 NGHI_TRUNG", k.chi() + " " + k.ds.get(1).lyDo);
        k = new KhoThu(); k.vao("MOMO", "Thanh toán Grab 50.000đ", T); k.vao("MOMO", "Nạp tiền thành công 50.000đ", T + 40000); k.vao("VCB", vcb("-50,000", "11:00:03", "NAP MOMO"), T + 50000); kt("ghép đúng khoản nạp", "50000 0 3", k.chi() + " " + k.ds.get(0).ghep + " " + k.ds.get(1).ghep);
        k = new KhoThu(); k.vao("MOMO", "Thanh toán 50.000đ cho A", T); BoMay.chonNhom(k, 1, "an"); k.vao("VCB", vcb("-50,000", "11:00:03", "MOMO"), T); kt("đã chọn nhóm trước khi bank tới", "50000 XONG", k.chi() + " " + k.ds.get(1).trangThai);
        k = new KhoThu(); k.vao("MOMO", "Thanh toán 50.000đ cho A", T); k.vao("VCB", vcb("-50,000", "11:08:00", "MOMO cho ban"), T); kt("cách 8 phút thì hỏi, không tự ghép", "MOMO_TREO", k.ds.get(1).lyDo);

        // Sửa một dòng của cặp
        k = new KhoThu(); k.vao("VCB", vcb("-50,000", "11:00:00", "ck"), T); k.vao("VIETIN", vt("+50,000", "11:00", "ck"), T);
        GiaoDich s = k.ds.get(0).ban(); s.soTien = 70000; s.nhom = "an"; s.trangThai = "XONG"; s.lyDo = ""; BoMay.luuTay(k, k.ds.get(0), s); BoMay.traLoiNoiBo(k, 2, true);
        kt("sửa tiền thì gỡ cặp", "70000 0 0 THU XONG", k.chi() + " " + k.ds.get(0).ghep + " " + k.ds.get(1).ghep + " " + k.ds.get(1).loai + " " + k.ds.get(1).trangThai);
        k = new KhoThu(); k.vao("VCB", vcb("-50,000", "11:00:00", "ck"), T); k.vao("VIETIN", vt("+50,000", "11:00", "ck"), T); BoMay.traLoiNoiBo(k, 2, true);
        kt("nút thông báo cũ không ghi đè", "false 0", BoMay.chonNhom(k, 1, "an") + " " + k.chi());
        BoMay.xoa(k, 2); kt("xóa một dòng nội bộ thì dòng kia về lại là chi", "1 50000 CHUA_NHOM", k.ds.size() + " " + k.chi() + " " + k.ds.get(0).lyDo);
        k = new KhoThu(); k.vao("VCB", vcb("-50,000", "11:00:00", "MOMO"), T); k.vao("MOMO", "Thanh toán 50.000đ cho A", T); BoMay.xoa(k, 2); kt("xóa dòng MoMo thì bank hỏi lại", "MOMO_TREO", k.ds.get(0).lyDo);

        // Riêng tư
        kt("mã bí mật", "true true true true false", DocThongBao.coOtp("MOMO", "Mã PIN của bạn 4821") + " " + DocThongBao.coOtp("MOMO", "Your verification code is 482193") + " " + DocThongBao.coOtp("MOMO", "Mã OTP thanh toán 50.000đ là 1234") + " " + DocThongBao.coOtp("VCB", "Mật khẩu mới") + " " + DocThongBao.coOtp("MOMO", "Thanh toán thành công 50.000đ. Không chia sẻ OTP"));
        k = new KhoThu(); k.vao("VCB", vcb("-9,000", "11:00:00", "cafe. Khong cung cap OTP cho ai"), T); kt("câu nhắc OTP không làm mất giao dịch", 9000, k.chi());
        kt("số tài khoản có dấu cách", "TK … x 01-01-2027 10:04", DocThongBao.che("TK 0123 4567 89 x 01-01-2027 10:04"));

        // Vòng soát chéo thứ hai
        k = new KhoThu(); k.vao("VCB", vcb("-50,000", "11:00:00", "MBVCB.1234567890.cafe"), T); k.vao("VCB", "Số dư TK VCB 0123456789 -50,000 VND lúc 01-01-2027 11:00:00. Ref MBVCB.1234567890.cafe", T + 1500); kt("đăng lại không kèm số dư", 50000, k.chi());
        k = new KhoThu(); String an = "TK 59x|GD: -7,000VND 01/01/27 10:00 |SD: ***VND|ND: cafe"; k.vao("VIETIN", an, T); k.vao("VIETIN", an, T + 30000); kt("vietin che số dư, không tự bỏ", "2 NGHI_TRUNG", k.ds.size() + " " + k.ds.get(1).lyDo);
        k = new KhoThu(); k.vao("MOMO", "Thanh toán 50.000đ mua pin", T); kt("mua pin", 50000, k.chi());
        k = new KhoThu(); kt("vừa yêu cầu", "CO_OTP", k.vao("MOMO", "Bạn vừa yêu cầu thanh toán 50.000đ. Mã OTP của bạn là 123456", T));
        k = new KhoThu(); k.vao("MOMO", "Thanh toán thành công 50.000đ. Mã đăng nhập 123456", T); kt("che mã trong giao dịch thật", "50000 false", k.chi() + " " + k.ds.get(0).noiDung.contains("123456"));
        kt("số dư TK", "x", DocThongBao.boSoDu("x Số dư TK: 4.000.000đ"));
        k = new KhoThu(); k.vao("VCB", "Số dư TK 0123456789 -50,000 VND lúc 01-01-2027 11:00:00. Ref a", T); kt("bỏ số dư không ăn mất tiền giao dịch", 50000, k.chi());
        k = new KhoThu(); k.vao("VCB", vcb("-50,000", "11:00:00", "ck"), T); k.vao("VIETIN", vt("+50,000", "11:01", "ck"), T); BoMay.traLoiNoiBo(k, 1, true); s = k.ds.get(1).ban(); s.thoiGian += 60000; BoMay.luuTay(k, k.ds.get(1), s); kt("chỉ sửa giờ thì giữ cặp", "0 2", k.chi() + " " + k.ds.get(0).ghep);
        k = new KhoThu(); k.vao("VCB", vcb("-50,000", "11:00:00", "MOMO"), T); s = k.ds.get(0).ban(); s.loai = "CHI"; s.nhom = "an"; s.trangThai = "XONG"; s.lyDo = ""; BoMay.luuTay(k, k.ds.get(0), s); k.vao("MOMO", "Thanh toán thành công 50.000đ cho Highlands", T + 60000); kt("đã nhận là chi trước khi MoMo tới", "50000 NGHI_TRUNG", k.chi() + " " + k.ds.get(1).lyDo);

        System.out.println(dung + " đúng, " + sai + " sai");
        if (sai > 0) System.exit(1);
    }
}
