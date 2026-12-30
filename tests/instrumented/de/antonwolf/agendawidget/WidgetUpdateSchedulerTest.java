package de.antonwolf.agendawidget;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.job.JobInfo;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.net.Uri;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class WidgetUpdateSchedulerTest {
	@Test
	public void immediateRefreshTargetsWidgetJobService() {
		Context context = InstrumentationRegistry.getInstrumentation()
				.getTargetContext();

		JobInfo job = WidgetUpdateScheduler.createJob(context,
				WidgetUpdateScheduler.JOB_REFRESH, 0, false);

		assertEquals(WidgetService.class.getName(), job.getService()
				.getClassName());
		assertEquals(0, job.getMinLatencyMillis());
		assertEquals(0, job.getTriggerContentUris() == null ? 0
				: job.getTriggerContentUris().length);
	}

	@Test
	public void calendarChangeJobWatchesCalendarProvider() {
		Context context = InstrumentationRegistry.getInstrumentation()
				.getTargetContext();

		JobInfo job = WidgetUpdateScheduler.createJob(context,
				WidgetUpdateScheduler.JOB_CALENDAR_CHANGES, 0, true);

		assertNotNull(job.getTriggerContentUris());
		assertEquals(1, job.getTriggerContentUris().length);
		assertEquals(Uri.parse("content://com.android.calendar"),
				job.getTriggerContentUris()[0].getUri());
		assertTrue(job.getTriggerContentMaxDelay() >= job
				.getTriggerContentUpdateDelay());
	}

	@Test
	public void clockAndBootReceiverIsPrivateAndDeclared() throws Exception {
		Context context = InstrumentationRegistry.getInstrumentation()
				.getTargetContext();

		ActivityInfo receiver = context.getPackageManager().getReceiverInfo(
				new ComponentName(context, WidgetRefreshReceiver.class),
				PackageManager.GET_META_DATA);

		assertNotNull(receiver);
		assertFalse(receiver.exported);
	}
}
