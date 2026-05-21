package com.example.ui.dashboard

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.glass.GlassCard
import com.example.ui.glass.GlassTheme
import kotlinx.coroutines.launch
import java.util.Locale

// ==========================================
// CENTRAL IELTS VOCABULARY LAB ROOT COMPOSABLE
// ==========================================

@Composable
fun IeltsVocabularyLabScreen(
    state: IeltsState,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    var activeSubTab by remember { mutableStateOf(0) } // 0 = Synonym Lab, 1 = Skill Library, 2 = Saved Words

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Page Title Header
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 24.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Vocab",
                        tint = GlassTheme.AccentPurple,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "IELTS Vocabulary Lab",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = GlassTheme.TextPrimary,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Refine your vocabulary to Band 9 descriptors and track custom lexicon targets.",
                    fontSize = 11.sp,
                    color = GlassTheme.TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Sub Navigation Segmented Control
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val tabs = listOf("Synonym Lab", "Skill Word Library", "Saved Words")
            tabs.forEachIndexed { index, title ->
                val isActive = activeSubTab == index
                val bgColor = if (isActive) GlassTheme.AccentPurple.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f)
                val borderColor = if (isActive) GlassTheme.AccentPurple.copy(alpha = 0.40f) else Color.White.copy(alpha = 0.15f)

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(bgColor)
                        .border(1.dp, borderColor, RoundedCornerShape(16.dp))
                        .clickable { activeSubTab = index }
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isActive) GlassTheme.TextPrimary else GlassTheme.TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Content Display with smooth Crossfade or slide-like rendering
        Crossfade(
            targetState = activeSubTab,
            label = "LabSubTabCrossfade",
            animationSpec = tween(350)
        ) { tabIndex ->
            when (tabIndex) {
                0 -> SynonymGeneratorLayout(state)
                1 -> SkillSpecificVocabularyLayout(state)
                2 -> SavedVocabularyDatabaseLayout(state)
            }
        }
    }
}


// ==========================================
// 1. SYNONYM GENERATOR VIEW (FEATURE 1 & 3)
// ==========================================

@Composable
fun SynonymGeneratorLayout(state: IeltsState) {
    val coroutineScope = rememberCoroutineScope()
    var inputWord by remember { mutableStateOf("") }
    var saveDialogOpened by remember { mutableStateOf(false) }
    var selectedSaveBand by remember { mutableStateOf("Band 9") }
    var selectedSaveSkill by remember { mutableStateOf("Writing Task 2") }

    val mockExamples = listOf("important", "good", "problem", "big")

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        
        // Input Controls Card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 28.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Band Descriptor Upgrader",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = GlassTheme.TextPrimary
                )

                // Glass Styled Input Field
                OutlinedTextField(
                    value = inputWord,
                    onValueChange = { inputWord = it },
                    placeholder = {
                        Text(
                            text = "Enter a word, phrase, or sentence...",
                            fontSize = 12.sp,
                            color = GlassTheme.TextSecondary
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vocab_input_field"),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = GlassTheme.TextPrimary,
                        unfocusedTextColor = GlassTheme.TextPrimary,
                        focusedBorderColor = GlassTheme.AccentPurple.copy(alpha = 0.8f),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                        focusedContainerColor = Color.White.copy(alpha = 0.05f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.03f)
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    singleLine = true
                )

                // Recommendation chips/suggestions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Try:",
                        fontSize = 10.sp,
                        color = GlassTheme.TextSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                    mockExamples.forEach { tag ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .clickable { inputWord = tag }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = tag,
                                fontSize = 10.sp,
                                color = GlassTheme.TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Call Action Button
                Button(
                    onClick = {
                        coroutineScope.launch {
                            state.generateWordDetails(inputWord)
                        }
                    },
                    enabled = !state.isGeneratingVocab.value,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("vocab_generate_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GlassTheme.AccentPurple,
                        contentColor = Color.White
                    )
                ) {
                    if (state.isGeneratingVocab.value) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Querying Gemini API...", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(imageVector = Icons.Default.Search, contentDescription = "Query", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Analyze & Upgrade Band", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Error message
                if (state.labErrorMessage.value.isNotEmpty()) {
                    Text(
                        text = state.labErrorMessage.value,
                        fontSize = 11.sp,
                        color = GlassTheme.CoralAccent,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Output Result Section
        AnimatedVisibility(
            visible = state.currentLabResult.value != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            val result = state.currentLabResult.value
            if (result != null) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    
                    // Shared definition Card
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = result.word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() },
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Black,
                                        color = GlassTheme.TextPrimary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(GlassTheme.AccentPurple.copy(alpha = 0.15f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = result.band9.partOfSpeech.lowercase(Locale.getDefault()),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = GlassTheme.TextPrimary
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Meaning: " + result.band9.meaning,
                                    fontSize = 11.sp,
                                    color = GlassTheme.TextSecondary
                                )
                            }
                            
                            // Save Launcher
                            IconButton(
                                onClick = { saveDialogOpened = true },
                                modifier = Modifier
                                    .background(GlassTheme.AccentPurple.copy(alpha = 0.1f), CircleShape)
                                    .border(1.dp, GlassTheme.AccentPurple.copy(alpha = 0.3f), CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FavoriteBorder,
                                    contentDescription = "Save word icon",
                                    tint = GlassTheme.AccentPurple,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Band Comparison Cards
                    val bands = listOf(
                        Triple("Band 6", result.band6, GlassTheme.TextSecondary),
                        Triple("Band 7", result.band7, GlassTheme.SoftLavender),
                        Triple("Band 8", result.band8, GlassTheme.AccentPurple),
                        Triple("Band 9", result.band9, GlassTheme.CoralAccent)
                    )

                    bands.forEach { (bandLabel, details, colorAccent) ->
                        GlassCard(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = bandLabel,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = colorAccent
                                    )
                                    Text(
                                        text = details.partOfSpeech,
                                        fontSize = 9.sp,
                                        color = GlassTheme.TextSecondary
                                    )
                                }

                                Text(
                                    text = details.synonym,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GlassTheme.TextPrimary
                                )

                                Text(
                                    text = "Meaning: " + details.meaning,
                                    fontSize = 10.sp,
                                    color = GlassTheme.TextSecondary
                                )

                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "IELTS Study Drill:",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GlassTheme.TextPrimary
                                )
                                Text(
                                    text = "“" + details.exampleSentence + "”",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = GlassTheme.TextPrimary
                                )
                            }
                        }
                    }

                    // Collocations Module
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Collocations",
                                    tint = GlassTheme.AccentPurple,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "IELTS Recommended Collocations",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GlassTheme.TextPrimary
                                )
                            }
                            
                            val collocationsCombined = result.band9.collocations + result.band8.collocations
                            val uniqueCollocations = collocationsCombined.distinct().take(4)
                            uniqueCollocations.forEach { collocation ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .background(GlassTheme.AccentPurple, CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = collocation,
                                        fontSize = 11.sp,
                                        color = GlassTheme.TextPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    // Dynamic Custom AI Sentences generated (Feature 3)
                    AnimatedVisibility(
                        visible = state.currentLabSentences.value != null,
                        enter = fadeIn() + expandVertically()
                    ) {
                        val sentences = state.currentLabSentences.value
                        if (sentences != null) {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = "Sentence",
                                            tint = GlassTheme.CoralAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Sentence Structuring Generator",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = GlassTheme.TextPrimary
                                        )
                                    }

                                    listOf(
                                        Pair("Band 6 Quality Match", sentences.band6),
                                        Pair("Band 7 Connector Blend", sentences.band7),
                                        Pair("Band 8 Grammar Sophistry", sentences.band8),
                                        Pair("Band 9 Master Rhetoric", sentences.band9)
                                    ).forEach { (label, sentence) ->
                                        Divider(color = Color.White.copy(alpha = 0.08f))
                                        Column(modifier = Modifier.padding(vertical = 2.dp)) {
                                            Text(
                                                text = label,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = GlassTheme.TextSecondary
                                            )
                                            Text(
                                                text = sentence,
                                                fontSize = 11.sp,
                                                color = GlassTheme.TextPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Fallback info card when no word has been generated yet
        if (state.currentLabResult.value == null && !state.isGeneratingVocab.value) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Instructional",
                        tint = GlassTheme.AccentPurple.copy(alpha = 0.5f),
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Awaiting Vocabulary Query",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = GlassTheme.TextPrimary
                    )
                    Text(
                        text = "Enter any phrase, essay word or argument sentence, then witness high-level IELTS rephrasing transformations powered by Gemini API.",
                        fontSize = 10.sp,
                        color = GlassTheme.TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
        }
    }

    // Saving Dialog popup
    if (saveDialogOpened) {
        val details = state.currentLabResult.value
        if (details != null) {
            Dialog(onDismissRequest = { saveDialogOpened = false }) {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    cornerRadius = 28.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "Save Vocabulary Word",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = GlassTheme.TextPrimary
                        )

                        Text(
                            text = "Which band upgrade under '${details.word}' would you like to save?",
                            fontSize = 11.sp,
                            color = GlassTheme.TextSecondary
                        )

                        // Option Selectors
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("Band 7", "Band 8", "Band 9").forEach { band ->
                                val selected = selectedSaveBand == band
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) GlassTheme.AccentPurple else Color.White.copy(alpha = 0.1f))
                                        .border(1.dp, if (selected) GlassTheme.AccentPurple else Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                                        .clickable { selectedSaveBand = band }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = band, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }

                        Text(
                            text = "Associate with IELTS Skill",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = GlassTheme.TextPrimary
                        )

                        // Skill tabs selector
                        val skills = listOf("Reading", "Listening", "Speaking", "Writing Task 1", "Writing Task 2")
                        Column {
                            skills.chunked(3).forEach { rowItems ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    rowItems.forEach { skill ->
                                        val selected = selectedSaveSkill == skill
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (selected) GlassTheme.AccentPurple.copy(alpha = 0.3f) else Color.White.copy(alpha = 0.05f))
                                            .border(1.dp, if (selected) GlassTheme.AccentPurple else Color.White.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
                                            .clickable { selectedSaveSkill = skill }
                                            .padding(vertical = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(text = skill, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = GlassTheme.TextPrimary)
                                        }
                                    }
                                    if (rowItems.size < 3) {
                                        Spacer(modifier = Modifier.weight((3 - rowItems.size).toFloat()))
                                    }
                                }
                            }
                        }

                        Divider(color = Color.White.copy(alpha = 0.1f))

                        // Trigger buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TextButton(
                                onClick = { saveDialogOpened = false },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Cancel", color = GlassTheme.TextSecondary, fontSize = 12.sp)
                            }
                            
                            val activeDetail = when (selectedSaveBand) {
                                "Band 7" -> details.band7
                                "Band 8" -> details.band8
                                else -> details.band9
                            }

                            Button(
                                onClick = {
                                    coroutineScope.launch {
                                        state.saveVocabularyWord(
                                            word = details.word,
                                            synonym = activeDetail.synonym,
                                            meaning = activeDetail.meaning,
                                            skill = selectedSaveSkill
                                        )
                                        saveDialogOpened = false
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = GlassTheme.AccentPurple)
                            ) {
                                Text("Save Now", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}


// ==========================================
// 2. CURATED SPECIALLY INDEXED SKILL TABS LAYOUT (FEATURE 2)
// ==========================================

@Composable
fun SkillSpecificVocabularyLayout(state: IeltsState) {
    val coroutineScope = rememberCoroutineScope()
    var selectedSkillTab by remember { mutableStateOf("Reading") }

    val skillTabs = listOf("Reading", "Listening", "Speaking", "Writing Task 1", "Writing Task 2")

    // Curated high-yield dictionary libraries
    val curatedLibrary = mapOf(
        "Reading" to listOf(
            Triple("verify", "validate", "prove accuracy, demonstrate truth directly through evidence analysis"),
            Triple("understand", "comprehend", "grasp the mental meaning or obtain full diagnostic clarity"),
            Triple("disagree", "refute", "prove statements or essay opinions to be false or incorrect"),
            Triple("diverse", "heterogeneous", "consisting of elements that are highly distinct, varied or unlike")
        ),
        "Listening" to listOf(
            Triple("hear", "discern", "recognize context or perceive auditory content clearly with focus"),
            Triple("distract", "divert", "turn user attention aside from the core auditory query paths"),
            Triple("predict", "anticipate", "foresee probabilities and estimate upcoming sentence elements"),
            Triple("difficult", "arduous", "involving strenuous effort; tiring and demanding")
        ),
        "Speaking" to listOf(
            Triple("relax", "unwind", "release mental tension, pause structural pressure and rest"),
            Triple("think", "ponder", "meditate or weigh options in deliberate conversational speech"),
            Triple("like", "relish", "enjoy greatly, show substantial enthusiasm or prefer heavily"),
            Triple("boring", "monotonous", "lacking variety or interest; repetitious and tedious")
        ),
        "Writing Task 1" to listOf(
            Triple("rise", "escalate", "increase rapidly, ascend or climb higher on standard data curves"),
            Triple("decrease", "plummet", "fall or drop straight down at very high speed"),
            Triple("change", "fluctuate", "rise and fall irregularly in number, rate, or amount"),
            Triple("show", "illustrate", "serve as a visual explanation or clear descriptive presentation")
        ),
        "Writing Task 2" to listOf(
            Triple("agree", "concur", "hold same structural opinion or agree academically"),
            Triple("cause", "catalyst", "an event or person that precipitates an inevitable developmental change"),
            Triple("solve", "alleviate", "make problems less severe, or resolve difficulties neatly"),
            Triple("harmful", "detrimental", "tending to cause harm, injury, or disadvantageous outcomes")
        )
    )

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        
        // Skill Selector Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            skillTabs.forEach { skill ->
                val active = selectedSkillTab == skill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) GlassTheme.AccentPurple.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.05f))
                        .border(1.dp, if (active) GlassTheme.AccentPurple else Color.White.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                        .clickable { selectedSkillTab = skill }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = skill,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) Color.White else GlassTheme.TextSecondary
                    )
                }
            }
        }

        Text(
            text = "Curated High-Yield $selectedSkillTab Upgrades",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = GlassTheme.TextPrimary
        )

        // Render Cards
        val vocabList = curatedLibrary[selectedSkillTab] ?: emptyList()
        vocabList.forEach { (word, synonym, meaning) ->
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = word,
                                fontSize = 12.sp,
                                color = GlassTheme.TextSecondary,
                                style = androidx.compose.ui.text.TextStyle(
                                    textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough
                                )
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Upgrade icon indicator",
                                tint = GlassTheme.AccentPurple,
                                modifier = Modifier.size(10.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = synonym,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = GlassTheme.TextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = meaning,
                            fontSize = 10.sp,
                            color = GlassTheme.TextSecondary
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        // Quick Load tool
                        IconButton(
                            onClick = {
                                coroutineScope.launch {
                                    state.generateWordDetails(synonym)
                                }
                            },
                            modifier = Modifier.size(32.dp).background(Color.White.copy(alpha = 0.05f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search details",
                                tint = GlassTheme.TextPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                        }

                        // Immediate save
                        IconButton(
                            onClick = {
                                coroutineScope.launch {
                                    state.saveVocabularyWord(
                                        word = word,
                                        synonym = synonym,
                                        meaning = meaning,
                                        skill = selectedSkillTab
                                    )
                                }
                            },
                            modifier = Modifier.size(32.dp).background(GlassTheme.AccentPurple.copy(alpha = 0.1f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Save directly",
                                tint = GlassTheme.AccentPurple,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}


// ==========================================
// 3. SAVED VOCABULARY LIST LAYOUT (FEATURE 4)
// ==========================================

@Composable
fun SavedVocabularyDatabaseLayout(state: IeltsState) {
    val coroutineScope = rememberCoroutineScope()

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        
        // Synced Information Banner
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Saved Vocabulary Items (${state.savedVocabularyList.size})",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = GlassTheme.TextPrimary
            )
            
            Text(
                text = if (state.isLoggedIn.value) "CLOUD: synced vocabulary_saved" else "SANDBOX: local only",
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = if (state.isLoggedIn.value) GlassTheme.TextSecondary else GlassTheme.CoralAccent
            )
        }

        if (state.savedVocabularyList.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.List,
                        contentDescription = "Empty list",
                        tint = GlassTheme.TextSecondary.copy(alpha = 0.4f),
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No Vocabulary Words Saved Only",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = GlassTheme.TextPrimary
                    )
                    Text(
                        text = "Any word saved in Synonym generator or directly on libraries will persist permanently here.",
                        fontSize = 10.sp,
                        color = GlassTheme.TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            state.savedVocabularyList.forEach { vocab ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = vocab.word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() },
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black,
                                    color = GlassTheme.TextPrimary
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "To",
                                    tint = GlassTheme.AccentPurple,
                                    modifier = Modifier.size(10.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = vocab.synonym,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black,
                                    color = GlassTheme.SoftLavender
                                )
                            }

                            // Delete Action
                            IconButton(
                                onClick = {
                                    coroutineScope.launch {
                                        state.deleteVocabularyWord(vocab.id)
                                    }
                                },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Remove item",
                                    tint = GlassTheme.CoralAccent.copy(alpha = 0.8f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Text(
                            text = vocab.meaning,
                            fontSize = 10.sp,
                            color = GlassTheme.TextSecondary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(GlassTheme.AccentPurple.copy(alpha = 0.12f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = vocab.skill,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GlassTheme.TextPrimary
                                )
                            }

                            Text(
                                text = "Saved: " + vocab.createdAt,
                                fontSize = 8.sp,
                                color = GlassTheme.TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}


// ==========================================
// CENTRAL AI COACH SCORES INSIGHTS VIEW
// ==========================================

@Composable
fun AiScoresInsightsView(
    state: IeltsState,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        
        // Coach Profile Header
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(GlassTheme.AccentPurple, GlassTheme.CoralAccent)
                            ),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Face,
                        contentDescription = "Coach avatar",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "IELTS AI Coach Analysis",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = GlassTheme.TextPrimary
                    )
                    Text(
                        text = "Direct neural trend insights extracted from score record history.",
                        fontSize = 10.sp,
                        color = GlassTheme.TextSecondary
                    )
                }
            }
        }

        // Metrics Quick Recap Card (calculated dynamically inside state)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val bestSkill = state.getBestSkill()
            val weakestSkill = state.getWeakestSkill()

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White.copy(alpha = 0.05f))
                    .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(24.dp))
                    .padding(16.dp)
            ) {
                Column {
                    Text(text = "PEAK COGNITION", fontSize = 8.sp, color = GlassTheme.TextSecondary, fontWeight = FontWeight.Bold)
                    Text(text = bestSkill.first, fontSize = 13.sp, fontWeight = FontWeight.Black, color = GlassTheme.SoftLavender)
                    Text(text = "Average: ${bestSkill.second}", fontSize = 10.sp, color = GlassTheme.TextSecondary)
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White.copy(alpha = 0.05f))
                    .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(24.dp))
                    .padding(16.dp)
            ) {
                Column {
                    Text(text = "CRUCIAL FOCUS", fontSize = 8.sp, color = GlassTheme.TextSecondary, fontWeight = FontWeight.Bold)
                    Text(text = weakestSkill.first, fontSize = 13.sp, fontWeight = FontWeight.Black, color = GlassTheme.CoralAccent)
                    Text(text = "Average: ${weakestSkill.second}", fontSize = 10.sp, color = GlassTheme.TextSecondary)
                }
            }
        }

        // Action Trigger Card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "AIP (AI Coach Insights Protocol)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = GlassTheme.TextPrimary
                )
                Text(
                    text = "The neural engine reads through all standard mock diagnostic entries (${state.historyLog.size} logs available) to identify patterns, evaluate preparation intervals, and pinpoint score fluctuations.",
                    fontSize = 11.sp,
                    color = GlassTheme.TextSecondary
                )

                Button(
                    onClick = {
                        coroutineScope.launch {
                            state.runAiHistoryInsights()
                        }
                    },
                    enabled = !state.isAnalyzingInsights.value,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("run_analytics_insights_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GlassTheme.AccentPurple,
                        contentColor = Color.White
                    )
                ) {
                    if (state.isAnalyzingInsights.value) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Reading Score Sheets...", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = "Run", modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Generate Live Progress Insights", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (state.insightsErrorMessage.value.isNotEmpty()) {
                    Text(
                        text = state.insightsErrorMessage.value,
                        fontSize = 10.sp,
                        color = GlassTheme.CoralAccent,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Live analytical insight cards
        state.aiInsightsList.forEachIndexed { idx, insight ->
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(18.dp)
                            .background(
                                color = if (idx == 0) GlassTheme.SoftLavender.copy(alpha = 0.2f)
                                else if (idx == 1) GlassTheme.CoralAccent.copy(alpha = 0.2f)
                                else GlassTheme.AccentPurple.copy(alpha = 0.2f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(
                                    color = if (idx == 0) GlassTheme.SoftLavender
                                    else if (idx == 1) GlassTheme.CoralAccent
                                    else GlassTheme.AccentPurple,
                                    shape = CircleShape
                                )
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = insight,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        color = GlassTheme.TextPrimary,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}
