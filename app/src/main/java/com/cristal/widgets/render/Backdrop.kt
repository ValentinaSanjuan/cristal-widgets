package com.cristal.widgets.render

import com.cristal.widgets.data.Background
import com.cristal.widgets.data.Prefs
import com.cristal.widgets.data.WidgetLook
import com.cristal.widgets.glass.Frame
import com.cristal.widgets.glass.GlassRenderer

/** Pinta el fondo de un widget: cristal o nada (totalmente transparente). */
fun drawBackdrop(f: Frame, prefs: Prefs, look: WidgetLook, sky: IntArray? = null) {
    if (look.background == Background.GLASS) {
        GlassRenderer.drawBackground(f, prefs.glassStyle(), sky)
    }
}
