package com.example.game

class SanitySystem {
    var sanity: Int = 100
        private set
    private var ambientDrainAcc = 0f

    val whisperActive: Boolean get() = sanity < 50
    val hallucinationActive: Boolean get() = sanity < 30

    fun set(value: Int) {
        sanity = value.coerceIn(0, 100)
    }

    fun change(delta: Int) {
        sanity = (sanity + delta).coerceIn(0, 100)
    }

    fun tick(dt: Float, night: Int, powerOut: Boolean, inBasement: Boolean, hiding: Boolean, flashlightOn: Boolean) {
        var drainRate = 0.22f + night * 0.05f
        if (powerOut && !flashlightOn) drainRate += 1.0f
        if (inBasement) drainRate += 0.65f
        if (hiding) drainRate -= 0.45f // slight breath recovery under counter

        ambientDrainAcc += drainRate * dt
        if (ambientDrainAcc >= 1f) {
            val whole = ambientDrainAcc.toInt()
            ambientDrainAcc -= whole
            sanity = (sanity - whole).coerceIn(0, 100)
        } else if (ambientDrainAcc <= -1f) {
            val whole = (-ambientDrainAcc).toInt()
            ambientDrainAcc += whole
            sanity = (sanity + whole).coerceIn(0, 100)
        }
    }
}
