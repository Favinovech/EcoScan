package pe.ecoscan.app.presentation.rewards

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import pe.ecoscan.app.R
import pe.ecoscan.app.core.designsystem.theme.EcoScanTheme
import pe.ecoscan.app.domain.model.Reward

// Confirma la recompensa, el costo y el saldo que quedará antes de canjear.
@Composable
fun ConfirmRedemptionDialog(
    reward: Reward,
    balance: Int,
    isRedeeming: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!isRedeeming) onDismiss() },
        title = { Text(stringResource(R.string.rewards_confirm_title)) },
        text = {
            Text(
                stringResource(
                    R.string.rewards_confirm_message_format,
                    reward.title,
                    reward.cost,
                    balance - reward.cost
                )
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !isRedeeming) {
                Text(stringResource(R.string.rewards_confirm_button))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isRedeeming) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@PreviewLightDark
@Composable
private fun ConfirmRedemptionDialogPreview() {
    EcoScanTheme {
        ConfirmRedemptionDialog(
            reward = Reward(
                id = "1",
                title = "Entrada al zoológico",
                description = "Un boleto para el zoológico de Lima",
                cost = 150,
                active = true
            ),
            balance = 200,
            isRedeeming = false,
            onConfirm = {},
            onDismiss = {}
        )
    }
}
