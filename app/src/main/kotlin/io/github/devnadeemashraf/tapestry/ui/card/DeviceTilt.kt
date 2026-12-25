package io.github.devnadeemashraf.tapestry.ui.card

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect

@Composable
fun rememberMotionAllowed(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember { Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f }
}

/** How far the phone leans from how it was first held, from -1 to 1 on each axis. */
@Composable
fun rememberDeviceTilt(enabled: Boolean): State<Offset> {
    val context = LocalContext.current
    val tilt = remember { mutableStateOf(Offset.Zero) }
    LifecycleResumeEffect(enabled) {
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = manager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
        val listener = object : SensorEventListener {
            var rest: Offset? = null
            override fun onSensorChanged(event: SensorEvent) {
                val lean = Offset(event.values[0], event.values[1]) / SensorManager.GRAVITY_EARTH
                // The resting pose drifts towards how the phone is held, so the card settles level.
                val base = rest?.let { it + (lean - it) * 0.01f } ?: lean
                rest = base
                val target = Offset((lean.x - base.x).coerceIn(-.5f, .5f) * 2, (lean.y - base.y).coerceIn(-.5f, .5f) * 2)
                tilt.value += (target - tilt.value) * 0.12f
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (enabled && sensor != null) manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        onPauseOrDispose { manager?.unregisterListener(listener) }
    }
    return tilt
}
