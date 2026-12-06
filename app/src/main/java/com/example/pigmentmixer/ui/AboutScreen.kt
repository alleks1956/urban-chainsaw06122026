package com.example.pigmentmixer.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.pigmentmixer.data.RalColorCatalog

/** Превращает текст с выделением **жирным** в AnnotatedString. */
private fun styled(raw: String): AnnotatedString = buildAnnotatedString {
    val parts = raw.split("**")
    parts.forEachIndexed { index, part ->
        if (index % 2 == 1) {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(part) }
        } else {
            append(part)
        }
    }
}

private val deltaRows = listOf(
    "меньше 1" to "разницы не видно",
    "1–2" to "заметна только опытному глазу при сравнении рядом",
    "2–3,5" to "заметна при внимательном взгляде",
    "3,5–5" to "отличие видно сразу",
    "больше 5" to "воспринимаются как разные цвета"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("О приложении", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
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
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            items(aboutBlocks) { block ->
                when (block) {
                    is AboutBlock.H1 -> Text(
                        text = block.text,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 20.dp, bottom = 8.dp)
                    )
                    is AboutBlock.H2 -> Text(
                        text = block.text,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
                    )
                    is AboutBlock.Para -> Text(
                        text = styled(block.text),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                    is AboutBlock.Bullet -> Row(modifier = Modifier.padding(vertical = 3.dp)) {
                        Text("•", modifier = Modifier.width(20.dp))
                        Text(
                            text = styled(block.text),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    is AboutBlock.Numbered -> Row(modifier = Modifier.padding(vertical = 3.dp)) {
                        Text("${block.number}.", modifier = Modifier.width(24.dp))
                        Text(
                            text = styled(block.text),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    AboutBlock.DeltaTable -> DeltaTable()
                    AboutBlock.PigmentTable -> PigmentTable()
                }
            }
        }
    }
}

@Composable
private fun DeltaTable() {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Text("ΔE", fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.3f))
            Text("Как воспринимается", fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.7f))
        }
        HorizontalDivider()
        deltaRows.forEach { (range, meaning) ->
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Text(range, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(0.3f))
                Text(meaning, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(0.7f))
            }
            HorizontalDivider()
        }
    }
}

/** Таблица пигментов берётся из того же списка, который использует подбор. */
@Composable
private fun PigmentTable() {
    val pigments = RalColorCatalog.colors
        .filter { it.code in RalColorCatalog.basePigmentCodes }
        .sortedBy { it.code }

    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        pigments.forEach { ral ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .background(Color(ral.r, ral.g, ral.b), CircleShape)
                        .border(1.dp, Color.Gray, CircleShape)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "${ral.code} · ${ral.nameRu}",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${ral.r}, ${ral.g}, ${ral.b}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            HorizontalDivider()
        }
    }
}
