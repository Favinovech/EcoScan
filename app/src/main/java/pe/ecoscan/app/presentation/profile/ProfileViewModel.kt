package pe.ecoscan.app.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pe.ecoscan.app.core.common.DispatcherProvider
import pe.ecoscan.app.data.notification.NotificationPoster
import pe.ecoscan.app.data.reminder.ReminderScheduler
import pe.ecoscan.app.domain.model.User
import pe.ecoscan.app.domain.model.UserProfile
import pe.ecoscan.app.domain.notification.HabitAlertNotifier
import pe.ecoscan.app.domain.preferences.NotificationPreferences
import pe.ecoscan.app.domain.repository.AuthRepository
import pe.ecoscan.app.domain.usecase.DeleteAccountUseCase
import pe.ecoscan.app.domain.usecase.GetHabitAlertUseCase
import pe.ecoscan.app.domain.usecase.ObserveUserProfileUseCase
import pe.ecoscan.app.domain.usecase.RefreshUserProfileUseCase
import pe.ecoscan.app.domain.usecase.SaveUserProfileUseCase
import javax.inject.Inject

private const val TEST_NOTIFICATION_ID = 1002
private const val TEST_HABIT_ALERT_NOTIFICATION_ID = 1004

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val observeUserProfileUseCase: ObserveUserProfileUseCase,
    private val refreshUserProfileUseCase: RefreshUserProfileUseCase,
    private val saveUserProfileUseCase: SaveUserProfileUseCase,
    private val deleteAccountUseCase: DeleteAccountUseCase,
    private val dispatcherProvider: DispatcherProvider,
    private val reminderScheduler: ReminderScheduler,
    private val notificationPreferences: NotificationPreferences,
    private val notificationPoster: NotificationPoster,
    private val getHabitAlertUseCase: GetHabitAlertUseCase,
    private val habitAlertNotifier: HabitAlertNotifier
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private var currentUser: User? = null

    // Último perfil conocido (Room). Sirve para saber si el formulario tiene cambios.
    private var baseline: UserProfile? = null

    init {
        observeProfile()
        observeNotificationPreferences()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeProfile() {
        authRepository.currentUser
            .filterNotNull()
            .distinctUntilChanged()
            .onEach { user ->
                currentUser = user
                _uiState.update { it.copy(email = user.email, isLoading = true) }
                refreshInBackground(user)
            }
            .flatMapLatest { user -> observeUserProfileUseCase(user.uid) }
            .onEach { profile -> onProfileEmitted(profile) }
            .catch { error ->
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = error.message ?: "Error al cargar el perfil")
                }
            }
            .launchIn(viewModelScope)
    }

    // Intenta traer la versión de Firestore. Si no hay red no pasa nada: se muestra lo cacheado.
    private fun refreshInBackground(user: User) {
        viewModelScope.launch(dispatcherProvider.main) {
            refreshUserProfileUseCase(user)
        }
    }

    private fun onProfileEmitted(profile: UserProfile?) {
        baseline = profile
        _uiState.update { state ->
            when {
                profile == null -> state.copy(isLoading = false)
                // Si el usuario está editando, no le pisamos lo que escribió.
                state.hasUnsavedChanges -> state.copy(isLoading = false, isSynced = profile.isSynced)
                else -> state.applyProfile(profile).copy(isLoading = false)
            }
        }
    }

    fun onDisplayNameChange(value: String) {
        _uiState.update {
            it.copy(displayName = value.take(UserProfile.MAX_NAME_LENGTH)).withDirtyFlag()
        }
    }

    fun onDistrictChange(value: String) {
        _uiState.update {
            it.copy(district = value.take(UserProfile.MAX_DISTRICT_LENGTH)).withDirtyFlag()
        }
    }

    fun onNotificationsChange(enabled: Boolean) {
        _uiState.update { it.copy(notificationsEnabled = enabled).withDirtyFlag() }
    }

    // Sonido y vibración (HU09, parte 2): se guardan al toque, no con "Guardar cambios", porque
    // viven en DataStore y no en el perfil (Room/Firestore).
    private fun observeNotificationPreferences() {
        combine(
            notificationPreferences.soundEnabled,
            notificationPreferences.vibrationEnabled
        ) { sound, vibration -> sound to vibration }
            .onEach { (sound, vibration) ->
                _uiState.update { it.copy(soundEnabled = sound, vibrationEnabled = vibration) }
            }
            .launchIn(viewModelScope)
    }

    fun onSoundChange(enabled: Boolean) {
        viewModelScope.launch(dispatcherProvider.main) {
            notificationPreferences.setSoundEnabled(enabled)
        }
    }

    fun onVibrationChange(enabled: Boolean) {
        viewModelScope.launch(dispatcherProvider.main) {
            notificationPreferences.setVibrationEnabled(enabled)
        }
    }

    fun onWeeklyGoalChange(goalKg: Int) {
        val clamped = goalKg.coerceIn(
            UserProfile.MIN_WEEKLY_GOAL_KG,
            UserProfile.MAX_WEEKLY_GOAL_KG
        )
        _uiState.update { it.copy(weeklyGoalKg = clamped).withDirtyFlag() }
    }

    fun onPhotoSelected(uri: String) {
        _uiState.update { it.copy(pendingPhotoUri = uri).withDirtyFlag() }
    }

    fun saveProfile() {
        val user = currentUser ?: return
        val state = _uiState.value
        if (state.isSaving) return

        viewModelScope.launch(dispatcherProvider.main) {
            _uiState.update { it.copy(isSaving = true, errorMessage = null, infoMessage = null) }
            val draft = UserProfile(
                uid = user.uid,
                email = user.email,
                displayName = state.displayName,
                district = state.district,
                photoUrl = state.photoUrl,
                notificationsEnabled = state.notificationsEnabled,
                weeklyGoalKg = state.weeklyGoalKg
            )
            saveUserProfileUseCase(draft, state.pendingPhotoUri)
                .onSuccess { saved ->
                    baseline = saved
                    _uiState.update { current ->
                        // Si la foto no se pudo subir (sin conexión) se conserva para reintentar.
                        val keepPhoto = current.pendingPhotoUri != null && !saved.isSynced
                        current.applyProfile(saved).copy(
                            isSaving = false,
                            pendingPhotoUri = if (keepPhoto) current.pendingPhotoUri else null,
                            infoMessage = if (saved.isSynced) {
                                "Perfil actualizado"
                            } else {
                                "Sin conexión: guardamos tus cambios en el dispositivo. " +
                                        "Vuelve a guardar cuando tengas internet."
                            }
                        ).withDirtyFlag()
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = error.message ?: "No se pudo guardar el perfil"
                        )
                    }
                }
        }
    }

    fun signOut() {
        viewModelScope.launch(dispatcherProvider.main) {
            authRepository.signOut()
            _uiState.update { it.copy(isSignedOut = true) }
        }
    }

    fun deleteAccount(password: String) {
        val user = currentUser ?: return
        if (_uiState.value.isDeleting) return

        viewModelScope.launch(dispatcherProvider.main) {
            _uiState.update { it.copy(isDeleting = true, errorMessage = null, infoMessage = null) }
            deleteAccountUseCase(user.uid, password)
                .onSuccess {
                    _uiState.update { state -> state.copy(isDeleting = false, isSignedOut = true) }
                }
                .onFailure { error ->
                    _uiState.update { state ->
                        state.copy(
                            isDeleting = false,
                            errorMessage = error.message ?: "No se pudo eliminar la cuenta"
                        )
                    }
                }
        }
    }

    // Botón "Probar recordatorio" (solo en builds debug, ver ProfileScreen).
    fun onTestReminderClicked() {
        reminderScheduler.scheduleTestReminder()
    }

    // Botón "Probar notificación" (solo en builds debug, ver ProfileScreen): muestra una
    // notificación con la combinación actual de preferencias, sin esperar a un recordatorio o
    // un mensaje de FCM. Recibe los textos ya resueltos (stringResource) porque el ViewModel no
    // depende de Context para recursos.
    fun onTestNotificationClicked(title: String, body: String) {
        viewModelScope.launch(dispatcherProvider.main) {
            notificationPoster.post(notificationId = TEST_NOTIFICATION_ID, title = title, body = body)
        }
    }

    // Botón "Probar alerta de hábitos" (solo en builds debug, ver ProfileScreen): a diferencia
    // del Worker diario, ignora el límite de 3 días entre avisos. Si no hay caída ni
    // inactividad ahora mismo, muestra un aviso de ejemplo con los textos recibidos (ya dicen
    // que es una prueba) en vez de no hacer nada.
    fun onTestHabitAlertClicked(exampleTitle: String, exampleBody: String) {
        viewModelScope.launch(dispatcherProvider.main) {
            val alert = getHabitAlertUseCase().first()
            if (alert != null) {
                habitAlertNotifier.notify(alert)
            } else {
                notificationPoster.post(
                    notificationId = TEST_HABIT_ALERT_NOTIFICATION_ID,
                    title = exampleTitle,
                    body = exampleBody
                )
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, infoMessage = null) }
    }

    private fun ProfileUiState.applyProfile(profile: UserProfile): ProfileUiState = copy(
        displayName = profile.displayName,
        district = profile.district,
        photoUrl = profile.photoUrl,
        notificationsEnabled = profile.notificationsEnabled,
        weeklyGoalKg = profile.weeklyGoalKg,
        isSynced = profile.isSynced
    )

    // Compara el formulario con el último perfil guardado para habilitar/deshabilitar "Guardar".
    private fun ProfileUiState.withDirtyFlag(): ProfileUiState {
        val base = baseline
        val dirty = pendingPhotoUri != null ||
                displayName != (base?.displayName ?: "") ||
                district != (base?.district ?: "") ||
                notificationsEnabled != (base?.notificationsEnabled ?: true) ||
                weeklyGoalKg != (base?.weeklyGoalKg ?: UserProfile.DEFAULT_WEEKLY_GOAL_KG)
        return copy(hasUnsavedChanges = dirty)
    }
}
