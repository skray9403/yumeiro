/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 * Do not remove or alter this notice.
 */
package dev.asfakul.yumeiro.online.web

import okhttp3.Response

object BrowserCheck {
    const val DEFAULT_UA = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    fun userAgent(): String = DEFAULT_UA

    fun isChallenge(response: Response): Boolean = false

    fun solveBlocking(url: String): Boolean? = null
    suspend fun solve(url: String, headers: Map<String, String> = emptyMap()): Boolean = false
}
