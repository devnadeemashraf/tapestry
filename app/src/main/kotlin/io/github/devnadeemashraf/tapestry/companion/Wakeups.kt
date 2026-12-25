package io.github.devnadeemashraf.tapestry.companion

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import io.github.devnadeemashraf.tapestry.TapestryApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

private const val HOUR = 60L * 60 * 1000

/** The home screen widget. Android wakes it a few times a day, which also catches a due warning. */
class KiteWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, widgets: AppWidgetManager, ids: IntArray) = refresh(context)

    override fun onAppWidgetOptionsChanged(context: Context, widgets: AppWidgetManager, id: Int, options: Bundle) = refresh(context)

    private fun refresh(context: Context) {
        val app = context.applicationContext as? TapestryApplication ?: return
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                app.wakeUp()
            } finally {
                pending?.finish()
            }
        }
    }
}

/** Looks at the balance every few hours, also after the phone restarts. Never goes online. */
class BalanceWatch : JobService() {
    private val scope = CoroutineScope(Dispatchers.Default)
    private var work: Job? = null

    override fun onStartJob(job: JobParameters): Boolean {
        val app = application as? TapestryApplication ?: return false
        work = scope.launch {
            app.wakeUp()
            jobFinished(job, false)
        }
        return true
    }

    override fun onStopJob(job: JobParameters): Boolean {
        work?.cancel()
        return false
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }

    companion object {
        private const val ID = 1
        private const val EVERY_HOURS = 4

        fun schedule(context: Context) {
            val jobs = context.getSystemService(JobScheduler::class.java) ?: return
            if (jobs.getPendingJob(ID) != null) return
            jobs.schedule(
                JobInfo.Builder(ID, ComponentName(context, BalanceWatch::class.java))
                    .setPeriodic(EVERY_HOURS * HOUR)
                    .setPersisted(true)
                    .build(),
            )
        }
    }
}
