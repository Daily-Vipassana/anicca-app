@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package com.dalmia.anicca

import com.dalmia.anicca.domain.widgetJson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import platform.Foundation.NSFileManager
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.writeToFile

/**
 * Tells the home screen widget to read `widget.json` again. WidgetKit has no Kotlin binding, so Swift sets this
 * to `WidgetCenter.shared.reloadAllTimelines()` when the app starts.
 */
var reloadWidgets: () -> Unit = {}

private const val APP_GROUP = "group.com.dalmia.anicca"

/**
 * Keeps `widget.json` in the App Group in step while the app runs: sittings saved, edited or deleted, sittings
 * from another phone, Profile → Theme and the account's language. Signed out (also after account deletion) the file is deleted.
 */
fun keepWidgetInStep(
    container: AppContainer,
    scope: CoroutineScope,
) {
    val path =
        NSFileManager.defaultManager
            .containerURLForSecurityApplicationGroupIdentifier(APP_GROUP)
            ?.URLByAppendingPathComponent("widget.json")
            ?.path
    if (path == null) {
        println("IosWidget: no App Group $APP_GROUP, so the widget gets no file")
        return
    }
    scope.launch {
        combine(
            container.auth.user,
            container.sittings.sittings(),
            container.themeSettings.mode(),
            container.themeSettings.language(),
        ) { user, sittings, mode, language ->
            if (user == null) {
                NSFileManager.defaultManager.removeItemAtPath(path, null)
            } else {
                val json = widgetJson(sittings, container.clock.now(), container.clock.zone, mode, language)
                NSString
                    .create(string = json)
                    .writeToFile(path, atomically = true, encoding = NSUTF8StringEncoding, error = null)
            }
            reloadWidgets()
        }.collect {}
    }
}
