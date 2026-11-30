package com.gewol.tugasku

data class TaskTemplate(
    val id: Long,
    val name: String,
    val title: String = "",
    val subject: String = "",
    val lecturer: String = "",
    val note: String = "",
    val priority: Int = PRIORITY_MEDIUM,
    val reminders: List<Int> = emptyList(),
    val tags: List<String> = emptyList(),
    val subtasks: List<String> = emptyList()
)

/**
 * Template bawaan untuk mahasiswa. ID negatif sengaja dipakai agar tidak bentrok
 * dengan template buatan pengguna yang disimpan dengan ID positif.
 */
object BuiltInTemplates {
    val all: List<TaskTemplate> = listOf(
        TaskTemplate(
            id = -1L,
            name = "Laporan praktikum",
            title = "Laporan praktikum ",
            note = "Lengkapi tujuan, prosedur, data, analisis, dan kesimpulan.",
            reminders = listOf(1440),
            tags = listOf("praktikum", "laporan"),
            subtasks = listOf(
                "Baca panduan praktikum",
                "Catat data eksperimen",
                "Susun analisis",
                "Tulis kesimpulan",
                "Periksa format laporan"
            )
        ),
        TaskTemplate(
            id = -2L,
            name = "Makalah",
            title = "Makalah ",
            note = "Tentukan topik, kumpulkan referensi, susun kerangka, lalu tulis dan sunting isi.",
            reminders = listOf(1440),
            tags = listOf("makalah", "tugas"),
            subtasks = listOf(
                "Pilih topik",
                "Kumpulkan referensi",
                "Buat kerangka",
                "Tulis draf",
                "Sunting dan format",
                "Kumpulkan"
            )
        ),
        TaskTemplate(
            id = -3L,
            name = "Presentasi",
            title = "Presentasi ",
            note = "Siapkan poin utama, slide ringkas, lalu latih penyampaian dan waktu.",
            reminders = listOf(1440),
            tags = listOf("presentasi"),
            subtasks = listOf(
                "Tentukan poin utama",
                "Buat slide",
                "Tambahkan visual",
                "Latih presentasi",
                "Uji waktu",
                "Finalisasi"
            )
        ),
        TaskTemplate(
            id = -4L,
            name = "Tugas coding",
            title = "Tugas coding ",
            note = "Pahami spesifikasi, implementasi kode, jalankan pengujian, lalu dokumentasikan.",
            reminders = listOf(1440),
            tags = listOf("coding", "tugas"),
            subtasks = listOf(
                "Baca spesifikasi",
                "Siapkan lingkungan",
                "Tulis kode",
                "Jalankan pengujian",
                "Perbaiki bug",
                "Tulis dokumentasi"
            )
        ),
        TaskTemplate(
            id = -5L,
            name = "Review materi",
            title = "Review materi ",
            note = "Ringkas materi, buat peta konsep, lalu uji pemahaman dengan latihan soal.",
            reminders = listOf(1440),
            tags = listOf("belajar", "review"),
            subtasks = listOf(
                "Baca catatan",
                "Buat ringkasan",
                "Buat peta konsep",
                "Kerjakan latihan soal",
                "Ulangi bagian yang sulit"
            )
        )
    )
}
