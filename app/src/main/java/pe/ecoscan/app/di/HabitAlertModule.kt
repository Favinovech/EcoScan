package pe.ecoscan.app.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import pe.ecoscan.app.data.notification.VisualHabitAlertNotifier
import pe.ecoscan.app.data.preferences.DataStoreHabitAlertPreferences
import pe.ecoscan.app.domain.notification.HabitAlertNotifier
import pe.ecoscan.app.domain.preferences.HabitAlertPreferences
import javax.inject.Singleton

// HU13 criterio 5: alertas proactivas de hábitos. Módulo aparte de ReminderModule y
// NotificationModule para no mezclar sus bindings con los de la HU09.
@Module
@InstallIn(SingletonComponent::class)
abstract class HabitAlertModule {

    @Binds
    @Singleton
    abstract fun bindHabitAlertNotifier(impl: VisualHabitAlertNotifier): HabitAlertNotifier

    @Binds
    @Singleton
    abstract fun bindHabitAlertPreferences(impl: DataStoreHabitAlertPreferences): HabitAlertPreferences
}
