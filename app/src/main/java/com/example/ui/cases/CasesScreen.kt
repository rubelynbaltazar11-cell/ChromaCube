package com.example.ui.cases

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AlgProgressEntity
import com.example.data.preferences.TimerSettings
import com.example.domain.AlgCategory
import com.example.domain.AlgStatus
import com.example.domain.AlgorithmCatalog
import com.example.domain.F2lSlot
import com.example.ui.components.RgbText
import com.example.ui.components.rgbBorder
import com.example.ui.lab.AlgQuizDialog
import com.example.ui.lab.AlgorithmsHub
import com.example.ui.lab.RecognitionGuideDialog
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.RgbScope

@Composable
fun CasesScreen(
    settings: TimerSettings,
    algProgress: Map<String, AlgProgressEntity>,
    rgbPhase: Float,
    onSetAlgStatus: (String, AlgStatus) -> Unit,
    onRecordAlgPractice: (String, Long) -> Unit,
    onOpenScanner: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedCategory by rememberSaveable { mutableStateOf<AlgCategory?>(null) }
    var showRecognitionGuide by remember { mutableStateOf(false) }
    var guideCategory by remember { mutableStateOf(AlgCategory.OLL) }
    var showMixedQuiz by remember { mutableStateOf(false) }

    selectedCategory?.let { BackHandler { selectedCategory = null } }
    if (showRecognitionGuide) {
        BackHandler { showRecognitionGuide = false }
    }
    if (showMixedQuiz) {
        BackHandler { showMixedQuiz = false }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
        ) {
            Spacer(Modifier.height(10.dp))

            val currentCategory = selectedCategory
            if (currentCategory == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        RgbText(
                            text = "CFOP Case Library",
                            preset = settings.rgbPreset,
                            phase = rgbPhase,
                            enabled = settings.rgbScope != RgbScope.TIMER_ONLY,
                            style = MaterialTheme.typography.headlineMedium,
                        )
                        Text(
                            text = "Dedicated OLL, PLL & F2L menus — clean & focused",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenScanner,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("cases_open_scanner_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Scan 3D")
                    }
                }

                Spacer(Modifier.height(14.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    item {
                        CaseCategoryMenuCard(
                            title = "OLL • 57 Cases",
                            subtitle = "Orient all 57 Last Layer yellow shapes (Sune, T, U, Pi, L, H, Dots, Shapes)",
                            category = AlgCategory.OLL,
                            accentColor = NeonAmber,
                            icon = Icons.Default.GridView,
                            algProgress = algProgress,
                            settings = settings,
                            rgbPhase = rgbPhase,
                            onClick = { selectedCategory = AlgCategory.OLL },
                            modifier = Modifier.testTag("cases_menu_oll"),
                        )
                    }
                    item {
                        CaseCategoryMenuCard(
                            title = "PLL • 21 Cases",
                            subtitle = "Permute Last Layer edges & corners (Ua/Ub, T, Jb, Y, G-perms, V, E, N)",
                            category = AlgCategory.PLL,
                            accentColor = NeonCyan,
                            icon = Icons.Default.SwapHoriz,
                            algProgress = algProgress,
                            settings = settings,
                            rgbPhase = rgbPhase,
                            onClick = { selectedCategory = AlgCategory.PLL },
                            modifier = Modifier.testTag("cases_menu_pll"),
                        )
                    }
                    item {
                        CaseCategoryMenuCard(
                            title = "F2L • 41 Cases (4 Slots)",
                            subtitle = "All 41 intuitive & advanced F2L pairs with FR, FL, BR, BL slot algorithms",
                            category = AlgCategory.F2L,
                            accentColor = NeonLime,
                            icon = Icons.Default.Layers,
                            algProgress = algProgress,
                            settings = settings,
                            rgbPhase = rgbPhase,
                            onClick = { selectedCategory = AlgCategory.F2L },
                            modifier = Modifier.testTag("cases_menu_f2l"),
                        )
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    guideCategory = AlgCategory.OLL
                                    showRecognitionGuide = true
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("cases_recognition_guide_button"),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Recognition")
                            }
                            Button(
                                onClick = { showMixedQuiz = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("cases_mixed_quiz_button"),
                            ) {
                                Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Last Layer Quiz")
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(
                        onClick = { selectedCategory = null },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("cases_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Cases Menu",
                        )
                    }
                    RgbText(
                        text = "${currentCategory.label} Case Menu",
                        preset = settings.rgbPreset,
                        phase = rgbPhase,
                        enabled = settings.rgbScope != RgbScope.TIMER_ONLY,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(Modifier.height(6.dp))

                AlgorithmsHub(
                    settings = settings,
                    algProgress = algProgress,
                    rgbPhase = rgbPhase,
                    onSetAlgStatus = onSetAlgStatus,
                    onRecordAlgPractice = onRecordAlgPractice,
                    onOpenRecognitionGuide = { cat ->
                        guideCategory = cat
                        showRecognitionGuide = true
                    },
                    initialCategory = currentCategory,
                    lockedCategory = true,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    if (showRecognitionGuide) {
        RecognitionGuideDialog(
            initialCategory = guideCategory,
            settings = settings,
            rgbPhase = rgbPhase,
            onDismiss = { showRecognitionGuide = false },
        )
    }

    if (showMixedQuiz) {
        val pool = remember { AlgorithmCatalog.all.filter { it.category != AlgCategory.F2L } }
        AlgQuizDialog(
            pool = pool,
            category = AlgCategory.OLL,
            initialSlot = F2lSlot.FRONT_RIGHT,
            settings = settings,
            rgbPhase = rgbPhase,
            onCorrect = { algId -> onRecordAlgPractice(algId, 0L) },
            onDismiss = { showMixedQuiz = false },
        )
    }
}

@Composable
private fun CaseCategoryMenuCard(
    title: String,
    subtitle: String,
    category: AlgCategory,
    accentColor: Color,
    icon: ImageVector,
    algProgress: Map<String, AlgProgressEntity>,
    settings: TimerSettings,
    rgbPhase: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val total = remember(category) { AlgorithmCatalog.all.count { it.category == category } }
    val mastered = remember(category, algProgress) {
        AlgorithmCatalog.all.count { it.category == category && algProgress[it.id]?.status == AlgStatus.MASTERED.name }
    }
    val frac = if (total > 0) mastered.toFloat() / total.toFloat() else 0f

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .rgbBorder(settings.rgbPreset, rgbPhase, RoundedCornerShape(20.dp), 1.2.dp)
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accentColor.copy(alpha = 0.16f))
                        .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Open $title",
                    tint = accentColor,
                )
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Mastered $mastered / $total",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "${(frac * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                )
            }
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { frac },
                color = accentColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
            )
        }
    }
}
