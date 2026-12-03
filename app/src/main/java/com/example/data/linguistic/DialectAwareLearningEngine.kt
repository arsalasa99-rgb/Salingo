package com.example.data.linguistic

import com.example.audio.audio_metadata.AudioAsset
import com.example.audio.audio_repository.AudioRepository
import com.example.data.model.CurriculumLevel
import com.example.data.model.CurriculumSection
import com.example.data.model.CurriculumUnit
import com.example.data.model.DictionaryEntry
import com.example.data.model.ExerciseFormat
import com.example.data.model.ExerciseQuestion
import com.example.data.model.MatchPair
import com.example.data.model.NodeType
import com.example.data.model.SpeechRegister
import com.example.data.model.VocabularyMasteryRecord
import kotlin.math.abs

/**
 * Dialect-Aware Learning & Challenge Engine powered directly by SALINGO's Big Database.
 *
 * Strict linguistic guarantees:
 * 1. Every learning unit, guidebook vocabulary list, and exercise is built from the active
 *    pathway's database-backed entries (never identical hardcoded lessons across dialects).
 * 2. Unmapped entries (`isUnmapped == true`) are strictly excluded from all dialect pathways.
 * 3. `basa_sasak_alus` is strictly isolated to `SpeechRegister.ALUS` entries — never mixing
 *    `BIASA`, `KASAR`, or `UMUM` vocabulary.
 * 4. Distractors are pulled from the same pathway & compatible word class (`posCode`) with
 *    overlap checks so no ambiguous or duplicate answers are generated.
 * 5. Listening challenges (`ExerciseFormat.LISTENING`) are generated ONLY when a real,
 *    dialect-matched playable [AudioAsset] exists; otherwise a verified reading/translation
 *    or contextual challenge is generated cleanly without fake audio.
 * 6. Words previously answered incorrectly by the learner for the active pathway are prioritized
 *    in `DUMBBELL_REVIEW` and review slots (`isReviewItem = true`).
 * 7. When a dialect pathway has limited dialect-specific attested data for a thematic unit,
 *    `isContentLimited = true` and a transparent `contentCoverageNote` are surfaced instead of
 *    inventing vocabulary.
 */
object DialectAwareLearningEngine {

    private data class UnitBlueprint(
        val unitNumber: Int,
        val sectionNumber: Int,
        val themeTag: String,
        val title: String,
        val subtitle: String,
        val introduction: String,
        val objectives: List<String>,
        val culturalNote: String,
        val levelTitles: List<String>,
        val levelNodeTypes: List<NodeType>,
        val alusOnlyFocus: Boolean = false
    )

    private val unitBlueprints = listOf(
        UnitBlueprint(
            unitNumber = 1,
            sectionNumber = 1,
            themeTag = "sapaan_perkenalan",
            title = "Sapaan & Perkenalan",
            subtitle = "Menyapa dengan ramah dan memperkenalkan diri",
            introduction = "Pelajari sapaan dasar, kata ganti orang, dan etika membuka percakapan sesuai jalur dialek atau ragam tutur yang kamu pilih.",
            objectives = listOf(
                "Mengenali sapaan dan kata ganti sesuai dialek/ragam aktif",
                "Membedakan respon sopan dan sehari-hari berdasarkan kamus rujukan",
                "Menyusun kalimat perkenalan sederhana yang akurat"
            ),
            culturalNote = "Sapaan dan kata ganti di Pulau Lombok mencerminkan variasi dialek lokal sekaligus kesantunan tutur. Selalu perhatikan konteks lawan bicara.",
            levelTitles = listOf("Sapaan Pertama", "Ulangi & Mantapkan", "Perkenalan Kontekstual", "Evaluasi Unit 1"),
            levelNodeTypes = listOf(NodeType.STAR_LESSON, NodeType.DUMBBELL_REVIEW, NodeType.BOOK_MATERIAL, NodeType.TROPHY_ASSESSMENT)
        ),
        UnitBlueprint(
            unitNumber = 2,
            sectionNumber = 1,
            themeTag = "keluarga_rumah",
            title = "Keluarga & Rumah",
            subtitle = "Anggota keluarga, kerabat, dan ruang hidup Sasak",
            introduction = "Kenali kosakata kekerabatan, panggilan keluarga, dan istilah seputar rumah (bale) serta kampung (gubuk) dari kamus rujukan.",
            objectives = listOf(
                "Mengenali sebutan anggota keluarga dan kerabat",
                "Memahami kosakata rumah, lingkungan, dan kebersamaan",
                "Menggunakan kosakata keluarga dalam kalimat nyata"
            ),
            culturalNote = "Dalam tradisi Sasak, kekerabatan dan penghormatan kepada orang tua serta sesepuh sangat dijunjung tinggi.",
            levelTitles = listOf("Kosakata Keluarga", "Latihan Ulang Kekerabatan", "Bale & Lingkungan", "Evaluasi Unit 2"),
            levelNodeTypes = listOf(NodeType.STAR_LESSON, NodeType.DUMBBELL_REVIEW, NodeType.HEADPHONES_LISTENING, NodeType.TROPHY_ASSESSMENT)
        ),
        UnitBlueprint(
            unitNumber = 3,
            sectionNumber = 1,
            themeTag = "angka_hidangan",
            title = "Angka & Hidangan",
            subtitle = "Berhitung dasar, makanan, dan minuman sehari-hari",
            introduction = "Pelajari bilangan dasar Bahasa Sasak serta kosakata kuliner dan hidangan sehari-hari yang tercatat pada kamus rujukan.",
            objectives = listOf(
                "Menyebutkan bilangan dasar dalam Bahasa Sasak",
                "Mengenali kosakata makanan, minuman, dan rasa",
                "Menyusun kalimat sederhana seputar makan dan minum"
            ),
            culturalNote = "Di Lombok, kata kerja makan berbeda menurut tingkatan tutur: 'mangan' untuk ragam biasa, dan 'madaran' untuk ragam halus (Basa Sasak Alus).",
            levelTitles = listOf("Bilangan & Rasa", "Latihan Ulang Hidangan", "Makan & Minum", "Evaluasi Unit 3"),
            levelNodeTypes = listOf(NodeType.STAR_LESSON, NodeType.DUMBBELL_REVIEW, NodeType.BOOK_MATERIAL, NodeType.TROPHY_ASSESSMENT)
        ),
        UnitBlueprint(
            unitNumber = 4,
            sectionNumber = 1,
            themeTag = "aktivitas_harian",
            title = "Aktivitas Harian",
            subtitle = "Kata kerja dan kegiatan sehari-hari",
            introduction = "Kuasai kata kerja inti untuk aktivitas harian seperti pergi, datang, melihat, mendengar, tidur, dan berjalan sesuai data kamus.",
            objectives = listOf(
                "Mengenali kata kerja dasar dan sifat keseharian",
                "Membedakan bentuk kata kerja pada dialek/ragam aktif",
                "Menyusun kalimat aktivitas harian secara utuh"
            ),
            culturalNote = "Beberapa kata kerja memiliki bentuk khusus per wilayah atau tingkatan tutur (misalnya lalo vs lumbar, tindok vs sare).",
            levelTitles = listOf("Kata Kerja Dasar", "Latihan Ulang Aktivitas", "Kalimat Keseharian", "Evaluasi Unit 4"),
            levelNodeTypes = listOf(NodeType.STAR_LESSON, NodeType.DUMBBELL_REVIEW, NodeType.HEADPHONES_LISTENING, NodeType.TROPHY_ASSESSMENT)
        ),
        UnitBlueprint(
            unitNumber = 5,
            sectionNumber = 2,
            themeTag = "peken_transaksi",
            title = "Peken & Transaksi",
            subtitle = "Menanyakan harga dan berbelanja di pasar tradisional",
            introduction = "Berlatih percakapan praktis di pasar tradisional (peken): menanyakan harga, jumlah, membeli, dan berinteraksi sopan.",
            objectives = listOf(
                "Menanyakan harga dan jumlah barang secara alami",
                "Mengenali kosakata transaksi dan niaga lokal",
                "Menerjemahkan ungkapan belanja sehari-hari"
            ),
            culturalNote = "Peken adalah pusat interaksi sosial warga Lombok. Memulai transaksi dengan sapaan ramah membuat komunikasi terasa hangat.",
            levelTitles = listOf("Kosakata Peken", "Latihan Ulang Transaksi", "Tawar & Belanja", "Evaluasi Unit 5"),
            levelNodeTypes = listOf(NodeType.STAR_LESSON, NodeType.DUMBBELL_REVIEW, NodeType.BOOK_MATERIAL, NodeType.TROPHY_ASSESSMENT)
        ),
        UnitBlueprint(
            unitNumber = 6,
            sectionNumber = 2,
            themeTag = "arah_alam",
            title = "Arah, Alam & Pertanian",
            subtitle = "Penunjuk arah mata angin, sawah, dan bentang alam Lombok",
            introduction = "Pelajari sistem arah mata angin Sasak (daya, lauq, timuq, bat) serta kosakata alam dan pertanian yang melekat dengan kehidupan Lombok.",
            objectives = listOf(
                "Memahami orientasi arah mata angin masyarakat Sasak",
                "Mengenali kosakata alam, sawah, dan laut",
                "Menggunakan penunjuk arah dalam kalimat kontekstual"
            ),
            culturalNote = "Dalam budaya Lombok, 'daya' mengarah ke utara (Gunung Rinjani) dan 'lauq' mengarah ke selatan (laut).",
            levelTitles = listOf("Mata Angin Sasak", "Latihan Ulang Alam", "Sawah & Segare", "Evaluasi Unit 6"),
            levelNodeTypes = listOf(NodeType.STAR_LESSON, NodeType.DUMBBELL_REVIEW, NodeType.HEADPHONES_LISTENING, NodeType.TROPHY_ASSESSMENT)
        ),
        UnitBlueprint(
            unitNumber = 7,
            sectionNumber = 2,
            themeTag = "kesehatan_cuaca",
            title = "Cuaca, Waktu & Kondisi Diri",
            subtitle = "Menyatakan waktu, cuaca, dan keadaan tubuh",
            introduction = "Pelajari kosakata waktu (hari, malam), cuaca (hujan, panas), dan ungkapan kondisi tubuh berdasarkan rujukan kamus.",
            objectives = listOf(
                "Menyebutkan kosakata cuaca dan waktu dengan tepat",
                "Mengungkapkan kondisi tubuh dan kesehatan dasar",
                "Menyusun kalimat tentang situasi harian dan cuaca"
            ),
            culturalNote = "Ketika menanyakan atau menyebut kondisi sakit kepada sesepuh, gunakan ragam halus seperti 'sungkan' alih-alih kata biasa.",
            levelTitles = listOf("Waktu & Cuaca", "Latihan Ulang Kondisi", "Dialog Cuaca & Tubuh", "Evaluasi Unit 7"),
            levelNodeTypes = listOf(NodeType.STAR_LESSON, NodeType.DUMBBELL_REVIEW, NodeType.BOOK_MATERIAL, NodeType.TROPHY_ASSESSMENT)
        ),
        UnitBlueprint(
            unitNumber = 8,
            sectionNumber = 2,
            themeTag = "wisata_budaya",
            title = "Budaya, Adat & Tradisi",
            subtitle = "Mengenal berugak, begawai, merariq, dan kearifan Sasak",
            introduction = "Pahami kosakata budaya dan tradisi masyarakat Sasak yang terdokumentasi di Kamus NTB 2017 dan Kamus Kec. Selong 2025.",
            objectives = listOf(
                "Mengenali istilah tradisi dan arsitektur budaya Sasak",
                "Memahami konteks sosial di balik istilah adat",
                "Menerjemahkan kalimat bertema budaya lokal"
            ),
            culturalNote = "Berugak (balai menerima tamu) dan begawai (perhelatan adat/gotong royong) adalah pilar kebersamaan masyarakat Sasak.",
            levelTitles = listOf("Istilah Adat Sasak", "Latihan Ulang Budaya", "Cerita Kearifan Lokal", "Evaluasi Unit 8"),
            levelNodeTypes = listOf(NodeType.STAR_LESSON, NodeType.DUMBBELL_REVIEW, NodeType.HEADPHONES_LISTENING, NodeType.TROPHY_ASSESSMENT)
        ),
        UnitBlueprint(
            unitNumber = 9,
            sectionNumber = 3,
            themeTag = "basa_alus",
            title = "Dasar Basa Sasak Alus",
            subtitle = "Pronomina hormat dan tutur santun kepada sesepuh",
            introduction = "Kuasai fondasi Basa Sasak Alus (tingkatan tutur kesantunan lintas dialek): pelungguh, pelinggih, tiang, matur, lungguh, madaran, dan sampun.",
            objectives = listOf(
                "Menggunakan kata ganti dan sapaan ragam Alus secara tepat",
                "Membedakan leksikon Basa Alus dari ragam biasa",
                "Menyusun kalimat tutur santun yang berterima"
            ),
            culturalNote = "Basa Sasak Alus adalah tingkatan tutur kesantunan (speech register) lintas wilayah di Pulau Lombok, bukan dialek geografis keenam.",
            levelTitles = listOf("Pronomina & Sapaan Alus", "Latihan Ulang Basa Alus", "Verba Santun Utama", "Evaluasi Unit 9"),
            levelNodeTypes = listOf(NodeType.STAR_LESSON, NodeType.DUMBBELL_REVIEW, NodeType.BOOK_MATERIAL, NodeType.TROPHY_ASSESSMENT),
            alusOnlyFocus = true
        ),
        UnitBlueprint(
            unitNumber = 10,
            sectionNumber = 3,
            themeTag = "basa_alus",
            title = "Tata Krama & Bertamu",
            subtitle = "Menyambut tamu, memohon izin, dan berbicara dengan sesepuh",
            introduction = "Terapkan ungkapan kesantunan saat bertamu, mempersilakan duduk, memohon maaf (nunas ampun), dan menghormati orang tua.",
            objectives = listOf(
                "Mempersilakan tamu dan menyampaikan maksud dengan santun",
                "Menggunakan ungkapan permohonan maaf dan terima kasih halus",
                "Merangkai percakapan tata krama Sasak"
            ),
            culturalNote = "Menyebut 'tabeq' saat melintas atau memulai bicara dan 'silaq pelungguh lungguh' saat menerima tamu mencerminkan adab luhur Sasak.",
            levelTitles = listOf("Etika Bertamu", "Latihan Ulang Tata Krama", "Permohonan & Hormat", "Evaluasi Unit 10"),
            levelNodeTypes = listOf(NodeType.STAR_LESSON, NodeType.DUMBBELL_REVIEW, NodeType.HEADPHONES_LISTENING, NodeType.TROPHY_ASSESSMENT),
            alusOnlyFocus = true
        ),
        UnitBlueprint(
            unitNumber = 11,
            sectionNumber = 3,
            themeTag = "basa_alus",
            title = "Komunikasi Formal & Layanan",
            subtitle = "Tutur halus dalam forum desa, acara resmi, dan layanan publik",
            introduction = "Perkuat penguasaan kosakata Basa Alus untuk berbicara di forum masyarakat, acara resmi, dan interaksi formal.",
            objectives = listOf(
                "Mengenali leksikon Alus untuk tindakan dan pernyataan formal",
                "Menyampaikan undangan dan informasi secara hormat",
                "Mengevaluasi ketepatan penggunaan ragam Alus"
            ),
            culturalNote = "Pada forum adat atau pertemuan masyarakat, penggunaan ragam Alus menjaga keharmonisan lintas generasi dan lintas dialek.",
            levelTitles = listOf("Ungkapan Formal", "Latihan Ulang Forum", "Komunikasi Santun", "Evaluasi Unit 11"),
            levelNodeTypes = listOf(NodeType.STAR_LESSON, NodeType.DUMBBELL_REVIEW, NodeType.BOOK_MATERIAL, NodeType.TROPHY_ASSESSMENT),
            alusOnlyFocus = true
        ),
        UnitBlueprint(
            unitNumber = 12,
            sectionNumber = 3,
            themeTag = "lintas_dialek",
            title = "Sintesis & Wawasan Dialek",
            subtitle = "Memantapkan penguasaan jalur aktif dan kepekaan variasi Sasak",
            introduction = "Uji pemahaman menyeluruh atas kosakata inti jalur aktifmu dari seluruh unit sebelumnya melalui latihan gabungan dan pengulangan terarah.",
            objectives = listOf(
                "Mengulas kosakata lintas tema dari jalur aktif secara akurat",
                "Menguatkan kembali kosakata yang pernah keliru dijawab",
                "Menyelesaikan evaluasi komprehensif jalur belajar"
            ),
            culturalNote = "Setiap dialek Sasak memiliki kekayaan leksikon sendiri yang saling memperkaya khazanah bahasa di Pulau Lombok.",
            levelTitles = listOf("Ulasan Menyeluruh", "Penguatan Kata Sulit", "Tantangan Kontekstual", "Evaluasi Akhir Jalur"),
            levelNodeTypes = listOf(NodeType.STAR_LESSON, NodeType.DUMBBELL_REVIEW, NodeType.HEADPHONES_LISTENING, NodeType.TROPHY_ASSESSMENT)
        )
    )

    /**
     * Builds the complete 3-Section, 12-Unit, 48-Level dialect-aware curriculum for [pathwayId]
     * using ONLY entries retrieved from the centralized database for that pathway.
     */
    fun buildCurriculum(
        pathwayId: String,
        pathwayEntries: List<DictionaryEntry>,
        masteryRecords: List<VocabularyMasteryRecord> = emptyList(),
        audioAssets: List<AudioAsset> = emptyList(),
        isAudioPlayable: (AudioAsset) -> Boolean = { false }
    ): List<CurriculumSection> {
        val pathway = SasakLinguisticCatalog.pathwayById(pathwayId)
        val isAlusPathway = pathwayId == SasakLinguisticCatalog.PATHWAY_BASA_ALUS

        // Defense-in-depth strict linguistic filter:
        // 1. Exclude unmapped entries unconditionally.
        // 2. For Basa Sasak Alus, strictly keep ONLY SpeechRegister.ALUS entries.
        // 3. For the 5 regional dialects, strictly EXCLUDE SpeechRegister.ALUS and KASAR entries!
        val cleanPool = pathwayEntries.filter { entry ->
            val registerAllowed = if (isAlusPathway) {
                entry.speechRegister == SpeechRegister.ALUS
            } else {
                entry.speechRegister != SpeechRegister.ALUS && entry.speechRegister != SpeechRegister.KASAR
            }
            !entry.isUnmapped &&
                entry.normalizedDisplayForm.isNotBlank() &&
                entry.indonesianMeaning.isNotBlank() &&
                registerAllowed
        }.distinctBy { it.normalizedDisplayForm.lowercase().trim() to it.indonesianMeaning.lowercase().trim() }

        val masteryByEntryId = masteryRecords
            .filter { it.pathwayId == pathwayId }
            .associateBy { it.entryId }

        val sourceOriginalCount = cleanPool.count { it.classificationOrigin == "SOURCE_ORIGINAL" }
        val dialectSpecificCount = cleanPool.count { it.isDialectSpecific && it.classificationOrigin == "SOURCE_ORIGINAL" }
        val isSparseDialect = !isAlusPathway && sourceOriginalCount < 15

        // Index entries by theme tag, keeping SOURCE_ORIGINAL & dialect-specific entries first!
        val byTheme: Map<String, List<DictionaryEntry>> = cleanPool.groupBy { it.themeTag.ifBlank { "aktivitas_harian" } }
            .mapValues { (_, list) ->
                list.sortedWith(
                    compareByDescending<DictionaryEntry> { it.classificationOrigin == "SOURCE_ORIGINAL" }
                        .thenByDescending { it.isDialectSpecific }
                        .thenByDescending { it.exampleSentence.isNotBlank() }
                        .thenBy { it.entryId }
                )
            }

        val alusEntries = cleanPool.filter { it.speechRegister == SpeechRegister.ALUS }
            .sortedWith(
                compareByDescending<DictionaryEntry> { it.isDialectSpecific }
                    .thenByDescending { it.exampleSentence.isNotBlank() }
                    .thenBy { it.entryId }
            )

        val usedEntryIdsAcrossUnits = mutableSetOf<String>()
        val builtUnits = mutableListOf<CurriculumUnit>()

        for (bp in unitBlueprints) {
            val unitId = "${pathwayId}_u${bp.unitNumber}"

            // For regional dialects, Units 9-11 present advanced dialect vocabulary (never mixing ALUS!)
            val effectiveBp = if (!isAlusPathway && bp.alusOnlyFocus) {
                regionalAdvancedBlueprint(bp, pathway.name)
            } else {
                bp
            }

            // Select entries strictly matching this pathway + unit theme
            val (unitVocab, unitLimited, coverageNote) = selectUnitVocabulary(
                blueprint = effectiveBp,
                pathwayId = pathwayId,
                pathwayName = pathway.name,
                isAlusPathway = isAlusPathway,
                isSparseDialect = isSparseDialect,
                dialectSpecificTotal = dialectSpecificCount,
                cleanPool = cleanPool,
                byTheme = byTheme,
                alusEntries = alusEntries,
                alreadyUsed = usedEntryIdsAcrossUnits
            )

            // If a unit has fewer than 3 valid entries, honestly mark as unvalidated/waiting
            val hasMinimumData = unitVocab.size >= 3
            val levels = if (hasMinimumData) {
                buildLevelsForUnit(
                    blueprint = effectiveBp,
                    unitId = unitId,
                    pathwayId = pathwayId,
                    pathwayName = pathway.name,
                    unitVocab = unitVocab,
                    fullPathwayPool = if (isAlusPathway) alusEntries else cleanPool,
                    masteryByEntryId = masteryByEntryId,
                    audioAssets = audioAssets,
                    isAudioPlayable = isAudioPlayable,
                    isUnitLimited = unitLimited,
                    coverageNote = coverageNote
                )
            } else {
                (0 until 4).map { idx ->
                    val levelNum = (effectiveBp.unitNumber - 1) * 4 + (idx + 1)
                    CurriculumLevel(
                        id = "${pathwayId}_l$levelNum",
                        levelNumber = levelNum,
                        unitId = unitId,
                        title = effectiveBp.levelTitles[idx],
                        objective = "Menunggu perluasan kosakata terverifikasi untuk ${pathway.name}.",
                        durationMinutes = 3,
                        nodeType = effectiveBp.levelNodeTypes[idx],
                        isContentValidated = false,
                        vocabularyEntryIds = emptyList(),
                        exercises = emptyList(),
                        pathwayId = pathwayId,
                        isContentLimited = true,
                        contentCoverageNote = coverageNote
                    )
                }
            }

            if (hasMinimumData) {
                usedEntryIdsAcrossUnits.addAll(unitVocab.map { it.entryId })
            }

            val specificInUnit = unitVocab.count { it.isDialectSpecific }
            val sectionId = "${pathwayId}_s${effectiveBp.sectionNumber}"
            val enrichedSubtitle = if (isAlusPathway) {
                "${effectiveBp.subtitle} (Ragam Alus)"
            } else {
                "${effectiveBp.subtitle} • ${pathway.name}"
            }

            builtUnits.add(
                CurriculumUnit(
                    id = unitId,
                    unitNumber = effectiveBp.unitNumber,
                    sectionId = sectionId,
                    title = effectiveBp.title,
                    subtitle = enrichedSubtitle,
                    introduction = effectiveBp.introduction,
                    learningObjectives = effectiveBp.objectives,
                    culturalOrRegisterNote = if (coverageNote.isNotBlank()) {
                        "${effectiveBp.culturalNote}\n\nCatatan Cakupan Data: $coverageNote"
                    } else {
                        effectiveBp.culturalNote
                    },
                    vocabularyEntryIds = unitVocab.map { it.entryId },
                    levels = levels,
                    isContentValidated = hasMinimumData,
                    pathwayId = pathwayId,
                    isContentLimited = unitLimited,
                    contentCoverageNote = coverageNote,
                    verifiedDialectEntryCount = specificInUnit
                )
            )
        }

        val s1 = CurriculumSection(
            id = "${pathwayId}_s1",
            sectionNumber = 1,
            name = "TUNAS",
            cefrInspiredTarget = "Fondasi Pemula • ${pathway.name}",
            description = if (isAlusPathway) {
                "Pengenalan dasar Basa Sasak Alus (ragam santun lintas dialek) dari kosakata terverifikasi kamus."
            } else {
                "Pengenalan sapaan, keluarga, hidangan, dan aktivitas harian murni ${pathway.name}."
            },
            units = builtUnits.filter { it.unitNumber in 1..4 }
        )

        val s2 = CurriculumSection(
            id = "${pathwayId}_s2",
            sectionNumber = 2,
            name = "BEBALE",
            cefrInspiredTarget = "Komunikasi Harian • ${pathway.name}",
            description = if (isAlusPathway) {
                "Penerapan Basa Sasak Alus dalam situasi harian, bertamu, dan percakapan sopan."
            } else {
                "Percakapan pasar tradisional (peken), arah mata angin, alam, cuaca, dan budaya dalam ${pathway.name}."
            },
            units = builtUnits.filter { it.unitNumber in 5..8 }
        )

        val s3 = CurriculumSection(
            id = "${pathwayId}_s3",
            sectionNumber = 3,
            name = "KRAMA",
            cefrInspiredTarget = if (isAlusPathway) {
                "Kesantunan & Ragam Alus • ${pathway.name}"
            } else {
                "Pendalaman & Sintesis • ${pathway.name}"
            },
            description = if (isAlusPathway) {
                "Penguasaan Basa Sasak Alus (tingkatan tutur kesantunan lintas wilayah) secara murni tanpa campuran ragam biasa."
            } else {
                "Pendalaman kosakata lanjutan dan sintesis percakapan murni ${pathway.name} (tanpa mencampur Basa Alus; pelajari ragam Alus di jalur khusus Basa Sasak Alus)."
            },
            units = builtUnits.filter { it.unitNumber in 9..12 }
        )

        return if (isAlusPathway) {
            listOf(s3, s1, s2)
        } else {
            listOf(s1, s2, s3)
        }
    }

    private data class UnitSelectionResult(
        val entries: List<DictionaryEntry>,
        val isLimited: Boolean,
        val coverageNote: String
    )

    private fun regionalAdvancedBlueprint(base: UnitBlueprint, pathwayName: String): UnitBlueprint {
        return when (base.unitNumber) {
            9 -> base.copy(
                themeTag = "pendalaman_verba",
                title = "Ungkapan & Aksi Lanjutan",
                subtitle = "Kata kerja dan frasa keseharian tingkat lanjut",
                introduction = "Perluas perbendaharaan kata kerja dan ungkapan aktif murni $pathwayName dari kamus rujukan tanpa mencampur Basa Alus.",
                objectives = listOf(
                    "Mengenali kata kerja lanjutan yang digunakan pada $pathwayName",
                    "Membedakan nuansa makna kosakata dalam konteks kalimat",
                    "Menyusun frasa percakapan lanjutan secara tepat"
                ),
                culturalNote = "Untuk mempelajari tingkatan tutur halus (Basa Sasak Alus) kepada sesepuh, kamu dapat berpindah kapan saja ke jalur khusus Basa Sasak Alus.",
                levelTitles = listOf("Kata Kerja Lanjutan", "Ulangi & Mantapkan", "Konteks Percakapan", "Evaluasi Unit 9"),
                alusOnlyFocus = false
            )
            10 -> base.copy(
                themeTag = "pendalaman_deskripsi",
                title = "Ragam Sifat & Deskripsi",
                subtitle = "Menggambarkan keadaan, rasa, dan suasana lokal",
                introduction = "Pelajari kata sifat dan ungkapan deskriptif khas $pathwayName untuk menceritakan benda, tempat, dan perasaan.",
                objectives = listOf(
                    "Menggunakan kata sifat dan deskripsi dalam $pathwayName",
                    "Membandingkan keadaan dan suasana secara alami",
                    "Menyusun kalimat deskriptif dari kosakata kamus"
                ),
                culturalNote = "Kekayaan kata sifat dalam Bahasa Sasak membantu penutur menggambarkan nuansa alam, rasa kuliner, dan suasana kampung dengan hidup.",
                levelTitles = listOf("Kosakata Sifat", "Latihan Ulang Deskripsi", "Nuansa & Makna", "Evaluasi Unit 10"),
                alusOnlyFocus = false
            )
            else -> base.copy(
                themeTag = "pendalaman_komunitas",
                title = "Interaksi Sosial & Komunitas",
                subtitle = "Berinteraksi akrab bersama tetangga dan warga gubuk",
                introduction = "Mantapkan kosakata komunikasi sosial dan aktivitas bersama dalam $pathwayName untuk percakapan nyata sehari-hari.",
                objectives = listOf(
                    "Menggunakan ungkapan interaksi sosial pada $pathwayName",
                    "Memahami kosakata kebersamaan dan kehidupan bermasyarakat",
                    "Mengevaluasi pemahaman kosakata komunitas"
                ),
                culturalNote = "Setiap dialek geografis Sasak menjaga identitas dan keakraban komunitasnya. Untuk ragam santun lintas dialek, gunakan jalur Basa Sasak Alus.",
                levelTitles = listOf("Percakapan Gubuk", "Latihan Ulang Sosial", "Interaksi Harian", "Evaluasi Unit 11"),
                alusOnlyFocus = false
            )
        }
    }

    private fun selectUnitVocabulary(
        blueprint: UnitBlueprint,
        pathwayId: String,
        pathwayName: String,
        isAlusPathway: Boolean,
        isSparseDialect: Boolean,
        dialectSpecificTotal: Int,
        cleanPool: List<DictionaryEntry>,
        byTheme: Map<String, List<DictionaryEntry>>,
        alusEntries: List<DictionaryEntry>,
        alreadyUsed: Set<String>
    ): UnitSelectionResult {
        val targetCount = 8

        // Case A: Basa Sasak Alus pathway — strictly ALUS entries across every unit!
        if (isAlusPathway) {
            val activeAlusPool = alusEntries
            if (activeAlusPool.size < 3) {
                return UnitSelectionResult(
                    entries = emptyList(),
                    isLimited = true,
                    coverageNote = "Kosakata Basa Sasak Alus terverifikasi belum mencukupi untuk unit ini."
                )
            }
            val sliceStart = when (blueprint.unitNumber) {
                9 -> 0
                10 -> 8
                11 -> 16
                12 -> 24
                1 -> 32
                2 -> 40
                3 -> 48
                4 -> 54
                else -> -1
            }
            if (sliceStart >= 0) {
                val slice = activeAlusPool.drop(sliceStart).take(targetCount).ifEmpty {
                    activeAlusPool.take(targetCount)
                }
                val isLim = slice.size < 6 || sliceStart >= activeAlusPool.size
                val note = if (isLim) {
                    "Konten terbatas: menampilkan ${slice.size} entri murni Basa Sasak Alus (Klasifikasi Asli Sumber) tanpa mencampur ragam biasa/kasar."
                } else {
                    "Menggunakan ${slice.size} entri murni Basa Sasak Alus terkonfirmasi (Klasifikasi Asli Sumber) dari database kamus."
                }
                return UnitSelectionResult(slice, isLim, note)
            }
            return UnitSelectionResult(
                entries = emptyList(),
                isLimited = true,
                coverageNote = "Unit tematik khusus Basa Sasak Alus sedang diperluas. Jalur Basa Sasak Alus tidak pernah mencampur kosakata ragam biasa/kasar."
            )
        }

        // Case B: Advanced regional dialect Units 9, 10, 11 (strictly non-ALUS/non-KASAR from active dialect pool!)
        if (blueprint.unitNumber in 9..11) {
            val freshPool = cleanPool.filter { it.entryId !in alreadyUsed }
            val preferred = when (blueprint.unitNumber) {
                9 -> freshPool.filter { it.posCode == "v" || it.themeTag == "aktivitas_harian" }
                10 -> freshPool.filter { it.posCode == "a" || it.posCode == "adv" || it.themeTag == "kesehatan_cuaca" }
                else -> freshPool.filter { it.posCode == "n" || it.themeTag == "wisata_budaya" || it.themeTag == "keluarga_rumah" }
            }
            val picked = mutableListOf<DictionaryEntry>()
            picked.addAll(preferred.take(targetCount))
            if (picked.size < targetCount) {
                picked.addAll(freshPool.filter { f -> picked.none { it.entryId == f.entryId } }.take(targetCount - picked.size))
            }
            if (picked.size < 4) {
                val offset = (blueprint.unitNumber - 9) * 5
                picked.addAll(cleanPool.drop(offset).filter { c -> picked.none { it.entryId == c.entryId } }.take(6 - picked.size))
            }
            val uniquePicked = picked.distinctBy { it.entryId }
            if (uniquePicked.size < 3) {
                return UnitSelectionResult(
                    entries = emptyList(),
                    isLimited = true,
                    coverageNote = "Kosakata lanjutan untuk $pathwayName masih dalam tahap perluasan."
                )
            }
            val origCount = uniquePicked.count { it.classificationOrigin == "SOURCE_ORIGINAL" }
            val provCount = uniquePicked.size - origCount
            val isLim = isSparseDialect || provCount > 0 || uniquePicked.size < 6
            val note = buildCoverageNote(pathwayName, uniquePicked.size, origCount, provCount, isSparseDialect, pathwayId)
            return UnitSelectionResult(uniquePicked, isLim, note)
        }

        // Case C: Synthesis Unit 12 — combines active dialect's verified non-ALUS entries across themes
        if (blueprint.themeTag == "lintas_dialek") {
            val synth = cleanPool
                .sortedWith(
                    compareByDescending<DictionaryEntry> { it.classificationOrigin == "SOURCE_ORIGINAL" }
                        .thenByDescending { it.isDialectSpecific }
                        .thenByDescending { it.exampleSentence.isNotBlank() }
                        .thenBy { abs((it.entryId + pathwayId).hashCode()) }
                )
                .take(targetCount)
            val origCount = synth.count { it.classificationOrigin == "SOURCE_ORIGINAL" }
            val provCount = synth.size - origCount
            val isLim = isSparseDialect || provCount > 0 || synth.size < 6
            val note = buildCoverageNote(pathwayName, synth.size, origCount, provCount, isSparseDialect, pathwayId)
            return UnitSelectionResult(synth, isLim, note)
        }

        // Case D: Thematic Units 1–8 for the 5 geographical dialects
        val themeMatches = byTheme[blueprint.themeTag].orEmpty()

        val picked = mutableListOf<DictionaryEntry>()
        val sourceOriginalFirst = themeMatches.filter { it.classificationOrigin == "SOURCE_ORIGINAL" && it.entryId !in alreadyUsed }
        val provisionalFresh = themeMatches.filter { it.classificationOrigin != "SOURCE_ORIGINAL" && it.entryId !in alreadyUsed }
        val remainingTheme = themeMatches.filter { it.entryId in alreadyUsed }

        if (pathwayId == SasakLinguisticCatalog.PATHWAY_NGENO_NGENE) {
            val curatedNgeno = themeMatches.filter { it.entryId.startsWith("ss_") }
            val selongEntries = themeMatches.filter { it.sourceId == "KAMUS_2025_SELONG" && !it.entryId.startsWith("ss_") }
            picked.addAll(curatedNgeno.take(4))
            picked.addAll(selongEntries.filter { s -> picked.none { it.normalizedDisplayForm.equals(s.normalizedDisplayForm, ignoreCase = true) } }.take(targetCount - picked.size))
            if (picked.size < targetCount) {
                picked.addAll(curatedNgeno.drop(4).take(targetCount - picked.size))
            }
            if (picked.size < targetCount) {
                picked.addAll(provisionalFresh.filter { p -> picked.none { it.entryId == p.entryId } }.take(targetCount - picked.size))
            }
        } else {
            picked.addAll(sourceOriginalFirst.take(targetCount))
            if (picked.size < targetCount) {
                picked.addAll(provisionalFresh.take(targetCount - picked.size))
            }
            if (picked.size < 4) {
                picked.addAll(remainingTheme.take(4 - picked.size))
            }
        }

        val uniquePicked = picked.distinctBy { it.entryId }

        if (uniquePicked.size < 3) {
            return UnitSelectionResult(
                entries = emptyList(),
                isLimited = true,
                coverageNote = "Kosakata tema '${blueprint.title}' khusus dialek $pathwayName masih terbatas di kamus rujukan (${uniquePicked.size} entri) dan sedang dalam proses verifikasi."
            )
        }

        val origCount = uniquePicked.count { it.classificationOrigin == "SOURCE_ORIGINAL" }
        val provCount = uniquePicked.size - origCount
        val limited = isSparseDialect || provCount > 0 || uniquePicked.size < 5
        val coverageNote = buildCoverageNote(pathwayName, uniquePicked.size, origCount, provCount, isSparseDialect, pathwayId)

        return UnitSelectionResult(uniquePicked, limited, coverageNote)
    }

    private fun buildCoverageNote(
        pathwayName: String,
        total: Int,
        sourceOriginalCount: Int,
        provisionalCount: Int,
        isSparseDialect: Boolean,
        pathwayId: String
    ): String {
        return when {
            pathwayId == SasakLinguisticCatalog.PATHWAY_NGENO_NGENE && sourceOriginalCount > 0 && provisionalCount == 0 ->
                "Memuat $sourceOriginalCount entri Klasifikasi Asli Sumber (Kamus Kec. Selong 2025 & Kamus NTB 2017)."
            sourceOriginalCount > 0 && provisionalCount > 0 ->
                "Memuat $sourceOriginalCount entri Klasifikasi Asli Sumber & $provisionalCount entri Pemetaan Sementara dari kamus rujukan (tanpa mencampur Basa Alus/dialek lain)."
            provisionalCount > 0 ->
                "Pemetaan Sementara ($provisionalCount entri kamus rujukan untuk $pathwayName; menunggu perluasan data asli sumber tanpa mencampur Basa Alus)."
            isSparseDialect ->
                "Korpus asli sumber $pathwayName sedang diperluas ($total entri terverifikasi)."
            else -> ""
        }
    }

    private fun buildLevelsForUnit(
        blueprint: UnitBlueprint,
        unitId: String,
        pathwayId: String,
        pathwayName: String,
        unitVocab: List<DictionaryEntry>,
        fullPathwayPool: List<DictionaryEntry>,
        masteryByEntryId: Map<String, VocabularyMasteryRecord>,
        audioAssets: List<AudioAsset>,
        isAudioPlayable: (AudioAsset) -> Boolean,
        isUnitLimited: Boolean,
        coverageNote: String
    ): List<CurriculumLevel> {
        // Identify missed words for this pathway to prioritize in Review levels
        val missedEntries = fullPathwayPool.filter { entry ->
            val rec = masteryByEntryId[entry.entryId]
            rec != null && (rec.needsReview || rec.wrongCount > rec.correctCount)
        }.sortedByDescending { masteryByEntryId[it.entryId]?.wrongCount ?: 0 }

        return (0 until 4).map { idx ->
            val levelNumber = (blueprint.unitNumber - 1) * 4 + (idx + 1)
            val levelId = "${pathwayId}_l$levelNumber"
            val nodeType = blueprint.levelNodeTypes[idx]
            val difficultyTier = blueprint.sectionNumber // 1=Tunas, 2=Bebale, 3=Krama

            val exercises = generateExercisesForLevel(
                levelId = levelId,
                levelIndexInUnit = idx,
                nodeType = nodeType,
                difficultyTier = difficultyTier,
                pathwayId = pathwayId,
                pathwayName = pathwayName,
                unitVocab = unitVocab,
                distractorPool = fullPathwayPool,
                missedEntries = missedEntries,
                audioAssets = audioAssets,
                isAudioPlayable = isAudioPlayable
            )

            val levelObj = when (nodeType) {
                NodeType.STAR_LESSON -> "Mengenal kosakata inti ${blueprint.title} ($pathwayName)."
                NodeType.DUMBBELL_REVIEW -> if (missedEntries.isNotEmpty()) {
                    "Mengulang kata yang perlu diperkuat dan kosakata inti ${blueprint.title}."
                } else {
                    "Memantapkan penguasaan kosakata ${blueprint.title} melalui variasi latihan."
                }
                NodeType.BOOK_MATERIAL -> "Memahami penggunaan kosakata ${blueprint.title} dalam kalimat nyata."
                NodeType.HEADPHONES_LISTENING -> "Berlatih pelafalan, menyimak (jika audio tersedia), dan konteks kalimat."
                NodeType.TROPHY_ASSESSMENT -> "Evaluasi menyeluruh penguasaan Unit ${blueprint.unitNumber} ($pathwayName)."
            }

            CurriculumLevel(
                id = levelId,
                levelNumber = levelNumber,
                unitId = unitId,
                title = blueprint.levelTitles[idx],
                objective = levelObj,
                durationMinutes = if (nodeType == NodeType.TROPHY_ASSESSMENT) 4 else 3,
                nodeType = nodeType,
                isContentValidated = exercises.isNotEmpty(),
                vocabularyEntryIds = unitVocab.map { it.entryId },
                exercises = exercises,
                pathwayId = pathwayId,
                isContentLimited = isUnitLimited,
                contentCoverageNote = coverageNote
            )
        }
    }

    private fun generateExercisesForLevel(
        levelId: String,
        levelIndexInUnit: Int,
        nodeType: NodeType,
        difficultyTier: Int,
        pathwayId: String,
        pathwayName: String,
        unitVocab: List<DictionaryEntry>,
        distractorPool: List<DictionaryEntry>,
        missedEntries: List<DictionaryEntry>,
        audioAssets: List<AudioAsset>,
        isAudioPlayable: (AudioAsset) -> Boolean
    ): List<ExerciseQuestion> {
        if (unitVocab.isEmpty()) return emptyList()
        val questions = mutableListOf<ExerciseQuestion>()
        val usedTargetIdsInSession = mutableSetOf<String>()

        // Helper to pick next distinct target entry without excessive repetition in one session
        fun nextEntry(preferredList: List<DictionaryEntry> = unitVocab, offset: Int = 0): DictionaryEntry {
            val fresh = preferredList.filter { it.entryId !in usedTargetIdsInSession }
            val chosen = if (fresh.isNotEmpty()) {
                fresh[offset % fresh.size]
            } else {
                val unitFresh = unitVocab.filter { it.entryId !in usedTargetIdsInSession }
                if (unitFresh.isNotEmpty()) unitFresh[offset % unitFresh.size]
                else unitVocab[(levelIndexInUnit + offset) % unitVocab.size]
            }
            usedTargetIdsInSession.add(chosen.entryId)
            return chosen
        }

        // Rotate unit vocab deterministically per level so levels 1..4 feel distinct
        val rotatedVocab = unitVocab.indices.map { i ->
            unitVocab[(i + levelIndexInUnit * 2) % unitVocab.size]
        }

        // Entries that actually have a real, dialect-matched, playable audio recording
        val audioLinkedEntries = rotatedVocab.filter { entry ->
            AudioRepository.resolveForVocabulary(
                assets = audioAssets,
                entryId = entry.entryId,
                vocabDisplayForm = entry.normalizedDisplayForm,
                activePathwayId = pathwayId,
                isFilePlayable = isAudioPlayable
            ) != null
        }

        val sentenceEntries = rotatedVocab.filter { entry ->
            entry.exampleSentence.isNotBlank() &&
                entry.exampleTranslation.isNotBlank() &&
                entry.exampleSentence.split(" ").size in 3..8
        }

        when (nodeType) {
            NodeType.STAR_LESSON -> {
                // Q1: Sasak -> ID vocabulary introduction multiple choice
                val e1 = nextEntry(rotatedVocab, 0)
                questions.add(buildSasakToIndoMcq("${levelId}_q1", e1, distractorPool, pathwayId, pathwayName, isReview = false))

                // Q2: ID -> Sasak multiple choice
                val e2 = nextEntry(rotatedVocab, 1)
                questions.add(buildIndoToSasakMcq("${levelId}_q2", e2, distractorPool, pathwayId, pathwayName, isReview = false))

                // Q3: Match Pairs (3-4 distinct entries from unit)
                buildMatchPairsQuestion("${levelId}_q3", rotatedVocab, pathwayId, pathwayName)?.let {
                    questions.add(it)
                }

                // Q4: Fill in blank OR Word Bank from real example sentence (or Sasak->ID MCQ if no sentence)
                val e4 = sentenceEntries.firstOrNull { it.entryId !in usedTargetIdsInSession }
                    ?: sentenceEntries.firstOrNull()
                if (e4 != null) {
                    usedTargetIdsInSession.add(e4.entryId)
                    buildFillInBlank("${levelId}_q4", e4, distractorPool, pathwayId, pathwayName)
                        ?.let { questions.add(it) }
                        ?: questions.add(buildWordBankQuestion("${levelId}_q4", e4, pathwayId, pathwayName))
                } else {
                    val fb = nextEntry(rotatedVocab, 2)
                    questions.add(buildSasakToIndoMcq("${levelId}_q4", fb, distractorPool, pathwayId, pathwayName, isReview = false))
                }
            }

            NodeType.DUMBBELL_REVIEW -> {
                // Prioritize missed words from VocabularyMastery first!
                val reviewPool = missedEntries.take(2)
                var qIdx = 1
                reviewPool.forEach { missed ->
                    usedTargetIdsInSession.add(missed.entryId)
                    if (qIdx % 2 == 1) {
                        questions.add(buildSasakToIndoMcq("${levelId}_q$qIdx", missed, distractorPool, pathwayId, pathwayName, isReview = true))
                    } else {
                        questions.add(buildIndoToSasakMcq("${levelId}_q$qIdx", missed, distractorPool, pathwayId, pathwayName, isReview = true))
                    }
                    qIdx++
                }
                while (questions.size < 2) {
                    val e = nextEntry(rotatedVocab, qIdx)
                    questions.add(
                        if (qIdx % 2 == 1) buildIndoToSasakMcq("${levelId}_q$qIdx", e, distractorPool, pathwayId, pathwayName, isReview = false)
                        else buildSasakToIndoMcq("${levelId}_q$qIdx", e, distractorPool, pathwayId, pathwayName, isReview = false)
                    )
                    qIdx++
                }

                // Match pairs reinforcement
                buildMatchPairsQuestion("${levelId}_q${questions.size + 1}", rotatedVocab.reversed(), pathwayId, pathwayName)?.let {
                    questions.add(it)
                }

                // Translation or Word Bank reinforcement
                val eTrans = nextEntry(rotatedVocab, 3)
                questions.add(buildTranslationQuestion("${levelId}_q${questions.size + 1}", eTrans, pathwayId, pathwayName, sasakToIndo = difficultyTier == 1, isReview = eTrans in reviewPool))
            }

            NodeType.BOOK_MATERIAL -> {
                val e1 = nextEntry(rotatedVocab, 0)
                questions.add(buildSasakToIndoMcq("${levelId}_q1", e1, distractorPool, pathwayId, pathwayName, isReview = false))

                // Contextual Word Bank from real DB example sentence
                val wbEntry = sentenceEntries.firstOrNull { it.entryId !in usedTargetIdsInSession }
                    ?: sentenceEntries.firstOrNull()
                if (wbEntry != null) {
                    usedTargetIdsInSession.add(wbEntry.entryId)
                    questions.add(buildWordBankQuestion("${levelId}_q2", wbEntry, pathwayId, pathwayName))
                } else {
                    val e2 = nextEntry(rotatedVocab, 1)
                    questions.add(buildIndoToSasakMcq("${levelId}_q2", e2, distractorPool, pathwayId, pathwayName, isReview = false))
                }

                // Fill in the blank from real DB example sentence
                val fibEntry = sentenceEntries.firstOrNull { it.entryId !in usedTargetIdsInSession }
                    ?: sentenceEntries.lastOrNull()
                if (fibEntry != null) {
                    usedTargetIdsInSession.add(fibEntry.entryId)
                    buildFillInBlank("${levelId}_q3", fibEntry, distractorPool, pathwayId, pathwayName)
                        ?.let { questions.add(it) }
                        ?: questions.add(buildIndoToSasakMcq("${levelId}_q3", fibEntry, distractorPool, pathwayId, pathwayName, isReview = false))
                } else {
                    val e3 = nextEntry(rotatedVocab, 2)
                    questions.add(buildIndoToSasakMcq("${levelId}_q3", e3, distractorPool, pathwayId, pathwayName, isReview = false))
                }

                // Translation challenge
                val e4 = nextEntry(rotatedVocab, 3)
                questions.add(buildTranslationQuestion("${levelId}_q4", e4, pathwayId, pathwayName, sasakToIndo = false, isReview = false))
            }

            NodeType.HEADPHONES_LISTENING -> {
                // ONLY emit ExerciseFormat.LISTENING when real dialect-matched audio actually exists!
                if (audioLinkedEntries.isNotEmpty()) {
                    val audEntry = audioLinkedEntries.first()
                    usedTargetIdsInSession.add(audEntry.entryId)
                    val asset = AudioRepository.resolveForVocabulary(
                        assets = audioAssets,
                        entryId = audEntry.entryId,
                        vocabDisplayForm = audEntry.normalizedDisplayForm,
                        activePathwayId = pathwayId,
                        isFilePlayable = isAudioPlayable
                    )
                    questions.add(
                        buildListeningQuestion(
                            id = "${levelId}_q1",
                            entry = audEntry,
                            distractorPool = distractorPool,
                            pathwayId = pathwayId,
                            pathwayName = pathwayName,
                            verifiedAudioPath = asset?.storedFilePath
                        )
                    )
                } else {
                    // Clean, honest fallback when no real recording is uploaded yet: phonetic recognition MCQ
                    val e1 = nextEntry(rotatedVocab, 0)
                    questions.add(buildSasakToIndoMcq("${levelId}_q1", e1, distractorPool, pathwayId, pathwayName, isReview = false))
                }

                val e2 = nextEntry(rotatedVocab, 1)
                questions.add(buildIndoToSasakMcq("${levelId}_q2", e2, distractorPool, pathwayId, pathwayName, isReview = false))

                val wbEntry = sentenceEntries.firstOrNull { it.entryId !in usedTargetIdsInSession }
                    ?: sentenceEntries.firstOrNull()
                if (wbEntry != null) {
                    usedTargetIdsInSession.add(wbEntry.entryId)
                    questions.add(buildWordBankQuestion("${levelId}_q3", wbEntry, pathwayId, pathwayName))
                } else {
                    buildMatchPairsQuestion("${levelId}_q3", rotatedVocab, pathwayId, pathwayName)?.let {
                        questions.add(it)
                    }
                }

                val e4 = nextEntry(rotatedVocab, 2)
                questions.add(buildTranslationQuestion("${levelId}_q4", e4, pathwayId, pathwayName, sasakToIndo = true, isReview = false))
            }

            NodeType.TROPHY_ASSESSMENT -> {
                // Comprehensive 5-question unit assessment mixing formats + missed-word slot
                val reviewItem = missedEntries.firstOrNull()
                if (reviewItem != null) {
                    usedTargetIdsInSession.add(reviewItem.entryId)
                    questions.add(buildSasakToIndoMcq("${levelId}_q1", reviewItem, distractorPool, pathwayId, pathwayName, isReview = true))
                } else {
                    val e1 = nextEntry(rotatedVocab, 0)
                    questions.add(buildSasakToIndoMcq("${levelId}_q1", e1, distractorPool, pathwayId, pathwayName, isReview = false))
                }

                val e2 = nextEntry(rotatedVocab, 1)
                questions.add(buildIndoToSasakMcq("${levelId}_q2", e2, distractorPool, pathwayId, pathwayName, isReview = false))

                buildMatchPairsQuestion("${levelId}_q3", rotatedVocab, pathwayId, pathwayName)?.let {
                    questions.add(it)
                }

                val fibEntry = sentenceEntries.firstOrNull { it.entryId !in usedTargetIdsInSession }
                    ?: sentenceEntries.firstOrNull()
                if (fibEntry != null) {
                    usedTargetIdsInSession.add(fibEntry.entryId)
                    buildFillInBlank("${levelId}_q4", fibEntry, distractorPool, pathwayId, pathwayName)
                        ?.let { questions.add(it) }
                        ?: questions.add(buildWordBankQuestion("${levelId}_q4", fibEntry, pathwayId, pathwayName))
                }

                val e5 = nextEntry(rotatedVocab, 3)
                questions.add(buildTranslationQuestion("${levelId}_q5", e5, pathwayId, pathwayName, sasakToIndo = false, isReview = false))
            }
        }

        return questions
    }

    private fun buildSasakToIndoMcq(
        id: String,
        entry: DictionaryEntry,
        pool: List<DictionaryEntry>,
        pathwayId: String,
        pathwayName: String,
        isReview: Boolean
    ): ExerciseQuestion {
        val correct = cleanShortMeaning(entry.indonesianMeaning)
        val distractors = pickNonAmbiguousDistractors(
            target = entry,
            pool = pool,
            extractValue = { cleanShortMeaning(it.indonesianMeaning) },
            seed = id,
            count = 3
        )
        val options = deterministicShuffle(listOf(correct) + distractors, id)
        return ExerciseQuestion(
            id = id,
            format = ExerciseFormat.MULTIPLE_CHOICE,
            prompt = if (isReview) {
                "Ulangi kata ini: apa arti dalam Bahasa Indonesia?"
            } else {
                "Apa arti kata Bahasa Sasak ($pathwayName) berikut?"
            },
            highlightText = entry.normalizedDisplayForm,
            options = options,
            correctAnswer = correct,
            explanation = "'${entry.normalizedDisplayForm}' (${entry.wordClass}, ${entry.speechRegister.displayLabel}) berarti '${entry.indonesianMeaning}'." +
                if (entry.exampleSentence.isNotBlank()) " Contoh: \"${entry.exampleSentence}\" (${entry.exampleTranslation})." else "",
            sourceNote = buildSourceNote(entry),
            phoneticHint = entry.pronunciationNote.ifBlank { entry.originalVocabulary },
            vocabularyEntryId = entry.entryId,
            pathwayId = pathwayId,
            dialectLabel = entry.dialectOrSubdialectLabel,
            registerLabel = entry.speechRegister.displayLabel,
            isReviewItem = isReview
        )
    }

    private fun buildIndoToSasakMcq(
        id: String,
        entry: DictionaryEntry,
        pool: List<DictionaryEntry>,
        pathwayId: String,
        pathwayName: String,
        isReview: Boolean
    ): ExerciseQuestion {
        val correct = entry.normalizedDisplayForm
        val distractors = pickNonAmbiguousDistractors(
            target = entry,
            pool = pool,
            extractValue = { it.normalizedDisplayForm },
            seed = id,
            count = 3
        )
        val options = deterministicShuffle(listOf(correct) + distractors, id)
        return ExerciseQuestion(
            id = id,
            format = ExerciseFormat.MULTIPLE_CHOICE,
            prompt = if (isReview) {
                "Latihan ulang ($pathwayName): pilih padanan Sasak yang tepat!"
            } else {
                "Pilih padanan Bahasa Sasak ($pathwayName) untuk arti berikut:"
            },
            highlightText = cleanShortMeaning(entry.indonesianMeaning),
            options = options,
            correctAnswer = correct,
            explanation = "'${cleanShortMeaning(entry.indonesianMeaning)}' dalam jalur $pathwayName adalah '${entry.normalizedDisplayForm}' (${entry.speechRegister.displayLabel}).",
            sourceNote = buildSourceNote(entry),
            phoneticHint = "",
            vocabularyEntryId = entry.entryId,
            pathwayId = pathwayId,
            dialectLabel = entry.dialectOrSubdialectLabel,
            registerLabel = entry.speechRegister.displayLabel,
            isReviewItem = isReview
        )
    }

    private fun buildListeningQuestion(
        id: String,
        entry: DictionaryEntry,
        distractorPool: List<DictionaryEntry>,
        pathwayId: String,
        pathwayName: String,
        verifiedAudioPath: String?
    ): ExerciseQuestion {
        val correct = cleanShortMeaning(entry.indonesianMeaning)
        val distractors = pickNonAmbiguousDistractors(
            target = entry,
            pool = distractorPool,
            extractValue = { cleanShortMeaning(it.indonesianMeaning) },
            seed = id,
            count = 3
        )
        val options = deterministicShuffle(listOf(correct) + distractors, id)
        return ExerciseQuestion(
            id = id,
            format = ExerciseFormat.LISTENING,
            prompt = "Simak rekaman pelafalan ($pathwayName), lalu pilih arti yang tepat:",
            highlightText = entry.normalizedDisplayForm,
            options = options,
            correctAnswer = correct,
            explanation = "'${entry.normalizedDisplayForm}' (${entry.speechRegister.displayLabel}) berarti '${entry.indonesianMeaning}'.",
            sourceNote = buildSourceNote(entry),
            phoneticHint = entry.pronunciationNote.ifBlank { entry.originalVocabulary },
            verifiedAudioPath = verifiedAudioPath,
            vocabularyEntryId = entry.entryId,
            pathwayId = pathwayId,
            dialectLabel = entry.dialectOrSubdialectLabel,
            registerLabel = entry.speechRegister.displayLabel
        )
    }

    private fun buildMatchPairsQuestion(
        id: String,
        entries: List<DictionaryEntry>,
        pathwayId: String,
        pathwayName: String
    ): ExerciseQuestion? {
        // Ensure every Sasak headword AND every Indonesian meaning in the board is strictly unique
        val selected = mutableListOf<DictionaryEntry>()
        val usedSasak = mutableSetOf<String>()
        val usedIndo = mutableSetOf<String>()
        for (e in entries) {
            val sKey = normalizeToken(e.normalizedDisplayForm)
            val iKey = normalizeToken(cleanShortMeaning(e.indonesianMeaning))
            if (sKey.isNotBlank() && iKey.isNotBlank() && sKey !in usedSasak && iKey !in usedIndo) {
                selected.add(e)
                usedSasak.add(sKey)
                usedIndo.add(iKey)
                if (selected.size == 4) break
            }
        }
        if (selected.size < 3) return null
        val pairs = selected.map { MatchPair(it.normalizedDisplayForm, cleanShortMeaning(it.indonesianMeaning)) }
        return ExerciseQuestion(
            id = id,
            format = ExerciseFormat.MATCH_PAIRS,
            prompt = "Pasangkan kosakata $pathwayName dengan arti Bahasa Indonesianya:",
            matchPairs = pairs,
            explanation = "Semua pasangan kosakata berasal langsung dari database terverifikasi jalur $pathwayName.",
            sourceNote = selected.map { it.sourceDocument }.distinct().joinToString(" & "),
            vocabularyEntryId = selected.first().entryId,
            pathwayId = pathwayId,
            dialectLabel = pathwayName,
            registerLabel = selected.first().speechRegister.displayLabel
        )
    }

    private fun buildWordBankQuestion(
        id: String,
        entry: DictionaryEntry,
        pathwayId: String,
        pathwayName: String
    ): ExerciseQuestion {
        val cleanSentence = entry.exampleSentence
            .replace("\"", "")
            .replace("?", "")
            .replace(".", "")
            .replace(",", "")
            .replace("!", "")
            .trim()
        val tokens = cleanSentence.split(Regex("\\s+")).filter { it.isNotBlank() }
        val shuffledTokens = deterministicShuffle(tokens, "${id}_wb")
        return ExerciseQuestion(
            id = id,
            format = ExerciseFormat.WORD_BANK,
            prompt = "Susun kalimat Bahasa Sasak ($pathwayName) dari terjemahan berikut:",
            highlightText = entry.exampleTranslation,
            correctAnswer = tokens.joinToString(" "),
            wordBankTokens = shuffledTokens,
            explanation = "Susunan tepat: \"${entry.exampleSentence}\" — artinya: \"${entry.exampleTranslation}\".",
            sourceNote = buildSourceNote(entry),
            vocabularyEntryId = entry.entryId,
            pathwayId = pathwayId,
            dialectLabel = entry.dialectOrSubdialectLabel,
            registerLabel = entry.speechRegister.displayLabel
        )
    }

    private fun buildFillInBlank(
        id: String,
        entry: DictionaryEntry,
        pool: List<DictionaryEntry>,
        pathwayId: String,
        pathwayName: String
    ): ExerciseQuestion? {
        val sentence = entry.exampleSentence.trim()
        if (sentence.isBlank()) return null
        val targetWord = entry.normalizedDisplayForm.trim()
        val regex = Regex("\\b${Regex.escape(targetWord)}\\b", RegexOption.IGNORE_CASE)
        val match = regex.find(sentence) ?: return null
        val matchedText = match.value
        val blanked = sentence.replaceRange(match.range, "_____")
        val distractors = pickNonAmbiguousDistractors(
            target = entry,
            pool = pool,
            extractValue = { it.normalizedDisplayForm },
            seed = id,
            count = 3
        )
        val options = deterministicShuffle(listOf(matchedText) + distractors, id)
        return ExerciseQuestion(
            id = id,
            format = ExerciseFormat.FILL_IN_BLANK,
            prompt = "Lengkapi kalimat $pathwayName berikut (${entry.exampleTranslation}):",
            highlightText = blanked,
            options = options,
            correctAnswer = matchedText,
            explanation = "Kalimat utuh: \"$sentence\" (${entry.exampleTranslation}).",
            sourceNote = buildSourceNote(entry),
            vocabularyEntryId = entry.entryId,
            pathwayId = pathwayId,
            dialectLabel = entry.dialectOrSubdialectLabel,
            registerLabel = entry.speechRegister.displayLabel
        )
    }

    private fun buildTranslationQuestion(
        id: String,
        entry: DictionaryEntry,
        pathwayId: String,
        pathwayName: String,
        sasakToIndo: Boolean,
        isReview: Boolean
    ): ExerciseQuestion {
        val shortMeaning = cleanShortMeaning(entry.indonesianMeaning)
        val meaningVariants = entry.indonesianMeaning
            .split(";", "/", ",")
            .map { it.replace(Regex("\\([^)]*\\)"), "").trim() }
            .filter { it.length >= 2 }

        return if (sasakToIndo) {
            ExerciseQuestion(
                id = id,
                format = ExerciseFormat.TRANSLATION,
                prompt = "Ketik arti Bahasa Indonesia dari kata $pathwayName berikut:",
                highlightText = entry.normalizedDisplayForm,
                correctAnswer = shortMeaning,
                acceptableAnswers = (listOf(entry.indonesianMeaning, shortMeaning) + meaningVariants).distinct(),
                explanation = "'${entry.normalizedDisplayForm}' berarti '${entry.indonesianMeaning}'.",
                sourceNote = buildSourceNote(entry),
                phoneticHint = entry.pronunciationNote,
                vocabularyEntryId = entry.entryId,
                pathwayId = pathwayId,
                dialectLabel = entry.dialectOrSubdialectLabel,
                registerLabel = entry.speechRegister.displayLabel,
                isReviewItem = isReview
            )
        } else {
            val origClean = entry.originalVocabulary.replace(".", "").replace("'", "").replace("^", "").replace("*", "").trim()
            ExerciseQuestion(
                id = id,
                format = ExerciseFormat.TRANSLATION,
                prompt = "Ketik padanan Bahasa Sasak ($pathwayName) untuk kata berikut:",
                highlightText = shortMeaning,
                correctAnswer = entry.normalizedDisplayForm,
                acceptableAnswers = listOf(entry.normalizedDisplayForm, origClean, entry.originalVocabulary).filter { it.isNotBlank() }.distinct(),
                explanation = "'$shortMeaning' dalam $pathwayName adalah '${entry.normalizedDisplayForm}' (${entry.speechRegister.displayLabel}).",
                sourceNote = buildSourceNote(entry),
                phoneticHint = "",
                vocabularyEntryId = entry.entryId,
                pathwayId = pathwayId,
                dialectLabel = entry.dialectOrSubdialectLabel,
                registerLabel = entry.speechRegister.displayLabel,
                isReviewItem = isReview
            )
        }
    }

    /**
     * Picks up to [count] non-ambiguous distractors from the SAME pathway pool, preferring
     * entries with the same normalized word class (`posCode`) and guaranteeing zero semantic
     * or lexical overlap with the target's correct answer or each other.
     */
    private fun pickNonAmbiguousDistractors(
        target: DictionaryEntry,
        pool: List<DictionaryEntry>,
        extractValue: (DictionaryEntry) -> String,
        seed: String,
        count: Int
    ): List<String> {
        val targetVal = extractValue(target)
        val targetNorm = normalizeToken(targetVal)
        val targetMeaningTokens = meaningCoreTokens(target.indonesianMeaning)
        val targetSasakNorm = normalizeToken(target.normalizedDisplayForm)

        val candidates = pool
            .filter { cand ->
                if (cand.entryId == target.entryId) return@filter false
                val candVal = extractValue(cand)
                val candNorm = normalizeToken(candVal)
                if (candNorm.isBlank() || candNorm == targetNorm) return@filter false
                if (normalizeToken(cand.normalizedDisplayForm) == targetSasakNorm) return@filter false
                // Reject synonyms / overlapping meanings so there is strictly ONE unambiguous correct answer!
                val candMeaningTokens = meaningCoreTokens(cand.indonesianMeaning)
                if (candMeaningTokens.intersect(targetMeaningTokens).isNotEmpty()) return@filter false
                true
            }
            .sortedWith(
                compareByDescending<DictionaryEntry> {
                    target.posCode.isNotBlank() && it.posCode == target.posCode
                }.thenByDescending {
                    it.speechRegister == target.speechRegister
                }.thenBy {
                    abs("${seed}_${it.entryId}".hashCode())
                }
            )

        val chosen = mutableListOf<String>()
        val chosenNorms = mutableSetOf(targetNorm)
        for (cand in candidates) {
            val valStr = extractValue(cand)
            val norm = normalizeToken(valStr)
            if (norm !in chosenNorms) {
                chosen.add(valStr)
                chosenNorms.add(norm)
                if (chosen.size == count) break
            }
        }
        return chosen
    }

    private fun cleanShortMeaning(raw: String): String {
        val noParens = raw.replace(Regex("\\([^)]*\\)"), "").trim()
        val firstClause = noParens.split(";").firstOrNull()?.trim().orEmpty()
        return firstClause.ifBlank { raw.trim() }
    }

    private fun meaningCoreTokens(meaning: String): Set<String> {
        val stopWords = setOf("ragam", "halus", "biasa", "kasar", "umum", "yang", "dan", "atau", "untuk", "di", "ke", "dari", "kata")
        return meaning.lowercase()
            .replace(Regex("[^a-z\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 3 && it !in stopWords }
            .toSet()
    }

    private fun normalizeToken(s: String): String {
        return s.lowercase().replace(Regex("[^a-z0-9\\s]"), "").replace(Regex("\\s+"), " ").trim()
    }

    private fun <T> deterministicShuffle(list: List<T>, seed: String): List<T> {
        return list.sortedBy { abs("${seed}_${it.toString()}".hashCode()) }
    }

    private fun buildSourceNote(entry: DictionaryEntry): String {
        val pagePart = entry.sourcePage.ifBlank {
            listOfNotNull(
                entry.printedPage?.let { "Hal. $it" },
                entry.pdfPage?.let { "PDF hal. $it" }
            ).joinToString(", ")
        }
        return if (pagePart.isNotBlank()) "${entry.sourceDocument} • $pagePart" else entry.sourceDocument
    }
}
