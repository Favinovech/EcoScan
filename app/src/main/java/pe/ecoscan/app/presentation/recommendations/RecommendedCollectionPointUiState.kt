package pe.ecoscan.app.presentation.recommendations

import pe.ecoscan.app.domain.model.CollectionPointRecommendationResult

// Estado de la tarjeta «Punto de acopio recomendado» (HU13 criterio 4). Carga por
// separado del resto de la pantalla: Loading es el único estado propio, el resultado del
// caso de uso se usa tal cual una vez listo.
sealed class RecommendedCollectionPointUiState {
    data object Loading : RecommendedCollectionPointUiState()
    data class Loaded(val result: CollectionPointRecommendationResult) : RecommendedCollectionPointUiState()
}
