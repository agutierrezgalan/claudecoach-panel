package coach.data

/** Hora (epoch ms) y fecha local del dispositivo (AAAA-MM-DD). */
interface DeviceClock {
    fun now(): Long
    fun today(): String
}
