package com.example.games.wordguess

import com.example.data.WordDifficulty
import kotlin.random.Random

enum class WordChainCategory(val label: String, val hint: String) {
    RANDOM("Acak Kategori", "Kategori berganti otomatis setiap ronde"),
    ANIMALS("Hewan", "Contoh: Domba, Ayam, Macan"),
    OBJECTS("Benda", "Contoh: Meja, Lemari, Kunci"),
    COUNTRIES("Negara", "Contoh: Indonesia, Jepang, Brasil"),
    FRUITS("Buah", "Contoh: Apel, Mangga, Durian"),
    FOOD("Makanan", "Contoh: Rendang, Bakso, Soto"),
    CITIES("Kota", "Contoh: Jakarta, Bandung, Tokyo"),
    PROFESSIONS("Profesi", "Contoh: Dokter, Guru, Pilot");

    companion object {
        val concreteCategories: List<WordChainCategory> =
            entries.filter { it != RANDOM }
    }
}

enum class WordPhase {
    ACTIVE_TURN,
    ROUND_RESULT,
    FINAL_RESULTS
}

data class WordChainEntry(
    val playerName: String,
    val word: String,
    val startLetter: Char,
    val endLetter: Char,
    val pointsEarned: Int,
    val categoryLabel: String = ""
)

data class WordPlayerScore(
    val name: String,
    val score: Int = 0
)

data class WordGuessState(
    val players: List<WordPlayerScore>,
    val difficulty: WordDifficulty,
    val totalRounds: Int,
    val currentRound: Int = 1,
    val currentPlayerIndex: Int = 0,
    val phase: WordPhase = WordPhase.ACTIVE_TURN,
    val selectedCategory: WordChainCategory = WordChainCategory.RANDOM,
    val activeCategory: WordChainCategory = WordChainCategory.ANIMALS,
    val startingLetter: Char,
    val requiredLetter: Char,
    val chain: List<WordChainEntry> = emptyList(),
    val usedWords: Set<String> = emptySet(),
    val remainingSeconds: Int = difficulty.seconds,
    val guessInput: String = "",
    val errorMessage: String? = null,
    val pendingOverrideWord: String? = null,
    val lastEliminatedOrPassed: String? = null
) {
    val currentPlayer: WordPlayerScore get() = players[currentPlayerIndex]
}

object WordGuessEngine {
    // Common letters that have plentiful Indonesian entries across categories
    private val validStartLetters = "ABCDEFGHIJKLMNPRST".toList()

    private val categoryDictionaries: Map<WordChainCategory, Set<String>> = mapOf(
        WordChainCategory.ANIMALS to setOf(
            "ayam", "anjing", "angsa", "anoa", "antelope", "albatros",
            "babi", "badak", "banteng", "bintang laut", "buaya", "bebek", "beruang", "bunglon", "burung", "belalang", "bekantan", "biawak",
            "cicak", "cacing", "cumi", "capung", "cheetah", "cendrawasih",
            "domba", "dugong", "dinosaurus", "dolphin", "derkuku",
            "elang", "entok", "emu",
            "flamingo", "ferret",
            "gajah", "gagak", "gorila", "gurita", "garuda", "gabus",
            "harimau", "hiu", "hamster", "hyena", "hiena",
            "ikan", "iguana", "itik", "impala",
            "jerapah", "jaguar", "jangkrik", "jalak",
            "kucing", "kuda", "kambing", "kelinci", "komodo", "kangguru", "kanguru", "kodok", "katak", "kepiting", "kura", "kura-kura", "kupu", "kupu-kupu", "koala", "kadal", "kalkun", "keledai", "kerbau", "kijang", "kancil",
            "laba", "laba-laba", "lebah", "lalat", "landak", "lumba", "lumba-lumba", "lutung", "lele", "lipan", "llama",
            "macan", "monyet", "merpati", "musang", "marmut", "merak", "marmot", "mako", "mujaer",
            "nyamuk", "naga", "nila", "nuri", "narwhal",
            "orangutan", "onta", "otter", "orca",
            "paus", "panda", "pinguin", "penguin", "pelikan", "penyu", "pipit", "puma", "panter", "puyuh",
            "rusa", "rubah", "rayap", "rajawali", "rakun", "salmon",
            "sapi", "singa", "serigala", "semut", "siput", "sotong", "serangga", "salamander", "siamang",
            "tikus", "tupai", "tokek", "trenggiling", "tapir", "tawon", "tuna", "teripang", "tarantula",
            "ular", "udang", "unta", "ulat", "undur-undur",
            "walet", "walrus", "wombat", "zebra"
        ),
        WordChainCategory.OBJECTS to setOf(
            "amplop", "alarm", "antena", "asbak", "aquarium", "akuarium", "angklung", "aneka", "atap",
            "buku", "bantal", "bola", "botol", "baju", "bangku", "boneka", "baterai", "blender", "berkas", "bedak", "bel",
            "cangkir", "cermin", "celana", "cat", "cincin", "cerek", "colokan", "catur",
            "dompet", "dasi", "drum", "dinding", "dandang", "dapur",
            "ember", "engsel", "elektronik", "eskalator", "etalase",
            "foto", "flashdisk", "faktur", "filter",
            "gelas", "garpu", "gunting", "guling", "gitar", "gembok", "gerobak", "gayung", "gorden", "gaun", "gergaji",
            "handuk", "helm", "hp", "handphone", "headset", "hanger", "harmonika",
            "ikat pinggang", "isolasi", "inhaler", "infus",
            "jam", "jaket", "jendela", "jurnal", "jarum", "jas", "jaring", "jepit",
            "kursi", "kunci", "kaca", "kacamata", "kasur", "kompor", "kulkas", "kipas", "kamera", "kalender", "kartu", "kalung", "koper", "komputer", "kertas", "kapak", "keramik", "kuali", "kabel", "kantong", "kemeja", "kaos", "kuas", "kotak",
            "lampu", "lemari", "laptop", "lilin", "laci", "lensa", "lonceng", "layang", "loyang",
            "meja", "mobil", "motor", "mug", "masker", "mikrofon", "mic", "monitor", "mouse", "mangkuk", "mangkok", "matras", "mesin", "meteran", "magnet",
            "nota", "nampan", "neon", "net", "neraca",
            "obeng", "oven", "ongkos", "organ",
            "pintu", "piring", "pensil", "pulpen", "pena", "penghapus", "penggaris", "payung", "panci", "pisau", "paku", "palu", "pita", "papan", "pakaian", "perahu", "pesawat", "piano", "poster", "pot", "printer", "pouch", "powerbank",
            "rak", "radio", "remote", "rantai", "roda", "ransel", "roket", "rapor",
            "sendok", "sepatu", "sandal", "sofa", "selimut", "sprei", "sikat", "sabun", "sisir", "speaker", "sepeda", "senter", "serbet", "stiker", "suling", "sapu", "setrika", "sarung", "stampel", "stapler",
            "tas", "topi", "tali", "telepon", "televisi", "tv", "tisu", "termos", "teko", "tenda", "tang", "tong", "tinta", "toples", "tikar", "tablet", "tombol", "trofi", "teropong",
            "uang", "ulasan", "ulekan", "ukulele",
            "vas", "ventilator", "violin", "voucher",
            "wajan", "webcam", "wig", "wesel"
        ),
        WordChainCategory.COUNTRIES to setOf(
            "indonesia", "india", "inggris", "italia", "irak", "iran", "irlandia", "islandia", "israel",
            "amerika", "argentina", "australia", "austria", "afrika selatan", "afganistan", "albania", "aljazair", "andorra", "angola", "armenia", "azerbaijan", "arab saudi",
            "belanda", "belgia", "brasil", "brazil", "brunei", "bulgaria", "bolivia", "bangladesh", "bahrain", "bhutan", "bosnia",
            "cina", "china", "chile", "cili", "ceko", "czech",
            "denmark", "dominika",
            "ekuador", "estonia", "etiopia", "ethiopia",
            "filipina", "finlandia", "fiji",
            "ghana", "georgia", "guatemala", "guinea", "gabon", "gambia",
            "hungaria", "honduras", "haiti",
            "jepang", "jerman", "jamaika", "yordania",
            "kanada", "korea", "korea selatan", "korea utara", "kamboja", "kolombia", "kroasia", "kuba", "kenya", "kuwait", "kazakhstan", "katar",
            "laos", "latvia", "lebanon", "libya", "lithuania", "luksemburg",
            "malaysia", "meksiko", "mesir", "maroko", "myanmar", "mongolia", "monako", "maladewa", "madagaskar", "malta", "moldova",
            "norwegia", "nigeria", "nepal", "nikaragua", "niger", "namibia",
            "oman",
            "prancis", "perancis", "portugal", "polandia", "pakistan", "palestina", "panama", "peru", "paraguay", "papua nugini",
            "qatar",
            "rusia", "rumania", "romania", "rwanda",
            "singapura", "spanyol", "swedia", "swiss", "selandia baru", "senegal", "serbia", "siria", "slowakia", "slovenia", "somalia", "srilanka", "sudan", "suriname",
            "thailand", "turki", "taiwan", "tanzania", "tunisia", "timor leste", "togo", "tonga", "tiongkok",
            "ukraina", "uganda", "uruguay", "uzbekistan", "uni emirat arab",
            "vietnam", "venezuela", "vatikan",
            "yaman", "yunani", "yordania", "zambia", "zimbabwe"
        ),
        WordChainCategory.FRUITS to setOf(
            "apel", "anggur", "alpukat", "aprikot", "asam", "arbei",
            "belimbing", "bengkoang", "blueberry", "berry", "blackberi",
            "ceri", "cempedak", "citrus", "cranberi",
            "durian", "duku", "delima", "dates",
            "enau", "elderberi",
            "frambos", "feijoa",
            "guava", "gandaria", "grapefruit",
            "huckleberry",
            "jambu", "jambu air", "jambu biji", "jeruk", "jeruk nipis", "jeruk bali", "juwet",
            "kelapa", "kiwi", "kurma", "kedondong", "kelengkeng", "kemang", "kersen", "kesemek", "kokosan", "kundang", "kolang kaling",
            "lemon", "leci", "langsat", "labu", "lontar", "limau",
            "mangga", "melon", "manggis", "markisa", "matoa", "mengkudu", "murbei",
            "nanas", "nangka", "nektarin",
            "olive", "orange",
            "pisang", "pepaya", "pir", "persik", "plum", "pamelo",
            "rambutan", "raspberry", "rasberi",
            "semangka", "salak", "sawo", "sirsak", "srikaya", "stroberi", "sukun", "starfruit",
            "tomat", "terong belanda", "timun suri", "tamarind", "tin",
            "ubi", "yuzu", "zaitun"
        ),
        WordChainCategory.FOOD to setOf(
            "ayam goreng", "ayam bakar", "asinan", "arem", "abon",
            "bakso", "batagor", "bubur", "burger", "bakmi", "bihun", "biskuit", "bolu", "brownies", "bakwan", "bebek goreng", "botok", "brem",
            "cireng", "cilok", "coto", "capcay", "croissant", "cokelat", "combro", "cendol",
            "donat", "dimsum", "dendeng", "dadar", "dodol",
            "empal", "es krim", "es teler",
            "fuyunghai",
            "gado", "gado-gado", "gulai", "gorengan", "gudeg", "getuk", "geprek",
            "hamburger", "hotdog", "hunkwe",
            "ikan bakar", "ikan goreng", "indomie",
            "jagung bakar", "jamur", "jenang", "jengkol",
            "ketoprak", "ketupat", "karedok", "klepon", "kerupuk", "kwetiau", "kue", "kebab", "kari", "krengsengan", "kolak", "kerak telor",
            "lontong", "lumpia", "lemper", "lasagna", "laksa", "lupis", "lalapan",
            "mie", "mi", "mie goreng", "martabak", "mendoan", "mochi", "macaroni",
            "nasi", "nasi goreng", "nasi uduk", "nasi padang", "nasi kuning", "nugget", "nagasari", "nastar",
            "opor", "omelet", "onde", "onde-onde", "otak-otak",
            "pempek", "pecel", "pizza", "pasta", "pisang goreng", "pastel", "pudding", "puding", "perkedel", "papeda", "putu", "pancake", "pie",
            "rendang", "rawon", "roti", "ramen", "risol", "rujak", "rempeyek",
            "soto", "sate", "siomay", "seblak", "sushi", "steak", "spaghetti", "sandwich", "serabi", "semur", "sup", "sop", "salad", "sayur asem", "sosis",
            "tempe", "tahu", "tahu gejrot", "telur", "tekwan", "tongseng", "tape", "timlo", "taco", "terang bulan", "tumpeng",
            "udon", "urap", "waffle", "wonton", "wingko"
        ),
        WordChainCategory.CITIES to setOf(
            "ambon", "amsterdam", "athena", "auckland",
            "bandung", "bogor", "bekasi", "batam", "banjarmasin", "balikpapan", "bengkulu", "bali", "blitar", "bontang", "bangkok", "berlin", "beijing", "boston", "barcelona", "brussels", "budapest", "bukit tinggi",
            "cirebon", "cimahi", "cilegon", "chicago", "cairo", "canberra",
            "depok", "denpasar", "dumai", "dubai", "delhi", "dublin", "doha",
            "ende", "edinburgh",
            "flores", "frankfurt", "florence",
            "garut", "gorontalo", "gresik", "geneva", "glasgow",
            "helsinki", "hongkong", "houston", "hanoi",
            "indramayu", "istanbul", "incheon",
            "jakarta", "jambi", "jayapura", "jember", "jepara", "jogja", "jeddah",
            "kediri", "kupang", "kendari", "karawang", "klaten", "kudus", "kyoto", "kuala lumpur", "kairo",
            "lampung", "lombok", "lhokseumawe", "london", "lisbon", "los angeles", "lima", "lyon",
            "medan", "makassar", "malang", "manado", "mataram", "magelang", "madiun", "mojokerto", "madrid", "manila", "milan", "melbourne", "moskow", "mumbai", "munich", "miami",
            "nganjuk", "nairobi", "naples", "new york",
            "osaka", "oslo", "ottawa", "oxford",
            "padang", "palembang", "pekanbaru", "pontianak", "palu", "pangkalpinang", "pekalongan", "purwokerto", "pasuruan", "probolinggo", "pariaman", "paris", "perth", "praha", "penang",
            "riau", "rangkasbitung", "roma", "rotterdam", "riyadh",
            "surabaya", "semarang", "solo", "surakarta", "serang", "sidoarjo", "sukabumi", "samarinda", "singkawang", "sorong", "salatiga", "subang", "seoul", "sydney", "singapura", "shanghai", "stockholm", "sofia",
            "tangerang", "tasikmalaya", "tegal", "tarakan", "ternate", "tidore", "tuban", "tokyo", "toronto", "taipei", "teheran",
            "ubud", "ungaran", "vienna", "venezia", "vancouver", "warsawa", "wina", "wellington",
            "yogyakarta", "zurich"
        ),
        WordChainCategory.PROFESSIONS to setOf(
            "arsitek", "akuntan", "aktor", "aktris", "apoteker", "atlet", "astronaut", "astronom", "admin", "animator", "advokat",
            "bidan", "barista", "blogger", "bendahara", "butcher", "baker", "buruh",
            "chef", "cameraman", "cleaning service",
            "dokter", "dosen", "desainer", "direktur", "detektif", "developer", "diplomat", "dalang",
            "editor", "engineer", "ekonom",
            "fotografer", "farmasis", "fisikawan", "filsuf",
            "guru", "grafis", "gubernur", "geolog", "guard",
            "hakim", "humas", "host", "hrd",
            "insinyur", "ilustrator", "influenser", "influencer", "imam", "inspector",
            "jaksa", "jurnalis", "juru masak", "juru parkir", "juru tulis",
            "koki", "kasir", "karyawan", "kurir", "kapten", "konsultan", "komikus", "komposer", "kopilot", "kiper", "kontraktor", "koordinator",
            "lurah", "librarian", "lawyer",
            "montir", "masinis", "manajer", "menteri", "musisi", "model", "moderator", "mekanik", "marketing", "makeup artist",
            "nelayan", "notaris", "nakhoda", "novelis", "nurse",
            "operator", "ophthalmologist", "ortodontis",
            "pilot", "polisi", "perawat", "petani", "pedagang", "penulis", "pelukis", "penyanyi", "programmer", "pengacara", "psikolog", "pramugari", "pramugara", "pemadam", "penjahit", "pegawai", "penerjemah", "presenter", "produser", "peneliti", "pengusaha", "pelaut", "pustakawan",
            "reporter", "resepsionis", "rektor", "regiser",
            "supir", "sopir", "satpam", "sekretaris", "seniman", "sutradara", "staf", "sales", "scientist", "stylist", "sastrawan",
            "tentara", "teknisi", "translator", "trainer", "tutor", "terapis", "teller", "tukang", "tukang kayu", "tukang las", "tukang cukur",
            "ustadz", "ulama", "veterinarian", "videografer", "vokalis", "wali kota", "wartawan", "web developer", "youtuber"
        )
    )

    fun pickConcreteCategory(
        selected: WordChainCategory,
        random: Random = Random.Default
    ): WordChainCategory {
        return if (selected == WordChainCategory.RANDOM) {
            WordChainCategory.concreteCategories[random.nextInt(WordChainCategory.concreteCategories.size)]
        } else {
            selected
        }
    }

    fun randomStartingLetter(
        category: WordChainCategory = WordChainCategory.ANIMALS,
        random: Random = Random.Default
    ): Char {
        val dict = categoryDictionaries[category]
        val availableLetters = if (!dict.isNullOrEmpty()) {
            validStartLetters.filter { letter ->
                dict.any { it.startsWith(letter, ignoreCase = true) }
            }.ifEmpty { validStartLetters }
        } else {
            validStartLetters
        }
        return availableLetters[random.nextInt(availableLetters.size)]
    }

    fun normalizeWord(text: String): String {
        return text.trim()
            .lowercase()
            .replace(Regex("\\s+"), " ")
    }

    fun extractFirstLetter(word: String): Char? {
        return normalizeWord(word).firstOrNull { it.isLetter() }?.uppercaseChar()
    }

    fun extractLastLetter(word: String): Char? {
        return normalizeWord(word).lastOrNull { it.isLetter() }?.uppercaseChar()
    }

    fun isWordInCategory(normalizedWord: String, category: WordChainCategory): Boolean {
        val dict = categoryDictionaries[category] ?: return true
        if (normalizedWord in dict) return true
        // Allow simple Indonesian word-without-space/hyphen matches or base headwords
        val compact = normalizedWord.replace("-", " ").trim()
        if (compact in dict) return true
        val noSpace = normalizedWord.replace(" ", "").replace("-", "")
        return dict.any { entry -> entry.replace(" ", "").replace("-", "") == noSpace }
    }

    fun suggestExamples(category: WordChainCategory, startingLetter: Char, limit: Int = 2): List<String> {
        val dict = categoryDictionaries[category] ?: return emptyList()
        return dict.filter { it.startsWith(startingLetter, ignoreCase = true) }
            .sorted()
            .take(limit)
            .map { it.uppercase() }
    }

    fun createInitialState(
        playerNames: List<String>,
        difficulty: WordDifficulty,
        totalRounds: Int = 5,
        category: WordChainCategory = WordChainCategory.RANDOM,
        random: Random = Random.Default
    ): WordGuessState {
        val concrete = pickConcreteCategory(category, random)
        val letter = randomStartingLetter(concrete, random)
        return WordGuessState(
            players = playerNames.map { WordPlayerScore(it) },
            difficulty = difficulty,
            totalRounds = totalRounds,
            currentRound = 1,
            currentPlayerIndex = 0,
            phase = WordPhase.ACTIVE_TURN,
            selectedCategory = category,
            activeCategory = concrete,
            startingLetter = letter,
            requiredLetter = letter,
            remainingSeconds = difficulty.seconds
        )
    }

    fun submitWord(
        state: WordGuessState,
        rawInput: String,
        bypassCategoryDict: Boolean = false
    ): WordGuessState {
        if (state.phase != WordPhase.ACTIVE_TURN) return state

        val normalized = normalizeWord(rawInput)
        if (normalized.isBlank()) {
            return state.copy(errorMessage = "Masukkan kata terlebih dahulu.", pendingOverrideWord = null)
        }
        if (normalized.length < 2 || !normalized.all { it.isLetter() || it == '-' || it == ' ' }) {
            return state.copy(errorMessage = "Kata minimal 2 huruf dan hanya boleh berisi huruf.", pendingOverrideWord = null)
        }
        val firstChar = extractFirstLetter(normalized)
        val lastChar = extractLastLetter(normalized)
        if (firstChar == null || lastChar == null) {
            return state.copy(errorMessage = "Kata tidak valid.", pendingOverrideWord = null)
        }
        if (firstChar != state.requiredLetter) {
            return state.copy(
                errorMessage = "Kata harus diawali huruf '${state.requiredLetter}'!",
                pendingOverrideWord = null
            )
        }
        if (normalized in state.usedWords) {
            return state.copy(
                errorMessage = "Kata '$rawInput' sudah pernah dipakai di ronde ini!",
                pendingOverrideWord = null
            )
        }

        val activeCat = state.activeCategory
        if (!bypassCategoryDict && !isWordInCategory(normalized, activeCat)) {
            val examples = suggestExamples(activeCat, state.requiredLetter, 2)
            val exampleText = if (examples.isNotEmpty()) " (Contoh: ${examples.joinToString(", ")})" else ""
            return state.copy(
                errorMessage = "'${rawInput.trim().uppercase()}' belum ada di kamus ${activeCat.label}$exampleText. Jika kata valid menurut pemain lain, tekan 'Terima (Valid)'.",
                pendingOverrideWord = normalized
            )
        }

        val pts = calculatePoints(state.difficulty, state.remainingSeconds)
        val updatedPlayers = state.players.toMutableList()
        val active = updatedPlayers[state.currentPlayerIndex]
        updatedPlayers[state.currentPlayerIndex] = active.copy(score = active.score + pts)

        val displayWord = rawInput.trim().replace(Regex("\\s+"), " ").uppercase()
        val entry = WordChainEntry(
            playerName = active.name,
            word = displayWord,
            startLetter = firstChar,
            endLetter = lastChar,
            pointsEarned = pts,
            categoryLabel = activeCat.label
        )

        val nextIdx = (state.currentPlayerIndex + 1) % updatedPlayers.size
        return state.copy(
            players = updatedPlayers,
            currentPlayerIndex = nextIdx,
            requiredLetter = lastChar,
            chain = state.chain + entry,
            usedWords = state.usedWords + normalized,
            remainingSeconds = state.difficulty.seconds,
            guessInput = "",
            errorMessage = null,
            pendingOverrideWord = null,
            lastEliminatedOrPassed = null
        )
    }

    fun handlePassOrTimeout(state: WordGuessState, reason: String): WordGuessState {
        if (state.phase != WordPhase.ACTIVE_TURN) return state
        val failingPlayer = state.currentPlayer.name
        return state.copy(
            phase = WordPhase.ROUND_RESULT,
            guessInput = "",
            errorMessage = null,
            pendingOverrideWord = null,
            lastEliminatedOrPassed = "$failingPlayer $reason pada kategori ${state.activeCategory.label} huruf '${state.requiredLetter}'."
        )
    }

    fun advanceToNextRound(state: WordGuessState, random: Random = Random.Default): WordGuessState {
        if (state.currentRound >= state.totalRounds) {
            return state.copy(phase = WordPhase.FINAL_RESULTS)
        }
        val nextCategory = pickConcreteCategory(state.selectedCategory, random)
        val nextLetter = randomStartingLetter(nextCategory, random)
        val nextStarter = (state.currentRound) % state.players.size
        return state.copy(
            currentRound = state.currentRound + 1,
            currentPlayerIndex = nextStarter,
            phase = WordPhase.ACTIVE_TURN,
            activeCategory = nextCategory,
            startingLetter = nextLetter,
            requiredLetter = nextLetter,
            chain = emptyList(),
            usedWords = emptySet(),
            remainingSeconds = state.difficulty.seconds,
            guessInput = "",
            errorMessage = null,
            pendingOverrideWord = null,
            lastEliminatedOrPassed = null
        )
    }

    fun calculatePoints(difficulty: WordDifficulty, remainingSeconds: Int): Int {
        return difficulty.basePoints + (remainingSeconds * 2)
    }
}
