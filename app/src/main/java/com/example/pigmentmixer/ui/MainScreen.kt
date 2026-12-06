package com.example.pigmentmixer.ui

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.pigmentmixer.data.RalPalettePickerDialog
import com.example.pigmentmixer.engine.MixResult
import com.example.pigmentmixer.engine.Pigment
import com.example.pigmentmixer.viewmodel.PigmentViewModel
import com.example.pigmentmixer.viewmodel.ScanMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: PigmentViewModel) {
    val state by viewModel.uiState.collectAsState()
    var showAbout by rememberSaveable { mutableStateOf(false) }

    // Выбор цвета из фото в галерее: для какого шага выбираем и загруженное фото
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var photoMode by remember { mutableStateOf<ScanMode?>(null) }
    var photoBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) {
            photoMode = null
        } else {
            scope.launch {
                val bitmap = withContext(Dispatchers.IO) { loadBitmapForSampling(context, uri) }
                if (bitmap == null) {
                    photoMode = null
                    Toast.makeText(context, "Не удалось открыть фото", Toast.LENGTH_SHORT).show()
                } else {
                    photoBitmap = bitmap
                }
            }
        }
    }
    val pickPhotoFor: (ScanMode) -> Unit = { mode ->
        photoMode = mode
        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    if (state.scanMode != ScanMode.NONE) {
        Box(modifier = Modifier.fillMaxSize()) {
            ColorScannerScreen(
                onColorCaptured = { rgb -> viewModel.onColorCapturedFromCamera(rgb) }
            )
            TextButton(
                onClick = { viewModel.cancelScanning() },
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 48.dp, end = 16.dp)
            ) {
                Text("Закрыть", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
        return
    }

    if (showAbout) {
        AboutScreen(onBack = { showAbout = false })
        return
    }

    if (state.pendingPigmentRgb != null) {
        var pigmentName by remember { mutableStateOf("") }
        val rgb = state.pendingPigmentRgb!!

        AlertDialog(
            onDismissRequest = { viewModel.cancelScanning() },
            title = { Text("Новый пигмент") },
            text = {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(Color(rgb.first, rgb.second, rgb.third), CircleShape)
                                .border(1.dp, Color.Gray, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("RGB: ${rgb.first}, ${rgb.second}, ${rgb.third}")
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = pigmentName,
                        onValueChange = { pigmentName = it },
                        label = { Text("Название (напр. Синий PB15:3)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.confirmAddPigment(pigmentName) }) {
                    Text("Добавить")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelScanning() }) {
                    Text("Отмена")
                }
            }
        )
    }

    val activePhoto = photoBitmap
    val activePhotoMode = photoMode
    if (activePhoto != null && activePhotoMode != null) {
        PhotoColorPickerDialog(
            bitmap = activePhoto,
            title = if (activePhotoMode == ScanMode.ADD_PIGMENT) "Цвет пигмента с фото" else "Целевой цвет с фото",
            onUse = { rgb ->
                viewModel.onColorPickedFromPhoto(activePhotoMode, rgb)
                photoBitmap = null
                photoMode = null
            },
            onDismiss = {
                photoBitmap = null
                photoMode = null
            }
        )
    }

    if (state.showRalDialog) {
        RalPalettePickerDialog(
            onDismiss = { viewModel.toggleRalDialog(false) },
            onColorSelected = { ral ->
                viewModel.setTargetFromRal(ral.code, ral.nameRu, ral.toTriple())
            }
        )
    }

    if (state.showSuggestDialog && state.targetRgb != null) {
        RalSuggestionDialog(
            targetRgb = state.targetRgb!!,
            targetLabel = state.targetLabel,
            maxPigments = state.suggestMaxPigments,
            suggestions = state.suggestions,
            isLoading = state.isSuggesting,
            onMaxChange = { viewModel.setSuggestMax(it) },
            onApply = { viewModel.applySuggestion(it) },
            onDismiss = { viewModel.closeSuggestions() }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Подбор цвета", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = { showAbout = true }) {
                        Icon(Icons.Default.Info, contentDescription = "О приложении")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "1. Базовые пигменты (${state.pigments.size}/10)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (state.pigments.size < 10) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = { viewModel.startScanning(ScanMode.ADD_PIGMENT) },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Скан", maxLines = 1, softWrap = false)
                                }
                                FilledTonalButton(
                                    onClick = { pickPhotoFor(ScanMode.ADD_PIGMENT) },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                                ) {
                                    Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Из фото", maxLines = 1, softWrap = false)
                                }
                            }
                        }

                        if (state.pigments.isEmpty()) {
                            Text(
                                text = "Отсканируйте или загрузите из фото до 10 пробников водных дисперсий",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                }
            }

            items(state.pigments, key = { it.id }) { pigment ->
                PigmentItemCard(
                    pigment = pigment,
                    onStrengthChange = { viewModel.updatePigmentStrength(pigment.id, it) },
                    onDelete = { viewModel.removePigment(pigment.id) }
                )
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "2. Целевой цвет",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val targetColor = state.targetRgb?.let {
                                Color(it.first, it.second, it.third)
                            } ?: Color.LightGray

                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(targetColor, RoundedCornerShape(8.dp))
                                    .border(1.dp, Color.Gray, RoundedCornerShape(8.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = state.targetLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.startScanning(ScanMode.SET_TARGET) },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                            ) {
                                Text("Сканировать", maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(
                                onClick = { pickPhotoFor(ScanMode.SET_TARGET) },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                            ) {
                                Text("Из фото", maxLines = 1, softWrap = false)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { viewModel.toggleRalDialog(true) },
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                        ) {
                            Text("Каталог RAL", maxLines = 1, softWrap = false)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        FilledTonalButton(
                            onClick = { viewModel.openSuggestions() },
                            enabled = state.targetRgb != null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Подобрать пигменты из RAL")
                        }
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "3. Расчет рецептуры",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = state.totalWeightText,
                            onValueChange = { viewModel.updateTotalWeight(it) },
                            label = { Text("Общий вес замеса (грамм)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { viewModel.calculateRecipe() },

                            enabled = state.pigments.isNotEmpty() && state.targetRgb != null,
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Text("Рассчитать колер", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            state.mixResult?.let { result ->
                item {
                    ResultCard(
                        targetRgb = state.targetRgb!!,
                        result = result
                    )
                }
            }
        }
    }
}
@Composable
fun PigmentItemCard(
    pigment: Pigment,
    onStrengthChange: (Double) -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                    .size(32.dp)
                    .background(Color(pigment.r, pigment.g, pigment.b), CircleShape)
                    .border(1.dp, Color.Gray, CircleShape)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(pigment.name, fontWeight = FontWeight.Bold)
                    Text(
                        "RGB: ${pigment.r}, ${pigment.g}, ${pigment.b}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Удалить")
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Сила: ${((pigment.strength * 10).roundToInt() / 10.0)}",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.width(72.dp)
                )
                Slider(
                    value = pigment.strength.toFloat(),
                    onValueChange = { onStrengthChange(it.toDouble()) },
                    valueRange = 0.1f..2.0f,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
@Composable
fun ResultCard(
    targetRgb: Triple<Int, Int, Int>,
    result: MixResult
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Итоговая рецептура",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .background(
                            Color(targetRgb.first, targetRgb.second, targetRgb.third),
                            RoundedCornerShape(8.dp)
                        )
                        .border(1.dp, Color.Gray, RoundedCornerShape(8.dp))
                    )
                    Text("Целевой", style = MaterialTheme.typography.bodySmall)
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val pred = result.predictedRgb
                    Box(
                        modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .background(
                            Color(pred.first, pred.second, pred.third),
                            RoundedCornerShape(8.dp)
                        )
                        .border(1.dp, Color.Gray, RoundedCornerShape(8.dp))
                    )
                    Text("Расчетный", style = MaterialTheme.typography.bodySmall)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            val accuracyColor = when {
                result.deltaE <= 1.5 -> Color(0xFF2E7D32)
                result.deltaE <= 3.0 -> Color(0xFFEF6C00)
                else -> Color(0xFFC62828)
            }
            Text(
                text = "Точность совпадения: ΔE2000 = ${result.deltaE}",
                color = accuracyColor,
                fontWeight = FontWeight.Bold
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
            result.recipe.forEach { item ->
                Row(
                    modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                        .size(16.dp)
                        .background(
                            Color(item.pigment.r, item.pigment.g, item.pigment.b),
                            CircleShape
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = item.pigment.name,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "${item.percentage}% (${item.weightGrams} г)",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}
