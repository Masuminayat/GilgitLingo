package com.gilgitlingo.app.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gilgitlingo.app.data.model.Word
import com.gilgitlingo.app.ui.theme.*
import com.gilgitlingo.app.utils.SoundManager
import com.gilgitlingo.app.viewmodel.CourseViewModel
import com.gilgitlingo.app.viewmodel.LessonNode
import com.gilgitlingo.app.viewmodel.LessonStep
import kotlinx.coroutines.delay

@Composable
fun LessonScreen(
    lessonNode: LessonNode,
    viewModel: CourseViewModel,
    onBackToPath: () -> Unit
) {
    var steps by remember { mutableStateOf<List<LessonStep>>(emptyList()) }
    var currentStepIndex by remember { mutableStateOf(0) }
    var isLessonComplete by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }

    // Choice / Listening state
    var selectedOptionIndex by remember { mutableStateOf<Int?>(null) }
    var isAnswerChecked by remember { mutableStateOf(false) }
    var isAnswerCorrect by remember { mutableStateOf(false) }

    // Matching state
    var selectedTileId by remember { mutableStateOf<String?>(null) }
    var matchedTileIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var wrongTileId by remember { mutableStateOf<String?>(null) }

    // Word Bank state
    var selectedWordBankChips by remember { mutableStateOf<List<String>>(emptyList()) }

    LaunchedEffect(lessonNode.id) {
        steps = viewModel.generateLessonSteps(lessonNode.category)
    }

    if (steps.isEmpty()) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

    LaunchedEffect(isLessonComplete) {
        if (isLessonComplete) {
            viewModel.completeLesson(lessonNode.id, pointsEarned = 50)
        }
    }

    if (isLessonComplete) {
        LessonCompleteCelebration(
            lessonNode = lessonNode,
            onContinue = {
                onBackToPath()
            }
        )
        return
    }

    val currentStep = steps[currentStepIndex]
    val progress = (currentStepIndex.toFloat()) / steps.size.toFloat()

    // Auto-pronounce audio when step loads
    LaunchedEffect(currentStepIndex) {
        selectedOptionIndex = null
        isAnswerChecked = false
        isAnswerCorrect = false
        selectedTileId = null
        wrongTileId = null
        selectedWordBankChips = emptyList()

        when (currentStep) {
            is LessonStep.IntroStep -> {
                delay(300)
                currentStep.word.burushaskiAudioFile?.let { viewModel.playAudio(it) }
            }
            is LessonStep.ChoiceStep -> {
                if (currentStep.isAudioQuestion) {
                    delay(300)
                    currentStep.word.burushaskiAudioFile?.let { viewModel.playAudio(it) }
                }
            }
            is LessonStep.WordBankStep -> {
                delay(300)
                currentStep.audioFileName?.let { viewModel.playPhraseAudio(it) }
            }
            else -> {}
        }
    }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { showExitDialog = true }) {
                    Icon(Icons.Default.Close, contentDescription = "Exit")
                }
                Spacer(modifier = Modifier.width(8.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .weight(1f)
                        .height(10.dp)
                        .clip(CircleShape),
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "${currentStepIndex + 1}/${steps.size}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        bottomBar = {
            // Action & Feedback Bottom Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = if (isAnswerChecked) {
                    if (isAnswerCorrect) Success.copy(alpha = 0.12f) else Error.copy(alpha = 0.12f)
                } else MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    if (isAnswerChecked) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(bottom = 12.dp)
                        ) {
                            Icon(
                                imageVector = if (isAnswerCorrect) Icons.Default.CheckCircle else Icons.Default.Cancel,
                                contentDescription = null,
                                tint = if (isAnswerCorrect) Success else Error,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = if (isAnswerCorrect) "Excellent! ✨" else "Incorrect",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isAnswerCorrect) Success else Error
                                )
                                if (!isAnswerCorrect) {
                                    val correctText = when (currentStep) {
                                        is LessonStep.ChoiceStep -> currentStep.options[currentStep.correctIndex]
                                        is LessonStep.WordBankStep -> currentStep.burushaskiTarget
                                        else -> ""
                                    }
                                    if (correctText.isNotBlank()) {
                                        Text(
                                            text = "Correct answer: $correctText",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Primary CTA Button
                    when (currentStep) {
                        is LessonStep.IntroStep -> {
                            Button(
                                onClick = {
                                    if (currentStepIndex + 1 < steps.size) {
                                        currentStepIndex++
                                    } else {
                                        isLessonComplete = true
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(52.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Text("Got It! Let's Practice", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                        is LessonStep.ChoiceStep -> {
                            Button(
                                onClick = {
                                    if (!isAnswerChecked) {
                                        val isCorrect = selectedOptionIndex == currentStep.correctIndex
                                        isAnswerCorrect = isCorrect
                                        isAnswerChecked = true
                                        if (isCorrect) {
                                            SoundManager.playCorrect()
                                            currentStep.word.burushaskiAudioFile?.let { viewModel.playAudio(it) }
                                        } else {
                                            SoundManager.playWrong()
                                        }
                                    } else {
                                        if (currentStepIndex + 1 < steps.size) {
                                            currentStepIndex++
                                        } else {
                                            isLessonComplete = true
                                        }
                                    }
                                },
                                enabled = selectedOptionIndex != null,
                                modifier = Modifier.fillMaxWidth().height(52.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isAnswerChecked) {
                                        if (isAnswerCorrect) Success else Error
                                    } else MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Text(
                                    text = if (!isAnswerChecked) "Check Answer" else "Continue",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        is LessonStep.MatchingStep -> {
                            val allMatched = matchedTileIds.size == (currentStep.pairs.size * 2)
                            Button(
                                onClick = {
                                    if (currentStepIndex + 1 < steps.size) {
                                        currentStepIndex++
                                    } else {
                                        isLessonComplete = true
                                    }
                                },
                                enabled = allMatched,
                                modifier = Modifier.fillMaxWidth().height(52.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Success)
                            ) {
                                Text(
                                    text = if (allMatched) "Awesome! Continue" else "Match all pairs to proceed",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        is LessonStep.WordBankStep -> {
                            Button(
                                onClick = {
                                    if (!isAnswerChecked) {
                                        val isCorrect = selectedWordBankChips == currentStep.correctSequence
                                        isAnswerCorrect = isCorrect
                                        isAnswerChecked = true
                                        if (isCorrect) {
                                            SoundManager.playCorrect()
                                            currentStep.audioFileName?.let { viewModel.playPhraseAudio(it) }
                                        } else {
                                            SoundManager.playWrong()
                                        }
                                    } else {
                                        if (currentStepIndex + 1 < steps.size) {
                                            currentStepIndex++
                                        } else {
                                            isLessonComplete = true
                                        }
                                    }
                                },
                                enabled = selectedWordBankChips.isNotEmpty(),
                                modifier = Modifier.fillMaxWidth().height(52.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isAnswerChecked) {
                                        if (isAnswerCorrect) Success else Error
                                    } else MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Text(
                                    text = if (!isAnswerChecked) "Check Sentence" else "Continue",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            when (currentStep) {
                is LessonStep.IntroStep -> {
                    IntroStepView(
                        step = currentStep,
                        onPlayAudio = { fileName -> viewModel.playAudio(fileName) }
                    )
                }
                is LessonStep.ChoiceStep -> {
                    ChoiceStepView(
                        step = currentStep,
                        selectedIndex = selectedOptionIndex,
                        isAnswerChecked = isAnswerChecked,
                        onSelect = { if (!isAnswerChecked) selectedOptionIndex = it },
                        onPlayAudio = { fileName -> viewModel.playAudio(fileName) }
                    )
                }
                is LessonStep.MatchingStep -> {
                    MatchingStepView(
                        step = currentStep,
                        selectedTileId = selectedTileId,
                        matchedTileIds = matchedTileIds,
                        wrongTileId = wrongTileId,
                        onTileClick = { tileId ->
                            if (matchedTileIds.contains(tileId)) return@MatchingStepView
                            if (selectedTileId == null) {
                                selectedTileId = tileId
                                wrongTileId = null
                            } else if (selectedTileId == tileId) {
                                selectedTileId = null
                            } else {
                                // Check if selected pair matches
                                val isMatch = currentStep.pairs.any { pair ->
                                    (pair.first == selectedTileId && pair.second == tileId) ||
                                    (pair.second == selectedTileId && pair.first == tileId)
                                }
                                if (isMatch) {
                                    SoundManager.playCorrect()
                                    matchedTileIds = matchedTileIds + setOf(selectedTileId!!, tileId)
                                    selectedTileId = null
                                    wrongTileId = null
                                } else {
                                    SoundManager.playWrong()
                                    wrongTileId = tileId
                                    selectedTileId = null
                                }
                            }
                        }
                    )
                }
                is LessonStep.WordBankStep -> {
                    WordBankStepView(
                        step = currentStep,
                        selectedChips = selectedWordBankChips,
                        onAddChip = { chip ->
                            if (!isAnswerChecked) selectedWordBankChips = selectedWordBankChips + chip
                        },
                        onRemoveChip = { idx ->
                            if (!isAnswerChecked) {
                                val mutable = selectedWordBankChips.toMutableList()
                                mutable.removeAt(idx)
                                selectedWordBankChips = mutable
                            }
                        },
                        onPlayAudio = { currentStep.audioFileName?.let { viewModel.playPhraseAudio(it) } }
                    )
                }
            }
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("Quit Lesson?") },
            text = { Text("Are you sure you want to exit? Your progress in this lesson won't be saved.") },
            confirmButton = {
                TextButton(onClick = {
                    showExitDialog = false
                    onBackToPath()
                }) {
                    Text("Quit", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                Button(onClick = { showExitDialog = false }) {
                    Text("Keep Learning")
                }
            }
        )
    }
}

// -------------------------------------------------------------
// STEP VIEWS
// -------------------------------------------------------------

@Composable
fun IntroStepView(
    step: LessonStep.IntroStep,
    onPlayAudio: (String) -> Unit
) {
    val word = step.word
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Tag badge
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.padding(bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(step.subtitle, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
        }

        // Card with illustration styling
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = word.burushaskiText,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )

                if (!word.notes.isNullOrBlank()) {
                    Text(
                        text = "• ${word.notes} •",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Big Audio Button
                if (!word.burushaskiAudioFile.isNullOrBlank()) {
                    FilledIconButton(
                        onClick = { onPlayAudio(word.burushaskiAudioFile) },
                        modifier = Modifier.size(64.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.secondary)
                    ) {
                        Icon(Icons.Default.VolumeUp, contentDescription = "Play Audio", tint = Color.White, modifier = Modifier.size(32.dp))
                    }
                    Text("Tap to hear native pronunciation", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
                }

                Spacer(modifier = Modifier.height(20.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(16.dp))

                // Meaning
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("English Meaning", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(word.english, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Urdu Meaning", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(word.urdu, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
fun ChoiceStepView(
    step: LessonStep.ChoiceStep,
    selectedIndex: Int?,
    isAnswerChecked: Boolean,
    onSelect: (Int) -> Unit,
    onPlayAudio: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = step.prompt,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // Target Word Display
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (!step.word.burushaskiAudioFile.isNullOrBlank()) {
                    IconButton(
                        onClick = { onPlayAudio(step.word.burushaskiAudioFile) },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondary)
                    ) {
                        Icon(Icons.Default.VolumeUp, contentDescription = "Play Audio", tint = Color.White)
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                }
                Column {
                    Text(
                        text = if (step.isAudioQuestion) "🎵 [Listen to Audio]" else step.word.burushaskiText,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (!step.word.notes.isNullOrBlank() && !step.isAudioQuestion) {
                        Text(
                            text = step.word.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Option Cards
        step.options.forEachIndexed { idx, optionText ->
            val isSelected = selectedIndex == idx
            val isCorrect = idx == step.correctIndex

            val cardColor = when {
                isAnswerChecked && isCorrect -> Success.copy(alpha = 0.15f)
                isAnswerChecked && isSelected && !isCorrect -> Error.copy(alpha = 0.15f)
                isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                else -> MaterialTheme.colorScheme.surface
            }

            val borderColor = when {
                isAnswerChecked && isCorrect -> Success
                isAnswerChecked && isSelected && !isCorrect -> Error
                isSelected -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.outlineVariant
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSelect(idx) },
                shape = RoundedCornerShape(16.dp),
                color = cardColor,
                border = BorderStroke(if (isSelected || isAnswerChecked) 2.dp else 1.dp, borderColor)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${idx + 1}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = optionText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun MatchingStepView(
    step: LessonStep.MatchingStep,
    selectedTileId: String?,
    matchedTileIds: Set<String>,
    wrongTileId: String?,
    onTileClick: (String) -> Unit
) {
    // Generate 8 tiles: 4 Burushaski words and 4 English words
    val allTiles = remember(step) {
        val burushaski = step.pairs.map { it.first }
        val english = step.pairs.map { it.second }
        (burushaski + english).shuffled()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Tap matching word pairs",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Match each Burushaski word with its English translation",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 20.dp)
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(allTiles) { tileText ->
                val isMatched = matchedTileIds.contains(tileText)
                val isSelected = selectedTileId == tileText
                val isWrong = wrongTileId == tileText

                val cardBg = when {
                    isMatched -> Success.copy(alpha = 0.12f)
                    isWrong -> Error.copy(alpha = 0.15f)
                    isSelected -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surface
                }

                val borderColor = when {
                    isMatched -> Success
                    isWrong -> Error
                    isSelected -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.outlineVariant
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(enabled = !isMatched) { onTileClick(tileText) },
                    shape = RoundedCornerShape(16.dp),
                    color = cardBg,
                    border = BorderStroke(if (isSelected || isMatched) 2.dp else 1.dp, borderColor)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tileText,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isMatched) Success else MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WordBankStepView(
    step: LessonStep.WordBankStep,
    selectedChips: List<String>,
    onAddChip: (String) -> Unit,
    onRemoveChip: (Int) -> Unit,
    onPlayAudio: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Translate this phrase into Burushaski:",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Target Phrase Banner
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onPlayAudio,
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondary)
                ) {
                    Icon(Icons.Default.VolumeUp, contentDescription = "Play Audio", tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = step.englishPrompt,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Answer Line Box (Where chosen chips land)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth().heightIn(min = 90.dp)
        ) {
            if (selectedChips.isEmpty()) {
                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    Text("Tap words below to build your sentence", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    selectedChips.forEachIndexed { idx, chip ->
                        SuggestionChip(
                            onClick = { onRemoveChip(idx) },
                            label = { Text(chip, fontWeight = FontWeight.Bold) },
                            colors = SuggestionChipDefaults.suggestionChipColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                labelColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))
        Text("Word Bank", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(12.dp))

        // Available Bank of Chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            step.wordChips.forEach { chip ->
                val countInSelected = selectedChips.count { it == chip }
                val countInBank = step.wordChips.count { it == chip }
                val isAvailable = countInSelected < countInBank

                FilterChip(
                    selected = false,
                    onClick = { if (isAvailable) onAddChip(chip) },
                    label = { Text(chip, fontWeight = FontWeight.SemiBold) },
                    enabled = isAvailable
                )
            }
        }
    }
}

// -------------------------------------------------------------
// CELEBRATION
// -------------------------------------------------------------

@Composable
fun LessonCompleteCelebration(
    lessonNode: LessonNode,
    onContinue: () -> Unit
) {
    LaunchedEffect(Unit) {
        SoundManager.playCelebration()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Trophy Orb
        Box(
            modifier = Modifier
                .size(110.dp)
                .clip(CircleShape)
                .background(PointsBadge.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Text("🏆", fontSize = 56.sp)
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Lesson Complete!",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = "You mastered \"${lessonNode.title}\"",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Rewards Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("⚡ XP Earned", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("+${lessonNode.xpReward}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = PointsBadge)
                }
            }

            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("🔥 Daily Streak", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("+1 Day", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = StreakFlame)
                }
            }
        }

        Spacer(modifier = Modifier.height(40.dp))

        Button(
            onClick = onContinue,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Text("Continue Learning Path", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}
