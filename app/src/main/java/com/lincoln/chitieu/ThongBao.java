package com.lincoln.chitieu;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Icon;

import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/** Thông báo do app gửi cho bạn. */
final class ThongBao {
    static final String THE_THU = "THU", THE_HOI = "HOI", THE_BAO = "BAO";
    private static final String KENH_HOI = "hoi_nhom", KENH_BAO = "canh_bao";

    private ThongBao() {
    }

    private static NotificationManager quanLy(Context c) {
        NotificationManager m = c.getSystemService(NotificationManager.class);
        m.createNotificationChannel(new NotificationChannel(KENH_HOI, "Hỏi khoản chi", NotificationManager.IMPORTANCE_DEFAULT));
        m.createNotificationChannel(new NotificationChannel(KENH_BAO, "Cảnh báo mất dữ liệu", NotificationManager.IMPORTANCE_HIGH));
        return m;
    }

    /** false nếu bạn đã tắt thông báo của app hoặc tắt riêng một trong hai kênh. */
    static boolean guiDuoc(Context c) {
        NotificationManager m = quanLy(c);
        return m.areNotificationsEnabled() && m.getNotificationChannel(KENH_HOI).getImportance() != NotificationManager.IMPORTANCE_NONE
                && m.getNotificationChannel(KENH_BAO).getImportance() != NotificationManager.IMPORTANCE_NONE;
    }

    private static PendingIntent moApp(Context c) {
        Intent i = new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return PendingIntent.getActivity(c, 0, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    private static Notification.Builder tao(Context c, String kenh, String tieuDe, String than) {
        return new Notification.Builder(c, kenh).setSmallIcon(R.drawable.ic_vi).setContentTitle(tieuDe).setContentText(than)
                .setStyle(new Notification.BigTextStyle().bigText(than)).setContentIntent(moApp(c)).setAutoCancel(true)
                .setVisibility(Notification.VISIBILITY_PRIVATE);
    }

    static String tien(long v) {
        return NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN")).format(v) + "đ";
    }

    /** "150.000đ là khoản gì?" kèm 3 nút nhóm hay dùng. */
    static void hoi(Context c, GiaoDich g, List<String[]> nhom) {
        boolean hoiNhom = GiaoDich.CHUA_NHOM.equals(g.lyDo) || GiaoDich.MAU_MOMO.equals(g.lyDo);
        String tieuDe = hoiNhom ? tien(g.soTien) + " là khoản gì?" : tien(g.soTien) + " cần bạn xem lại";
        Notification.Builder b = tao(c, KENH_HOI, tieuDe, g.noiDung);
        if (hoiNhom) {
            int i = 0;
            for (String[] n : nhom) {
                Intent it = new Intent(c, NutReceiver.class).putExtra("id", g.id).putExtra("nhom", n[0]);
                PendingIntent p = PendingIntent.getBroadcast(c, (int) (g.id * 4 + i++), it,
                        PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
                b.addAction(new Notification.Action.Builder((Icon) null, n[1], p).build());
            }
        }
        quanLy(c).notify(THE_HOI, (int) g.id, b.build());
    }

    static void tatHoi(Context c, long id) {
        quanLy(c).cancel(THE_HOI, (int) id);
    }

    static void baoDong(Context c, String tieuDe, String than) {
        quanLy(c).notify(THE_BAO, 1, tao(c, KENH_BAO, tieuDe, than).build());
    }

    /** Gửi một thông báo giả để thử cả đường ống mà không cần chuyển tiền. */
    static void guiThu(Context c) {
        String gio = LocalDateTime.now(DocThongBao.GIO_VN).format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss"));
        quanLy(c).notify(THE_THU, 2, tao(c, KENH_HOI, "Thử đọc thông báo",
                "Số dư TK VCB -15,000 VND lúc " + gio + ". Ref THU cafe").setTimeoutAfter(15_000).build());
    }
}
