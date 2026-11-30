package com.example.ui.academy

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.preferences.TimerSettings
import com.example.domain.AcademyCatalog
import com.example.domain.AcademyCourse
import com.example.domain.AlgCategory
import com.example.ui.components.RgbText
import com.example.ui.components.rgbBorder
import com.example.ui.lab.CubeBattleArena
import com.example.ui.lab.FingertricksHub
import com.example.ui.lab.RecognitionGuideDialog
import com.example.ui.lab.TpsMetronomePanel
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.RgbScope

private enum class AcademyTab(val label: String) {
    COURSES("Cube Academy"),
    FINGERTRICKS("Fingertricks"),
    BATTLE("1v1 Battle"),
    METRONOME("TPS Trainer"),
}

@Composable
fun AcademyScreen(
    settings: TimerSettings,
    rgbPhase: Float,
    onToggleStepCompleted: (String) -> Unit,
    onOpenCasesTab: () -> Unit,
    onOpenScanner: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by rememberSaveable { mutableStateOf(AcademyTab.COURSES) }
    var activeCourseId by rememberSaveable { mutableStateOf<String?>(null) }
    var showRecognitionGuide by remember { mutableStateOf(false) }

    val activeCourse = remember(activeCourseId) {
        activeCourseId?.let { id -> AcademyCatalog.courses.firstOrNull { it.id == id } }
    }

    if (activeCourse != null && selectedTab == AcademyTab.COURSES) {
        BackHandler { activeCourseId = null }
    }
    if (showRecognitionGuide) {
        BackHandler { showRecognitionGuide = false }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
        ) {
            Spacer(Modifier.height(10.dp))

            if (activeCourse == null || selectedTab != AcademyTab.COURSES) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        RgbText(
                            text = "Cube Academy",
                            preset = settings.rgbPreset,
                            phase = rgbPhase,
                            enabled = settings.rgbScope != RgbScope.TIMER_ONLY,
                            style = MaterialTheme.typography.headlineMedium,
                        )
                        Text(
                            text = "WCA puzzles + Beginner, CFOP, Roux, ZB, ZZ & Petrus",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenScanner,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("academy_open_scanner_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Solve 3D")
                    }
                }

                Spacer(Modifier.height(8.dp))

                ScrollableTabRow(
                    selectedTabIndex = selectedTab.ordinal,
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                    edgePadding = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp)),
                ) {
                    AcademyTab.entries.forEach { tab ->
                        Tab(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            text = { Text(tab.label, fontWeight = FontWeight.SemiBold, maxLines = 1) },
                            modifier = Modifier.testTag("academy_tab_${tab.name.lowercase()}"),
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
            }

            when (selectedTab) {
                AcademyTab.COURSES -> {
                    if (activeCourse == null) {
                        AcademyCoursesOverview(
                            settings = settings,
                            rgbPhase = rgbPhase,
                            onSelectCourse = { course -> activeCourseId = course.id },
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        AcademyCourseLessonViewer(
                            course = activeCourse,
                            settings = settings,
                            rgbPhase = rgbPhase,
                            onBack = { activeCourseId = null },
                            onToggleStepCompleted = onToggleStepCompleted,
                            onOpenCasesTab = onOpenCasesTab,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                AcademyTab.FINGERTRICKS -> FingertricksHub(
                    settings = settings,
                    rgbPhase = rgbPhase,
                    onOpenRecognitionGuide = { showRecognitionGuide = true },
                    modifier = Modifier.weight(1f),
                )
                AcademyTab.BATTLE -> CubeBattleArena(
                    settings = settings,
                    rgbPhase = rgbPhase,
                    modifier = Modifier.weight(1f),
                )
                AcademyTab.METRONOME -> TpsMetronomePanel(
                    settings = settings,
                    rgbPhase = rgbPhase,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    if (showRecognitionGuide) {
        RecognitionGuideDialog(
            initialCategory = AlgCategory.F2L,
            settings = settings,
            rgbPhase = rgbPhase,
            onDismiss = { showRecognitionGuide = false },
        )
    }
}

@Composable
private fun AcademyCoursesOverview(
    settings: TimerSettings,
    rgbPhase: Float,
    onSelectCourse: (AcademyCourse) -> Unit,
    modifier: Modifier = Modifier,
) {
    val filters = remember { listOf("All", "WCA Puzzles", "3x3 Methods") }
    var selectedFilter by rememberSaveable { mutableStateOf("All") }

    val visibleCourses = remember(selectedFilter) {
        when (selectedFilter) {
            "WCA Puzzles" -> AcademyCatalog.courses.filter { it.categoryLabel != "3x3 Methods" }
            "3x3 Methods" -> AcademyCatalog.courses.filter {
                it.categoryLabel == "3x3 Methods" || it.id.contains("3x3")
            }
            else -> AcademyCatalog.courses
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            filters.forEach { label ->
                FilterChip(
                    selected = selectedFilter == label,
                    onClick = { selectedFilter = label },
                    label = { Text(label) },
                    modifier = Modifier.testTag("academy_filter_${label.lowercase().replace(" ", "_")}"),
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            items(visibleCourses, key = { it.id }) { course ->
                val doneCount = course.steps.count { it.id in settings.completedAcademySteps }
                val totalSteps = course.steps.size.coerceAtLeast(1)
                val progress = doneCount.toFloat() / totalSteps.toFloat()
                val badgeColor = when (course.categoryLabel) {
                    "3x3 Methods" -> NeonMagenta
                    "3x3 Track" -> NeonLime
                    "Big Cubes" -> NeonAmber
                    else -> NeonCyan
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .rgbBorder(settings.rgbPreset, rgbPhase, RoundedCornerShape(18.dp), 1.1.dp)
                        .clickable { onSelectCourse(course) }
                        .testTag("academy_${course.id}"),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = badgeColor.copy(alpha = 0.16f),
                                ) {
                                    Text(
                                        text = course.methodBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = badgeColor,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                                Text(
                                    text = course.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Open ${course.shortTitle}",
                                tint = badgeColor,
                            )
                        }

                        Spacer(Modifier.height(6.dp))

                        Text(
                            text = course.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${course.difficulty} • $doneCount/${course.steps.size} lessons",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "${(progress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeColor,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            color = badgeColor,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp)),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AcademyCourseLessonViewer(
    course: AcademyCourse,
    settings: TimerSettings,
    rgbPhase: Float,
    onBack: () -> Unit,
    onToggleStepCompleted: (String) -> Unit,
    onOpenCasesTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var stepIndex by rememberSaveable(course.id) { mutableIntStateOf(0) }
    val safeIndex = stepIndex.coerceIn(0, (course.steps.size - 1).coerceAtLeast(0))
    val step = course.steps[safeIndex]
    val isDone = step.id in settings.completedAcademySteps

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("academy_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to courses",
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                RgbText(
                    text = course.title,
                    preset = settings.rgbPreset,
                    phase = rgbPhase,
                    enabled = settings.rgbScope != RgbScope.TIMER_ONLY,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${course.methodBadge} • Step ${safeIndex + 1} of ${course.steps.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (course.id.contains("cfop") || course.id.contains("zb")) {
                TextButton(
                    onClick = onOpenCasesTab,
                    modifier = Modifier.testTag("academy_jump_cases_button"),
                ) {
                    Text("Cases")
                }
            }
        }

        // Step Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            course.steps.forEachIndexed { idx, s ->
                val done = s.id in settings.completedAcademySteps
                FilterChip(
                    selected = idx == safeIndex,
                    onClick = { stepIndex = idx },
                    leadingIcon = if (done) {
                        {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = NeonLime,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    } else null,
                    label = { Text("Step ${idx + 1}") },
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = step.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = step.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            AcademyStepDiagram(
                step = step,
                settings = settings,
                rgbPhase = rgbPhase,
            )

            if (step.keyAlgorithms.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Key Algorithms",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = NeonCyan,
                        )
                        step.keyAlgorithms.forEach { (name, alg) ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                    .padding(10.dp),
                            ) {
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = alg,
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                                    color = NeonCyan,
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = NeonAmber.copy(alpha = 0.10f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NeonAmber.copy(alpha = 0.35f), RoundedCornerShape(16.dp)),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Default.Visibility,
                        contentDescription = null,
                        tint = NeonAmber,
                        modifier = Modifier.size(18.dp),
                    )
                    Column {
                        Text(
                            text = "Recognition",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = NeonAmber,
                        )
                        Text(
                            text = step.recognitionCue,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = NeonLime.copy(alpha = 0.10f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NeonLime.copy(alpha = 0.35f), RoundedCornerShape(16.dp)),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Default.Lightbulb,
                        contentDescription = null,
                        tint = NeonLime,
                        modifier = Modifier.size(18.dp),
                    )
                    Column {
                        Text(
                            text = "Pro Tip",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = NeonLime,
                        )
                        Text(
                            text = step.proTip,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
        }

        // Footer Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = { if (safeIndex > 0) stepIndex = safeIndex - 1 },
                enabled = safeIndex > 0,
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Prev")
            }

            Button(
                onClick = { onToggleStepCompleted(step.id) },
                modifier = Modifier.testTag("academy_toggle_done_button"),
            ) {
                Icon(
                    imageVector = if (isDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(if (isDone) "Completed" else "Mark Done")
            }

            OutlinedButton(
                onClick = { if (safeIndex < course.steps.lastIndex) stepIndex = safeIndex + 1 },
                enabled = safeIndex < course.steps.lastIndex,
            ) {
                Text("Next")
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}
