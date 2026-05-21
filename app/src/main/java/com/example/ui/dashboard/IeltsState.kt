package com.example.ui.dashboard

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.FileProvider
import com.example.data.ScoreDb
import com.example.data.SupabaseClient
import com.example.data.UserDb
import com.example.data.RailwayClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.*
import kotlin.math.roundToInt

// A single historical IELTS trial record
data class MockRecord(
    val id: String,
    val date: String,
    val listening: Float,
    val reading: Float,
    val speaking: Float,
    val task1: Float,
    val task2: Float,
    val overall: Float,
    val studyHours: Float = 0.0f,
    val notes: String = ""
) {
    // Standard computed writing score: Task 2 is weighted double (2/3 of writing)
    val computedWriting: Float
        get() = ((task1 * 1f + task2 * 2f) / 3f).roundToHalf()
}

data class SavedVocabulary(
    val id: String,
    val word: String,
    val synonym: String,
    val meaning: String,
    val skill: String,
    val createdAt: String
)

// Extension to round band score to standard IELTS nearest half or whole
fun Float.roundToHalf(): Float {
    val integerPart = this.toInt()
    val fraction = this - integerPart
    val roundedFraction = when {
        fraction < 0.25f -> 0.0f
        fraction < 0.75f -> 0.5f
        else -> 1.0f
    }
    return integerPart + roundedFraction
}

// Master state model and view model container for IELTS Journey
class IeltsState {
    private val TAG = "IeltsState"
    
    // Auth States
    val isLoggedIn = mutableStateOf(false)
    val currentUsername = mutableStateOf("Alex Mercer")
    val isSyncing = mutableStateOf(false)
    val apiErrorMessage = mutableStateOf("")

    // Student general configuration
    var targetScore = mutableStateOf(7.5f)

    // Saved Vocabularies Sandbox & database synced list
    val savedVocabularyList = mutableStateListOf<SavedVocabulary>(
        SavedVocabulary("v1", "important", "paramount", "more important than anything else; supreme", "Writing Task 2", "May 20"),
        SavedVocabulary("v2", "difficult", "challenging", "testing one's abilities; demanding", "Reading", "May 21")
    )

    // Synonym Lab & custom sentences generation reactive bindings
    val currentLabWord = mutableStateOf("")
    val currentLabResult = mutableStateOf<com.example.data.VocabResponse?>(null)
    val currentLabSentences = mutableStateOf<com.example.data.CustomSentencesResponse?>(null)
    val isGeneratingVocab = mutableStateOf(false)
    val isSavingVocab = mutableStateOf(false)
    val labErrorMessage = mutableStateOf("")

    // AI Analytical Progress Insights List
    val aiInsightsList = mutableStateListOf<String>(
        "Listening tracker showcases active growth over the last 3 diagnostic practice rounds.",
        "Writing Task 2 continues to be your weakest component. Master the double-weight essay cohesive templates.",
        "Your average band score of 6.25 is steadily climbing toward your ambitious 7.5 target."
    )
    val isAnalyzingInsights = mutableStateOf(false)
    val insightsErrorMessage = mutableStateOf("")
    
    
    // Interactive Simulator Slider values
    var readingBand = mutableStateOf(7.0f)
    var listeningBand = mutableStateOf(6.5f)
    var speakingBand = mutableStateOf(7.5f)
    var task1Band = mutableStateOf(6.0f)
    var task2Band = mutableStateOf(6.5f)

    // Calculated Writing Overall Band (Task 2 has double weight)
    val computedWritingBand: Float
        get() = ((task1Band.value * 1f + task2Band.value * 2f) / 3f).roundToHalf()

    // Calculated Overall Band: average of (Reading + Listening + Speaking + Writing) rounded to nearest 0.5
    val computedOverallBand: Float
        get() {
            val average = (readingBand.value + listeningBand.value + speakingBand.value + computedWritingBand) / 4f
            return average.roundToHalf()
        }

    // Historical records (will sync from Supabase if logged in, otherwise sandbox)
    val historyLog = mutableStateListOf<MockRecord>(
        MockRecord("1", "May 01", 5.5f, 6.0f, 6.0f, 5.0f, 5.5f, 5.5f, 1.5f, "Initial diagnostic"),
        MockRecord("2", "May 06", 6.0f, 6.5f, 6.5f, 5.5f, 6.0f, 6.0f, 2.0f, "Great skim reading speed Improvement"),
        MockRecord("3", "May 12", 6.5f, 6.5f, 7.0f, 6.0f, 6.0f, 6.5f, 3.0f, "Essay structure was cohesive"),
        MockRecord("4", "May 18", 6.5f, 7.0f, 7.5f, 6.0f, 6.5f, 7.0f, 4.5f, "Cue cards presentation went very smooth")
    )

    // Score page searching and filtering query state
    val scoreSearchQuery = mutableStateOf("")

    // List of records to display, filtered by search query
    val filteredHistoryLog: List<MockRecord>
        get() {
            val query = scoreSearchQuery.value.trim().lowercase()
            if (query.isEmpty()) return historyLog.toList()
            return historyLog.filter {
                it.date.lowercase().contains(query) ||
                it.notes.lowercase().contains(query) ||
                it.reading.toString().contains(query) ||
                it.listening.toString().contains(query) ||
                it.speaking.toString().contains(query) ||
                it.overall.toString().contains(query)
            }
        }

    // Milestone progress roadmap nodes (client-side interactive tracker)
    val roadmaps = mutableStateListOf(
        RoadmapNode("1", "Diagnostic Prep", "Initial diagnosis and study blueprints", isCompleted = true,
            tasks = mutableStateListOf(
                "Complete Listening diagnostic trial" to true,
                "Structure daily vocabulary flashcards" to true,
                "Audit official scoring criteria" to true
            )
        ),
        RoadmapNode("2", "Speed Tactics", "Speed-skimming and reading strategy maps", isCompleted = true,
            tasks = mutableStateListOf(
                "Scan academic articles under 15 mins" to true,
                "Isolate T/F/NG indicator words" to false,
                "Revise speed-tracking drills limit" to false
            )
        ),
        RoadmapNode("3", "Active Auditory", "Mapping fast audio tracks & distractors", isCompleted = false,
            tasks = mutableStateListOf(
                "Master orientation diagram terminology" to true,
                "Execute auditory mock drills (1.2x)" to false,
                "Clean spelling of tricky plural/number phrases" to false
            )
        ),
        RoadmapNode("4", "Fluency Forge", "Simulate cue-cards, reduce hesitation", isCompleted = false,
            tasks = mutableStateListOf(
                "Minimize pauses below 1.5 seconds" to false,
                "Record & self-review cue card answers" to true,
                "Incorporate complex subordinators (\"whilst\", \"whereas\")" to false
            )
        ),
        RoadmapNode("5", "Essay Mastery", "Task 1 comparisons & Task 2 thesis", isCompleted = false,
            tasks = mutableStateListOf(
                "Outline custom templates for academic graphs" to true,
                "Exceed 250 words essay criteria under 40 mins" to false,
                "Validate 15 target cohesion connectors" to false
            )
        )
    )

    private var appContext: Context? = null
    val backendProvider = mutableStateOf("railway") // "railway" or "supabase"

    // SUPABASE & RAILWAY INTEGRATION RUNNERS & INITIALIZATION
    fun checkSupabaseSession(context: Context) {
        val appCtx = context.applicationContext
        appContext = appCtx
        
        // Load the saved backend provider preference
        val prefs = appCtx.getSharedPreferences("ielts_global_prefs", Context.MODE_PRIVATE)
        backendProvider.value = prefs.getString("backend_provider", "railway") ?: "railway"

        // Initialize both client objects
        SupabaseClient.init(appCtx)
        RailwayClient.init(appCtx)

        if (backendProvider.value == "railway") {
            if (RailwayClient.jwtToken != null) {
                isLoggedIn.value = true
                currentUsername.value = RailwayClient.currentUsername ?: "User"
                Log.d(TAG, "Restored active Railway logged user: ${currentUsername.value}")
            }
        } else {
            if (SupabaseClient.currentUser != null) {
                isLoggedIn.value = true
                currentUsername.value = SupabaseClient.currentUsername ?: "User"
                Log.d(TAG, "Restored active Supabase logged user: ${currentUsername.value}")
            }
        }
    }

    fun setBackendProvider(provider: String) {
        val appCtx = appContext ?: return
        val prefs = appCtx.getSharedPreferences("ielts_global_prefs", Context.MODE_PRIVATE)
        prefs.edit().putString("backend_provider", provider).apply()
        backendProvider.value = provider
        
        // Reset logged states
        isLoggedIn.value = false
        currentUsername.value = "Guest Sandbox"
        
        // Verify session for the selected provider
        if (provider == "railway") {
            if (RailwayClient.jwtToken != null) {
                isLoggedIn.value = true
                currentUsername.value = RailwayClient.currentUsername ?: "Railway User"
            }
        } else {
            if (SupabaseClient.currentUser != null) {
                isLoggedIn.value = true
                currentUsername.value = SupabaseClient.currentUsername ?: "Supabase User"
            }
        }
    }

    suspend fun handleSignUp(username: String, pword: String): Boolean {
        val ctx = appContext ?: return false
        isSyncing.value = true
        apiErrorMessage.value = ""
        try {
            val success = if (backendProvider.value == "railway") {
                RailwayClient.signUpWithUsername(ctx, username, pword)
            } else {
                SupabaseClient.signUpWithUsername(username, pword)
            }

            if (success) {
                isLoggedIn.value = true
                currentUsername.value = username
                syncScoresFromSupabase()
                return true
            }
        } catch (e: Exception) {
            apiErrorMessage.value = e.message ?: "Signup error"
            Log.e(TAG, "Signup failed", e)
        } finally {
            isSyncing.value = false
        }
        return false
    }

    suspend fun handleLogin(username: String, pword: String): Boolean {
        val ctx = appContext ?: return false
        isSyncing.value = true
        apiErrorMessage.value = ""
        try {
            val success = if (backendProvider.value == "railway") {
                RailwayClient.loginWithUsername(ctx, username, pword)
            } else {
                SupabaseClient.loginWithUsername(username, pword)
            }

            if (success) {
                isLoggedIn.value = true
                currentUsername.value = if (backendProvider.value == "railway") {
                    RailwayClient.currentUsername ?: username
                } else {
                    SupabaseClient.currentUsername ?: username
                }
                syncScoresFromSupabase()
                return true
            }
        } catch (e: Exception) {
            apiErrorMessage.value = e.message ?: "Authentication error"
            Log.e(TAG, "Login failed", e)
        } finally {
            isSyncing.value = false
        }
        return false
    }

    fun handleLogout() {
        val ctx = appContext
        if (ctx != null) {
            RailwayClient.logout(ctx)
        }
        SupabaseClient.logout()
        
        isLoggedIn.value = false
        currentUsername.value = "Guest Sandbox"
        // Roll back default history log on sign out
        historyLog.clear()
        historyLog.addAll(
            listOf(
                MockRecord("1", "May 01", 5.5f, 6.0f, 6.0f, 5.0f, 5.5f, 5.5f, 1.5f, "Initial diagnostic"),
                MockRecord("2", "May 06", 6.0f, 6.5f, 6.5f, 5.5f, 6.0f, 6.0f, 2.0f, "Great skim reading speed Improvement"),
                MockRecord("3", "May 12", 6.5f, 6.5f, 7.0f, 6.0f, 6.0f, 6.5f, 3.0f, "Essay structure was cohesive"),
                MockRecord("4", "May 18", 6.5f, 7.0f, 7.5f, 6.0f, 6.5f, 7.0f, 4.5f, "Cue cards presentation went very smooth")
            )
        )
        // Reset saved vocabularies 
        savedVocabularyList.clear()
        savedVocabularyList.addAll(
            listOf(
                SavedVocabulary("v1", "important", "paramount", "more important than anything else; supreme", "Writing Task 2", "May 20"),
                SavedVocabulary("v2", "difficult", "challenging", "testing one's abilities; demanding", "Reading", "May 21")
            )
        )
    }

    suspend fun syncScoresFromSupabase() {
        if (!isLoggedIn.value) return
        isSyncing.value = true
        try {
            val fetched = if (backendProvider.value == "railway") {
                RailwayClient.fetchScores()
            } else {
                SupabaseClient.fetchScores()
            }

            val mapped = fetched.map { db ->
                val computedOvr = (db.readingScore + db.listeningScore + db.speakingScore + ((db.writingTask1Score * 1f + db.writingTask2Score * 2f) / 3f).roundToHalf()) / 4f
                MockRecord(
                    id = db.id ?: "temp",
                    date = db.date,
                    reading = db.readingScore,
                    listening = db.listeningScore,
                    speaking = db.speakingScore,
                    task1 = db.writingTask1Score,
                    task2 = db.writingTask2Score,
                    overall = computedOvr.roundToHalf(),
                    studyHours = db.studyHours,
                    notes = db.notes
                )
            }.sortedBy { it.date }
            
            historyLog.clear()
            historyLog.addAll(mapped)
            
            // Auto sync sliders with the latest logged record score if available
            if (mapped.isNotEmpty()) {
                val latest = mapped.last()
                readingBand.value = latest.reading
                listeningBand.value = latest.listening
                speakingBand.value = latest.speaking
                task1Band.value = latest.task1
                task2Band.value = latest.task2
            }
            
            // Also trigger vocabulary sync concurrently
            syncVocabularyFromSupabase()
        } catch (e: Exception) {
            Log.e(TAG, "Failed syncing scores", e)
        } finally {
            isSyncing.value = false
        }
    }

    // ==========================================
    // IELTS VOCABULARY LAB & ACTION METHODS
    // ==========================================

    suspend fun syncVocabularyFromSupabase() {
        if (!isLoggedIn.value) return
        try {
            val fetched = if (backendProvider.value == "railway") {
                RailwayClient.fetchVocabulary()
            } else {
                SupabaseClient.fetchVocabulary()
            }

            val mapped = fetched.map { db ->
                SavedVocabulary(
                    id = db.id ?: UUID.randomUUID().toString(),
                    word = db.word,
                    synonym = db.synonym,
                    meaning = db.meaning,
                    skill = db.skill,
                    createdAt = db.createdAt?.take(10) ?: "Today"
                )
            }
            savedVocabularyList.clear()
            savedVocabularyList.addAll(mapped)
        } catch (e: Exception) {
            Log.e(TAG, "Failed syncing vocabulary", e)
        }
    }

    suspend fun saveVocabularyWord(word: String, synonym: String, meaning: String, skill: String) {
        if (isLoggedIn.value) {
            val row = com.example.data.VocabularyDb(
                word = word,
                synonym = synonym,
                meaning = meaning,
                skill = skill
            )
            isSavingVocab.value = true
            try {
                val success = if (backendProvider.value == "railway") {
                    RailwayClient.saveNewVocabulary(row)
                } else {
                    SupabaseClient.saveNewVocabulary(row)
                }

                if (success) {
                    syncVocabularyFromSupabase()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to persist vocabulary", e)
            } finally {
                isSavingVocab.value = false
            }
        } else {
            // Local Sandbox Fallback
            val newItem = SavedVocabulary(
                id = UUID.randomUUID().toString(),
                word = word,
                synonym = synonym,
                meaning = meaning,
                skill = skill,
                createdAt = "Just now"
            )
            savedVocabularyList.add(0, newItem)
        }
    }

    suspend fun deleteVocabularyWord(id: String) {
        if (isLoggedIn.value) {
            try {
                val success = if (backendProvider.value == "railway") {
                    RailwayClient.deleteVocabularyItem(id)
                } else {
                    SupabaseClient.deleteVocabularyItem(id)
                }

                if (success) {
                    syncVocabularyFromSupabase()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed deleting vocab", e)
            }
        } else {
            savedVocabularyList.removeIf { it.id == id }
        }
    }

    suspend fun generateWordDetails(word: String) {
        val trimmed = word.trim()
        if (trimmed.isEmpty()) {
            labErrorMessage.value = "Please enter a word, phrase, or sentence first."
            return
        }
        isGeneratingVocab.value = true
        labErrorMessage.value = ""
        currentLabWord.value = trimmed
        currentLabResult.value = null
        currentLabSentences.value = null
        try {
            if (backendProvider.value == "railway") {
                val synonyms = RailwayClient.generateSynonymsProxy(trimmed)
                currentLabResult.value = synonyms

                try {
                    val customSent = RailwayClient.generateCustomSentencesProxy(trimmed)
                    currentLabSentences.value = customSent
                } catch (csEx: Exception) {
                    Log.e(TAG, "Proxy sentence generation skipped/failed", csEx)
                }
            } else {
                val synonyms = com.example.data.GeminiClient.generateSynonyms(trimmed)
                currentLabResult.value = synonyms

                try {
                    val customSent = com.example.data.GeminiClient.generateCustomSentences(trimmed)
                    currentLabSentences.value = customSent
                } catch (csEx: Exception) {
                    Log.e(TAG, "Local sentence generation skipped/failed", csEx)
                }
            }
        } catch (e: Exception) {
            labErrorMessage.value = e.message ?: "Failed to generate vocabulary metrics from Gemini API."
            Log.e(TAG, "Synonym generation failed", e)
        } finally {
            isGeneratingVocab.value = false
        }
    }

    suspend fun runAiHistoryInsights() {
        isAnalyzingInsights.value = true
        insightsErrorMessage.value = ""
        try {
            val logsSummary = if (historyLog.isEmpty()) {
                "No logged scores yet."
            } else {
                historyLog.joinToString("\n") {
                    "Date: ${it.date}, Reading: ${it.reading}, Listening: ${it.listening}, Speaking: ${it.speaking}, Writing: ${it.computedWriting} (overall: ${it.overall}), Study Hours: ${it.studyHours}"
                }
            }

            val analysisResult = if (backendProvider.value == "railway") {
                RailwayClient.analyzeProgressInsightsProxy(logsSummary)
            } else {
                com.example.data.GeminiClient.analyzeProgressInsights(logsSummary)
            }

            aiInsightsList.clear()
            aiInsightsList.addAll(analysisResult.insights)
        } catch (e: Exception) {
            insightsErrorMessage.value = e.message ?: "Failed analyzing progress history. Make sure Gemini API Key is configured."
            Log.e(TAG, "Insights generation failed", e)
        } finally {
            isAnalyzingInsights.value = false
        }
    }

    // Save, Update & Delete CRUD Methods
    suspend fun saveScore(date: String, reading: Float, listening: Float, speaking: Float, t1: Float, t2: Float, hours: Float, notesString: String): Boolean {
        val overall = ((reading + listening + speaking + ((t1 * 1f + t2 * 2f) / 3f).roundToHalf()) / 4f).roundToHalf()
        
        if (isLoggedIn.value) {
            val row = ScoreDb(
                date = date,
                readingScore = reading,
                listeningScore = listening,
                speakingScore = speaking,
                writingTask1Score = t1,
                writingTask2Score = t2,
                studyHours = hours,
                notes = notesString
            )
            val success = if (backendProvider.value == "railway") {
                RailwayClient.saveNewScore(row)
            } else {
                SupabaseClient.saveNewScore(row)
            }

            if (success) {
                syncScoresFromSupabase()
                return true
            }
        } else {
            // Local Sandbox save
            val nRecord = MockRecord(
                id = UUID.randomUUID().toString(),
                date = date,
                reading = reading,
                listening = listening,
                speaking = speaking,
                task1 = t1,
                task2 = t2,
                overall = overall,
                studyHours = hours,
                notes = notesString
            )
            historyLog.add(nRecord)
            return true
        }
        return false
    }

    suspend fun editScore(id: String, date: String, reading: Float, listening: Float, speaking: Float, t1: Float, t2: Float, hours: Float, notesString: String): Boolean {
        val overall = ((reading + listening + speaking + ((t1 * 1f + t2 * 2f) / 3f).roundToHalf()) / 4f).roundToHalf()
        
        if (isLoggedIn.value) {
            val row = ScoreDb(
                id = id,
                date = date,
                readingScore = reading,
                listeningScore = listening,
                speakingScore = speaking,
                writingTask1Score = t1,
                writingTask2Score = t2,
                studyHours = hours,
                notes = notesString
            )
            val success = if (backendProvider.value == "railway") {
                RailwayClient.updateExisingScore(id, row)
            } else {
                SupabaseClient.updateExisingScore(id, row)
            }

            if (success) {
                syncScoresFromSupabase()
                return true
            }
        } else {
            // Sandbox local edit
            val idx = historyLog.indexOfFirst { it.id == id }
            if (idx != -1) {
                historyLog[idx] = MockRecord(
                    id = id,
                    date = date,
                    reading = reading,
                    listening = listening,
                    speaking = speaking,
                    task1 = t1,
                    task2 = t2,
                    overall = overall,
                    studyHours = hours,
                    notes = notesString
                )
                return true
            }
        }
        return false
    }

    suspend fun deleteScore(id: String): Boolean {
        if (isLoggedIn.value) {
            val success = if (backendProvider.value == "railway") {
                RailwayClient.deleteScoreItem(id)
            } else {
                SupabaseClient.deleteScoreItem(id)
            }

            if (success) {
                syncScoresFromSupabase()
                return true
            }
        } else {
            // Local Sandbox delete
            val removed = historyLog.removeIf { it.id == id }
            return removed
        }
        return false
    }

    // Adjust Score sliders locally
    fun adjustScore(component: String, delta: Float) {
        when(component) {
            "Reading" -> readingBand.value = (readingBand.value + delta).coerceIn(1.0f, 9.0f)
            "Listening" -> listeningBand.value = (listeningBand.value + delta).coerceIn(1.0f, 9.0f)
            "Speaking" -> speakingBand.value = (speakingBand.value + delta).coerceIn(1.0f, 9.0f)
            "Task1" -> task1Band.value = (task1Band.value + delta).coerceIn(1.0f, 9.0f)
            "Task2" -> task2Band.value = (task2Band.value + delta).coerceIn(1.0f, 9.0f)
        }
    }

    // Recording live slider values inside the active state
    fun recordNewMockExam(dateString: String) {
        val overall = computedOverallBand
        val newRecord = MockRecord(
            id = UUID.randomUUID().toString(),
            date = dateString,
            listening = listeningBand.value,
            reading = readingBand.value,
            speaking = speakingBand.value,
            task1 = task1Band.value,
            task2 = task2Band.value,
            overall = overall,
            studyHours = 1.0f,
            notes = "Quick simulation trial"
        )
        historyLog.add(newRecord)
    }

    fun resetToDefaults() {
        readingBand.value = 7.0f
        listeningBand.value = 6.5f
        speakingBand.value = 7.5f
        task1Band.value = 6.0f
        task2Band.value = 6.5f
    }

    // ==========================================
    // STATS & CALCULATOR METRICS FOR THE THEME
    // ==========================================

    // Listens for historical average band scores based on logged scores
    fun getAverageBandScore(): Float {
        if (historyLog.isEmpty()) return computedOverallBand
        val avg = historyLog.map { it.overall }.average().toFloat()
        return (avg * 2f).roundToInt() / 2f // Round to nearest 0.5
    }

    // Returns best performing skill average
    fun getBestSkill(): Pair<String, Float> {
        if (historyLog.isEmpty()) return "Reading" to readingBand.value
        val averages = mapOf(
            "Reading" to historyLog.map { it.reading }.average().toFloat(),
            "Listening" to historyLog.map { it.listening }.average().toFloat(),
            "Speaking" to historyLog.map { it.speaking }.average().toFloat(),
            "Writing Task 1" to historyLog.map { it.task1 }.average().toFloat(),
            "Writing Task 2" to historyLog.map { it.task2 }.average().toFloat()
        )
        val bestEntry = averages.maxByOrNull { it.value }
        val best = if (bestEntry != null) Pair(bestEntry.key, bestEntry.value) else Pair("Reading", 7.0f)
        return best.first to (best.second * 10f).roundToInt() / 10f
    }

    // Returns weakest performing skill average
    fun getWeakestSkill(): Pair<String, Float> {
        if (historyLog.isEmpty()) return "Writing Task 1" to task1Band.value
        val averages = mapOf(
            "Reading" to historyLog.map { it.reading }.average().toFloat(),
            "Listening" to historyLog.map { it.listening }.average().toFloat(),
            "Speaking" to historyLog.map { it.speaking }.average().toFloat(),
            "Writing Task 1" to historyLog.map { it.task1 }.average().toFloat(),
            "Writing Task 2" to historyLog.map { it.task2 }.average().toFloat()
        )
        val weakestEntry = averages.minByOrNull { it.value }
        val weakest = if (weakestEntry != null) Pair(weakestEntry.key, weakestEntry.value) else Pair("Writing Task 1", 6.0f)
        return weakest.first to (weakest.second * 10f).roundToInt() / 10f
    }

    // Exports score lists database into shareable raw text / CSV File Share context
    fun exportCSV(context: Context) {
        val header = "ID,Date,Reading,Listening,Speaking,WritingTask1,WritingTask2,Overall,StudyHours,Notes\n"
        val rows = historyLog.joinToString("") {
            "${it.id},\"${it.date}\",${it.reading},${it.listening},${it.speaking},${it.task1},${it.task2},${it.overall},${it.studyHours},\"${it.notes.replace("\"", "\"\"")}\"\n"
        }
        val csvText = header + rows

        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "IELTS Journey Score Log Export")
                putExtra(Intent.EXTRA_TEXT, csvText)
            }
            context.startActivity(Intent.createChooser(intent, "Export IELTS CSV Data"))
        } catch (e: Exception) {
            Log.e(TAG, "Export CSV error", e)
        }
    }
}

// A single progress roadmap node
data class RoadmapNode(
    val id: String,
    val title: String,
    val subtitle: String,
    var isCompleted: Boolean,
    val tasks: List<Pair<String, Boolean>> // Task description mapped to checked status
)
