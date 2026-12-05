package pe.ecoscan.app.domain.preferences

import kotlinx.coroutines.flow.Flow

// Fecha del último aviso de hábitos mostrado (HU13 criterio 5), para no avisar más de una vez
// cada 3 días. Es un dato del dispositivo (se guarda con DataStore en la capa data), no del
// perfil del usuario: no se sincroniza con Firestore.
interface HabitAlertPreferences {
    val lastAlertAtMillis: Flow<Long?>

    suspend fun setLastAlertAtMillis(valueMillis: Long)
}
