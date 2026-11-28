package com.mistysteps.app.ui

import com.mistysteps.app.map.Fix
import com.mistysteps.app.map.LocateRules
import com.mistysteps.app.map.LocateStatus
import com.mistysteps.app.resources.Res
import com.mistysteps.app.resources.locate_improving
import com.mistysteps.app.resources.locate_improving_unknown
import com.mistysteps.app.resources.locate_looking
import com.mistysteps.app.resources.locate_not_found
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString

/**
 * What the iPhone shows for a locate tap, from the same rules as Android ([LocateRules]): a [message] for the slot at the
 * bottom (null: nothing), [busy] while the button shows a spinner, [notFound] when it gave up, and [fly] when the camera should
 * go to the newest fix now (the caller decides what counts as fresh by the [fixTimeMs] it passes).
 */
class LocateUi(val message: String?, val busy: Boolean, val notFound: Boolean, val fly: Boolean)

/** [accuracyM] is negative when unknown (Core Location's own convention). Times are milliseconds since 1970. */
fun locateUi(hasFix: Boolean, fixTimeMs: Long, accuracyM: Float, nowMs: Long, tappedAtMs: Long, flown: Boolean): LocateUi {
    val fix = if (hasFix) Fix(0.0, 0.0, null, null, if (accuracyM >= 0f) accuracyM else null, fixTimeMs) else null
    val status = LocateRules.status(fix, nowMs, tappedAtMs)
    val message = when (status) {
        LocateStatus.Looking -> runBlocking { getString(Res.string.locate_looking) }
        is LocateStatus.Improving -> runBlocking {
            val meters = status.accuracyM
            if (meters != null) getString(Res.string.locate_improving, meters) else getString(Res.string.locate_improving_unknown)
        }
        LocateStatus.NotFound -> runBlocking { getString(Res.string.locate_not_found) }
        LocateStatus.Idle, is LocateStatus.Approximate -> null
    }
    return LocateUi(
        message = message,
        busy = status == LocateStatus.Looking || status is LocateStatus.Improving,
        notFound = status == LocateStatus.NotFound,
        fly = LocateRules.shouldFly(fix, nowMs, tappedAtMs, flown),
    )
}
