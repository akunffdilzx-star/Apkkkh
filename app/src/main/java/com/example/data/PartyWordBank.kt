package com.example.data

enum class WordCategory(val label: String) {
    ALL("Campuran"),
    ANIMALS("Hewan"),
    FOOD("Makanan & Minuman"),
    PROFESSIONS("Profesi"),
    OBJECTS("Benda Sehari-hari"),
    PLACES("Tempat & Wisata"),
    ENTERTAINMENT("Film & Musik")
}

enum class WordDifficulty(val label: String, val seconds: Int, val basePoints: Int) {
    EASY("Mudah", 60, 100),
    MEDIUM("Sedang", 45, 150),
    HARD("Sulit", 30, 220)
}

data class WordPrompt(
    val word: String,
    val category: WordCategory,
    val difficulty: WordDifficulty,
    val hint: String
)

object PartyWordBank {
    val words: List<WordPrompt> = listOf(
        // Hewan
        WordPrompt("Komodo", WordCategory.ANIMALS, WordDifficulty.EASY, "Kadal raksasa asli Indonesia"),
        WordPrompt("Kupu-kupu", WordCategory.ANIMALS, WordDifficulty.EASY, "Serangga bersayap warna-warni"),
        WordPrompt("Pinguin", WordCategory.ANIMALS, WordDifficulty.EASY, "Burung kutub yang tidak bisa terbang"),
        WordPrompt("Bunglon", WordCategory.ANIMALS, WordDifficulty.MEDIUM, "Reptil yang bisa mengubah warna tubuh"),
        WordPrompt("Trenggiling", WordCategory.ANIMALS, WordDifficulty.HARD, "Mamalia bersisik pemakan semut"),
        WordPrompt("Gurita", WordCategory.ANIMALS, WordDifficulty.MEDIUM, "Hewan laut berlengan delapan"),
        WordPrompt("Orangutan", WordCategory.ANIMALS, WordDifficulty.EASY, "Primata berambut jingga dari Kalimantan"),
        WordPrompt("Kuda Nil", WordCategory.ANIMALS, WordDifficulty.MEDIUM, "Mamalia besar yang suka berendam di sungai"),

        // Makanan & Minuman
        WordPrompt("Rendang", WordCategory.FOOD, WordDifficulty.EASY, "Hidangan daging berbumbu santan khas Minang"),
        WordPrompt("Martabak", WordCategory.FOOD, WordDifficulty.EASY, "Jajanan malam manis atau berisi telur"),
        WordPrompt("Es Cendol", WordCategory.FOOD, WordDifficulty.MEDIUM, "Minuman dingin dengan gula merah dan santan"),
        WordPrompt("Klepon", WordCategory.FOOD, WordDifficulty.MEDIUM, "Kue hijau bulat berisi gula merah cair"),
        WordPrompt("Croissant", WordCategory.FOOD, WordDifficulty.HARD, "Roti berlapis berbentuk bulan sabit"),
        WordPrompt("Sate Lilit", WordCategory.FOOD, WordDifficulty.HARD, "Kuliner daging cincang khas Bali"),
        WordPrompt("Bakso", WordCategory.FOOD, WordDifficulty.EASY, "Bola daging kuah hangat favorit semua orang"),
        WordPrompt("Gado-gado", WordCategory.FOOD, WordDifficulty.MEDIUM, "Salad sayuran Nusantara dengan bumbu kacang"),

        // Profesi
        WordPrompt("Astronot", WordCategory.PROFESSIONS, WordDifficulty.EASY, "Penjelajah luar angkasa"),
        WordPrompt("Arsitek", WordCategory.PROFESSIONS, WordDifficulty.MEDIUM, "Perancang bangunan dan gedung"),
        WordPrompt("Koki", WordCategory.PROFESSIONS, WordDifficulty.EASY, "Ahli memasak di dapur profesional"),
        WordPrompt("Kurator", WordCategory.PROFESSIONS, WordDifficulty.HARD, "Pengelola koleksi museum atau galeri seni"),
        WordPrompt("Pemadam Kebakaran", WordCategory.PROFESSIONS, WordDifficulty.EASY, "Petugas penyelamat saat terjadi api"),
        WordPrompt("Sutradara", WordCategory.PROFESSIONS, WordDifficulty.MEDIUM, "Pengarah adegan dalam pembuatan film"),
        WordPrompt("Apoteker", WordCategory.PROFESSIONS, WordDifficulty.MEDIUM, "Ahli peracik dan pemberi obat"),

        // Benda Sehari-hari
        WordPrompt("Payung", WordCategory.OBJECTS, WordDifficulty.EASY, "Pelindung dari hujan atau terik matahari"),
        WordPrompt("Kompas", WordCategory.OBJECTS, WordDifficulty.MEDIUM, "Alat penunjuk arah mata angin"),
        WordPrompt("Teleskop", WordCategory.OBJECTS, WordDifficulty.MEDIUM, "Alat untuk melihat benda langit yang jauh"),
        WordPrompt("Termos", WordCategory.OBJECTS, WordDifficulty.EASY, "Wadah penyimpan air panas atau dingin"),
        WordPrompt("Metronom", WordCategory.OBJECTS, WordDifficulty.HARD, "Alat penentu tempo untuk pemain musik"),
        WordPrompt("Senter", WordCategory.OBJECTS, WordDifficulty.EASY, "Lampu genggam bertenaga baterai"),
        WordPrompt("Kamera", WordCategory.OBJECTS, WordDifficulty.EASY, "Alat untuk mengambil foto dan video"),

        // Tempat & Wisata
        WordPrompt("Bandara", WordCategory.PLACES, WordDifficulty.EASY, "Tempat pesawat lepas landas dan mendarat"),
        WordPrompt("Mercusuar", WordCategory.PLACES, WordDifficulty.MEDIUM, "Menara cahaya pemandu kapal di pantai"),
        WordPrompt("Candi Borobudur", WordCategory.PLACES, WordDifficulty.EASY, "Monumen Buddha terbesar di Jawa Tengah"),
        WordPrompt("Planetarium", WordCategory.PLACES, WordDifficulty.HARD, "Kubah teater simulasi langit dan bintang"),
        WordPrompt("Perpustakaan", WordCategory.PLACES, WordDifficulty.EASY, "Gedung tenang penuh koleksi buku"),
        WordPrompt("Stasiun", WordCategory.PLACES, WordDifficulty.EASY, "Tempat pemberhentian kereta api"),

        // Film & Musik
        WordPrompt("Gitar Akustik", WordCategory.ENTERTAINMENT, WordDifficulty.EASY, "Alat musik petik berdawai enam"),
        WordPrompt("Orkestra", WordCategory.ENTERTAINMENT, WordDifficulty.MEDIUM, "Kelompok besar pemain musik klasik"),
        WordPrompt("Animasi", WordCategory.ENTERTAINMENT, WordDifficulty.EASY, "Film dari rangkaian gambar bergerak"),
        WordPrompt("Saksofon", WordCategory.ENTERTAINMENT, WordDifficulty.HARD, "Alat musik tiup logam berlekuk"),
        WordPrompt("Panggung", WordCategory.ENTERTAINMENT, WordDifficulty.EASY, "Area tempat konser atau teater berlangsung")
    )

    data class DrawPromptItem(
        val word: String,
        val category: String
    )

    val drawPromptItems: List<DrawPromptItem> = listOf(
        // Hewan (20)
        DrawPromptItem("Kucing", "Hewan"),
        DrawPromptItem("Anjing", "Hewan"),
        DrawPromptItem("Gajah", "Hewan"),
        DrawPromptItem("Jerapah", "Hewan"),
        DrawPromptItem("Kelinci", "Hewan"),
        DrawPromptItem("Singa", "Hewan"),
        DrawPromptItem("Panda", "Hewan"),
        DrawPromptItem("Pinguin", "Hewan"),
        DrawPromptItem("Kura-kura", "Hewan"),
        DrawPromptItem("Ikan Hiu", "Hewan"),
        DrawPromptItem("Gurita", "Hewan"),
        DrawPromptItem("Kupu-kupu", "Hewan"),
        DrawPromptItem("Lebah", "Hewan"),
        DrawPromptItem("Burung Hantu", "Hewan"),
        DrawPromptItem("Buaya", "Hewan"),
        DrawPromptItem("Katak", "Hewan"),
        DrawPromptItem("Lumba-lumba", "Hewan"),
        DrawPromptItem("Monyet", "Hewan"),
        DrawPromptItem("Sapi", "Hewan"),
        DrawPromptItem("Ayam", "Hewan"),

        // Benda (20)
        DrawPromptItem("Payung", "Benda"),
        DrawPromptItem("Gunting", "Benda"),
        DrawPromptItem("Senter", "Benda"),
        DrawPromptItem("Kamera", "Benda"),
        DrawPromptItem("Jam Dinding", "Benda"),
        DrawPromptItem("Kacamata", "Benda"),
        DrawPromptItem("Kunci", "Benda"),
        DrawPromptItem("Gembok", "Benda"),
        DrawPromptItem("Pensil", "Benda"),
        DrawPromptItem("Buku", "Benda"),
        DrawPromptItem("Lampu", "Benda"),
        DrawPromptItem("Kursi", "Benda"),
        DrawPromptItem("Meja", "Benda"),
        DrawPromptItem("Botol", "Benda"),
        DrawPromptItem("Cangkir", "Benda"),
        DrawPromptItem("Topi", "Benda"),
        DrawPromptItem("Sepatu", "Benda"),
        DrawPromptItem("Ransel", "Benda"),
        DrawPromptItem("Telepon", "Benda"),
        DrawPromptItem("Kompas", "Benda"),

        // Makanan & Buah (20)
        DrawPromptItem("Apel", "Makanan & Buah"),
        DrawPromptItem("Pisang", "Makanan & Buah"),
        DrawPromptItem("Semangka", "Makanan & Buah"),
        DrawPromptItem("Nanas", "Makanan & Buah"),
        DrawPromptItem("Stroberi", "Makanan & Buah"),
        DrawPromptItem("Anggur", "Makanan & Buah"),
        DrawPromptItem("Wortel", "Makanan & Buah"),
        DrawPromptItem("Brokoli", "Makanan & Buah"),
        DrawPromptItem("Pizza", "Makanan & Buah"),
        DrawPromptItem("Burger", "Makanan & Buah"),
        DrawPromptItem("Donat", "Makanan & Buah"),
        DrawPromptItem("Es Krim", "Makanan & Buah"),
        DrawPromptItem("Kue Tar", "Makanan & Buah"),
        DrawPromptItem("Telur Ceplok", "Makanan & Buah"),
        DrawPromptItem("Bakso", "Makanan & Buah"),
        DrawPromptItem("Sate", "Makanan & Buah"),
        DrawPromptItem("Mi Instan", "Makanan & Buah"),
        DrawPromptItem("Roti", "Makanan & Buah"),
        DrawPromptItem("Permen", "Makanan & Buah"),
        DrawPromptItem("Cokelat", "Makanan & Buah"),

        // Kendaraan (14)
        DrawPromptItem("Mobil", "Kendaraan"),
        DrawPromptItem("Sepeda", "Kendaraan"),
        DrawPromptItem("Motor", "Kendaraan"),
        DrawPromptItem("Bus", "Kendaraan"),
        DrawPromptItem("Truk", "Kendaraan"),
        DrawPromptItem("Kereta Api", "Kendaraan"),
        DrawPromptItem("Pesawat", "Kendaraan"),
        DrawPromptItem("Helikopter", "Kendaraan"),
        DrawPromptItem("Roket", "Kendaraan"),
        DrawPromptItem("Kapal Laut", "Kendaraan"),
        DrawPromptItem("Perahu", "Kendaraan"),
        DrawPromptItem("Kapal Selam", "Kendaraan"),
        DrawPromptItem("Balon Udara", "Kendaraan"),
        DrawPromptItem("Skuter", "Kendaraan"),

        // Alam & Cuaca (14)
        DrawPromptItem("Matahari", "Alam & Cuaca"),
        DrawPromptItem("Bulan Sabit", "Alam & Cuaca"),
        DrawPromptItem("Bintang", "Alam & Cuaca"),
        DrawPromptItem("Pelangi", "Alam & Cuaca"),
        DrawPromptItem("Awan", "Alam & Cuaca"),
        DrawPromptItem("Petir", "Alam & Cuaca"),
        DrawPromptItem("Gunung", "Alam & Cuaca"),
        DrawPromptItem("Pohon Kelapa", "Alam & Cuaca"),
        DrawPromptItem("Bunga", "Alam & Cuaca"),
        DrawPromptItem("Kaktus", "Alam & Cuaca"),
        DrawPromptItem("Daun", "Alam & Cuaca"),
        DrawPromptItem("Jamur", "Alam & Cuaca"),
        DrawPromptItem("Api", "Alam & Cuaca"),
        DrawPromptItem("Ombak", "Alam & Cuaca"),

        // Olahraga & Musik (12)
        DrawPromptItem("Bola Sepak", "Olahraga & Musik"),
        DrawPromptItem("Bola Basket", "Olahraga & Musik"),
        DrawPromptItem("Raket", "Olahraga & Musik"),
        DrawPromptItem("Piala", "Olahraga & Musik"),
        DrawPromptItem("Medali", "Olahraga & Musik"),
        DrawPromptItem("Gitar", "Olahraga & Musik"),
        DrawPromptItem("Drum", "Olahraga & Musik"),
        DrawPromptItem("Piano", "Olahraga & Musik"),
        DrawPromptItem("Biola", "Olahraga & Musik"),
        DrawPromptItem("Terompet", "Olahraga & Musik"),
        DrawPromptItem("Mikrofon", "Olahraga & Musik"),
        DrawPromptItem("Headphone", "Olahraga & Musik"),

        // Bangunan (12)
        DrawPromptItem("Rumah", "Bangunan"),
        DrawPromptItem("Kastil", "Bangunan"),
        DrawPromptItem("Mercusuar", "Bangunan"),
        DrawPromptItem("Menara", "Bangunan"),
        DrawPromptItem("Jembatan", "Bangunan"),
        DrawPromptItem("Tenda", "Bangunan"),
        DrawPromptItem("Iglo", "Bangunan"),
        DrawPromptItem("Piramida", "Bangunan"),
        DrawPromptItem("Sekolah", "Bangunan"),
        DrawPromptItem("Kincir Angin", "Bangunan"),
        DrawPromptItem("Masjid", "Bangunan"),
        DrawPromptItem("Candi", "Bangunan")
    )

    val drawPrompts: List<String> = drawPromptItems.map { it.word }

    fun drawCategoryFor(word: String): String {
        return drawPromptItems.firstOrNull { it.word.equals(word, ignoreCase = true) }?.category ?: "Umum"
    }

    fun wordsFor(category: WordCategory, difficulty: WordDifficulty): List<WordPrompt> {
        val byCat = if (category == WordCategory.ALL) words else words.filter { it.category == category }
        val byDiff = byCat.filter { it.difficulty == difficulty }
        return if (byDiff.isNotEmpty()) byDiff else byCat
    }
}
