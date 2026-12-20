package com.daycountdown

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Runs at 7 am and 12 am, after reboot, app update or clock changes,
 * and whenever the notification is swiped away (it is simply posted again).
 */
class PhaseReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        CountdownScheduler.apply(context)
    }
}
