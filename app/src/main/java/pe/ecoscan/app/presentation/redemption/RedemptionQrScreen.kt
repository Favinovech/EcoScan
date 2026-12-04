package pe.ecoscan.app.presentation.redemption

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.ecoscan.app.R
import pe.ecoscan.app.core.common.toFormattedDate
import pe.ecoscan.app.core.designsystem.component.EcoScanEmptyState
import pe.ecoscan.app.core.designsystem.component.EcoScanLoading
import pe.ecoscan.app.core.designsystem.component.EcoScanTopBar
import pe.ecoscan.app.core.designsystem.theme.EcoScanTheme

private const val QR_SIZE_PX = 512

@Composable
fun RedemptionQrRoute(
    transactionId: String,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RedemptionQrViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(transactionId) {
        viewModel.load(transactionId)
    }

    RedemptionQrScreen(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        modifier = modifier
    )
}

@Composable
fun RedemptionQrScreen(
    uiState: RedemptionQrUiState,
    onNavigateBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            EcoScanTopBar(
                title = stringResource(R.string.redemption_qr_title),
                onNavigateBack = onNavigateBack
            )
        }
    ) { paddingValues ->
        when {
            uiState.isLoading -> EcoScanLoading(modifier = Modifier.padding(paddingValues))
            !uiState.found -> EcoScanEmptyState(
                message = stringResource(R.string.redemption_qr_not_found),
                modifier = Modifier.padding(paddingValues)
            )
            else -> RedemptionQrContent(
                uiState = uiState,
                modifier = Modifier.padding(paddingValues)
            )
        }
    }
}

@Composable
private fun RedemptionQrContent(uiState: RedemptionQrUiState, modifier: Modifier = Modifier) {
    val qrBitmap = remember(uiState.redemptionCode) {
        generateQrCodeBitmap(uiState.redemptionCode, QR_SIZE_PX)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            bitmap = qrBitmap.asImageBitmap(),
            contentDescription = stringResource(R.string.redemption_qr_content_description),
            modifier = Modifier.size(240.dp)
        )

        Text(
            text = uiState.redemptionCode,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 24.dp)
        )

        Text(
            text = uiState.rewardTitle,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 16.dp)
        )

        Text(
            text = stringResource(R.string.redemption_qr_date_format, uiState.recordedAt.toFormattedDate()),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )

        Text(
            text = stringResource(R.string.redemption_qr_instruction),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 24.dp)
        )
    }
}

@PreviewLightDark
@Composable
private fun RedemptionQrScreenContentPreview() {
    EcoScanTheme {
        RedemptionQrScreen(
            uiState = RedemptionQrUiState(
                isLoading = false,
                found = true,
                rewardTitle = "Entrada al zoológico",
                redemptionCode = "ECO-AB3C-7HKT",
                recordedAt = System.currentTimeMillis()
            )
        )
    }
}

@PreviewLightDark
@Composable
private fun RedemptionQrScreenNotFoundPreview() {
    EcoScanTheme {
        RedemptionQrScreen(uiState = RedemptionQrUiState(isLoading = false, found = false))
    }
}
