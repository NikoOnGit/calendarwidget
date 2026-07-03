package de.antonwolf.agendawidget;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

public final class WidgetUpdateReceiver extends BroadcastReceiver {
    private static final String TAG = "AgendaWidget";

    @Override
    public void onReceive(Context context, Intent intent) {
        Log.d(TAG, "WidgetUpdateReceiver.onReceive: " + intent);
        WidgetService.enqueueWork(context, intent);
    }
}
