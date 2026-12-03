package com.example.dinex

internal data class TransitFareCity(val name: String, val fare: Double, val halfFare: Double)

internal val transitFareCities = listOf(
    TransitFareCity("Arequipa", 1.30, 0.50),
    TransitFareCity("Lima y Callao", 3.50, 1.60),
    TransitFareCity("Trujillo", 2.50, 2.20),
    TransitFareCity("Cusco", 1.30, 0.50),
    TransitFareCity("Juliaca", 1.50, 0.70),
)

internal data class TransitFareConfig(
    val city: String,
    val fare: Double,
    val halfFare: Double,
    val useHalf: Boolean,
) {
    val selectedFare: Double get() = if (useHalf) halfFare else fare

    fun movement(id: Int): Movement = Movement(
        id = id,
        title = "${if (useHalf) "Medio pasaje" else "Pasaje"} · $city",
        category = "Transporte",
        amount = selectedFare,
        income = false,
        day = currentDayOfMonth(),
        method = "Efectivo",
    )
}
