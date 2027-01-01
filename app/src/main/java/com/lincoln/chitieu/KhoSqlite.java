package com.lincoln.chitieu;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Dữ liệu nằm trong vùng riêng của app trên máy, không gửi đi đâu. */
public final class KhoSqlite extends SQLiteOpenHelper implements Kho {
    private static final String COT = "id,thoi_gian,nguon,tien_ra,loai,so_tien,noi_dung,nhom,trang_thai,ly_do,ghep,da_xem,ma";
    private static final List<String> LOAI = List.of(GiaoDich.CHI, GiaoDich.THU, GiaoDich.CHUYEN, GiaoDich.BO);
    private static final List<String> NGUON = List.of(DocThongBao.VCB, DocThongBao.VIETIN, DocThongBao.MOMO, DocThongBao.TIEN_MAT);
    private static final long NAM_2000 = 946_684_800_000L, NAM_2100 = 4_102_444_800_000L;
    private static KhoSqlite mot;

    public static synchronized KhoSqlite lay(Context c) {
        if (mot == null) mot = new KhoSqlite(c.getApplicationContext());
        return mot;
    }

    private KhoSqlite(Context c) {
        super(c, "chitieu.db", null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE giao_dich(id INTEGER PRIMARY KEY AUTOINCREMENT, thoi_gian INTEGER NOT NULL, nguon TEXT NOT NULL,"
                + " tien_ra INTEGER NOT NULL, loai TEXT NOT NULL, so_tien INTEGER NOT NULL, noi_dung TEXT NOT NULL, nhom TEXT NOT NULL,"
                + " trang_thai TEXT NOT NULL, ly_do TEXT NOT NULL, ghep INTEGER NOT NULL, da_xem INTEGER NOT NULL, ma TEXT NOT NULL)");
        db.execSQL("CREATE INDEX gd_thoi_gian ON giao_dich(thoi_gian)");
        db.execSQL("CREATE INDEX gd_ma ON giao_dich(ma)");
        db.execSQL("CREATE TABLE da_xu_ly(khoa TEXT PRIMARY KEY, luc INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE nhat_ky(id INTEGER PRIMARY KEY AUTOINCREMENT, luc INTEGER NOT NULL, nguon TEXT NOT NULL, ly_do TEXT NOT NULL, noi_dung TEXT NOT NULL)");
        db.execSQL("CREATE TABLE cau_hinh(ten TEXT PRIMARY KEY, gia_tri TEXT NOT NULL)");
        datGiaTri(db, "cau_hinh", CAU_HINH_DAU);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int cu, int moi) {
        // Khi thêm cột ở bản sau: tăng số phiên bản và viết ALTER TABLE ở đây, không xóa bảng cũ.
    }

    /* ---------- Kho ---------- */

    @Override
    public boolean danhDauMoi(String khoa, long luc) {
        ContentValues v = new ContentValues();
        v.put("khoa", khoa);
        v.put("luc", luc);
        return getWritableDatabase().insertWithOnConflict("da_xu_ly", null, v, SQLiteDatabase.CONFLICT_IGNORE) != -1;
    }

    @Override
    public GiaoDich timTheoMa(String ma) {
        return dau(tim("ma=?", new String[]{ma}, "id DESC"));
    }

    @Override
    public GiaoDich timTheoId(long id) {
        return dau(tim("id=?", new String[]{String.valueOf(id)}, "id"));
    }

    @Override
    public List<GiaoDich> trongKhoang(long tu, long den) {
        return tim("thoi_gian BETWEEN ? AND ?", new String[]{String.valueOf(tu), String.valueOf(den)}, "thoi_gian DESC, id DESC");
    }

    @Override
    public long them(GiaoDich g) {
        return getWritableDatabase().insertOrThrow("giao_dich", null, thanhCot(g));
    }

    @Override
    public void sua(GiaoDich g) {
        getWritableDatabase().update("giao_dich", thanhCot(g), "id=?", new String[]{String.valueOf(g.id)});
    }

    @Override
    public void xoaDong(long id) {
        getWritableDatabase().delete("giao_dich", "id=?", new String[]{String.valueOf(id)});
    }

    public interface Viec {
        void lam() throws JSONException;
    }

    /** Làm trọn vẹn hoặc không làm gì, và không chen ngang với việc đọc thông báo. */
    public void tronVen(Viec v) throws JSONException {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            v.lam();
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    @Override
    public List<String[]> tuKhoa() {
        List<String[]> r = new ArrayList<>();
        JSONArray nhom = cauHinh().optJSONArray("nhom");
        for (int i = 0; nhom != null && i < nhom.length(); i++) {
            JSONObject n = nhom.optJSONObject(i);
            if (n == null) continue;
            for (String t : n.optString("tuKhoa").split(",")) {
                if (!t.trim().isEmpty()) r.add(new String[]{t.trim(), n.optString("id")});
            }
        }
        return r;
    }

    @Override
    public boolean tinMauMomo() {
        return cauHinh().optBoolean("tinMomo", false);
    }

    @Override
    public void nhatKy(long luc, String nguon, String lyDo, String noiDung) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put("luc", luc);
        v.put("nguon", nguon);
        v.put("ly_do", lyDo);
        v.put("noi_dung", noiDung);
        db.insert("nhat_ky", null, v);
        db.execSQL("DELETE FROM nhat_ky WHERE id NOT IN (SELECT id FROM nhat_ky ORDER BY id DESC LIMIT 200)");
        db.execSQL("DELETE FROM da_xu_ly WHERE luc < ?", new Object[]{luc - 60L * 86_400_000L});
    }

    /* ---------- Cấu hình ---------- */

    public JSONObject cauHinh() {
        try {
            return new JSONObject(giaTri("cau_hinh", CAU_HINH_DAU));
        } catch (JSONException e) {
            throw new IllegalStateException("Cấu hình hỏng", e);
        }
    }

    public void luuCauHinh(String json) throws JSONException {
        JSONObject o = new JSONObject(json);
        kiemCauHinh(o);
        datGiaTri("cau_hinh", o.toString());
    }

    /** Cấu hình sai kiểu sẽ làm giao diện không mở được, nên phải kiểm trước khi lưu. */
    private static void kiemCauHinh(JSONObject o) throws JSONException {
        kiemSo(o, "nganSach", true);
        JSONArray nhom = o.getJSONArray("nhom");
        if (nhom.length() == 0) throw new JSONException("Phải còn ít nhất một nhóm");
        Set<String> ma = new HashSet<>();
        for (int i = 0; i < nhom.length(); i++) {
            JSONObject n = nhom.getJSONObject(i);
            if (n.getString("ten").trim().isEmpty() || n.getString("id").isEmpty() || !ma.add(n.getString("id"))) {
                throw new JSONException("Nhóm thiếu tên hoặc trùng mã");
            }
            n.getString("mau");
            n.getString("tuKhoa");
            kiemSo(n, "tran", true);
        }
        JSONArray cd = o.getJSONArray("coDinh");
        for (int i = 0; i < cd.length(); i++) {
            JSONObject k = cd.getJSONObject(i);
            k.getString("ten");
            k.getString("daTra");
            kiemSo(k, "soTien", false);
        }
        o.getBoolean("tinMomo");
        o.getInt("soNgayBao");
    }

    private static void kiemSo(JSONObject o, String ten, boolean choTrong) throws JSONException {
        if (choTrong && o.isNull(ten)) return;
        if (!(o.get(ten) instanceof Number) || o.getLong(ten) <= 0) throw new JSONException("Số không hợp lệ: " + ten);
    }

    public String giaTri(String ten, String macDinh) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT gia_tri FROM cau_hinh WHERE ten=?", new String[]{ten})) {
            return c.moveToFirst() ? c.getString(0) : macDinh;
        }
    }

    public void datGiaTri(String ten, String giaTri) {
        datGiaTri(getWritableDatabase(), ten, giaTri);
    }

    private static void datGiaTri(SQLiteDatabase db, String ten, String giaTri) {
        ContentValues v = new ContentValues();
        v.put("ten", ten);
        v.put("gia_tri", giaTri);
        db.insertWithOnConflict("cau_hinh", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    /* ---------- Đọc cho giao diện, sao lưu ---------- */

    public JSONArray nhatKyJson() throws JSONException {
        JSONArray r = new JSONArray();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT luc,nguon,ly_do,noi_dung FROM nhat_ky ORDER BY id DESC", null)) {
            while (c.moveToNext()) {
                r.put(new JSONObject().put("luc", c.getLong(0)).put("nguon", c.getString(1))
                        .put("lyDo", c.getString(2)).put("noiDung", c.getString(3)));
            }
        }
        return r;
    }

    public void xoaNhatKy() {
        getWritableDatabase().delete("nhat_ky", null, null);
    }

    /** Giờ giao dịch gần nhất của các nguồn tự động; 0 là chưa có. */
    public long lanCuoi() {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT MAX(thoi_gian) FROM giao_dich WHERE nguon<>'TIEN_MAT'", null)) {
            return c.moveToFirst() && !c.isNull(0) ? c.getLong(0) : 0;
        }
    }

    /** Ba nhóm dùng nhiều nhất trong 30 ngày, để làm nút bấm trên thông báo. */
    public List<String[]> nhomHayDung(long luc) {
        List<String> ma = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT nhom FROM giao_dich WHERE loai='CHI' AND nhom<>'' AND thoi_gian>?"
                + " GROUP BY nhom ORDER BY COUNT(*) DESC", new String[]{String.valueOf(luc - 30L * 86_400_000L)})) {
            while (c.moveToNext()) ma.add(c.getString(0));
        }
        JSONArray nhom = cauHinh().optJSONArray("nhom");
        List<String[]> r = new ArrayList<>();
        for (int i = 0; nhom != null && i < nhom.length(); i++) {
            String id = nhom.optJSONObject(i).optString("id");
            if (!ma.contains(id)) ma.add(id);
        }
        for (String m : ma) {
            for (int i = 0; nhom != null && i < nhom.length() && r.size() < 3; i++) {
                JSONObject n = nhom.optJSONObject(i);
                if (n.optString("id").equals(m)) r.add(new String[]{m, n.optString("ten")});
            }
        }
        return r;
    }

    public JSONArray giaoDichJson(long tu) throws JSONException {
        JSONArray r = new JSONArray();
        for (GiaoDich g : trongKhoang(tu, Long.MAX_VALUE)) r.put(json(g));
        return r;
    }

    public String saoLuu() throws JSONException {
        JSONArray xong = new JSONArray();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT khoa,luc FROM da_xu_ly", null)) {
            while (c.moveToNext()) xong.put(new JSONObject().put("khoa", c.getString(0)).put("luc", c.getLong(1)));
        }
        return new JSONObject().put("app", "ChiTieu").put("phienBan", 1).put("daXuLy", xong)
                .put("cauHinh", cauHinh()).put("giaoDich", giaoDichJson(0)).toString();
    }

    /** Thay toàn bộ dữ liệu bằng bản sao lưu. Hỏng giữa chừng thì dữ liệu cũ vẫn còn nguyên. */
    public int khoiPhuc(String s) throws JSONException {
        JSONObject o = new JSONObject(s);
        if (!"ChiTieu".equals(o.optString("app"))) throw new JSONException("Không phải tệp sao lưu của app này");
        if (o.optInt("phienBan") != 1) throw new JSONException("Tệp thuộc phiên bản app khác");
        JSONArray ds = o.getJSONArray("giaoDich");
        JSONArray xong = o.getJSONArray("daXuLy");
        String cauHinh = o.getJSONObject("cauHinh").toString();
        tronVen(() -> {
            luuCauHinh(cauHinh);
            getWritableDatabase().delete("giao_dich", null, null);
            for (int i = 0; i < ds.length(); i++) {
                ContentValues v = thanhCot(tuJson(ds.getJSONObject(i), new GiaoDich()));
                v.put("id", ds.getJSONObject(i).getLong("id"));
                getWritableDatabase().insertOrThrow("giao_dich", null, v);
            }
            // Dấu "đã xử lý" phải cùng thời điểm với sổ, nếu không các thông báo sau lúc sao lưu sẽ không được đọc lại
            getWritableDatabase().delete("da_xu_ly", null, null);
            for (int i = 0; i < xong.length(); i++) danhDauMoi(xong.getJSONObject(i).getString("khoa"), xong.getJSONObject(i).getLong("luc"));
        });
        return ds.length();
    }

    public static JSONObject json(GiaoDich g) throws JSONException {
        return new JSONObject().put("id", g.id).put("thoiGian", g.thoiGian).put("nguon", g.nguon).put("tienRa", g.tienRa)
                .put("loai", g.loai).put("soTien", g.soTien).put("noiDung", g.noiDung).put("nhom", g.nhom)
                .put("trangThai", g.trangThai).put("lyDo", g.lyDo).put("ghep", g.ghep).put("daXem", g.daXem).put("ma", g.ma);
    }

    /** Chỉ ghi đè các trường có trong json. */
    public static GiaoDich tuJson(JSONObject o, GiaoDich g) throws JSONException {
        g.thoiGian = o.optLong("thoiGian", g.thoiGian);
        g.nguon = o.optString("nguon", g.nguon);
        g.tienRa = o.optBoolean("tienRa", g.tienRa);
        g.loai = o.optString("loai", g.loai);
        g.soTien = o.optLong("soTien", g.soTien);
        g.noiDung = o.optString("noiDung", g.noiDung);
        g.nhom = o.optString("nhom", g.nhom);
        g.trangThai = o.optString("trangThai", g.trangThai);
        g.lyDo = o.optString("lyDo", g.lyDo);
        g.ghep = o.optLong("ghep", g.ghep);
        g.daXem = o.optBoolean("daXem", g.daXem);
        g.ma = o.optString("ma", g.ma);
        if (!LOAI.contains(g.loai) || !NGUON.contains(g.nguon) || !(g.trangThai.equals(GiaoDich.XONG) || g.trangThai.equals(GiaoDich.CHO))) {
            throw new JSONException("Giao dịch có loại, nguồn hoặc trạng thái lạ");
        }
        if (g.soTien <= 0 || g.soTien > 10_000_000_000_000L || g.thoiGian < NAM_2000 || g.thoiGian > NAM_2100) throw new JSONException("Số tiền hoặc thời gian không hợp lệ");
        return g;
    }

    /* ---------- Phụ ---------- */

    private List<GiaoDich> tim(String dk, String[] ts, String thuTu) {
        List<GiaoDich> r = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT " + COT + " FROM giao_dich WHERE " + dk + " ORDER BY " + thuTu, ts)) {
            while (c.moveToNext()) {
                GiaoDich g = new GiaoDich();
                g.id = c.getLong(0);
                g.thoiGian = c.getLong(1);
                g.nguon = c.getString(2);
                g.tienRa = c.getInt(3) == 1;
                g.loai = c.getString(4);
                g.soTien = c.getLong(5);
                g.noiDung = c.getString(6);
                g.nhom = c.getString(7);
                g.trangThai = c.getString(8);
                g.lyDo = c.getString(9);
                g.ghep = c.getLong(10);
                g.daXem = c.getInt(11) == 1;
                g.ma = c.getString(12);
                r.add(g);
            }
        }
        return r;
    }

    private static GiaoDich dau(List<GiaoDich> ds) {
        return ds.isEmpty() ? null : ds.get(0);
    }

    private static ContentValues thanhCot(GiaoDich g) {
        ContentValues v = new ContentValues();
        v.put("thoi_gian", g.thoiGian);
        v.put("nguon", g.nguon);
        v.put("tien_ra", g.tienRa ? 1 : 0);
        v.put("loai", g.loai);
        v.put("so_tien", g.soTien);
        v.put("noi_dung", g.noiDung);
        v.put("nhom", g.nhom);
        v.put("trang_thai", g.trangThai);
        v.put("ly_do", g.lyDo);
        v.put("ghep", g.ghep);
        v.put("da_xem", g.daXem ? 1 : 0);
        v.put("ma", g.ma);
        return v;
    }

    private static final String CAU_HINH_DAU = "{\"nganSach\":null,\"coDinh\":[],\"tinMomo\":false,\"soNgayBao\":5,\"nhom\":["
            + "{\"id\":\"an\",\"ten\":\"Ăn uống\",\"mau\":\"la\",\"tran\":null,\"tuKhoa\":\"grabfood, shopeefood, highlands, cafe, coffee, com trua, quan an\"},"
            + "{\"id\":\"di\",\"ten\":\"Đi lại\",\"mau\":\"troi\",\"tran\":null,\"tuKhoa\":\"grab, be group, xanh sm, petrolimex, xang, gui xe\"},"
            + "{\"id\":\"mua\",\"ten\":\"Mua sắm\",\"mau\":\"hong\",\"tran\":null,\"tuKhoa\":\"shopee, shopeepay, lazada, tiktok shop\"},"
            + "{\"id\":\"cho\",\"ten\":\"Siêu thị\",\"mau\":\"cam\",\"tran\":null,\"tuKhoa\":\"winmart, coopmart, bach hoa xanh, circle k, gs25, familymart\"},"
            + "{\"id\":\"hoadon\",\"ten\":\"Hóa đơn\",\"mau\":\"tim\",\"tran\":null,\"tuKhoa\":\"tien dien, evn, tien nuoc, internet, fpt telecom, viettel, vinaphone, mobifone\"},"
            + "{\"id\":\"hoc\",\"ten\":\"Học tập\",\"mau\":\"vang\",\"tran\":null,\"tuKhoa\":\"hoc phi, ufm\"},"
            + "{\"id\":\"khoe\",\"ten\":\"Sức khỏe\",\"mau\":\"bien\",\"tran\":null,\"tuKhoa\":\"nha thuoc, pharmacity, long chau, benh vien\"},"
            + "{\"id\":\"khac\",\"ten\":\"Khác\",\"mau\":\"da\",\"tran\":null,\"tuKhoa\":\"\"}]}";
}
