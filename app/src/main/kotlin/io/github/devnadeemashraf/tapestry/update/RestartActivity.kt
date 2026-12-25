package io.github.devnadeemashraf.tapestry.update

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Process
import io.github.devnadeemashraf.tapestry.MainActivity

/**
 * Restarts the app. It runs in a process of its own, so it survives stopping the app and can open it
 * again, this time with the new version.
 */
class RestartActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val old = intent.getIntExtra(PID, 0)
        if (old != 0 && old != Process.myPid()) Process.killProcess(old)
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                .putExtra(MainActivity.JUST_UPDATED, true),
        )
        finish()
        Runtime.getRuntime().exit(0)
    }

    companion object {
        private const val PID = "pid"

        fun restart(context: Context) = context.startActivity(
            Intent(context, RestartActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                .putExtra(PID, Process.myPid()),
        )
    }
}
