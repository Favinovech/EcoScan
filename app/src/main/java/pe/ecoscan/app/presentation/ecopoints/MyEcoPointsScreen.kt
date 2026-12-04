package pe.ecoscan.app.presentation.ecopoints

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.ecoscan.app.R
import pe.ecoscan.app.core.designsystem.component.EcoScanButton
import pe.ecoscan.app.core.designsystem.component.EcoScanCard
import pe.ecoscan.app.core.designsystem.component.EcoScanLoading
import pe.ecoscan.app.core.designsystem.component.EcoScanTopBar
import pe.ecoscan.app.core.designsystem.theme.EcoScanTheme
import pe.ecoscan.app.domain.model.Badge
import pe.ecoscan.app.domain.model.BadgeId
import pe.ecoscan.app.domain.model.EcoPointsLevel
import pe.ecoscan.app.domain.model.EcoPointsLevelProgress

@Suppress("DEPRECATION")
@Composable
fun MyEcoPointsRoute(
    onNavigateBack: () -> Unit,
    onNavigateToRewards: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MyEcoPointsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    MyEcoPointsScreen(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onNavigateToRewards = onNavigateToRewards,
        onUserMessageShown = viewModel::clearUserMessage,
        modifier = modifier
    )
}

@Composable
fun MyEcoPointsScreen(
    uiState: MyEcoPointsUiState,
    onNavigateBack: () -> Unit = {},
    onNavigateToRewards: () -> Unit = {},
    onUserMessageShown: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.userMessage) {
        uiState.userMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            onUserMessageShown()
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            EcoScanTopBar(
                title = stringResource(R.string.ecopoints_title),
                onNavigateBack = onNavigateBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        if (uiState.isLoading || uiState.levelProgress == null) {
            EcoScanLoading(modifier = Modifier.padding(paddingValues))
        } else {
            MyEcoPointsContent(
                uiState = uiState,
                levelProgress = uiState.levelProgress,
                onNavigateToRewards = onNavigateToRewards,
                modifier = Modifier.padding(paddingValues)
            )
        }
    }
}

@Composable
private fun MyEcoPointsContent(
    uiState: MyEcoPointsUiState,
    levelProgress: EcoPointsLevelProgress,
    onNavigateToRewards: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            BalanceCard(uiState = uiState)
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            EcoScanButton(
                text = stringResource(R.string.ecopoints_redeem_button),
                onClick = onNavigateToRewards,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            LevelCard(levelProgress = levelProgress)
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(
                text = stringResource(R.string.ecopoints_badges_title),
                style = MaterialTheme.typography.titleMedium
            )
        }
        items(items = uiState.badges, key = { it.id.name }) { badge ->
            BadgeCard(badge = badge)
        }
    }
}

@Composable
private fun BalanceCard(uiState: MyEcoPointsUiState, modifier: Modifier = Modifier) {
    EcoScanCard(modifier = modifier) {
        Text(
            text = stringResource(R.string.ecopoints_balance_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = stringResource(R.string.ecopoints_balance_format, uiState.balance),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = stringResource(R.string.ecopoints_earned_format, uiState.earnedPoints),
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            text = stringResource(R.string.ecopoints_redeemed_format, uiState.redeemedPoints),
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun LevelCard(levelProgress: EcoPointsLevelProgress, modifier: Modifier = Modifier) {
    EcoScanCard(modifier = modifier) {
        Text(
            text = stringResource(R.string.ecopoints_level_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = levelProgress.currentLevel.toDisplayName(),
            style = MaterialTheme.typography.titleLarge
        )
        LinearProgressIndicator(
            progress = { levelProgress.progress },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        )
        val nextLevel = levelProgress.nextLevel
        Text(
            text = if (nextLevel != null) {
                stringResource(
                    R.string.ecopoints_points_to_next_level_format,
                    levelProgress.pointsToNextLevel,
                    nextLevel.toDisplayName()
                )
            } else {
                stringResource(R.string.ecopoints_level_max_reached)
            },
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun BadgeCard(badge: Badge, modifier: Modifier = Modifier) {
    EcoScanCard(modifier = modifier.alpha(if (badge.unlocked) 1f else 0.6f)) {
        Text(text = badge.id.toTitle(), style = MaterialTheme.typography.titleSmall)
        Text(
            text = badge.id.toDescription(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = stringResource(
                if (badge.unlocked) R.string.ecopoints_badge_unlocked else R.string.ecopoints_badge_locked
            ),
            style = MaterialTheme.typography.labelMedium,
            color = if (badge.unlocked) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(top = 8.dp)
        )
        Text(
            text = stringResource(R.string.ecopoints_badge_progress_format, badge.progress, badge.goal),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// internal: la reutiliza RecommendedActionsCard (HU13) para no duplicar el mapeo de nivel a texto.
@Composable
internal fun EcoPointsLevel.toDisplayName(): String = stringResource(
    when (this) {
        EcoPointsLevel.SEED -> R.string.ecopoints_level_seed
        EcoPointsLevel.SPROUT -> R.string.ecopoints_level_sprout
        EcoPointsLevel.BUSH -> R.string.ecopoints_level_bush
        EcoPointsLevel.TREE -> R.string.ecopoints_level_tree
        EcoPointsLevel.FOREST -> R.string.ecopoints_level_forest
    }
)

// internal: la reutiliza RecommendedActionsCard (HU13) para no duplicar el mapeo de insignia a texto.
@Composable
internal fun BadgeId.toTitle(): String = stringResource(
    when (this) {
        BadgeId.FIRST_STEP -> R.string.ecopoints_badge_first_step_name
        BadgeId.CONSISTENT -> R.string.ecopoints_badge_consistent_name
        BadgeId.PLASTIC_FRIEND -> R.string.ecopoints_badge_plastic_friend_name
        BadgeId.GLASS_SAFE -> R.string.ecopoints_badge_glass_safe_name
        BadgeId.PAPER_CARDBOARD -> R.string.ecopoints_badge_paper_cardboard_name
        BadgeId.METAL_RECOVERED -> R.string.ecopoints_badge_metal_recovered_name
        BadgeId.COMPOSTER -> R.string.ecopoints_badge_composter_name
        BadgeId.RESPONSIBLE_HANDLING -> R.string.ecopoints_badge_responsible_handling_name
        BadgeId.TEN_KILOS -> R.string.ecopoints_badge_ten_kilos_name
        BadgeId.GREEN_WEEK -> R.string.ecopoints_badge_green_week_name
        BadgeId.REPORTER -> R.string.ecopoints_badge_reporter_name
    }
)

@Composable
internal fun BadgeId.toDescription(): String = stringResource(
    when (this) {
        BadgeId.FIRST_STEP -> R.string.ecopoints_badge_first_step_description
        BadgeId.CONSISTENT -> R.string.ecopoints_badge_consistent_description
        BadgeId.PLASTIC_FRIEND -> R.string.ecopoints_badge_plastic_friend_description
        BadgeId.GLASS_SAFE -> R.string.ecopoints_badge_glass_safe_description
        BadgeId.PAPER_CARDBOARD -> R.string.ecopoints_badge_paper_cardboard_description
        BadgeId.METAL_RECOVERED -> R.string.ecopoints_badge_metal_recovered_description
        BadgeId.COMPOSTER -> R.string.ecopoints_badge_composter_description
        BadgeId.RESPONSIBLE_HANDLING -> R.string.ecopoints_badge_responsible_handling_description
        BadgeId.TEN_KILOS -> R.string.ecopoints_badge_ten_kilos_description
        BadgeId.GREEN_WEEK -> R.string.ecopoints_badge_green_week_description
        BadgeId.REPORTER -> R.string.ecopoints_badge_reporter_description
    }
)

@PreviewLightDark
@Composable
private fun MyEcoPointsScreenLoadingPreview() {
    EcoScanTheme {
        MyEcoPointsScreen(uiState = MyEcoPointsUiState(isLoading = true))
    }
}

@PreviewLightDark
@Composable
private fun MyEcoPointsScreenContentPreview() {
    EcoScanTheme {
        val badges = listOf(
            Badge(BadgeId.FIRST_STEP, goal = 1, progress = 1),
            Badge(BadgeId.CONSISTENT, goal = 10, progress = 4),
            Badge(BadgeId.PLASTIC_FRIEND, goal = 10, progress = 10),
            Badge(BadgeId.GLASS_SAFE, goal = 5, progress = 0),
            Badge(BadgeId.TEN_KILOS, goal = 10, progress = 3),
            Badge(BadgeId.REPORTER, goal = 1, progress = 0)
        )
        MyEcoPointsScreen(
            uiState = MyEcoPointsUiState(
                isLoading = false,
                balance = 185,
                earnedPoints = 220,
                redeemedPoints = 35,
                levelProgress = EcoPointsLevelProgress.calculate(220),
                badges = badges
            )
        )
    }
}
