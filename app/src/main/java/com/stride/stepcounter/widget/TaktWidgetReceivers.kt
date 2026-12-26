package com.stride.stepcounter.widget

import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

/**
 * Three distinct entries in the Android / HyperOS widget picker so users can add
 * Small (2×1), Medium (2×2), or Large (4×2) directly — while every placed widget
 * remains resizable and adapts automatically through [TaktStepWidget]'s SizeMode.Responsive.
 */
class TaktSmallWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TaktStepWidget()
}

class TaktMediumWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TaktStepWidget()
}

class TaktLargeWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TaktStepWidget()
}
