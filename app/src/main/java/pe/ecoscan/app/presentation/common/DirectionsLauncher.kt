package pe.ecoscan.app.presentation.common

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import pe.ecoscan.app.R
import pe.ecoscan.app.domain.model.CollectionPoint

private const val GOOGLE_MAPS_PACKAGE = "com.google.android.apps.maps"

// Abre la ruta hacia un punto de acopio en Google Maps, con reserva a cualquier otra app
// de mapas instalada. Compartida entre MapScreen y la tarjeta de punto recomendado de
// Recomendaciones (HU13 parte 2) para no duplicar esta lógica.
fun Context.openDirections(point: CollectionPoint) {
    val lat = point.location.latitude
    val lon = point.location.longitude
    val navigation = Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=$lat,$lon"))
        .setPackage(GOOGLE_MAPS_PACKAGE)
    val fallback = Intent(Intent.ACTION_VIEW, Uri.parse("geo:$lat,$lon?q=$lat,$lon"))
    try {
        startActivity(navigation)
    } catch (e: ActivityNotFoundException) {
        try {
            startActivity(fallback)
        } catch (e2: ActivityNotFoundException) {
            Toast.makeText(this, R.string.map_no_maps_app, Toast.LENGTH_SHORT).show()
        }
    }
}
