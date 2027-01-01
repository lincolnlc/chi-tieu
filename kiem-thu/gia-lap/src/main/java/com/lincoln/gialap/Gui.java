package com.lincoln.gialap;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Gửi một thông báo mẫu theo lệnh adb. Chỉ dùng trên máy ảo. */
public class Gui extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        NotificationManager m = c.getSystemService(NotificationManager.class);
        m.createNotificationChannel(new NotificationChannel("k", "Thử", NotificationManager.IMPORTANCE_DEFAULT));
        String nd = i.getStringExtra("nd");
        m.notify(i.getIntExtra("id", 1), new Notification.Builder(c, "k").setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(i.getStringExtra("td")).setContentText(nd)
                .setStyle(new Notification.BigTextStyle().bigText(nd)).build());
    }
}
