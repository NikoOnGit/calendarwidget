package de.antonwolf.agendawidget;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.util.Log;

final class WidgetUpdateScheduler {
	static final int JOB_REFRESH = 1;
	static final int JOB_CALENDAR_CHANGES = 2;
	static final int JOB_EVENT_TIME = 3;

	private static final String TAG = "AgendaWidget";
	private static final long CONTENT_UPDATE_DELAY_MILLIS = 30 * 1000L;
	private static final long CONTENT_MAX_DELAY_MILLIS = 5 * 60 * 1000L;

	private WidgetUpdateScheduler() {
	}

	static void requestRefresh(Context context) {
		cancelLegacyAlarms(context);
		schedule(context, createJob(context, JOB_REFRESH, 0, false));
	}

	static void cancelLegacyAlarms(Context context, int[] widgetIds) {
		AlarmManager alarms = (AlarmManager) context
				.getSystemService(Context.ALARM_SERVICE);
		if (alarms == null)
			return;
		for (int widgetId : widgetIds) {
			Intent intent = new Intent("update", Uri.parse("widget://"
					+ widgetId), context, WidgetService.class);
			PendingIntent pending = PendingIntent.getService(context, 0,
					intent, PendingIntent.FLAG_IMMUTABLE
							| PendingIntent.FLAG_NO_CREATE);
			if (pending != null) {
				alarms.cancel(pending);
				pending.cancel();
			}
		}
	}

	static void scheduleCalendarChangeMonitoring(Context context) {
		schedule(context, createJob(context, JOB_CALENDAR_CHANGES, 0, true));
	}

	static void scheduleNextEventRefresh(Context context, long updateAtMillis) {
		if (updateAtMillis <= 0) {
			cancel(context, JOB_EVENT_TIME);
			return;
		}
		long delay = Math.max(0, updateAtMillis - System.currentTimeMillis());
		schedule(context, createJob(context, JOB_EVENT_TIME, delay, false));
	}

	static void cancelBackgroundRefreshes(Context context) {
		cancel(context, JOB_CALENDAR_CHANGES);
		cancel(context, JOB_EVENT_TIME);
	}

	static void cancelIfNoWidgets(Context context) {
		AppWidgetManager manager = AppWidgetManager.getInstance(context);
		for (AppWidgetProviderInfo provider : manager.getInstalledProviders()) {
			if (context.getPackageName().equals(
					provider.provider.getPackageName())
					&& manager.getAppWidgetIds(provider.provider).length > 0)
				return;
		}
		JobScheduler scheduler = (JobScheduler) context
				.getSystemService(Context.JOB_SCHEDULER_SERVICE);
		if (scheduler != null)
			scheduler.cancelAll();
	}

	static JobInfo createJob(Context context, int jobId, long minimumLatency,
			boolean watchCalendarChanges) {
		JobInfo.Builder builder = new JobInfo.Builder(jobId, new ComponentName(
				context, WidgetService.class));
		if (minimumLatency > 0 || !watchCalendarChanges)
			builder.setMinimumLatency(minimumLatency);
		if (watchCalendarChanges) {
			builder.addTriggerContentUri(new JobInfo.TriggerContentUri(
					Uri.parse("content://com.android.calendar"),
					JobInfo.TriggerContentUri.FLAG_NOTIFY_FOR_DESCENDANTS));
			builder.setTriggerContentUpdateDelay(CONTENT_UPDATE_DELAY_MILLIS);
			builder.setTriggerContentMaxDelay(CONTENT_MAX_DELAY_MILLIS);
		}
		return builder.build();
	}

	private static void cancelLegacyAlarms(Context context) {
		AppWidgetManager manager = AppWidgetManager.getInstance(context);
		for (AppWidgetProviderInfo provider : manager.getInstalledProviders()) {
			if (!context.getPackageName().equals(
					provider.provider.getPackageName()))
				continue;
			cancelLegacyAlarms(context,
					manager.getAppWidgetIds(provider.provider));
		}
	}

	private static void schedule(Context context, JobInfo job) {
		JobScheduler scheduler = (JobScheduler) context
				.getSystemService(Context.JOB_SCHEDULER_SERVICE);
		if (scheduler == null || scheduler.schedule(job) != JobScheduler.RESULT_SUCCESS)
			Log.e(TAG, "Unable to schedule widget job " + job.getId());
	}

	private static void cancel(Context context, int jobId) {
		JobScheduler scheduler = (JobScheduler) context
				.getSystemService(Context.JOB_SCHEDULER_SERVICE);
		if (scheduler != null)
			scheduler.cancel(jobId);
	}
}
