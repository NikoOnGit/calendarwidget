package de.antonwolf.agendawidget;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public final class WidgetRefreshReceiver extends BroadcastReceiver {
	@Override
	public void onReceive(Context context, Intent intent) {
		if (intent == null)
			return;
		String action = intent.getAction();
		if (Intent.ACTION_BOOT_COMPLETED.equals(action)
				|| Intent.ACTION_DATE_CHANGED.equals(action)
				|| Intent.ACTION_TIME_CHANGED.equals(action)
				|| Intent.ACTION_TIMEZONE_CHANGED.equals(action))
			WidgetUpdateScheduler.requestRefresh(context);
	}
}
