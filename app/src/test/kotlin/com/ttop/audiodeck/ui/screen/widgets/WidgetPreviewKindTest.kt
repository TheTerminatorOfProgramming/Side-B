package com.ttop.audiodeck.ui.screen.widgets

import com.ttop.audiodeck.core.appwidgets.config.WidgetAction
import com.ttop.audiodeck.core.appwidgets.widget.CardWidget
import com.ttop.audiodeck.core.appwidgets.widget.CircleWidget
import com.ttop.audiodeck.core.appwidgets.widget.CookieWidget
import com.ttop.audiodeck.core.appwidgets.widget.GridWidget
import com.ttop.audiodeck.core.appwidgets.widget.LibraryWidget
import com.ttop.audiodeck.core.appwidgets.widget.TracklistWidget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetPreviewKindTest {

    @Test
    fun resolveWidgetPreviewKind_mapsEveryWidgetSubclass() {
        assertEquals(WidgetPreviewKind.Card, resolveWidgetPreviewKind(CardWidget()))
        assertEquals(WidgetPreviewKind.Grid, resolveWidgetPreviewKind(GridWidget()))
        assertEquals(WidgetPreviewKind.Circle, resolveWidgetPreviewKind(CircleWidget()))
        assertEquals(WidgetPreviewKind.Cookie, resolveWidgetPreviewKind(CookieWidget()))
        assertEquals(WidgetPreviewKind.Library, resolveWidgetPreviewKind(LibraryWidget()))
        assertEquals(WidgetPreviewKind.Tracklist, resolveWidgetPreviewKind(TracklistWidget()))
    }

    @Test
    fun widgetActionPreviewIconRes_providesIconForAllActionsExceptNone() {
        assertNull(WidgetAction.None.previewIconRes())
        WidgetAction.entries
            .filter { it != WidgetAction.None }
            .forEach { action ->
                assertNotNull("Expected icon resource for $action", action.previewIconRes())
            }
    }

    @Test
    fun widgetPreviewBackdrop_definesContrastAndGradients() {
        assertEquals(4, WidgetPreviewBackdrop.entries.size)
        assertTrue(WidgetPreviewBackdrop.Light.isLightBackdrop)
        assertFalse(WidgetPreviewBackdrop.Dark.isLightBackdrop)
        assertFalse(WidgetPreviewBackdrop.Sunset.isLightBackdrop)
        assertFalse(WidgetPreviewBackdrop.Ocean.isLightBackdrop)
        WidgetPreviewBackdrop.entries.forEach { backdrop ->
            assertTrue("Backdrop $backdrop should define a multi-stop gradient", backdrop.gradientColors.size >= 2)
        }
    }
}
