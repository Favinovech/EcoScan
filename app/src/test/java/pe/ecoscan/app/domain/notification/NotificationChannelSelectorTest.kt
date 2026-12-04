package pe.ecoscan.app.domain.notification

import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationChannelSelectorTest {

    @Test
    fun `sonido y vibracion activos devuelve el canal con ambos`() {
        val channelId = selectNotificationChannelId(soundEnabled = true, vibrationEnabled = true)

        assertEquals(NotificationChannelIds.SOUND_AND_VIBRATION, channelId)
    }

    @Test
    fun `solo vibracion activa devuelve el canal de solo vibracion`() {
        val channelId = selectNotificationChannelId(soundEnabled = false, vibrationEnabled = true)

        assertEquals(NotificationChannelIds.VIBRATION_ONLY, channelId)
    }

    @Test
    fun `solo sonido activo devuelve el canal de solo sonido`() {
        val channelId = selectNotificationChannelId(soundEnabled = true, vibrationEnabled = false)

        assertEquals(NotificationChannelIds.SOUND_ONLY, channelId)
    }

    @Test
    fun `ninguno activo devuelve el canal silencioso`() {
        val channelId = selectNotificationChannelId(soundEnabled = false, vibrationEnabled = false)

        assertEquals(NotificationChannelIds.SILENT, channelId)
    }

    // ---- Canal de hábitos (HU13 criterio 5) ----

    @Test
    fun `habitos con sonido y vibracion activos devuelve el canal de habitos con ambos`() {
        val channelId = selectHabitAlertChannelId(soundEnabled = true, vibrationEnabled = true)

        assertEquals(NotificationChannelIds.HABITS_SOUND_AND_VIBRATION, channelId)
    }

    @Test
    fun `habitos con solo vibracion activa devuelve el canal de habitos de solo vibracion`() {
        val channelId = selectHabitAlertChannelId(soundEnabled = false, vibrationEnabled = true)

        assertEquals(NotificationChannelIds.HABITS_VIBRATION_ONLY, channelId)
    }

    @Test
    fun `habitos con solo sonido activo devuelve el canal de habitos de solo sonido`() {
        val channelId = selectHabitAlertChannelId(soundEnabled = true, vibrationEnabled = false)

        assertEquals(NotificationChannelIds.HABITS_SOUND_ONLY, channelId)
    }

    @Test
    fun `habitos con ninguno activo devuelve el canal de habitos silencioso`() {
        val channelId = selectHabitAlertChannelId(soundEnabled = false, vibrationEnabled = false)

        assertEquals(NotificationChannelIds.HABITS_SILENT, channelId)
    }
}
