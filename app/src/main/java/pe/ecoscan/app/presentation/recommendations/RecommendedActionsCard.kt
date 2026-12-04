package pe.ecoscan.app.presentation.recommendations

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Recycling
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import pe.ecoscan.app.R
import pe.ecoscan.app.core.designsystem.component.EcoScanButton
import pe.ecoscan.app.core.designsystem.component.EcoScanCard
import pe.ecoscan.app.core.designsystem.theme.EcoScanTheme
import pe.ecoscan.app.domain.model.CollectionPoint
import pe.ecoscan.app.domain.model.GeoPoint
import pe.ecoscan.app.domain.model.RecommendedAction
import pe.ecoscan.app.domain.model.RecommendedActionDestination
import pe.ecoscan.app.domain.model.WasteCategory
import pe.ecoscan.app.domain.model.Badge
import pe.ecoscan.app.domain.model.BadgeId
import pe.ecoscan.app.presentation.ecopoints.toDisplayName
import pe.ecoscan.app.presentation.ecopoints.toTitle
import pe.ecoscan.app.presentation.history.toDisplayName

// Sección «Acciones para ti» (HU13 criterio 1): hasta 5 acciones del motor de
// recomendaciones, ya ordenadas por prioridad. Arriba de las tarjetas de «Recomendaciones»
// existentes. El botón de cada fila depende del destino de la acción.
@Composable
fun RecommendedActionsCard(
    actions: List<RecommendedAction>,
    onNavigateToScan: () -> Unit,
    onDirectionsClick: (CollectionPoint) -> Unit,
    onNavigateToMyEcoPoints: () -> Unit,
    onNavigateToProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    EcoScanCard(modifier = modifier) {
        Text(
            text = stringResource(R.string.recommendations_actions_title),
            style = MaterialTheme.typography.titleMedium
        )
        actions.forEachIndexed { index, action ->
            if (index > 0) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            }
            RecommendedActionRow(
                action = action,
                onNavigateToScan = onNavigateToScan,
                onDirectionsClick = onDirectionsClick,
                onNavigateToMyEcoPoints = onNavigateToMyEcoPoints,
                onNavigateToProfile = onNavigateToProfile,
                modifier = Modifier.padding(top = if (index == 0) 8.dp else 0.dp)
            )
        }
    }
}

@Composable
private fun RecommendedActionRow(
    action: RecommendedAction,
    onNavigateToScan: () -> Unit,
    onDirectionsClick: (CollectionPoint) -> Unit,
    onNavigateToMyEcoPoints: () -> Unit,
    onNavigateToProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(
                imageVector = action.toIcon(),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 2.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = action.toText(), style = MaterialTheme.typography.bodyMedium)
        }
        val buttonLabel = action.destination.toButtonLabel()
        if (buttonLabel != null) {
            EcoScanButton(
                text = buttonLabel,
                onClick = {
                    when (action.destination) {
                        RecommendedActionDestination.SCAN -> onNavigateToScan()
                        RecommendedActionDestination.DIRECTIONS -> {
                            val point = (action as? RecommendedAction.VisitCollectionPoint)?.point
                            if (point != null) onDirectionsClick(point)
                        }
                        RecommendedActionDestination.ECOPOINTS -> onNavigateToMyEcoPoints()
                        RecommendedActionDestination.PROFILE -> onNavigateToProfile()
                        RecommendedActionDestination.NONE -> Unit
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
        }
    }
}

@Composable
private fun RecommendedActionDestination.toButtonLabel(): String? = when (this) {
    RecommendedActionDestination.SCAN -> stringResource(R.string.recommendations_action_button_scan)
    RecommendedActionDestination.DIRECTIONS -> stringResource(R.string.map_directions)
    RecommendedActionDestination.ECOPOINTS -> stringResource(R.string.recommendations_action_button_ecopoints)
    RecommendedActionDestination.PROFILE -> stringResource(R.string.recommendations_action_button_profile)
    RecommendedActionDestination.NONE -> null
}

private fun RecommendedAction.toIcon(): ImageVector = when (this) {
    is RecommendedAction.GoalBehind -> Icons.Default.TrackChanges
    is RecommendedAction.StreakAtRisk -> Icons.Default.LocalFireDepartment
    is RecommendedAction.VisitCollectionPoint -> Icons.Default.Place
    is RecommendedAction.BadgeClose -> Icons.Default.EmojiEvents
    is RecommendedAction.LevelClose -> Icons.AutoMirrored.Filled.TrendingUp
    is RecommendedAction.ReduceMaterial -> Icons.Default.Recycling
    is RecommendedAction.TryOtherCategory -> Icons.Default.SwapHoriz
    is RecommendedAction.GoalReached -> Icons.Default.CheckCircle
    RecommendedAction.FirstScan -> Icons.Default.QrCodeScanner
}

@Composable
private fun RecommendedAction.toText(): String = when (this) {
    is RecommendedAction.GoalBehind -> pluralStringResource(
        R.plurals.recommendations_action_goal_behind_format,
        daysLeft,
        formatKg(missingKg),
        daysLeft
    )

    is RecommendedAction.StreakAtRisk -> pluralStringResource(
        R.plurals.recommendations_action_streak_at_risk_format,
        streakDays,
        streakDays
    )

    is RecommendedAction.VisitCollectionPoint -> stringResource(R.string.recommendations_action_visit_point)

    is RecommendedAction.BadgeClose -> stringResource(
        R.string.recommendations_action_badge_close_format,
        badge.progress,
        badge.goal,
        badge.id.toTitle()
    )

    is RecommendedAction.LevelClose -> stringResource(
        R.string.recommendations_action_level_close_format,
        levelProgress.pointsToNextLevel,
        levelProgress.nextLevel?.toDisplayName().orEmpty()
    )

    is RecommendedAction.ReduceMaterial -> stringResource(
        R.string.recommendations_action_reduce_material_format,
        category.toDisplayName(),
        stringArrayResource(category.toTipsArrayRes()).firstOrNull().orEmpty()
    )

    is RecommendedAction.TryOtherCategory -> stringResource(
        R.string.recommendations_action_try_other_category_format,
        category.toDisplayName(),
        pointsPerKg
    )

    is RecommendedAction.GoalReached -> if (suggestsRaisingGoal) {
        stringResource(R.string.recommendations_action_goal_reached_raise_format, profileGoalKg)
    } else {
        stringResource(R.string.recommendations_action_goal_reached)
    }

    RecommendedAction.FirstScan -> stringResource(R.string.recommendations_action_first_scan)
}

private fun previewPoint(name: String) = CollectionPoint(
    id = "1",
    name = name,
    location = GeoPoint(-12.1, -77.0),
    address = null,
    openingHours = null,
    acceptedMaterials = setOf(WasteCategory.PLASTIC),
    distanceMeters = 500
)

@PreviewLightDark
@Composable
private fun RecommendedActionsCardPreview() {
    EcoScanTheme {
        RecommendedActionsCard(
            actions = listOf(
                RecommendedAction.GoalBehind(missingKg = 1.5, daysLeft = 2, isUrgent = true),
                RecommendedAction.StreakAtRisk(streakDays = 3),
                RecommendedAction.VisitCollectionPoint(previewPoint("Punto Miraflores"), WasteCategory.PLASTIC),
                RecommendedAction.BadgeClose(Badge(BadgeId.CONSISTENT, goal = 10, progress = 7)),
                RecommendedAction.GoalReached(profileGoalKg = 5, suggestsRaisingGoal = true)
            ),
            onNavigateToScan = {},
            onDirectionsClick = {},
            onNavigateToMyEcoPoints = {},
            onNavigateToProfile = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun RecommendedActionsCardFirstScanPreview() {
    EcoScanTheme {
        RecommendedActionsCard(
            actions = listOf(RecommendedAction.FirstScan),
            onNavigateToScan = {},
            onDirectionsClick = {},
            onNavigateToMyEcoPoints = {},
            onNavigateToProfile = {}
        )
    }
}
