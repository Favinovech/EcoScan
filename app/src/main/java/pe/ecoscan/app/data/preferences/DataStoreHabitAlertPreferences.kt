package pe.ecoscan.app.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.map
import pe.ecoscan.app.domain.preferences.HabitAlertPreferences
import javax.inject.Inject
import javax.inject.Singleton

private val Context.habitAlertPreferencesDataStore by preferencesDataStore(
    name = "habit_alert_preferences"
)

private val LAST_ALERT_AT_MILLIS_KEY = longPreferencesKey("last_alert_at_millis")

// La fecha del último aviso de hábitos (HU13, parte 4) es un dato del dispositivo, igual que
// el sonido/vibración de la HU09: se guarda con Preferences DataStore, no en Room, y no se
// sincroniza con Firestore.
@Singleton
class DataStoreHabitAlertPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) : HabitAlertPreferences {

    override val lastAlertAtMillis = context.habitAlertPreferencesDataStore.data
        .map { prefs -> prefs[LAST_ALERT_AT_MILLIS_KEY] }

    override suspend fun setLastAlertAtMillis(valueMillis: Long) {
        context.habitAlertPreferencesDataStore.edit { prefs -> prefs[LAST_ALERT_AT_MILLIS_KEY] = valueMillis }
    }
}
