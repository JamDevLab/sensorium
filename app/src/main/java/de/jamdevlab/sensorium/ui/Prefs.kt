package de.jamdevlab.sensorium.ui

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit

fun Context.prefs(): SharedPreferences = getSharedPreferences("sensorium", Context.MODE_PRIVATE)

/** Like remember { mutableStateOf() }, but every change is stored. Supports String, Int, Long, Float and Boolean. */
@Composable
fun <T : Any> rememberPref(key: String, default: T): MutableState<T> {
    val prefs = LocalContext.current.prefs()
    return remember(key) { PrefState(prefs, key, default) }
}

private class PrefState<T : Any>(private val prefs: SharedPreferences, private val key: String, default: T) : MutableState<T> {
    @Suppress("UNCHECKED_CAST")
    private val state = mutableStateOf((prefs.all[key] ?: default) as T)
    override var value: T
        get() = state.value
        set(v) {
            state.value = v
            prefs.edit {
                when (v) {
                    is String -> putString(key, v)
                    is Int -> putInt(key, v)
                    is Long -> putLong(key, v)
                    is Float -> putFloat(key, v)
                    is Boolean -> putBoolean(key, v)
                    else -> error("unsupported type")
                }
            }
        }
    override fun component1() = value
    override fun component2(): (T) -> Unit = { value = it }
}
