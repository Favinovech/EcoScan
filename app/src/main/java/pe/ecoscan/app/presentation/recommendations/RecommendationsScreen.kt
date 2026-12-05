package pe.ecoscan.app.presentation.recommendations

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.ecoscan.app.R
import pe.ecoscan.app.core.designsystem.component.EcoScanButton
import pe.ecoscan.app.core.designsystem.component.EcoScanCard
import pe.ecoscan.app.core.designsystem.component.EcoScanEmptyState
import pe.ecoscan.app.core.designsystem.component.EcoScanLoading
import pe.ecoscan.app.core.designsystem.component.EcoScanTopBar
import pe.ecoscan.app.core.designsystem.theme.EcoScanTheme
import pe.ecoscan.app.domain.model.CollectionPoint
import pe.ecoscan.app.domain.model.HabitAlert
import pe.ecoscan.app.domain.model.HabitInsights
import pe.ecoscan.app.domain.model.MaterialPrediction
import pe.ecoscan.app.domain.model.RecommendedAction
import pe.ecoscan.app.domain.model.WasteCategory
import pe.ecoscan.app.domain.model.WeeklyGoalInsight
import pe.ecoscan.app.presentation.common.openDirections
import pe.ecoscan.app.presentation.history.toDisplayName

@Composable
fun RecommendationsRoute(
    onNavigateBack: () -> Unit,
    onNavigateToScan: () -> Unit,
    onNavigateToMyEcoPoints: () -> Unit,
    onNavigateToProfile: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RecommendationsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.any { it }) viewModel.loadRecommendedPoint()
    }

    RecommendationsScreen(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onNavigateToScan = onNavigateToScan,
        onNavigateToMyEcoPoints = onNavigateToMyEcoPoints,
        onNavigateToProfile = onNavigateToProfile,
        onDirectionsClick = { point -> context.openDirections(point) },
        onRequestLocationPermission = {
            permissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        },
        onRetryRecommendedPoint = viewModel::loadRecommendedPoint,
        modifier = modifier
    )
}

@Composable
fun RecommendationsScreen(
    uiState: RecommendationsUiState,
    modifier: Modifier = Modifier,
    onNavigateBack: () -> Unit = {},
    onNavigateToScan: () -> Unit = {},
    onNavigateToMyEcoPoints: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    onDirectionsClick: (CollectionPoint) -> Unit = {},
    onRequestLocationPermission: () -> Unit = {},
    onRetryRecommendedPoint: () -> Unit = {}
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            EcoScanTopBar(
                title = stringResource(R.string.recommendations_title),
                onNavigateBack = onNavigateBack
            )
        }
    ) { paddingValues ->
        val insights = uiState.insights
        when {
            uiState.isLoading -> EcoScanLoading(modifier = Modifier.padding(paddingValues))

            insights == null -> EcoScanEmptyState(
                message = stringResource(R.string.recommendations_empty_message),
                modifier = Modifier.padding(paddingValues),
                actionLabel = stringResource(R.string.recommendations_empty_action),
                onAction = onNavigateToScan
            )

            else -> RecommendationsContent(
                insights = insights,
                recommendedPointState = uiState.recommendedPointState,
                recommendedActions = uiState.recommendedActions,
                habitAlert = uiState.habitAlert,
                onNavigateToScan = onNavigateToScan,
                onNavigateToMyEcoPoints = onNavigateToMyEcoPoints,
                onNavigateToProfile = onNavigateToProfile,
                onDirectionsClick = onDirectionsClick,
                onRequestLocationPermission = onRequestLocationPermission,
                onRetryRecommendedPoint = onRetryRecommendedPoint,
                modifier = Modifier.padding(paddingValues)
            )
        }
    }
}

@Composable
private fun RecommendationsContent(
    insights: HabitInsights,
    recommendedPointState: RecommendedCollectionPointUiState,
    recommendedActions: List<RecommendedAction>,
    habitAlert: HabitAlert?,
    onNavigateToScan: () -> Unit,
    onNavigateToMyEcoPoints: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onDirectionsClick: (CollectionPoint) -> Unit,
    onRequestLocationPermission: () -> Unit,
    onRetryRecommendedPoint: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (habitAlert != null) {
            item { HabitAlertCard(alert = habitAlert, onNavigateToScan = onNavigateToScan) }
        }
        if (recommendedActions.isNotEmpty()) {
            item {
                RecommendedActionsCard(
                    actions = recommendedActions,
                    onNavigateToScan = onNavigateToScan,
                    onDirectionsClick = onDirectionsClick,
                    onNavigateToMyEcoPoints = onNavigateToMyEcoPoints,
                    onNavigateToProfile = onNavigateToProfile
                )
            }
        }
        item { WeeklyGoalCard(goal = insights.weeklyGoal) }
        item { MaterialPredictionCard(prediction = insights.materialPrediction) }
        item {
            RecommendedCollectionPointCard(
                state = recommendedPointState,
                onDirectionsClick = onDirectionsClick,
                onRequestLocationPermission = onRequestLocationPermission,
                onRetry = onRetryRecommendedPoint
            )
        }
    }
}

// Aviso de hábitos (HU13 criterio 6): mismo título y texto que la notificación
// (VisualHabitAlertNotifier), arriba de «Acciones para ti».
@Composable
private fun HabitAlertCard(alert: HabitAlert, onNavigateToScan: () -> Unit, modifier: Modifier = Modifier) {
    val (title, body) = when (alert) {
        is HabitAlert.FrequencyDrop -> stringResource(R.string.notification_habit_drop_title) to
            stringResource(
                R.string.notification_habit_drop_body,
                alert.daysWithRecordsLast7,
                formatDays(alert.baseDaysPerWeek)
            )

        is HabitAlert.Inactivity -> stringResource(
            R.string.notification_habit_inactivity_title,
            alert.daysWithoutRecords
        ) to stringResource(R.string.notification_habit_inactivity_body)
    }
    EcoScanCard(modifier = modifier) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
        )
        EcoScanButton(text = stringResource(R.string.recommendations_action_button_scan), onClick = onNavigateToScan)
    }
}

private fun formatDays(value: Double): String = String.format("%.1f", value)

@Composable
private fun WeeklyGoalCard(goal: WeeklyGoalInsight, modifier: Modifier = Modifier) {
    EcoScanCard(modifier = modifier) {
        Text(
            text = stringResource(R.string.recommendations_goal_card_title),
            style = MaterialTheme.typography.titleMedium
        )
        LinearProgressIndicator(
            progress = { goal.progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        )
        Text(
            text = stringResource(
                R.string.recommendations_goal_progress_format,
                formatKg(goal.currentWeekKg),
                formatKg(goal.goalKg)
            ),
            style = MaterialTheme.typography.bodyLarge
        )
        Text(
            text = when {
                goal.paceKg == null -> stringResource(R.string.recommendations_goal_explanation_no_pace)
                goal.reachesProfileGoal -> stringResource(
                    R.string.recommendations_goal_explanation_reached_format,
                    goal.profileGoalKg
                )
                else -> stringResource(
                    R.string.recommendations_goal_explanation_adjusting_format,
                    goal.profileGoalKg
                )
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
private fun MaterialPredictionCard(prediction: MaterialPrediction, modifier: Modifier = Modifier) {
    EcoScanCard(modifier = modifier) {
        Text(
            text = stringResource(R.string.recommendations_material_card_title),
            style = MaterialTheme.typography.titleMedium
        )
        val category = prediction.category
        if (category == null) {
            Text(
                text = stringResource(
                    R.string.recommendations_material_insufficient_format,
                    prediction.recordsInWindow
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(category.toAccentColor(), CircleShape)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = category.toDisplayName(), style = MaterialTheme.typography.titleSmall)
            }
            Text(
                text = stringResource(
                    R.string.recommendations_material_share_format,
                    formatPercentage(prediction.share ?: 0f)
                ),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp)
            )
            prediction.forecastKg?.let { forecastKg ->
                Text(
                    text = stringResource(
                        R.string.recommendations_material_forecast_format,
                        formatKg(forecastKg)
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Text(
                text = stringResource(R.string.recommendations_material_tips_title),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(top = 8.dp)
            )
            stringArrayResource(category.toTipsArrayRes()).forEach { tip ->
                Text(text = "• $tip", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

internal fun formatKg(kg: Double): String = String.format("%.1f", kg)

private fun formatPercentage(share: Float): String = String.format("%.0f", share * 100)

internal fun WasteCategory.toAccentColor(): Color = when (this) {
    WasteCategory.PLASTIC -> Color(0xFF1E88E5)
    WasteCategory.GLASS -> Color(0xFF26A69A)
    WasteCategory.PAPER -> Color(0xFFFFA000)
    WasteCategory.METAL -> Color(0xFF78909C)
    WasteCategory.ORGANIC -> Color(0xFF66BB6A)
    WasteCategory.HAZARDOUS -> Color(0xFFE53935)
}

internal fun WasteCategory.toTipsArrayRes(): Int = when (this) {
    WasteCategory.PLASTIC -> R.array.waste_category_tips_plastic
    WasteCategory.GLASS -> R.array.waste_category_tips_glass
    WasteCategory.PAPER -> R.array.waste_category_tips_paper
    WasteCategory.METAL -> R.array.waste_category_tips_metal
    WasteCategory.ORGANIC -> R.array.waste_category_tips_organic
    WasteCategory.HAZARDOUS -> R.array.waste_category_tips_hazardous
}

@PreviewLightDark
@Composable
private fun RecommendationsScreenLoadingPreview() {
    EcoScanTheme {
        RecommendationsScreen(uiState = RecommendationsUiState(isLoading = true))
    }
}

@PreviewLightDark
@Composable
private fun RecommendationsScreenContentPreview() {
    EcoScanTheme {
        RecommendationsScreen(
            uiState = RecommendationsUiState(
                isLoading = false,
                insights = HabitInsights(
                    weeklyGoal = WeeklyGoalInsight(
                        goalKg = 3.0,
                        profileGoalKg = 5,
                        currentWeekKg = 2.5,
                        progress = 2.5f / 3f,
                        paceKg = 2.1,
                        reachesProfileGoal = false
                    ),
                    materialPrediction = MaterialPrediction(
                        category = WasteCategory.PLASTIC,
                        share = 0.62f,
                        forecastKg = 2.1,
                        recordsInWindow = 14
                    )
                )
            )
        )
    }
}

@PreviewLightDark
@Composable
private fun RecommendationsScreenNoPacePreview() {
    EcoScanTheme {
        RecommendationsScreen(
            uiState = RecommendationsUiState(
                isLoading = false,
                insights = HabitInsights(
                    weeklyGoal = WeeklyGoalInsight(
                        goalKg = 2.0,
                        profileGoalKg = 5,
                        currentWeekKg = 0.8,
                        progress = 0.8f / 2f,
                        paceKg = null,
                        reachesProfileGoal = false
                    ),
                    materialPrediction = MaterialPrediction(
                        category = null,
                        share = null,
                        forecastKg = null,
                        recordsInWindow = 1
                    )
                )
            )
        )
    }
}

@PreviewLightDark
@Composable
private fun RecommendationsScreenEmptyPreview() {
    EcoScanTheme {
        RecommendationsScreen(uiState = RecommendationsUiState(isLoading = false, insights = null))
    }
}
