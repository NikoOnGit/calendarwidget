package de.antonwolf.agendawidget;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeFalse;

import android.content.Context;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class WidgetInfoTest {
	@Test
	public void deleteWithoutCalendarPermissionPreservesOtherWidgets() {
		Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
		assumeFalse(WidgetBase.hasCalendarPermission(context));
		SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
		int deletedId = 1900000001;
		String deletedLines = deletedId + "lines";
		String deletedCalendar = deletedId + "calendar42";
		String deletedHolidayCalendar = deletedId + "holidayCalendar42";
		String deletedHolidayColor = deletedId + "holidayColor";
		String otherCalendar = "1900000002calendar42";
		String otherHolidayCalendar = "1900000002holidayCalendar42";
		String otherColor = "1900000002calendarColor";
		try {
			assertTrue(prefs.edit().putString(deletedLines, "7")
					.putBoolean(deletedCalendar, false)
					.putBoolean(deletedHolidayCalendar, true)
					.putString(deletedHolidayColor, "#8E24AA")
					.putBoolean(otherCalendar, false)
					.putBoolean(otherHolidayCalendar, true)
					.putBoolean(otherColor, true).commit());

			WidgetInfo.delete(context, deletedId);

			assertFalse(prefs.contains(deletedLines));
			assertFalse(prefs.contains(deletedCalendar));
			assertFalse(prefs.contains(deletedHolidayCalendar));
			assertFalse(prefs.contains(deletedHolidayColor));
			assertTrue(prefs.contains(otherCalendar));
			assertFalse(prefs.getBoolean(otherCalendar, true));
			assertTrue(prefs.getBoolean(otherHolidayCalendar, false));
			assertTrue(prefs.getBoolean(otherColor, false));
		} finally {
			prefs.edit().remove(deletedLines).remove(deletedCalendar)
					.remove(deletedHolidayCalendar).remove(deletedHolidayColor)
					.remove(otherCalendar).remove(otherHolidayCalendar)
					.remove(otherColor).commit();
		}
	}
}
