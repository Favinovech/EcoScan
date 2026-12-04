package pe.ecoscan.app.presentation.recommendations

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import pe.ecoscan.app.R
import pe.ecoscan.app.core.designsystem.component.EcoScanButton
import pe.ecoscan.app.core.designsystem.component.EcoScanCard
import pe.ecoscan.app.core.designsystem.component.EcoScanEmptyState
import pe.ecoscan.app.core.designsystem.theme.EcoScanTheme
import pe.ecoscan.app.domain.model.CollectionPoint
import pe.ecoscan.app.domain.model.CollectionPointRanking
import pe.ecoscan.app.domain.model.CollectionPointRecommendationResult
import pe.ecoscan.app.domain.model.GeoPoint
import pe.ecoscan.app.domain.model.OpeningHoursStatus
import pe.ecoscan.app.domain.model.RankedCollectionPoint
import pe.ecoscan.app.domain.model.WasteCategory
import pe.ecoscan.app.presentation.history.toDisplayName
import pe.ecoscan.app.presentation.map.formatDistance
import java.time.LocalTime

// Tarjeta «Punto de acopio recomendado» (HU13 criterio 4). Carga aparte del resto de
// «Recomendaciones»: un fallo acá no afecta la meta semanal ni la predicción de material.
@Composable
fun RecommendedCollectionPointCard(
    state: RecommendedCollectionPointUiState,
    onDirectionsClick: (CollectionPoint) -> Unit,
    onRequestLocationPermission: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    EcoScanCard(modifier = modifier) {
        Text(
            text = stringResource(R.string.recommendations_point_card_title),
            style = MaterialTheme.typography.titleMedium
        )
        when (state) {
            RecommendedCollectionPointUiState.Loading -> CardLoading()

            is RecommendedCollectionPointUiState.Loaded -> when (val result = state.result) {
                is CollectionPointRecommendationResult.Recommended -> RecommendedPointContent(
                    ranking = result.ranking,
                    predictedMaterial = result.predictedMaterial,
                    isStale = result.isStale,
                    onDirectionsClick = onDirectionsClick,
                    modifier = Modifier.padding(top = 8.dp)
                )

                CollectionPointRecommendationResult.LocationUnavailable -> EcoScanEmptyState(
                    message = stringResource(R.string.recommendations_point_location_unavailable),
                    actionLabel = stringResource(R.string.map_permission_action),
                    onAction = onRequestLocationPermission
                )

                CollectionPointRecommendationResult.NoPointsNearby -> EcoScanEmptyState(
                    message = stringResource(R.string.recommendations_point_none_nearby)
                )

                is CollectionPointRecommendationResult.Error -> EcoScanEmptyState(
                    message = result.message,
                    actionLabel = stringResource(R.string.map_retry),
                    onAction = onRetry
                )
            }
        }
    }
}

@Composable
private fun CardLoading() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(96.dp)
            .padding(top = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun RecommendedPointContent(
    ranking: CollectionPointRanking,
    predictedMaterial: WasteCategory?,
    isStale: Boolean,
    onDirectionsClick: (CollectionPoint) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        MainRecommendedPoint(
            ranked = ranking.best,
            predictedMaterial = predictedMaterial,
            onDirectionsClick = onDirectionsClick
        )

        if (isStale) {
            Text(
                text = stringResource(R.string.recommendations_point_offline_note),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        if (ranking.alternatives.isNotEmpty()) {
            Text(
                text = stringResource(R.string.recommendations_point_alternatives_title),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(top = 12.dp)
            )
            ranking.alternatives.forEach { alternative ->
                AlternativePointRow(ranked = alternative, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

@Composable
private fun MainRecommendedPoint(
    ranked: RankedCollectionPoint,
    predictedMaterial: WasteCategory?,
    onDirectionsClick: (CollectionPoint) -> Unit
) {
    val point = ranked.collectionPoint
    Text(
        text = point.name ?: stringResource(R.string.map_point_unnamed),
        style = MaterialTheme.typography.titleSmall
    )
    Text(
        text = formatDistance(point.distanceMeters),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.primary
    )
    Text(
        text = formatOpeningStatus(ranked.openingStatus),
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(top = 4.dp)
    )
    if (predictedMaterial != null && point.acceptedMaterials.contains(predictedMaterial)) {
        Text(
            text = stringResource(
                R.string.recommendations_point_accepts_material_format,
                predictedMaterial.toDisplayName()
            ),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
    EcoScanButton(
        text = stringResource(R.string.map_directions),
        onClick = { onDirectionsClick(point) },
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
    )
}

@Composable
private fun AlternativePointRow(ranked: RankedCollectionPoint, modifier: Modifier = Modifier) {
    val point = ranked.collectionPoint
    Column(modifier = modifier) {
        Text(
            text = "${point.name ?: stringResource(R.string.map_point_unnamed)} · ${formatDistance(point.distanceMeters)}",
            style = MaterialTheme.typography.bodySmall
        )
        Text(
            text = formatOpeningStatus(ranked.openingStatus),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun formatOpeningStatus(status: OpeningHoursStatus): String = when (status) {
    is OpeningHoursStatus.OpenNow -> {
        val closesAt = status.closesAt
        if (closesAt != null) {
            stringResource(R.string.recommendations_point_hours_open_now_format, formatTime(closesAt))
        } else {
            stringResource(R.string.recommendations_point_hours_open_always)
        }
    }

    is OpeningHoursStatus.OpensLaterToday -> stringResource(
        R.string.recommendations_point_hours_opens_later_format,
        formatTime(status.opensAt)
    )

    is OpeningHoursStatus.ClosedToday -> stringResource(
        R.string.recommendations_point_hours_closed_format,
        stringArrayResource(R.array.recommendations_point_day_names)[status.opensOn.value - 1],
        formatTime(status.opensAt)
    )

    OpeningHoursStatus.Unknown -> stringResource(R.string.recommendations_point_hours_unknown)
}

private fun formatTime(time: LocalTime): String = "%02d:%02d".format(time.hour, time.minute)

private fun previewPoint(id: String, name: String, distanceMeters: Int, vararg materials: WasteCategory) =
    CollectionPoint(
        id = id,
        name = name,
        location = GeoPoint(-12.1, -77.0),
        address = null,
        openingHours = null,
        acceptedMaterials = materials.toSet(),
        distanceMeters = distanceMeters
    )

@PreviewLightDark
@Composable
private fun RecommendedCollectionPointCardLoadingPreview() {
    EcoScanTheme {
        RecommendedCollectionPointCard(
            state = RecommendedCollectionPointUiState.Loading,
            onDirectionsClick = {},
            onRequestLocationPermission = {},
            onRetry = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}

@PreviewLightDark
@Composable
private fun RecommendedCollectionPointCardRecommendedPreview() {
    EcoScanTheme {
        RecommendedCollectionPointCard(
            state = RecommendedCollectionPointUiState.Loaded(
                CollectionPointRecommendationResult.Recommended(
                    ranking = CollectionPointRanking(
                        best = RankedCollectionPoint(
                            collectionPoint = previewPoint(
                                "1",
                                "Punto de acopio Miraflores",
                                850,
                                WasteCategory.PLASTIC
                            ),
                            openingStatus = OpeningHoursStatus.OpenNow(LocalTime.of(17, 0))
                        ),
                        alternatives = listOf(
                            RankedCollectionPoint(
                                collectionPoint = previewPoint("2", "Punto de acopio Surco", 1_600),
                                openingStatus = OpeningHoursStatus.OpensLaterToday(LocalTime.of(15, 0))
                            ),
                            RankedCollectionPoint(
                                collectionPoint = previewPoint("3", "Punto de acopio San Borja", 2_300),
                                openingStatus = OpeningHoursStatus.ClosedToday(LocalTime.of(8, 0), java.time.DayOfWeek.MONDAY)
                            )
                        )
                    ),
                    predictedMaterial = WasteCategory.PLASTIC,
                    isStale = false
                )
            ),
            onDirectionsClick = {},
            onRequestLocationPermission = {},
            onRetry = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}

@PreviewLightDark
@Composable
private fun RecommendedCollectionPointCardStalePreview() {
    EcoScanTheme {
        RecommendedCollectionPointCard(
            state = RecommendedCollectionPointUiState.Loaded(
                CollectionPointRecommendationResult.Recommended(
                    ranking = CollectionPointRanking(
                        best = RankedCollectionPoint(
                            collectionPoint = previewPoint("1", "Punto de acopio Miraflores", 850),
                            openingStatus = OpeningHoursStatus.Unknown
                        ),
                        alternatives = emptyList()
                    ),
                    predictedMaterial = WasteCategory.PLASTIC,
                    isStale = true
                )
            ),
            onDirectionsClick = {},
            onRequestLocationPermission = {},
            onRetry = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}

@PreviewLightDark
@Composable
private fun RecommendedCollectionPointCardLocationUnavailablePreview() {
    EcoScanTheme {
        RecommendedCollectionPointCard(
            state = RecommendedCollectionPointUiState.Loaded(
                CollectionPointRecommendationResult.LocationUnavailable
            ),
            onDirectionsClick = {},
            onRequestLocationPermission = {},
            onRetry = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}

@PreviewLightDark
@Composable
private fun RecommendedCollectionPointCardNoPointsPreview() {
    EcoScanTheme {
        RecommendedCollectionPointCard(
            state = RecommendedCollectionPointUiState.Loaded(
                CollectionPointRecommendationResult.NoPointsNearby
            ),
            onDirectionsClick = {},
            onRequestLocationPermission = {},
            onRetry = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}

@PreviewLightDark
@Composable
private fun RecommendedCollectionPointCardErrorPreview() {
    EcoScanTheme {
        RecommendedCollectionPointCard(
            state = RecommendedCollectionPointUiState.Loaded(
                CollectionPointRecommendationResult.Error("Sin conexión a internet.")
            ),
            onDirectionsClick = {},
            onRequestLocationPermission = {},
            onRetry = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
