package pe.ecoscan.app.presentation.rewards

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.ecoscan.app.R
import pe.ecoscan.app.core.common.toFormattedDate
import pe.ecoscan.app.core.designsystem.component.EcoScanButton
import pe.ecoscan.app.core.designsystem.component.EcoScanButtonVariant
import pe.ecoscan.app.core.designsystem.component.EcoScanCard
import pe.ecoscan.app.core.designsystem.component.EcoScanEmptyState
import pe.ecoscan.app.core.designsystem.component.EcoScanLoading
import pe.ecoscan.app.core.designsystem.component.EcoScanTopBar
import pe.ecoscan.app.core.designsystem.theme.EcoScanTheme
import pe.ecoscan.app.domain.model.PointTransaction
import pe.ecoscan.app.domain.model.PointTransactionType
import pe.ecoscan.app.domain.model.Reward

@Composable
fun RewardsRoute(
    onNavigateBack: () -> Unit,
    onNavigateToQr: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RewardsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.openQrForTransactionId) {
        uiState.openQrForTransactionId?.let { transactionId ->
            onNavigateToQr(transactionId)
            viewModel.onQrOpened()
        }
    }

    RewardsScreen(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onRedeemRequested = viewModel::onRedeemRequested,
        onRedeemDismissed = viewModel::onRedeemDismissed,
        onRedeemConfirmed = viewModel::onRedeemConfirmed,
        onErrorShown = viewModel::onErrorShown,
        onPointsClaimedMessageShown = viewModel::onPointsClaimedMessageShown,
        onRedemptionClick = { onNavigateToQr(it.id) },
        modifier = modifier
    )
}

@Composable
fun RewardsScreen(
    uiState: RewardsUiState,
    onNavigateBack: () -> Unit = {},
    onRedeemRequested: (Reward) -> Unit = {},
    onRedeemDismissed: () -> Unit = {},
    onRedeemConfirmed: () -> Unit = {},
    onErrorShown: () -> Unit = {},
    onPointsClaimedMessageShown: () -> Unit = {},
    onRedemptionClick: (PointTransaction) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }

    val errorMessage = uiState.errorReason?.let { reason -> stringResource(reason.toMessageRes()) }
    LaunchedEffect(errorMessage) {
        errorMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            onErrorShown()
        }
    }

    LaunchedEffect(uiState.pointsClaimedMessage) {
        uiState.pointsClaimedMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            onPointsClaimedMessageShown()
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            EcoScanTopBar(
                title = stringResource(R.string.rewards_title),
                onNavigateBack = onNavigateBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        if (uiState.isLoading) {
            EcoScanLoading(modifier = Modifier.padding(paddingValues))
        } else {
            RewardsContent(
                uiState = uiState,
                onRedeemRequested = onRedeemRequested,
                onRedemptionClick = onRedemptionClick,
                modifier = Modifier.padding(paddingValues)
            )
        }
    }

    uiState.pendingConfirmation?.let { reward ->
        ConfirmRedemptionDialog(
            reward = reward,
            balance = uiState.balance,
            isRedeeming = uiState.isRedeeming,
            onConfirm = onRedeemConfirmed,
            onDismiss = onRedeemDismissed
        )
    }
}

@Composable
private fun RewardsErrorReason.toMessageRes(): Int = when (this) {
    RewardsErrorReason.INSUFFICIENT_BALANCE -> R.string.rewards_error_insufficient_balance
    RewardsErrorReason.NO_CONNECTION -> R.string.rewards_error_no_connection
    RewardsErrorReason.NO_SESSION -> R.string.rewards_error_no_session
    RewardsErrorReason.REWARD_UNAVAILABLE -> R.string.rewards_error_reward_unavailable
    RewardsErrorReason.UNKNOWN -> R.string.rewards_error_unknown
}

@Composable
private fun RewardsContent(
    uiState: RewardsUiState,
    onRedeemRequested: (Reward) -> Unit,
    onRedemptionClick: (PointTransaction) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { BalanceCard(balance = uiState.balance) }

        item {
            Text(
                text = stringResource(R.string.rewards_catalog_title),
                style = MaterialTheme.typography.titleMedium
            )
        }
        if (uiState.catalog.isEmpty()) {
            item { EcoScanEmptyState(message = stringResource(R.string.rewards_empty_catalog)) }
        } else {
            items(items = uiState.catalog, key = { it.reward.id }) { option ->
                RewardCard(option = option, onRedeemRequested = onRedeemRequested)
            }
        }

        item {
            Text(
                text = stringResource(R.string.rewards_my_redemptions_title),
                style = MaterialTheme.typography.titleMedium
            )
        }
        if (uiState.redemptions.isEmpty()) {
            item { EcoScanEmptyState(message = stringResource(R.string.rewards_empty_redemptions)) }
        } else {
            items(items = uiState.redemptions, key = { it.transaction.id }) { item ->
                RedemptionCard(item = item, onClick = { onRedemptionClick(item.transaction) })
            }
        }
    }
}

@Composable
private fun BalanceCard(balance: Int, modifier: Modifier = Modifier) {
    EcoScanCard(modifier = modifier) {
        Text(
            text = stringResource(R.string.rewards_balance_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = stringResource(R.string.rewards_balance_format, balance),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun RewardCard(
    option: RewardOption,
    onRedeemRequested: (Reward) -> Unit,
    modifier: Modifier = Modifier
) {
    EcoScanCard(modifier = modifier) {
        Text(text = option.reward.title, style = MaterialTheme.typography.titleMedium)
        Text(
            text = option.reward.description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.rewards_cost_format, option.reward.cost),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            if (option.canAfford) {
                EcoScanButton(
                    text = stringResource(R.string.rewards_redeem_button),
                    onClick = { onRedeemRequested(option.reward) },
                    variant = EcoScanButtonVariant.TONAL
                )
            } else {
                Text(
                    text = stringResource(R.string.rewards_missing_points_format, option.missingPoints),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun RedemptionCard(
    item: RedemptionItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    EcoScanCard(
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Text(text = item.rewardTitle, style = MaterialTheme.typography.titleSmall)
        Text(
            text = item.transaction.recordedAt.toFormattedDate(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = stringResource(R.string.rewards_redemption_points_format, -item.transaction.points),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.error
        )
    }
}

@PreviewLightDark
@Composable
private fun RewardsScreenContentPreview() {
    EcoScanTheme {
        val rewards = listOf(
            RewardOption(
                reward = Reward("1", "Entrada al zoológico", "Un boleto para el zoológico de Lima", 150, true),
                canAfford = true,
                missingPoints = 0
            ),
            RewardOption(
                reward = Reward("2", "Bicicleta reciclada", "Bicicleta reacondicionada con materiales reciclados", 500, true),
                canAfford = false,
                missingPoints = 350
            )
        )
        val redemptions = listOf(
            RedemptionItem(
                transaction = PointTransaction(
                    id = "t1",
                    type = PointTransactionType.REDEMPTION,
                    points = -150,
                    sourceId = "1",
                    recordedAt = System.currentTimeMillis(),
                    redemptionCode = "ECO-AB3C-7HKT"
                ),
                rewardTitle = "Entrada al zoológico"
            )
        )
        RewardsScreen(
            uiState = RewardsUiState(
                isLoading = false,
                balance = 150,
                catalog = rewards,
                redemptions = redemptions
            )
        )
    }
}

@PreviewLightDark
@Composable
private fun RewardsScreenLoadingPreview() {
    EcoScanTheme {
        RewardsScreen(uiState = RewardsUiState(isLoading = true))
    }
}
