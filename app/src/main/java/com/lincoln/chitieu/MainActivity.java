package com.lincoln.chitieu;

import android.Manifest;
import android.app.Activity;
import android.content.ClipData;
import android.content.ClipDescription;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Bundle;
import android.os.PersistableBundle;
import android.provider.Settings;
import android.view.WindowInsets;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.Toast;
import android.window.OnBackInvokedDispatcher;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Khung chứa giao diện (assets/index.html) và cầu nối sang dữ liệu. App không có quyền Internet. */
public final class MainActivity extends Activity {
    private static final String TRANG = "file:///android_asset/index.html";
    private static final int XUAT_CSV = 1, SAO_LUU = 2, KHOI_PHUC = 3, QUYEN_BAO = 4;
    private static final int TEP_TOI_DA = 20 * 1024 * 1024;
    private static final ExecutorService TEP = Executors.newSingleThreadExecutor();
    private static WeakReference<MainActivity> dangMo = new WeakReference<>(null);

    private WebView web;

    /** Gọi được từ bất kỳ luồng nào khi dữ liệu thay đổi. */
    static void taiLai() {
        MainActivity a = dangMo.get();
        if (a != null) a.runOnUiThread(() -> a.js("window.taiLai && window.taiLai()"));
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        dangMo = new WeakReference<>(this);

        web = new WebView(this);
        web.setBackgroundColor(getColor(R.color.nen));
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setAllowContentAccess(false);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                return true; // không rời khỏi giao diện của app
            }
        });
        web.addJavascriptInterface(new Cau(), "App");

        FrameLayout khung = new FrameLayout(this);
        khung.setBackgroundColor(getColor(R.color.nen));
        khung.addView(web);
        khung.setOnApplyWindowInsetsListener((v, ins) -> {
            Insets i = ins.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
            v.setPadding(i.left, i.top, i.right, i.bottom);
            return WindowInsets.CONSUMED;
        });
        setContentView(khung);

        getOnBackInvokedDispatcher().registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                () -> web.evaluateJavascript("!!(window.quayLai && window.quayLai())", r -> {
                    if (!"true".equals(r)) finish();
                }));
        web.loadUrl(TRANG);
        KiemTraJob.henLich(this);

        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, QUYEN_BAO);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        taiLai();
    }

    @Override
    protected void onDestroy() {
        if (dangMo.get() == this) dangMo.clear();
        web.destroy();
        super.onDestroy();
    }

    private void js(String lenh) {
        if (!isDestroyed()) web.evaluateJavascript(lenh, null);
    }

    private void bao(String s) {
        runOnUiThread(() -> Toast.makeText(this, s, Toast.LENGTH_LONG).show());
    }

    private void chonTep(int ma, String kieu, String ten) {
        Intent i = new Intent(ma == KHOI_PHUC ? Intent.ACTION_OPEN_DOCUMENT : Intent.ACTION_CREATE_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE).setType(kieu);
        if (ten != null) i.putExtra(Intent.EXTRA_TITLE, ten);
        runOnUiThread(() -> startActivityForResult(i, ma));
    }

    @Override
    protected void onActivityResult(int ma, int kq, Intent d) {
        super.onActivityResult(ma, kq, d);
        if (kq != RESULT_OK || d == null || d.getData() == null) return;
        Uri u = d.getData();
        KhoSqlite kho = KhoSqlite.lay(this);
        TEP.execute(() -> {
            try {
                if (ma == KHOI_PHUC) {
                    bao("Đã khôi phục " + kho.khoiPhuc(docTep(u)) + " giao dịch");
                    DocThongBaoService.docLai();
                } else {
                    String s = ma == XUAT_CSV ? csv(kho) : kho.saoLuu();
                    try (OutputStream out = getContentResolver().openOutputStream(u, "wt")) {
                        out.write(s.getBytes(StandardCharsets.UTF_8));
                    }
                    if (ma == SAO_LUU) kho.datGiaTri("sao_luu_cuoi", String.valueOf(System.currentTimeMillis()));
                    bao(ma == XUAT_CSV ? "Đã xuất CSV" : "Đã sao lưu");
                }
            } catch (IOException | JSONException | RuntimeException e) {
                bao("Không làm được, dữ liệu cũ vẫn giữ nguyên: " + e.getMessage());
            }
            taiLai();
        });
    }

    private String docTep(Uri u) throws IOException {
        try (InputStream in = getContentResolver().openInputStream(u)) {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] dem = new byte[8192];
            for (int n; (n = in.read(dem)) > 0; ) {
                o.write(dem, 0, n);
                if (o.size() > TEP_TOI_DA) throw new IOException("tệp quá lớn, có thể bạn chọn nhầm tệp");
            }
            return o.toString("UTF-8");
        }
    }

    private static String csv(KhoSqlite kho) {
        StringBuilder b = new StringBuilder("\uFEFFThời gian,Nguồn,Loại,Số tiền,Nhóm,Nội dung,Trạng thái\r\n");
        org.json.JSONArray nhom = kho.cauHinh().optJSONArray("nhom");
        DateTimeFormatter f = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        for (GiaoDich g : kho.trongKhoang(0, Long.MAX_VALUE)) {
            String ten = "";
            for (int i = 0; nhom != null && i < nhom.length(); i++) {
                if (nhom.optJSONObject(i).optString("id").equals(g.nhom)) ten = nhom.optJSONObject(i).optString("ten");
            }
            String[] o = {Instant.ofEpochMilli(g.thoiGian).atZone(DocThongBao.GIO_VN).format(f), g.nguon, g.loai,
                    String.valueOf(g.soTien), ten, g.noiDung, g.trangThai};
            for (int i = 0; i < o.length; i++) b.append(i == 0 ? "" : ",").append(oCsv(o[i]));
            b.append("\r\n");
        }
        return b.toString();
    }

    private static String oCsv(String s) {
        if (s.matches("(?s)^[=+\\-@].*")) s = "'" + s; // tránh bảng tính hiểu là công thức
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }

    /** Các hàm giao diện gọi được qua window.App */
    private final class Cau {
        private final KhoSqlite kho = KhoSqlite.lay(MainActivity.this);

        @JavascriptInterface
        public String duLieu() throws JSONException {
            long tu = LocalDate.now(DocThongBao.GIO_VN).withDayOfMonth(1).minusMonths(12).atStartOfDay(DocThongBao.GIO_VN).toInstant().toEpochMilli();
            return new JSONObject().put("cauHinh", kho.cauHinh()).put("giaoDich", kho.giaoDichJson(tu)).put("nhatKy", kho.nhatKyJson())
                    .put("coQuyen", KiemTraJob.coQuyen(MainActivity.this)).put("dangKetNoi", DocThongBaoService.dangKetNoi)
                    .put("guiDuoc", ThongBao.guiDuoc(MainActivity.this))
                    .put("ketQuaThu", kho.giaTri("ket_qua_thu", "")).put("saoLuuCuoi", kho.giaTri("sao_luu_cuoi", "")).toString();
        }

        /** id = 0 là ghi mới. Trả về chuỗi rỗng nếu thành công, ngược lại là lời báo lỗi. */
        @JavascriptInterface
        public String luuGiaoDich(String s) {
            try {
                JSONObject o = new JSONObject(s);
                long id = o.optLong("id", 0);
                kho.tronVen(() -> {
                    GiaoDich g = id == 0 ? new GiaoDich() : kho.timTheoId(id);
                    if (g == null) throw new JSONException("Giao dịch này không còn");
                    GiaoDich cu = g.ban();
                    KhoSqlite.tuJson(o, g);
                    if (id == 0) {
                        g.daXem = true;
                        kho.them(g);
                    } else {
                        BoMay.luuTay(kho, cu, g);
                    }
                });
                ThongBao.tatHoi(MainActivity.this, id);
                return "";
            } catch (JSONException e) {
                return e.getMessage();
            }
        }

        @JavascriptInterface
        public void noiBo(long id, boolean dung) throws JSONException {
            GiaoDich g = kho.timTheoId(id);
            if (g == null) return;
            kho.tronVen(() -> BoMay.traLoiNoiBo(kho, id, dung));
            ThongBao.tatHoi(MainActivity.this, id);
            ThongBao.tatHoi(MainActivity.this, g.ghep);
        }

        @JavascriptInterface
        public void xoa(long id) throws JSONException {
            kho.tronVen(() -> BoMay.xoa(kho, id));
            ThongBao.tatHoi(MainActivity.this, id);
        }

        @JavascriptInterface
        public String luuCauHinh(String s) {
            try {
                kho.luuCauHinh(s);
                return "";
            } catch (JSONException e) {
                return e.getMessage();
            }
        }

        @JavascriptInterface
        public void xoaNhatKy() {
            kho.xoaNhatKy();
        }

        @JavascriptInterface
        public void moQuyen() {
            startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                    .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                            new ComponentName(MainActivity.this, DocThongBaoService.class).flattenToString()));
        }

        @JavascriptInterface
        public void moThongTinApp() {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", getPackageName(), null)));
        }

        @JavascriptInterface
        public void moBao() {
            startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
        }

        @JavascriptInterface
        public void thuDoc() {
            kho.datGiaTri("ket_qua_thu", "CHO|" + System.currentTimeMillis());
            ThongBao.guiThu(MainActivity.this);
        }

        @JavascriptInterface
        public void xuatCsv() {
            chonTep(XUAT_CSV, "text/csv", "chi-tieu-" + LocalDate.now(DocThongBao.GIO_VN) + ".csv");
        }

        @JavascriptInterface
        public void saoLuu() {
            chonTep(SAO_LUU, "application/json", "chi-tieu-sao-luu-" + LocalDate.now(DocThongBao.GIO_VN) + ".json");
        }

        @JavascriptInterface
        public void khoiPhuc() {
            chonTep(KHOI_PHUC, "*/*", null);
        }

        @JavascriptInterface
        public void saoChep(String s) {
            ClipData c = ClipData.newPlainText("Mẫu thông báo", s);
            PersistableBundle b = new PersistableBundle();
            b.putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true);
            c.getDescription().setExtras(b);
            runOnUiThread(() -> getSystemService(ClipboardManager.class).setPrimaryClip(c));
        }
    }
}
