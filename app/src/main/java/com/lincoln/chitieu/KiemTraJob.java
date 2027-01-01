package com.lincoln.chitieu;

import android.app.NotificationManager;
import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.service.notification.NotificationListenerService;

/** Mỗi ngày kiểm tra một lần xem việc đọc thông báo còn hoạt động không. */
public final class KiemTraJob extends JobService {
    private static final int MA = 7;
    private static final long NGAY = 86_400_000L;

    static void henLich(Context c) {
        JobScheduler js = c.getSystemService(JobScheduler.class);
        if (js.getPendingJob(MA) != null) return;
        js.schedule(new JobInfo.Builder(MA, new ComponentName(c, KiemTraJob.class)).setPeriodic(NGAY).setPersisted(true).build());
    }

    static boolean coQuyen(Context c) {
        return c.getSystemService(NotificationManager.class)
                .isNotificationListenerAccessGranted(new ComponentName(c, DocThongBaoService.class));
    }

    @Override
    public boolean onStartJob(JobParameters p) {
        KhoSqlite kho = KhoSqlite.lay(this);
        long cuoi = kho.lanCuoi();
        int soNgay = kho.cauHinh().optInt("soNgayBao", 5);
        if (!coQuyen(this)) {
            // Vừa cài, chưa cấp quyền lần nào thì màn hình chính đã hướng dẫn, không cần báo động
            if (kho.giaTri("tung_co_quyen", "").isEmpty()) return false;
            ThongBao.baoDong(this, "App không còn đọc được thông báo", "Quyền đọc thông báo đã tắt. Chạm để bật lại.");
        } else {
            if (!DocThongBaoService.dangKetNoi) {
                NotificationListenerService.requestRebind(new ComponentName(this, DocThongBaoService.class));
            }
            if (cuoi > 0 && soNgay > 0 && System.currentTimeMillis() - cuoi > soNgay * NGAY) {
                ThongBao.baoDong(this, "Đã " + soNgay + " ngày không có giao dịch mới",
                        "Nếu bạn vẫn chi tiêu qua ngân hàng hoặc MoMo, hãy mở app kiểm tra.");
            }
        }
        return false;
    }

    @Override
    public boolean onStopJob(JobParameters p) {
        return false;
    }
}
