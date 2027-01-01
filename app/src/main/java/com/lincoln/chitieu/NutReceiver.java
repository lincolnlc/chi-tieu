package com.lincoln.chitieu;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import org.json.JSONException;

/** Bạn chạm một nhóm ngay trên thông báo. */
public final class NutReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        long id = i.getLongExtra("id", 0);
        String nhom = i.getStringExtra("nhom");
        KhoSqlite kho = KhoSqlite.lay(c);
        if (nhom != null) {
            try {
                kho.tronVen(() -> BoMay.chonNhom(kho, id, nhom));
            } catch (JSONException e) {
                throw new IllegalStateException(e);
            }
        }
        ThongBao.tatHoi(c, id);
        MainActivity.taiLai();
    }
}
