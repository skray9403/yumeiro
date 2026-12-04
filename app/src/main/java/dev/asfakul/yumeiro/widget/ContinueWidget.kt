/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 * Do not remove or alter this notice.
 */
package dev.asfakul.yumeiro.widget

import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent

class ContinueWidget : AppWidgetProvider() {
    companion object {
        fun refresh(context: Context) {}
        fun itemFrom(intent: Intent?): Any? = null
    }
}

object TitleNav {
    fun open(item: Any) {}
}
