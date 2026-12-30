package de.antonwolf.agendawidget;

import static org.junit.Assert.assertEquals;

import android.database.MatrixCursor;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class WidgetServiceTest {
	@Test
	public void eventColorFallsBackWhenProviderLeavesItUnset() {
		MatrixCursor cursor = new MatrixCursor(new String[] { "eventColor" });
		try {
			cursor.addRow(new Object[] { null });
			cursor.moveToFirst();

			assertEquals(0xff336699,
					WidgetService.getEventColor(cursor, 0xff336699, false, 0));
		} finally {
			cursor.close();
		}
	}

	@Test
	public void eventSpecificColorOverridesCalendarColor() {
		MatrixCursor cursor = new MatrixCursor(new String[] { "eventColor" });
		try {
			cursor.addRow(new Object[] { 0xffcc8844 });
			cursor.moveToFirst();

			assertEquals(0xffcc8844,
					WidgetService.getEventColor(cursor, 0xff336699, false, 0));
		} finally {
			cursor.close();
		}
	}

	@Test
	public void eventColorFallsBackWhenProviderOmitsColumn() {
		MatrixCursor cursor = new MatrixCursor(new String[] { "title" });
		try {
			cursor.addRow(new Object[] { "Appointment" });
			cursor.moveToFirst();

			assertEquals(0xff336699,
					WidgetService.getEventColor(cursor, 0xff336699, false, 0));
		} finally {
			cursor.close();
		}
	}

	@Test
	public void holidayCalendarColorOverridesEventAndCalendarColors() {
		MatrixCursor cursor = new MatrixCursor(new String[] { "eventColor" });
		try {
			cursor.addRow(new Object[] { 0xffcc8844 });
			cursor.moveToFirst();

			assertEquals(0xff8e24aa, WidgetService.getEventColor(cursor,
					0xff336699, true, 0xff8e24aa));
		} finally {
			cursor.close();
		}
	}
}
