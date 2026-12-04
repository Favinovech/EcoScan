package pe.ecoscan.app.domain.model

// Alerta proactiva de hábitos (HU13 criterio 5), devuelta por detectHabitAlert. El dominio no
// arma textos: cada subtipo solo lleva los datos que la presentación y el aviso necesitan.
sealed class HabitAlert {
    data class FrequencyDrop(val daysWithRecordsLast7: Int, val baseDaysPerWeek: Double) : HabitAlert()
    data class Inactivity(val daysWithoutRecords: Int) : HabitAlert()
}
