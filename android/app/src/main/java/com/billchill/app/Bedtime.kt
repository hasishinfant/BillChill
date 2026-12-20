package com.billchill.app

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.billchill.core.Calculator
import com.billchill.core.Constraints
import com.billchill.core.PlanResult
import com.billchill.core.PlanWords
import com.billchill.core.clock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.roundToInt

/**
 * The bedtime nudge: 15 minutes before bedtime the phone shows tonight's plan with an Apply button,
 * so the family does not have to open the app. Everything is computed on the phone.
 */
object Bedtime {
    private const val CHANNEL = "bedtime"
    const val SHOW = "com.billchill.app.SHOW_TONIGHT"
    const val APPLY = "com.billchill.app.APPLY_TONIGHT"
    private const val ID = 1

    /** Tonight's plan with no wishes: the coolest that stays under, else the smallest change, else the least overrun. */
    fun tonight(): PlanResult {
        val m = AppModel; val s = m.status(); val c = Constraints()
        return Calculator.searchPlans(s, m.curve, m.ratedWatts, m.bedtime, c).firstOrNull()
            ?: Calculator.closestFreePlan(s, m.curve, m.ratedWatts, m.bedtime, c)
            ?: Calculator.leastOverrun(s, m.curve, m.ratedWatts, m.bedtime, c)
    }

    fun schedule(ctx: Context) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val pi = broadcast(ctx, SHOW)
        am.cancel(pi)
        if (!AppModel.bedtimeNudge) return
        val at = (AppModel.bedtime - 15 + 1440) % 1440
        var day = LocalDate.now()
        if (LocalTime.now().toSecondOfDay() / 60 >= at) day = day.plusDays(1)
        val millis = day.atTime(at / 60, at % 60).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        // shortcut: an inexact alarm, so it may come a few minutes late when the phone is idle; fine for a nudge, needs no exact-alarm permission.
        am.set(AlarmManager.RTC_WAKEUP, millis, pi)
    }

    fun show(ctx: Context) {
        val r = tonight()
        val words = PlanWords.say(r.plan, AppModel.limitUnits.roundToInt(), PlanWords.Lang.EN)
        val title = "Tonight: ${r.plan.setpointC}°C" + (if (r.plan.sleepRamp) ", sleep mode" else "") + ", off ${clock(r.plan.offMinutes)}"
        val body = if (r.marginUnits >= 0) "$words The usual night would end the cycle at ${AppModel.projection(AppModel.habit).roundToInt()}."
            else "No setting keeps you under tonight; this one goes over by the least (${(-r.marginUnits).roundToInt()} units)."
        post(ctx, title, body, withApply = true)
    }

    fun post(ctx: Context, title: String, body: String, withApply: Boolean) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Bedtime plan", NotificationManager.IMPORTANCE_HIGH))
        val open = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val b = android.app.Notification.Builder(ctx, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentTitle(title).setContentText(body)
            .setStyle(android.app.Notification.BigTextStyle().bigText(body))
            .setContentIntent(open).setAutoCancel(true)
        if (withApply) b.addAction(android.app.Notification.Action.Builder(null, "Apply to AC", broadcast(ctx, APPLY)).build())
        nm.notify(ID, b.build())
    }

    private fun broadcast(ctx: Context, action: String) = PendingIntent.getBroadcast(
        ctx, action.hashCode(), Intent(ctx, BedtimeReceiver::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}

class BedtimeReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (!AppModel.loaded) AppModel.load(ctx)
        when (intent.action) {
            Bedtime.SHOW -> { Bedtime.show(ctx); Bedtime.schedule(ctx) }
            Bedtime.APPLY -> {
                val done = goAsync()
                CoroutineScope(Dispatchers.Default).launch {
                    val r = Bedtime.tonight()
                    AppModel.ac.apply(r.plan); AppModel.lastPlan = r; AppModel.save(ctx)
                    Bedtime.post(ctx, "Applied: ${r.plan.setpointC}°C, off ${clock(r.plan.offMinutes)}",
                        "Sent to the ${AppModel.ac.name}. The cycle ends near ${r.projectedUnits.roundToInt()} of ${AppModel.limitUnits.roundToInt()} units.", withApply = false)
                    done.finish()
                }
            }
            Intent.ACTION_BOOT_COMPLETED -> Bedtime.schedule(ctx)
        }
    }
}
