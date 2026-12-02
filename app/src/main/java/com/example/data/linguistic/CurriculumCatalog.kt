package com.example.data.linguistic

import com.example.data.model.CurriculumLevel
import com.example.data.model.CurriculumSection
import com.example.data.model.CurriculumUnit
import com.example.data.model.DictionaryEntry
import com.example.data.model.ExerciseFormat
import com.example.data.model.ExerciseQuestion
import com.example.data.model.MatchPair
import com.example.data.model.NodeType

/**
 * Full SALINGO curriculum architecture:
 * - 3 Sections: TUNAS (A1-inspired), BEBALE (A2-inspired), KRAMA (B1-inspired)
 * - 12 Thematic Units (4 per section)
 * - 48 Core Levels (4 per unit)
 *
 * Only units backed by validated dictionary entries are marked active (`isContentValidated = true`).
 * Unvalidated future levels preserve the structural roadmap without fabricating Sasak vocabulary.
 */
object CurriculumCatalog {

    fun buildCurriculumForPathway(pathwayId: String): List<CurriculumSection> {
        val isAlusPathway = pathwayId == SasakLinguisticCatalog.PATHWAY_BASA_ALUS
        val isUnmapped = pathwayId == SasakLinguisticCatalog.PATHWAY_LAINNYA

        val sections = listOf(
            CurriculumSection(
                id = "S1",
                sectionNumber = 1,
                name = "TUNAS",
                cefrInspiredTarget = "Target Internal Terinspirasi A1",
                description = "Fondasi percakapan dasar: sapaan, perkenalan diri, keluarga, angka, makanan, dan kalimat sederhana.",
                units = listOf(
                    buildUnit(
                        unitNumber = 1,
                        sectionId = "S1",
                        title = "Sapaan & Perkenalan",
                        subtitle = "Menyapa dengan hangat dan memperkenalkan diri",
                        introduction = "Pelajari sapaan sopan masyarakat Sasak seperti 'Sugeng rauh', 'Tabeq', serta cara menanyakan kabar dan menyebut nama diri.",
                        objectives = listOf(
                            "Menggunakan sapaan dasar dan ungkapan terima kasih Bahasa Sasak",
                            "Membedakan pronomina dasar (tiang, aku, side) sesuai lawan bicara",
                            "Memperkenalkan nama dan asal kampung secara sederhana"
                        ),
                        culturalNote = "Kata 'Tiang' dan 'Side' lazim dipakai lintas dialek saat berbicara sopan kepada orang yang baru dikenal atau lebih tua.",
                        vocabIds = listOf("ss_001", "ss_002", "ss_003", "ss_004", "ss_005", "ss_006", "ss_007", "ss_008", "ss_009", "ss_010", "ss_011", "ss_012", "ss_014"),
                        isValidated = !isUnmapped,
                        levelSpecs = listOf(
                            LevelSpec("Sapaan Hangat Sasak", "Mengenal sapaan dasar & ucapan sopan", NodeType.STAR_LESSON, listOf("ss_001", "ss_002", "ss_003", "ss_011")),
                            LevelSpec("Menanyakan Kabar", "Memahami kata tanya kabar & jawaban sehari-hari", NodeType.BOOK_MATERIAL, listOf("ss_004", "ss_005", "ss_012", "ss_014")),
                            LevelSpec("Memperkenalkan Diri", "Menyebut nama dengan ragam biasa dan sopan", NodeType.HEADPHONES_LISTENING, listOf("ss_006", "ss_007", "ss_008", "ss_009", "ss_010")),
                            LevelSpec("Evaluasi Unit 1", "Uji penguasaan sapaan dan perkenalan diri", NodeType.TROPHY_ASSESSMENT, listOf("ss_001", "ss_002", "ss_003", "ss_006", "ss_009"))
                        )
                    ),
                    buildUnit(
                        unitNumber = 2,
                        sectionId = "S1",
                        title = "Keluarga & Lingkungan Rumah",
                        subtitle = "Mengenal anggota keluarga dan tempat tinggal",
                        introduction = "Kenali sebutan kekerabatan khas Sasak seperti Inaq, Amaq, Papuq, serta konsep Bale dan Gubuk dalam kehidupan masyarakat Lombok.",
                        objectives = listOf(
                            "Menyebut anggota keluarga inti dan kakek/nenek dalam Bahasa Sasak",
                            "Memahami istilah rumah (bale) dan kampung (gubuk)",
                            "Menyusun kalimat sederhana tentang keluarga"
                        ),
                        culturalNote = "'Papuq' digunakan baik untuk kakek maupun nenek di banyak wilayah Lombok, menunjukkan penghormatan terhadap generasi sepuh.",
                        vocabIds = listOf("ss_016", "ss_017", "ss_018", "ss_019", "ss_020", "ss_021", "ss_022", "ss_023", "ss_024"),
                        isValidated = !isUnmapped,
                        levelSpecs = listOf(
                            LevelSpec("Orang Tua & Sesepuh", "Mengenal Inaq, Amaq, dan Papuq", NodeType.STAR_LESSON, listOf("ss_016", "ss_017", "ss_018", "ss_023")),
                            LevelSpec("Saudara & Sahabat", "Mengenal Kakaq, Ariq, Kanak, dan Batur", NodeType.BOOK_MATERIAL, listOf("ss_019", "ss_020", "ss_021", "ss_022")),
                            LevelSpec("Latihan Ulang Keluarga", "Memantapkan kosakata keluarga dan gubuk", NodeType.DUMBBELL_REVIEW, listOf("ss_016", "ss_018", "ss_021", "ss_023", "ss_024")),
                            LevelSpec("Evaluasi Unit 2", "Uji penguasaan tema keluarga & rumah", NodeType.TROPHY_ASSESSMENT, listOf("ss_016", "ss_017", "ss_019", "ss_020", "ss_024"))
                        )
                    ),
                    buildUnit(
                        unitNumber = 3,
                        sectionId = "S1",
                        title = "Angka & Hidangan Sasak",
                        subtitle = "Berhitung dasar dan mengenal kuliner Lombok",
                        introduction = "Pelajari angka dasar Bahasa Sasak (sekek, due, telu, lime, pituq) dan kosakata makan minum sehari-hari seperti nasiq, aiq, jaje, dan rasa pedis.",
                        objectives = listOf(
                            "Menggunakan bilangan dasar Sasak dalam percakapan sederhana",
                            "Mengenal kata kerja makan (mangan) dan minum (nginem)",
                            "Menyebut hidangan dan rasa khas kuliner Lombok"
                        ),
                        culturalNote = "Kuliner Sasak identik dengan rasa 'pedis' (pedas) dan kebersamaan saat menikmati hidangan di 'berugak'.",
                        vocabIds = listOf("ss_025", "ss_026", "ss_027", "ss_028", "ss_029", "ss_030", "ss_031", "ss_032", "ss_033", "ss_034", "ss_035"),
                        isValidated = !isUnmapped,
                        levelSpecs = listOf(
                            LevelSpec("Mengenal Angka Dasar", "Belajar sekek, due, telu, lime, dan pituq", NodeType.STAR_LESSON, listOf("ss_025", "ss_026", "ss_027", "ss_028", "ss_029")),
                            LevelSpec("Makan & Minum", "Menggunakan aiq, nasiq, mangan, dan nginem", NodeType.BOOK_MATERIAL, listOf("ss_030", "ss_031", "ss_032", "ss_033")),
                            LevelSpec("Jaje & Cita Rasa", "Mengenal jaje dan rasa pedis kuliner Lombok", NodeType.HEADPHONES_LISTENING, listOf("ss_031", "ss_034", "ss_035", "ss_025", "ss_026")),
                            LevelSpec("Evaluasi Unit 3", "Uji penguasaan angka dan makanan", NodeType.TROPHY_ASSESSMENT, listOf("ss_025", "ss_027", "ss_030", "ss_032", "ss_034"))
                        )
                    ),
                    buildUnit(
                        unitNumber = 4,
                        sectionId = "S1",
                        title = "Kata Kerja & Kalimat Dasar",
                        subtitle = "Menceritakan aktivitas harian sederhana",
                        introduction = "Rangkai kata kerja pokok seperti lalo (pergi), rauh (datang), lampaq (berjalan), tindok (tidur), gitaq (melihat), dan dengah (mendengar).",
                        objectives = listOf(
                            "Menguasai kata kerja aktivitas harian Bahasa Sasak",
                            "Menyusun kalimat aktif sederhana subjek + predikat + keterangan",
                            "Memahami variasi leksikal umum di kamus NTB 2017 & Selong 2025"
                        ),
                        culturalNote = "Pada Kamus Kecamatan Selong (2025), kata 'lampaq' sering dipakai untuk berjalan/melangkah selain kata umum 'lalo' (pergi).",
                        vocabIds = listOf("ss_036", "ss_037", "ss_038", "ss_039", "ss_040", "ss_041"),
                        isValidated = !isUnmapped,
                        levelSpecs = listOf(
                            LevelSpec("Pergi, Datang & Berjalan", "Menggunakan lalo, rauh, dan lampaq", NodeType.STAR_LESSON, listOf("ss_036", "ss_037", "ss_041", "ss_023")),
                            LevelSpec("Indra & Istirahat", "Menggunakan gitaq, dengah, dan tindok", NodeType.BOOK_MATERIAL, listOf("ss_038", "ss_039", "ss_040", "ss_018")),
                            LevelSpec("Latihan Kalimat Harian", "Latihan ulang menyusun kalimat sederhana", NodeType.DUMBBELL_REVIEW, listOf("ss_036", "ss_038", "ss_039", "ss_040", "ss_041")),
                            LevelSpec("Evaluasi Bagian TUNAS", "Evaluasi akhir Unit 4 & Bagian 1", NodeType.TROPHY_ASSESSMENT, listOf("ss_001", "ss_016", "ss_030", "ss_036", "ss_039"))
                        )
                    )
                )
            ),
            CurriculumSection(
                id = "S2",
                sectionNumber = 2,
                name = "BEBALE",
                cefrInspiredTarget = "Target Internal Terinspirasi A2",
                description = "Komunikasi keseharian di ruang sosial: pasar tradisional, belanja, arah mata angin, alam, pertanian, dan layanan umum.",
                units = listOf(
                    buildUnit(
                        unitNumber = 5,
                        sectionId = "S2",
                        title = "Peken & Transaksi Harian",
                        subtitle = "Berbelanja dengan ramah di pasar tradisional",
                        introduction = "Pelajari ungkapan menanyakan harga (pira aji), membeli (beli), uang (kepeng), dan percakapan sopan di peken (pasar tradisional).",
                        objectives = listOf(
                            "Menanyakan harga barang dengan kata 'pira' dan 'aji'",
                            "Menggunakan kosakata transaksi dasar (peken, beli, kepeng)",
                            "Menggabungkan angka dan kosakata belanja dalam kalimat utuh"
                        ),
                        culturalNote = "Di pasar tradisional Lombok (peken), menyapa penjual dengan panggilan kekerabatan seperti 'Inaq' atau 'Kakaq' mencerminkan keakraban.",
                        vocabIds = listOf("ss_042", "ss_043", "ss_044", "ss_045", "ss_046", "ss_034"),
                        isValidated = !isUnmapped,
                        levelSpecs = listOf(
                            LevelSpec("Suasana Peken", "Mengenal peken, beli, dan jaje", NodeType.STAR_LESSON, listOf("ss_042", "ss_045", "ss_034", "ss_025")),
                            LevelSpec("Menanyakan Harga", "Menggunakan pira, aji, dan kepeng", NodeType.BOOK_MATERIAL, listOf("ss_043", "ss_044", "ss_046", "ss_026")),
                            LevelSpec("Simulasi Belanja", "Latihan dialog singkat transaksi pasar", NodeType.HEADPHONES_LISTENING, listOf("ss_042", "ss_043", "ss_044", "ss_045", "ss_046")),
                            LevelSpec("Evaluasi Unit 5", "Uji penguasaan kosakata pasar & belanja", NodeType.TROPHY_ASSESSMENT, listOf("ss_042", "ss_043", "ss_044", "ss_045", "ss_046"))
                        )
                    ),
                    buildUnit(
                        unitNumber = 6,
                        sectionId = "S2",
                        title = "Arah, Alam & Pertanian",
                        subtitle = "Orientasi mata angin khas Lombok dan alam desa",
                        introduction = "Pahami orientasi arah masyarakat Sasak—daya (utara/arah gunung), lauq (selatan/arah laut), timuq (timur), bat (barat)—serta kosakata bangket, ujan, dan segare.",
                        objectives = listOf(
                            "Memahami empat arah mata angin utama Bahasa Sasak",
                            "Mengenal kosakata pertanian dan cuaca (bangket, ujan, segare)",
                            "Mendeskripsikan letak tempat di Pulau Lombok secara sederhana"
                        ),
                        culturalNote = "Orientasi 'daya' (hulu/gunung) dan 'lauq' (hilir/laut) berakar kuat pada geografi Pulau Lombok dengan Gunung Rinjani sebagai poros utara.",
                        vocabIds = listOf("ss_047", "ss_048", "ss_049", "ss_050", "ss_051", "ss_052", "ss_053"),
                        isValidated = !isUnmapped,
                        levelSpecs = listOf(
                            LevelSpec("Empat Arah Lombok", "Mengenal daya, lauq, timuq, dan bat", NodeType.STAR_LESSON, listOf("ss_047", "ss_048", "ss_049", "ss_050")),
                            LevelSpec("Bangket, Ujan & Segare", "Kosakata pertanian, cuaca, dan laut", NodeType.BOOK_MATERIAL, listOf("ss_051", "ss_052", "ss_053", "ss_024")),
                            LevelSpec("Latihan Arah & Alam", "Latihan ulang menunjukkan letak tempat", NodeType.DUMBBELL_REVIEW, listOf("ss_047", "ss_048", "ss_049", "ss_051", "ss_052")),
                            LevelSpec("Evaluasi Unit 6", "Uji penguasaan arah dan alam Lombok", NodeType.TROPHY_ASSESSMENT, listOf("ss_047", "ss_048", "ss_050", "ss_051", "ss_053"))
                        )
                    ),
                    buildUnit(
                        unitNumber = 7,
                        sectionId = "S2",
                        title = "Layanan Kesehatan & Cuaca",
                        subtitle = "Menyampaikan kondisi tubuh dan kesehatan",
                        introduction = "Unit ini disiapkan untuk kosakata layanan kesehatan, gejala ringan, dan perubahan cuaca setelah verifikasi korpus kamus rampung.",
                        objectives = listOf(
                            "Menyampaikan kondisi kesehatan secara sopan",
                            "Mengenal istilah fasilitas kesehatan dasar",
                            "Memahami perubahan cuaca musiman"
                        ),
                        culturalNote = "Konten unit ini menunggu validasi tambahan dari korpus kamus agar seluruh kosakata tetap akurat.",
                        vocabIds = listOf("ss_058", "ss_052"),
                        isValidated = false,
                        levelSpecs = listOf(
                            LevelSpec("Kondisi Kesehatan Dasar", "Menunggu validasi korpus kamus", NodeType.STAR_LESSON, emptyList()),
                            LevelSpec("Di Puskesmas & Klinik", "Menunggu validasi korpus kamus", NodeType.BOOK_MATERIAL, emptyList()),
                            LevelSpec("Cuaca & Aktivitas", "Menunggu validasi korpus kamus", NodeType.DUMBBELL_REVIEW, emptyList()),
                            LevelSpec("Evaluasi Unit 7", "Menunggu validasi korpus kamus", NodeType.TROPHY_ASSESSMENT, emptyList())
                        )
                    ),
                    buildUnit(
                        unitNumber = 8,
                        sectionId = "S2",
                        title = "Wisata & Percakapan Harian",
                        subtitle = "Berinteraksi di destinasi budaya dan alam Lombok",
                        introduction = "Unit ini memuat percakapan pariwisata berkelanjutan, kerajinan tenun, dan interaksi sehari-hari yang sedang dalam tahap validasi.",
                        objectives = listOf(
                            "Memandu percakapan sederhana tentang wisata budaya Lombok",
                            "Menanyakan rute dan rekomendasi tempat lokal",
                            "Memahami ungkapan keramahan masyarakat setempat"
                        ),
                        culturalNote = "SALINGO hanya mengaktifkan pelajaran setelah kosakata dan contoh kalimat terverifikasi dari kamus rujukan.",
                        vocabIds = listOf("ss_061", "ss_062"),
                        isValidated = false,
                        levelSpecs = listOf(
                            LevelSpec("Menjelajah Desa Adat", "Menunggu validasi korpus kamus", NodeType.STAR_LESSON, emptyList()),
                            LevelSpec("Kerajinan Tenun Sasak", "Menunggu validasi korpus kamus", NodeType.BOOK_MATERIAL, emptyList()),
                            LevelSpec("Dialog Wisata Harian", "Menunggu validasi korpus kamus", NodeType.HEADPHONES_LISTENING, emptyList()),
                            LevelSpec("Evaluasi Bagian BEBALE", "Menunggu validasi korpus kamus", NodeType.TROPHY_ASSESSMENT, emptyList())
                        )
                    )
                )
            ),
            CurriculumSection(
                id = "S3",
                sectionNumber = 3,
                name = "KRAMA",
                cefrInspiredTarget = "Target Internal Terinspirasi B1",
                description = "Basa Sasak Alus, etika berbicara dengan sesepuh, percakapan formal, layanan publik, keramahan, dan pemahaman lintas dialek.",
                units = listOf(
                    buildUnit(
                        unitNumber = 9,
                        sectionId = "S3",
                        title = "Dasar Basa Sasak Alus",
                        subtitle = "Tingkatan tutur halus & kesantunan berbahasa",
                        introduction = "Pelajari ragam Basa Sasak Alus (speech register): pelungguh, tiang, madaran, lungguh, matur, dan sampun untuk situasi hormat.",
                        objectives = listOf(
                            "Membedakan padanan kata Biasa vs Alus (mangan → madaran, aoq → nggih, ndeq → nten)",
                            "Menggunakan pronomina hormat 'pelungguh' dan 'tiang'",
                            "Menyampaikan ajakan sopan dengan 'silaq' dan 'ngiring'"
                        ),
                        culturalNote = "Basa Sasak Alus bukan dialek geografis, melainkan tingkatan tutur kesantunan yang digunakan lintas wilayah di Pulau Lombok.",
                        vocabIds = listOf("ss_054", "ss_055", "ss_056", "ss_057", "ss_013", "ss_015", "ss_064"),
                        isValidated = !isUnmapped,
                        levelSpecs = listOf(
                            LevelSpec("Pronomina & Jawaban Alus", "Mengenal pelungguh, tiang, nggih, dan nten", NodeType.STAR_LESSON, listOf("ss_054", "ss_006", "ss_013", "ss_015")),
                            LevelSpec("Tindakan dalam Basa Alus", "Menggunakan madaran, lungguh, matur, dan sampun", NodeType.BOOK_MATERIAL, listOf("ss_055", "ss_056", "ss_057", "ss_064")),
                            LevelSpec("Latihan Padanan Alus", "Membedakan ragam biasa dan ragam halus", NodeType.DUMBBELL_REVIEW, listOf("ss_054", "ss_055", "ss_056", "ss_013", "ss_015")),
                            LevelSpec("Evaluasi Unit 9", "Uji penguasaan dasar Basa Sasak Alus", NodeType.TROPHY_ASSESSMENT, listOf("ss_054", "ss_055", "ss_056", "ss_057", "ss_064"))
                        )
                    ),
                    buildUnit(
                        unitNumber = 10,
                        sectionId = "S3",
                        title = "Tata Krama & Bertutur dengan Sesepuh",
                        subtitle = "Etika bertamu, keramahan berugak, dan ungkapan hormat",
                        introduction = "Praktikkan tata krama bertutur kepada orang tua dan sesepuh: menerima tamu di berugak, menanyakan kabar kesehatan (sungkan), dan mendampingi tamu (ngiring).",
                        objectives = listOf(
                            "Menggunakan ungkapan keramahan menerima tamu di berugak",
                            "Menggunakan kata 'sungkan' dan 'ngiring' dalam konteks sopan",
                            "Memahami nilai gotong royong dalam tradisi 'begawai'"
                        ),
                        culturalNote = "Menyambut tamu dengan 'Sugeng rauh, silaq lungguh leq berugak' adalah wujud keramahan khas masyarakat Sasak.",
                        vocabIds = listOf("ss_058", "ss_059", "ss_060", "ss_061", "ss_062", "ss_001", "ss_003"),
                        isValidated = !isUnmapped,
                        levelSpecs = listOf(
                            LevelSpec("Keramahan di Berugak", "Menyambut tamu dengan silaq, lungguh, dan berugak", NodeType.STAR_LESSON, listOf("ss_001", "ss_056", "ss_061", "ss_003")),
                            LevelSpec("Hormat kepada Sesepuh", "Menggunakan sungkan, ngiring, dan begawai", NodeType.BOOK_MATERIAL, listOf("ss_058", "ss_059", "ss_062", "ss_057")),
                            LevelSpec("Simulasi Tutur Santun", "Latihan menyimak & merangkai kalimat sopan", NodeType.HEADPHONES_LISTENING, listOf("ss_058", "ss_059", "ss_060", "ss_061", "ss_054")),
                            LevelSpec("Evaluasi Unit 10", "Uji penguasaan tata krama & tutur sesepuh", NodeType.TROPHY_ASSESSMENT, listOf("ss_058", "ss_059", "ss_061", "ss_062", "ss_003"))
                        )
                    ),
                    buildUnit(
                        unitNumber = 11,
                        sectionId = "S3",
                        title = "Layanan Publik & Percakapan Formal",
                        subtitle = "Komunikasi santun di ruang layanan masyarakat",
                        introduction = "Unit ini disiapkan untuk percakapan formal di balai desa, forum musyawarah, dan layanan publik setelah validasi korpus selesai.",
                        objectives = listOf(
                            "Menyampaikan maksud dan permohonan secara formal",
                            "Memahami istilah kelembagaan dan layanan masyarakat",
                            "Menerapkan tata krama forum resmi"
                        ),
                        culturalNote = "Konten belum diaktifkan karena menunggu verifikasi penuh terhadap entri kamus rujukan.",
                        vocabIds = listOf("ss_057", "ss_059"),
                        isValidated = false,
                        levelSpecs = listOf(
                            LevelSpec("Bertutur di Balai Desa", "Menunggu validasi korpus kamus", NodeType.STAR_LESSON, emptyList()),
                            LevelSpec("Musyawarah & Adat", "Menunggu validasi korpus kamus", NodeType.BOOK_MATERIAL, emptyList()),
                            LevelSpec("Latihan Percakapan Formal", "Menunggu validasi korpus kamus", NodeType.DUMBBELL_REVIEW, emptyList()),
                            LevelSpec("Evaluasi Unit 11", "Menunggu validasi korpus kamus", NodeType.TROPHY_ASSESSMENT, emptyList())
                        )
                    ),
                    buildUnit(
                        unitNumber = 12,
                        sectionId = "S3",
                        title = "Pemahaman Lintas Dialek Sasak",
                        subtitle = "Mengenali persamaan dan perbedaan variasi tutur Lombok",
                        introduction = "Unit akhir untuk membandingkan variasi leksikal lintas dialek (Ngeno-Ngene, Meno-Mene, Ngeto-Ngete, Kuto-Kute, Meriaq-Meriku) berbasis pemetaan resmi.",
                        objectives = listOf(
                            "Memahami variasi pronomina dan kosakata antarwilayah",
                            "Menghargai keunikan dialek tanpa mencampur klasifikasi kamus",
                            "Mengukur kesiapan komunikasi lintas wilayah di Pulau Lombok"
                        ),
                        culturalNote = "Pemetaan lintas dialek disusun bertahap berdasarkan data terverifikasi tanpa asumsi padanan sepihak.",
                        vocabIds = listOf("ss_060", "ss_008", "ss_006"),
                        isValidated = false,
                        levelSpecs = listOf(
                            LevelSpec("Peta Variasi Pronomina", "Menunggu validasi korpus kamus", NodeType.STAR_LESSON, emptyList()),
                            LevelSpec("Leksikon Wilayah Utara & Selatan", "Menunggu validasi korpus kamus", NodeType.BOOK_MATERIAL, emptyList()),
                            LevelSpec("Dialog Lintas Dialek", "Menunggu validasi korpus kamus", NodeType.HEADPHONES_LISTENING, emptyList()),
                            LevelSpec("Evaluasi Akhir KRAMA", "Menunggu validasi korpus kamus", NodeType.TROPHY_ASSESSMENT, emptyList())
                        )
                    )
                )
            )
        )

        // For Basa Sasak Alus pathway, emphasize Section 3 (KRAMA) first while preserving all 3 sections / 12 units / 48 levels
        return if (isAlusPathway) {
            listOf(sections[2], sections[0], sections[1])
        } else {
            sections
        }
    }

    private data class LevelSpec(
        val title: String,
        val objective: String,
        val nodeType: NodeType,
        val vocabIds: List<String>
    )

    private fun buildUnit(
        unitNumber: Int,
        sectionId: String,
        title: String,
        subtitle: String,
        introduction: String,
        objectives: List<String>,
        culturalNote: String,
        vocabIds: List<String>,
        isValidated: Boolean,
        levelSpecs: List<LevelSpec>
    ): CurriculumUnit {
        val unitId = "U$unitNumber"
        val startLevelNum = (unitNumber - 1) * 4 + 1
        val levels = levelSpecs.mapIndexed { idx, spec ->
            val levelNum = startLevelNum + idx
            val levelId = "L$levelNum"
            val exercises = if (isValidated && spec.vocabIds.isNotEmpty()) {
                generateValidatedExercises(
                    levelId = levelId,
                    vocabIds = spec.vocabIds,
                    unitVocabIds = vocabIds,
                    nodeType = spec.nodeType
                )
            } else {
                emptyList()
            }
            CurriculumLevel(
                id = levelId,
                levelNumber = levelNum,
                unitId = unitId,
                title = spec.title,
                objective = spec.objective,
                durationMinutes = if (spec.nodeType == NodeType.TROPHY_ASSESSMENT) 7 else 5,
                nodeType = spec.nodeType,
                isContentValidated = isValidated && exercises.isNotEmpty(),
                vocabularyEntryIds = spec.vocabIds,
                exercises = exercises
            )
        }

        return CurriculumUnit(
            id = unitId,
            unitNumber = unitNumber,
            sectionId = sectionId,
            title = title,
            subtitle = subtitle,
            introduction = introduction,
            learningObjectives = objectives,
            culturalOrRegisterNote = culturalNote,
            vocabularyEntryIds = vocabIds,
            levels = levels,
            isContentValidated = isValidated
        )
    }

    /**
     * Generates 10 structured exercises per active lesson session (~5-7 minutes)
     * exclusively from validated DictionaryEntry records without fabricating words.
     * Covers all 6 formats: Multiple Choice, Match Pairs, Word Bank, Fill in the Blank,
     * Translation, and Listening (with honest phonetic/transcript support when native audio
     * files are not yet bundled).
     */
    private fun generateValidatedExercises(
        levelId: String,
        vocabIds: List<String>,
        unitVocabIds: List<String>,
        nodeType: NodeType
    ): List<ExerciseQuestion> {
        val entries = vocabIds.mapNotNull { SasakLinguisticCatalog.entryById[it] }
        if (entries.isEmpty()) return emptyList()

        val distractorPool = (unitVocabIds.mapNotNull { SasakLinguisticCatalog.entryById[it] } +
            SasakLinguisticCatalog.dictionaryEntries).distinctBy { it.entryId }

        val questions = mutableListOf<ExerciseQuestion>()

        // Q1: Multiple Choice — Sasak -> Indonesian
        val e0 = entries[0]
        questions += makeMultipleChoiceSasakToIndo("${levelId}_q1", e0, distractorPool)

        // Q2: Multiple Choice — Indonesian -> Sasak
        val e1 = entries[1 % entries.size]
        questions += makeMultipleChoiceIndoToSasak("${levelId}_q2", e1, distractorPool)

        // Q3: Match Pairs (4 validated pairs)
        val pairEntries = (entries + distractorPool.filter { it.entryId !in vocabIds })
            .distinctBy { it.entryId }
            .take(4)
        questions += ExerciseQuestion(
            id = "${levelId}_q3",
            format = ExerciseFormat.MATCH_PAIRS,
            prompt = "Pasangkan kosakata Bahasa Sasak dengan arti Bahasa Indonesianya",
            matchPairs = pairEntries.map { MatchPair(it.normalizedDisplayForm, simplifyMeaning(it.indonesianMeaning)) },
            explanation = pairEntries.joinToString(" • ") { "${it.normalizedDisplayForm} = ${simplifyMeaning(it.indonesianMeaning)}" },
            sourceNote = pairEntries.first().sourceDocument
        )

        // Q4: Fill in the Blank from authentic dictionary example sentence
        val blankEntry = entries.firstOrNull {
            it.exampleSentence.contains(it.originalVocabulary, ignoreCase = true)
        } ?: e0
        questions += makeFillInBlank("${levelId}_q4", blankEntry, distractorPool)

        // Q5: Word Bank — arrange authentic Sasak sentence
        val wbEntry = entries[2 % entries.size]
        questions += makeWordBank("${levelId}_q5", wbEntry)

        // Q6: Listening comprehension (plays verified audio if available, otherwise guided phonetic listening card)
        val listenEntry = if (nodeType == NodeType.HEADPHONES_LISTENING) entries[0] else entries[3 % entries.size]
        questions += makeListeningQuestion("${levelId}_q6", listenEntry, distractorPool)

        // Q7: Multiple Choice (register/meaning awareness)
        val e2 = entries[2 % entries.size]
        questions += makeMultipleChoiceSasakToIndo("${levelId}_q7", e2, distractorPool)

        // Q8: Translation — Indonesian -> Sasak word/phrase
        val transEntry = entries[1 % entries.size]
        questions += ExerciseQuestion(
            id = "${levelId}_q8",
            format = ExerciseFormat.TRANSLATION,
            prompt = "Terjemahkan ke dalam Bahasa Sasak:",
            highlightText = simplifyMeaning(transEntry.indonesianMeaning),
            correctAnswer = transEntry.originalVocabulary,
            acceptableAnswers = listOf(
                transEntry.originalVocabulary,
                transEntry.normalizedDisplayForm,
                transEntry.originalVocabulary.replace("q", "k"),
                transEntry.originalVocabulary.replace("q", "'")
            ).distinct(),
            explanation = "'${simplifyMeaning(transEntry.indonesianMeaning)}' dalam Bahasa Sasak adalah '${transEntry.normalizedDisplayForm}' (${transEntry.speechRegister.displayLabel}).",
            sourceNote = "${transEntry.sourceDocument} — ${transEntry.sourcePage}",
            phoneticHint = transEntry.pronunciationNote
        )

        // Q9: Fill in the Blank (second item)
        val blankEntry2 = entries.lastOrNull {
            it.entryId != blankEntry.entryId && it.exampleSentence.contains(it.originalVocabulary, ignoreCase = true)
        } ?: entries.last()
        questions += makeFillInBlank("${levelId}_q9", blankEntry2, distractorPool)

        // Q10: Word Bank or Final Translation review
        val finalEntry = entries.last()
        questions += if (nodeType == NodeType.TROPHY_ASSESSMENT) {
            ExerciseQuestion(
                id = "${levelId}_q10",
                format = ExerciseFormat.TRANSLATION,
                prompt = "Terjemahkan kata Sasak berikut ke Bahasa Indonesia:",
                highlightText = finalEntry.normalizedDisplayForm,
                correctAnswer = simplifyMeaning(finalEntry.indonesianMeaning),
                acceptableAnswers = finalEntry.indonesianMeaning
                    .split(";", "/", ",")
                    .map { it.substringBefore("(").trim() }
                    .filter { it.isNotBlank() },
                explanation = "'${finalEntry.normalizedDisplayForm}' berarti '${finalEntry.indonesianMeaning}'. Contoh: \"${finalEntry.exampleSentence}\" (${finalEntry.exampleTranslation}).",
                sourceNote = finalEntry.sourceDocument
            )
        } else {
            makeWordBank("${levelId}_q10", finalEntry)
        }

        return questions
    }

    private fun makeMultipleChoiceSasakToIndo(
        id: String,
        target: DictionaryEntry,
        pool: List<DictionaryEntry>
    ): ExerciseQuestion {
        val correct = simplifyMeaning(target.indonesianMeaning)
        val distractors = pool
            .filter { it.entryId != target.entryId }
            .map { simplifyMeaning(it.indonesianMeaning) }
            .distinct()
            .filter { !it.equals(correct, ignoreCase = true) }
            .take(3)
        val options = (listOf(correct) + distractors).sorted()
        return ExerciseQuestion(
            id = id,
            format = ExerciseFormat.MULTIPLE_CHOICE,
            prompt = "Apa arti kata Bahasa Sasak berikut?",
            highlightText = target.normalizedDisplayForm,
            options = options,
            correctAnswer = correct,
            explanation = "'${target.normalizedDisplayForm}' (${target.speechRegister.displayLabel}) berarti '${target.indonesianMeaning}'. Contoh: \"${target.exampleSentence}\".",
            sourceNote = "${target.sourceDocument} (${target.dialectOrSubdialectLabel})",
            phoneticHint = target.pronunciationNote
        )
    }

    private fun makeMultipleChoiceIndoToSasak(
        id: String,
        target: DictionaryEntry,
        pool: List<DictionaryEntry>
    ): ExerciseQuestion {
        val correct = target.normalizedDisplayForm
        val distractors = pool
            .filter { it.entryId != target.entryId }
            .map { it.normalizedDisplayForm }
            .distinct()
            .filter { !it.equals(correct, ignoreCase = true) }
            .take(3)
        val options = (listOf(correct) + distractors).sorted()
        return ExerciseQuestion(
            id = id,
            format = ExerciseFormat.MULTIPLE_CHOICE,
            prompt = "Pilih padanan Bahasa Sasak yang tepat untuk:",
            highlightText = simplifyMeaning(target.indonesianMeaning),
            options = options,
            correctAnswer = correct,
            explanation = "'${simplifyMeaning(target.indonesianMeaning)}' dipadankan dengan '${target.normalizedDisplayForm}' (${target.speechRegister.displayLabel}).",
            sourceNote = "${target.sourceDocument} — ${target.sourcePage}",
            phoneticHint = target.pronunciationNote
        )
    }

    private fun makeFillInBlank(
        id: String,
        target: DictionaryEntry,
        pool: List<DictionaryEntry>
    ): ExerciseQuestion {
        val sentence = target.exampleSentence
        val token = target.originalVocabulary
        val masked = if (sentence.contains(token, ignoreCase = true)) {
            Regex(Regex.escape(token), RegexOption.IGNORE_CASE).replaceFirst(sentence, "_____")
        } else {
            "_____ (${target.exampleTranslation})"
        }
        val correct = target.originalVocabulary
        val distractors = pool
            .filter { it.entryId != target.entryId }
            .map { it.originalVocabulary }
            .distinct()
            .filter { !it.equals(correct, ignoreCase = true) }
            .take(3)
        val options = (listOf(correct) + distractors).sorted()
        return ExerciseQuestion(
            id = id,
            format = ExerciseFormat.FILL_IN_BLANK,
            prompt = "Lengkapi kalimat Bahasa Sasak berikut:\n\"${target.exampleTranslation}\"",
            highlightText = masked,
            options = options,
            correctAnswer = correct,
            explanation = "Kalimat lengkap: \"${target.exampleSentence}\" (${target.exampleTranslation}).",
            sourceNote = target.sourceDocument
        )
    }

    private fun makeWordBank(
        id: String,
        target: DictionaryEntry
    ): ExerciseQuestion {
        val cleanSentence = target.exampleSentence.trim().trimEnd('.', '?', '!')
        val words = cleanSentence.split(Regex("\\s+")).filter { it.isNotBlank() }
        // Deterministic shuffle based on ID hash so tests & sessions stay consistent
        val shuffled = words.sortedBy { "${id}_$it".hashCode() }
        return ExerciseQuestion(
            id = id,
            format = ExerciseFormat.WORD_BANK,
            prompt = "Susun kata-kata menjadi kalimat Bahasa Sasak yang tepat:",
            highlightText = target.exampleTranslation,
            correctAnswer = cleanSentence,
            acceptableAnswers = listOf(cleanSentence),
            wordBankTokens = shuffled,
            explanation = "Susunan tepat: \"${target.exampleSentence}\" = \"${target.exampleTranslation}\".",
            sourceNote = target.sourceDocument
        )
    }

    private fun makeListeningQuestion(
        id: String,
        target: DictionaryEntry,
        pool: List<DictionaryEntry>
    ): ExerciseQuestion {
        val correct = simplifyMeaning(target.indonesianMeaning)
        val distractors = pool
            .filter { it.entryId != target.entryId }
            .map { simplifyMeaning(it.indonesianMeaning) }
            .distinct()
            .filter { !it.equals(correct, ignoreCase = true) }
            .take(3)
        val options = (listOf(correct) + distractors).sorted()
        return ExerciseQuestion(
            id = id,
            format = ExerciseFormat.LISTENING,
            prompt = "Simak pelafalan kosakata Sasak berikut, lalu pilih artinya:",
            highlightText = target.normalizedDisplayForm,
            options = options,
            correctAnswer = correct,
            explanation = "Pelafalan: ${target.pronunciationNote.ifBlank { target.normalizedDisplayForm }}. Artinya: '${target.indonesianMeaning}'.",
            sourceNote = "${target.sourceDocument} (${target.dialectOrSubdialectLabel})",
            phoneticHint = target.pronunciationNote.ifBlank { target.normalizedDisplayForm },
            verifiedAudioPath = target.verifiedAudioPath
        )
    }

    private fun simplifyMeaning(raw: String): String {
        return raw.substringBefore(";").substringBefore("(").trim()
            .replaceFirstChar { it.uppercase() }
    }
}
