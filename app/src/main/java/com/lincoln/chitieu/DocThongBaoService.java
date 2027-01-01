package com.lincoln.chitieu;

import android.app.Notification;
import android.content.ComponentName;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.util.Log;

import org.json.JSONException;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Android gọi lớp này mỗi khi có thông báo mới. Chỉ xử lý VCB, VietinBank, MoMo; còn lại bỏ qua ngay. */
public final class DocThongBaoService extends NotificationListenerService {
    static volatile boolean dangKetNoi;
    private static volatile DocThongBaoService dangChay;
    private static final ExecutorService VIEC = Executors.newSingleThreadExecutor();

    @Override
    public void onListenerConnected() {
        dangKetNoi = true;
        KiemTraJob.henLich(this);
        dangChay = this;
        VIEC.execute(() -> KhoSqlite.lay(this).datGiaTri("tung_co_quyen", "1"));
        docLai();
        MainActivity.taiLai();
    }

    /** Đọc lại các thông báo còn nằm trên thanh, sau khi dịch vụ bị ngắt hoặc sau khi khôi phục dữ liệu. */
    static void docLai() {
        DocThongBaoService d = dangChay;
        if (d == null || !dangKetNoi) return;
        StatusBarNotification[] ds = d.getActiveNotifications();
        if (ds != null) for (StatusBarNotification s : ds) d.nhan(s);
    }

    @Override
    public void onListenerDisconnected() {
        dangKetNoi = false;
        dangChay = null;
        requestRebind(new ComponentName(this, DocThongBaoService.class));
    }

    @Override
    public void onNotificationPosted(StatusBarNotification s) {
        nhan(s);
    }

    private void nhan(StatusBarNotification s) {
        Notification n = s.getNotification();
        boolean thu = getPackageName().equals(s.getPackageName()) && ThongBao.THE_THU.equals(s.getTag());
        String nguon = thu ? DocThongBao.VCB : DocThongBao.nguonTuGoi(s.getPackageName());
        if (nguon == null || (n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;
        String chu = chu(n);
        if (chu.isEmpty()) return;
        String khoa = s.getKey() + "|" + s.getPostTime();
        long luc = s.getPostTime();
        VIEC.execute(() -> {
            try {
                if (thu) docThu(chu, luc);
                else xuLy(nguon, chu, khoa, luc);
            } catch (RuntimeException e) {
                Log.e("ChiTieu", "Lỗi khi xử lý thông báo", e);
            }
            MainActivity.taiLai();
        });
    }

    private void xuLy(String nguon, String chu, String khoa, long luc) {
        KhoSqlite kho = KhoSqlite.lay(this);
        BoMay.KetQua[] k = new BoMay.KetQua[1];
        try {
            kho.tronVen(() -> k[0] = BoMay.xuLy(kho, nguon, chu, khoa, luc));
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        GiaoDich g = k[0].giaoDich;
        // Dòng kia vừa được ghép thì câu hỏi cũ về nó không còn đúng
        GiaoDich kia = g == null || g.ghep == 0 ? null : kho.timTheoId(g.ghep);
        if (kia != null && (GiaoDich.XONG.equals(kia.trangThai) || GiaoDich.NOI_BO.equals(kia.lyDo))) ThongBao.tatHoi(this, kia.id);
        if (g != null && GiaoDich.CHO.equals(g.trangThai)) ThongBao.hoi(this, g, kho.nhomHayDung(luc));
    }

    private void docThu(String chu, long luc) {
        String t = DocThongBao.boSoDu(DocThongBao.chuan(chu));
        GiaoDich g = DocThongBao.doc(DocThongBao.VCB, t, luc);
        String kq = g != null && g.soTien == 15_000 ? "OK" : DocThongBao.biAn(t) ? "BI_AN" : "SAI";
        KhoSqlite.lay(this).datGiaTri("ket_qua_thu", kq + "|" + luc);
    }

    private static String chu(Notification n) {
        Bundle e = n.extras;
        String tieuDe = s(e.getCharSequence(Notification.EXTRA_TITLE));
        String ngan = s(e.getCharSequence(Notification.EXTRA_TEXT));
        String dai = s(e.getCharSequence(Notification.EXTRA_BIG_TEXT));
        String than = dai.length() > ngan.length() ? dai : ngan;
        return (tieuDe.isEmpty() ? than : tieuDe + ". " + than).trim();
    }

    private static String s(CharSequence c) {
        return c == null ? "" : c.toString().trim();
    }
}
