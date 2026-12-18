package com.example.data

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.FluxAmber
import com.example.ui.theme.FluxBlue
import com.example.ui.theme.FluxCoral
import com.example.ui.theme.FluxCyan
import com.example.ui.theme.FluxMint
import com.example.ui.theme.FluxPink
import com.example.ui.theme.FluxPurple

enum class GameId(val routeKey: String) {
    CHESS("chess"),
    WORD_GUESS("word_guess"),
    UNO("uno"),
    UNO_FLIP("uno_flip"),
    UNO_NO_MERCY("uno_no_mercy"),
    DRAW_GUESS("draw_guess"),
    POKER("poker")
}

data class GameCatalogItem(
    val id: GameId,
    val title: String,
    val tagline: String,
    val playersLabel: String,
    val maxPlayers: Int,
    val minPlayers: Int,
    val supportsBot: Boolean,
    val botHonestyNote: String,
    val accentStart: Color,
    val accentEnd: Color,
    val rulesTitle: String,
    val rulesSections: List<Pair<String, String>>
)

object GameCatalog {
    val items: List<GameCatalogItem> = listOf(
        GameCatalogItem(
            id = GameId.CHESS,
            title = "Catur",
            tagline = "Duel strategi 8×8 lengkap dengan rokade, en passant, dan promosi pion.",
            playersLabel = "2 Pemain / vs Bot",
            maxPlayers = 2,
            minPlayers = 2,
            supportsBot = true,
            botHonestyNote = "Bot menggunakan evaluasi material & tangkapan 1–2 langkah (tingkat pemula–menengah), bukan mesin catur grandmaster.",
            accentStart = FluxBlue,
            accentEnd = FluxCyan,
            rulesTitle = "Aturan & Petunjuk Catur",
            rulesSections = listOf(
                "Aturan Dasar" to "Papan 8×8 standar. Putih berjalan lebih dulu. Ketuk bidak untuk melihat semua petak tujuan legal dan tangkapan yang sah.",
                "Aturan Khusus" to "Mendukung Rokade (raja dan benteng belum bergerak, jalur kosong, tidak sedang/melewati skak), En Passant (tangkapan pion lewat satu giliran setelah pion lawan maju dua langkah), dan Promosi Pion (pilih Menteri, Benteng, Gajah, atau Kuda).",
                "Validasi & Akhir Game" to "Langkah ilegal yang membuat raja sendiri dalam posisi skak otomatis dicegah. Permainan berakhir saat Skakmat (Menang/Kalah) atau Pat / Materi tidak cukup (Seri).",
                "Kemampuan Bot" to "Mode lawan bot memakai evaluator taktis dasar (nilai bidak, skak, dan tangkapan aman). Cocok untuk latihan santai."
            )
        ),
        GameCatalogItem(
            id = GameId.WORD_GUESS,
            title = "Tebak Kata",
            tagline = "Sambung huruf dengan kategori wajib! Contoh: Hewan D → DOMBA, lanjut huruf A.",
            playersLabel = "2–8 Pemain / Online",
            maxPlayers = 8,
            minPlayers = 2,
            supportsBot = false,
            botHonestyNote = "Mendukung mode Lokal (Pass & Play) dan Mabar Online lintas jaringan melalui kode ruang.",
            accentStart = FluxMint,
            accentEnd = FluxCyan,
            rulesTitle = "Aturan & Petunjuk Tebak Kata",
            rulesSections = listOf(
                "Kategori Wajib" to "Setiap ronde memakai kategori spesifik: Hewan, Benda, Negara, Buah, Makanan, Kota, atau Profesi (bisa Acak Kategori di Lobby). Semua kata yang dijawab wajib sesuai kategori aktif!",
                "Huruf Acak & Sambung Kata" to "Sistem mengacak huruf awal (misalnya D). Pemain 1 menjawab kata berawalan D sesuai kategori (misalnya DOMBA untuk Hewan). Pemain 2 wajib menjawab huruf terakhirnya (A, misalnya AYAM) dan seterusnya!",
                "Validasi & Override Ramah" to "Kata tidak boleh diulang dalam satu ronde. Jika kata valid namun belum tercatat di kamus bawaan, pemain bisa menekan 'Terima (Valid)' bersama.",
                "Skor & Giliran" to "Jawaban cepat memberi poin lebih tinggi (berdasarkan sisa waktu). Jika waktu habis atau pemain menekan Menyerah, ronde berakhir dan berganti kategori/huruf."
            )
        ),
        GameCatalogItem(
            id = GameId.UNO,
            title = "UNO",
            tagline = "Cocokkan warna atau simbol, aktifkan Wild, dan teriak UNO saat sisa 1 kartu!",
            playersLabel = "2–8 Pemain / vs Bot",
            maxPlayers = 8,
            minPlayers = 2,
            supportsBot = true,
            botHonestyNote = "Bot memilih kartu valid secara taktis (mengutamakan kartu angka/aksi warna terbanyak), namun belum memakai pembacaan memori kartu tingkat lanjut.",
            accentStart = FluxCoral,
            accentEnd = FluxAmber,
            rulesTitle = "Aturan & Petunjuk UNO",
            rulesSections = listOf(
                "Aturan Inti" to "Mainkan kartu yang cocok dengan warna, angka, atau simbol kartu teratas tumpukan buang, atau mainkan kartu Wild/Wild +4 untuk mengganti warna aktif.",
                "Kartu Aksi" to "Skip (lewati pemain berikutnya), Reverse (balik arah; pada 2 pemain bertindak seperti Skip), Draw Two (+2 & lewati giliran), Wild (pilih warna), Wild Draw Four (+4, pilih warna, & lewati giliran).",
                "Aturan UNO & House Rules" to "Saat kartu tersisa 1, tekan tombol 'UNO!' sebelum giliran selesai. Jika opsi 'Penalti Lupa UNO' aktif dan tombol tidak ditekan, pemain mendapat +2 kartu. Opsi 'Tumpuk +2/+4' adalah house rule opsional yang bisa dinyalakan di Lobby.",
                "Desain Orisinal" to "Seluruh kartu menggunakan desain vektor & warna orisinal Flux Party tanpa aset berhak cipta."
            )
        ),
        GameCatalogItem(
            id = GameId.UNO_FLIP,
            title = "UNO Flip",
            tagline = "Kartu dua sisi! Mainkan kartu Flip untuk membalik permainan ke Sisi Gelap.",
            playersLabel = "2–8 Pemain / vs Bot",
            maxPlayers = 8,
            minPlayers = 2,
            supportsBot = true,
            botHonestyNote = "Bot hanya melihat kartunya sendiri pada sisi aktif dan memilih kartu sah secara sederhana.",
            accentStart = FluxPurple,
            accentEnd = FluxPink,
            rulesTitle = "Aturan & Petunjuk UNO Flip",
            rulesSections = listOf(
                "Mekanik Dua Sisi" to "Setiap kartu memiliki Sisi Terang (Merah, Biru, Hijau, Kuning) dan Sisi Gelap (Pink, Teal, Oranye, Ungu). Semua tangan pemain tersembunyi di balik layar giliran lokal.",
                "Kartu Aksi Sisi Terang" to "Draw One (+1), Skip (lewati 1 pemain), Reverse (balik arah), Flip (balik semua kartu ke Sisi Gelap), Wild, dan Wild Draw Two (+2).",
                "Kartu Aksi Sisi Gelap" to "Draw Five (+5 & lewati), Skip Everyone (semua lawan dilewati sehingga Anda jalan lagi!), Reverse, Flip (kembali ke Sisi Terang), Wild, dan Wild Draw Color (lawan menarik kartu hingga mendapat warna pilihan Anda)."
            )
        ),
        GameCatalogItem(
            id = GameId.UNO_NO_MERCY,
            title = "UNO No Mercy",
            tagline = "Penalti ekstrem hingga +10, tukar tangan, dan eliminasi batas 25 kartu!",
            playersLabel = "2–8 Pemain / vs Bot",
            maxPlayers = 8,
            minPlayers = 2,
            supportsBot = true,
            botHonestyNote = "Bot mengikuti aturan penumpukan penalti dan pemilihan warna terbanyak di tangan.",
            accentStart = FluxPink,
            accentEnd = FluxPurple,
            rulesTitle = "Aturan & Petunjuk UNO No Mercy",
            rulesSections = listOf(
                "Mercy Rule (Eliminasi 25 Kartu)" to "Jika jumlah kartu seorang pemain mencapai 25 kartu atau lebih, pemain tersebut langsung tereliminasi dari ronde! Pemain terakhir yang bertahan atau yang pertama menghabiskan kartu menang.",
                "Penumpukan Penalti (Stacking)" to "Kartu penalti (+2, +4, Wild +6, Wild +10) dapat ditumpuk dengan kartu penalti yang nilainya sama atau lebih besar untuk meneruskan total penalti ke pemain berikutnya.",
                "Kartu Khusus yang Diterapkan" to "• Discard All: Buang semua kartu berwarna sama di tangan sekaligus.\n• Skip Everyone: Lewati semua lawan dan langsung jalan lagi.\n• 0 (Oper Tangan): Semua pemain mengoper seluruh kartunya ke pemain berikutnya sesuai arah giliran.\n• 7 (Tukar Tangan): Pilih pemain lain untuk bertukar seluruh kartu.\n• Wild Color Roulette: Pilih warna; pemain berikutnya menarik kartu hingga mendapat warna tersebut (tanpa stacking).",
                "Catatan Ruleset" to "Aturan mengikuti inti No Mercy yang didokumentasikan di atas secara konsisten; kartu fisik opsional lain di luar daftar di atas tidak disertakan."
            )
        ),
        GameCatalogItem(
            id = GameId.DRAW_GUESS,
            title = "Tebak Gambar",
            tagline = "Semua pemain pilih kata, gambar 50 detik, tunggu semua selesai, lalu tebak 40 detik!",
            playersLabel = "2–8 Pemain / Online",
            maxPlayers = 8,
            minPlayers = 2,
            supportsBot = false,
            botHonestyNote = "Mendukung mode Lokal (Pass & Play) dan Mabar Online lintas jaringan melalui kode ruang.",
            accentStart = FluxCyan,
            accentEnd = FluxBlue,
            rulesTitle = "Aturan & Petunjuk Tebak Gambar",
            rulesSections = listOf(
                "Semua Pemain Memilih Kata" to "Di awal ronde, setiap pemain memilih kata rahasia masing-masing sebelum sesi menggambar dimulai.",
                "Fase Menggambar (50 Detik)" to "Tersedia palet warna lengkap, 4 ukuran kuas, tombol Hapus (penghapus), Undo, Hapus Semua, dan Selesai Gambar. Jika seorang pemain selesai lebih cepat, permainan menunggu semua pemain selesai menggambar atau waktu 50 detik habis.",
                "Fase Menebak (40 Detik)" to "Saat fase menebak, gambar ditampilkan bersama nama Pembuat Gambar. Pembuat gambar dilarang menebak gambar miliknya sendiri (dan dalam mode 2 Tim, hanya tim lawan yang menebak)."
            )
        ),
        GameCatalogItem(
            id = GameId.POKER,
            title = "Capsa Banting",
            tagline = "Big Two 3–4 pemain! 3♦ mulai duluan, urutan 3–A–2 & Wajik < Keriting < Hati < Sekop.",
            playersLabel = "3–4 Pemain / vs Bot",
            maxPlayers = 4,
            minPlayers = 3,
            supportsBot = true,
            botHonestyNote = "Bot memilih kombinasi sah terendah untuk menghemat kartu kuat seperti 2 dan Bomb.",
            accentStart = FluxMint,
            accentEnd = FluxAmber,
            rulesTitle = "Aturan Capsa Banting (Big Two)",
            rulesSections = listOf(
                "Persiapan & Pembagian" to "Min 3, maks 4 pemain. 1 deck 52 kartu tanpa joker. Urutan angka: 3 < 4 < 5 < 6 < 7 < 8 < 9 < 10 < J < Q < K < A < 2 (2 paling tinggi). Urutan bunga: Wajik (♦) < Keriting (♣) < Hati (♥) < Sekop (♠). 4 pemain = 13 kartu; 3 pemain = 17 kartu (1 kartu sisa dibuang tertutup).",
                "Kombinasi Sah" to "Single (1), Pair (2 sama), Tris (3 sama), Straight (5 urut, tanpa 2), Flush (5 bunga sama), Full House (3+2), Bomb (4 sama), dan Straight Flush (5 urut bunga sama). Urutan 5-kartu/Bomb: Straight < Flush < Full House < Bomb < Straight Flush.",
                "Jalan Pertama & Giliran" to "Pemegang 3 Wajik (3♦) wajib jalan pertama dengan kombinasi yang mengandung 3♦. Giliran searah jarum jam dan harus melawan jenis & jumlah yang sama namun lebih tinggi (atau Bomb / Straight Flush). Seri angka ditentukan bunga tertinggi.",
                "Aturan Pass & Menang" to "Pass tidak menggugurkan pemain — pemain boleh masuk lagi di putaran sama jika ada yang melempar lebih tinggi. Jika semua pemain aktif lain Pass, pemenang putaran bebas membuka kombinasi baru. Pemain pertama yang menghabiskan kartu menjadi Juara 1, dilanjut Juara 2, 3, (dan 4)."
            )
        )
    )

    fun getById(id: GameId): GameCatalogItem = items.first { it.id == id }
}
