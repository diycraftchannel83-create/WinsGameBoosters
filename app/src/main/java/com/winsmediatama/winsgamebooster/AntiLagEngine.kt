package com.winsmediatama.winsgamebooster

import androidx.compose.ui.graphics.Color

data class AntiLagAdvice(
    val status: String,
    val summary: String,
    val tips: List<String>,
    val color: Color
)

object AntiLagEngine {
    fun evaluate(device: DeviceSnapshot, network: NetworkSnapshot): AntiLagAdvice {
        val tips = mutableListOf<String>()
        val thermal = device.thermal.lowercase()
        val hot = thermal in setOf("severe", "critical", "emergency", "shutdown")
        val warm = thermal == "moderate"
        val ramHigh = device.ramUsedPercent >= 85
        val networkPoor = (network.latencyMs ?: 0L) >= 180L ||
            (network.jitterMs ?: 0L) >= 45L ||
            (network.lossPercent ?: 0) >= 20

        if (hot) tips += "Perangkat terlalu panas. Hentikan permainan sementara dan dinginkan HP sebelum lanjut."
        else if (warm) tips += "Suhu mulai meningkat. Turunkan beban grafis dan beri jeda jika suhu terus naik."
        if (ramHigh) tips += "RAM sistem sedang padat (" + device.ramUsedPercent + "% terpakai). Tutup aplikasi yang tidak digunakan melalui Recent Apps."
        if (network.connection == "Offline") tips += "Tidak ada koneksi internet. Periksa Wi-Fi atau data seluler."
        else if (networkPoor) tips += "Kualitas probe jaringan kurang stabil. Dekatkan diri ke router atau gunakan jaringan yang lebih konsisten."
        if (tips.isEmpty()) tips += "Tidak ada indikator berat yang terdeteksi. Pertahankan koneksi stabil dan hindari bermain sambil mengisi daya jika HP cepat panas."
        if (network.latencyMs == null) tips += "Jalankan PRE-GAME CHECK untuk mengukur koneksi sebelum bermain."

        val status = when {
            hot || ramHigh -> "CAUTION"
            warm || networkPoor -> "CHECK"
            else -> "READY"
        }
        val summary = when (status) {
            "CAUTION" -> "Ada kondisi perangkat yang perlu ditangani sebelum bermain."
            "CHECK" -> "Periksa beberapa kondisi agar sesi bermain lebih stabil."
            else -> "Belum terlihat indikator utama yang membutuhkan tindakan."
        }
        val color = when (status) {
            "CAUTION" -> Color(0xFFFF765E)
            "CHECK" -> Color(0xFFFFC857)
            else -> Color(0xFF45E6BD)
        }
        return AntiLagAdvice(status, summary, tips, color)
    }
}
