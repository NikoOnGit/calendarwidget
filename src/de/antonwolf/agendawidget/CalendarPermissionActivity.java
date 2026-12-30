package de.antonwolf.agendawidget;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;

public final class CalendarPermissionActivity extends Activity {
	private static final int REQUEST_CALENDAR = 1;
	private static final String STATE_REQUESTING = "requesting";
	private static final String STATE_SETTINGS = "settings";
	private int widgetId;
	private boolean requestingPermission;
	private boolean openingSettings;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		if (savedInstanceState != null) {
			requestingPermission = savedInstanceState.getBoolean(STATE_REQUESTING);
			openingSettings = savedInstanceState.getBoolean(STATE_SETTINGS);
		}
		widgetId = getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,
				AppWidgetManager.INVALID_APPWIDGET_ID);
		if (AppWidgetManager.getInstance(this).getAppWidgetInfo(widgetId) == null) {
			finish();
			return;
		}
		if (!WidgetBase.hasCalendarPermission(this) && !requestingPermission
				&& !openingSettings)
			showPermissionDialog(false);
	}

	@Override
	protected void onSaveInstanceState(Bundle state) {
		state.putBoolean(STATE_REQUESTING, requestingPermission);
		state.putBoolean(STATE_SETTINGS, openingSettings);
		super.onSaveInstanceState(state);
	}

	@Override
	protected void onResume() {
		super.onResume();
		if (!isFinishing() && WidgetBase.hasCalendarPermission(this))
			refreshAndFinish();
		else if (!isFinishing() && openingSettings) {
			openingSettings = false;
			showPermissionDialog(true);
		}
	}

	@Override
	public void onRequestPermissionsResult(int requestCode, String[] permissions,
			int[] grantResults) {
		super.onRequestPermissionsResult(requestCode, permissions, grantResults);
		if (requestCode != REQUEST_CALENDAR)
			return;
		requestingPermission = false;
		if (grantResults.length > 0
				&& grantResults[0] == PackageManager.PERMISSION_GRANTED)
			refreshAndFinish();
		else
			showPermissionDialog(true);
	}

	private void showPermissionDialog(boolean denied) {
		new AlertDialog.Builder(this)
				.setTitle(R.string.calendar_permission_title)
				.setMessage(denied ? R.string.calendar_permission_denied
						: R.string.calendar_permission_explanation)
				.setPositiveButton(R.string.calendar_permission_allow,
						(dialog, which) -> {
							requestingPermission = true;
							requestPermissions(new String[] { Manifest.permission.READ_CALENDAR },
									REQUEST_CALENDAR);
						})
				.setNeutralButton(R.string.calendar_permission_settings,
						(dialog, which) -> {
							openingSettings = true;
							startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
									Uri.fromParts("package", getPackageName(), null)));
						})
				.setNegativeButton(R.string.calendar_permission_not_now,
						(dialog, which) -> finish())
				.setOnCancelListener(dialog -> finish())
				.show();
	}

	private void refreshAndFinish() {
		if (isFinishing())
			return;
		AppWidgetManager manager = AppWidgetManager.getInstance(this);
		for (AppWidgetProviderInfo provider : manager.getInstalledProviders()) {
			if (!getPackageName().equals(provider.provider.getPackageName()))
				continue;
			for (int id : manager.getAppWidgetIds(provider.provider)) {
				Intent intent = new Intent("update", Uri.parse("widget://" + id),
						this, WidgetService.class);
				startService(intent);
			}
		}
		finish();
	}
}
