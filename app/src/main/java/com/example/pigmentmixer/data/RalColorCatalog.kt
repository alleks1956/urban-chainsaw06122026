package com.example.pigmentmixer.data

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

data class RalColor(
    val code: String,
    val nameRu: String,
    val r: Int,
    val g: Int,
    val b: Int
) {
    fun toTriple(): Triple<Int, Int, Int> = Triple(r, g, b)
}

// RGB — экранные приближения RAL Classic (источник: pixelbrackets/ral-color-chart, GPL-2.0+; RAL 1015 — стандартное значение E6D690).
// Официального RGB у RAL нет, у разных источников значения отличаются.
object RalColorCatalog {

    /** Базовые пигменты, из которых подбирается рецептура (подбор не выходит за этот список). */
    val basePigmentCodes: Set<String> = setOf(
        "RAL 1003", "RAL 1021", "RAL 1016", "RAL 1018",
        "RAL 2002", "RAL 2004", "RAL 2009",
        "RAL 3020", "RAL 3003", "RAL 3027",
        "RAL 5002", "RAL 5015", "RAL 5012",
        "RAL 9016", "RAL 9003",
        "RAL 8014", "RAL 8017"
    )

    val colors = listOf(
        RalColor("RAL 1000", "Зелено-бежевый", 205, 186, 136),
        RalColor("RAL 1001", "Бежевый", 208, 176, 132),
        RalColor("RAL 1002", "Песочно-желтый", 210, 170, 109),
        RalColor("RAL 1003", "Сигнальный желтый", 249, 168, 0),
        RalColor("RAL 1004", "Золотисто-желтый", 228, 158, 0),
        RalColor("RAL 1005", "Медово-желтый", 203, 142, 0),
        RalColor("RAL 1006", "Кукурузно-желтый", 226, 144, 0),
        RalColor("RAL 1007", "Нарциссово-желтый", 232, 140, 0),
        RalColor("RAL 1011", "Коричнево-бежевый", 175, 128, 79),
        RalColor("RAL 1012", "Лимонно-желтый", 221, 175, 39),
        RalColor("RAL 1013", "Жемчужно-белый", 227, 217, 198),
        RalColor("RAL 1014", "Слоновая кость", 221, 196, 154),
        RalColor("RAL 1015", "Светлая слоновая кость", 230, 214, 144),
        RalColor("RAL 1016", "Серно-желтый", 241, 221, 56),
        RalColor("RAL 1017", "Шафраново-желтый", 246, 169, 80),
        RalColor("RAL 1018", "Цинково-желтый", 250, 202, 48),
        RalColor("RAL 1019", "Серо-бежевый", 164, 143, 122),
        RalColor("RAL 1020", "Оливково-желтый", 160, 143, 101),
        RalColor("RAL 1021", "Рапсово-желтый", 246, 182, 0),
        RalColor("RAL 1023", "Транспортный желтый", 247, 181, 0),
        RalColor("RAL 1024", "Желтая охра", 186, 143, 76),
        RalColor("RAL 1026", "Люминесцентный желтый", 255, 255, 0),
        RalColor("RAL 1027", "Карри", 167, 127, 14),
        RalColor("RAL 1028", "Дынно-желтый", 255, 155, 0),
        RalColor("RAL 1032", "Ракитниково-желтый", 226, 163, 0),
        RalColor("RAL 1033", "Георгиново-желтый", 249, 154, 28),
        RalColor("RAL 1034", "Пастельно-желтый", 235, 156, 82),
        RalColor("RAL 1035", "Жемчужно-бежевый", 144, 131, 112),
        RalColor("RAL 1036", "Жемчужно-золотой", 128, 100, 63),
        RalColor("RAL 1037", "Солнечно-желтый", 240, 146, 0),
        RalColor("RAL 2000", "Желто-оранжевый", 221, 121, 7),
        RalColor("RAL 2001", "Красно-оранжевый", 190, 78, 32),
        RalColor("RAL 2002", "Алый", 198, 57, 39),
        RalColor("RAL 2003", "Пастельно-оранжевый", 250, 132, 43),
        RalColor("RAL 2004", "Чисто-оранжевый", 231, 91, 18),
        RalColor("RAL 2005", "Люминесцентный оранжевый", 255, 35, 0),
        RalColor("RAL 2007", "Люминесцентный ярко-оранжевый", 255, 164, 33),
        RalColor("RAL 2008", "Ярко-красно-оранжевый", 243, 117, 44),
        RalColor("RAL 2009", "Транспортный оранжевый", 225, 85, 1),
        RalColor("RAL 2010", "Сигнальный оранжевый", 212, 101, 47),
        RalColor("RAL 2011", "Насыщенный оранжевый", 236, 124, 37),
        RalColor("RAL 2012", "Лососево-оранжевый", 219, 106, 80),
        RalColor("RAL 2013", "Жемчужно-оранжевый", 149, 69, 39),
        RalColor("RAL 3000", "Огненно-красный", 171, 37, 36),
        RalColor("RAL 3001", "Сигнальный красный", 160, 33, 40),
        RalColor("RAL 3002", "Карминово-красный", 161, 35, 43),
        RalColor("RAL 3003", "Рубиново-красный", 141, 29, 44),
        RalColor("RAL 3004", "Пурпурно-красный", 112, 31, 41),
        RalColor("RAL 3005", "Винно-красный", 94, 32, 40),
        RalColor("RAL 3007", "Черно-красный", 64, 34, 37),
        RalColor("RAL 3009", "Оксидно-красный", 112, 55, 49),
        RalColor("RAL 3011", "Коричнево-красный", 126, 41, 44),
        RalColor("RAL 3012", "Бежево-красный", 203, 141, 115),
        RalColor("RAL 3013", "Томатно-красный", 156, 50, 46),
        RalColor("RAL 3014", "Старо-розовый", 212, 116, 121),
        RalColor("RAL 3015", "Светло-розовый", 225, 166, 173),
        RalColor("RAL 3016", "Коралловый красный", 172, 64, 52),
        RalColor("RAL 3017", "Розовый", 211, 84, 95),
        RalColor("RAL 3018", "Клубнично-красный", 209, 65, 82),
        RalColor("RAL 3020", "Транспортный красный", 193, 18, 28),
        RalColor("RAL 3022", "Лососево-розовый", 213, 109, 86),
        RalColor("RAL 3024", "Люминесцентный красный", 247, 0, 0),
        RalColor("RAL 3026", "Люминесцентный ярко-красный", 255, 0, 0),
        RalColor("RAL 3027", "Малиново-красный", 180, 32, 65),
        RalColor("RAL 3028", "Чисто-красный", 231, 37, 18),
        RalColor("RAL 3031", "Ориентально-красный", 172, 50, 59),
        RalColor("RAL 3032", "Жемчужно-рубиновый", 113, 21, 33),
        RalColor("RAL 3033", "Жемчужно-розовый", 178, 76, 67),
        RalColor("RAL 4001", "Красно-сиреневый", 138, 90, 131),
        RalColor("RAL 4002", "Красно-фиолетовый", 147, 61, 80),
        RalColor("RAL 4003", "Вересково-фиолетовый", 209, 91, 143),
        RalColor("RAL 4004", "Бордово-фиолетовый", 105, 22, 57),
        RalColor("RAL 4005", "Сине-сиреневый", 131, 99, 157),
        RalColor("RAL 4006", "Транспортный пурпурный", 153, 37, 114),
        RalColor("RAL 4007", "Пурпурно-фиолетовый", 74, 32, 59),
        RalColor("RAL 4008", "Сигнальный фиолетовый", 144, 70, 132),
        RalColor("RAL 4009", "Пастельно-фиолетовый", 163, 137, 149),
        RalColor("RAL 4010", "Телемагента", 198, 54, 120),
        RalColor("RAL 4011", "Жемчужно-фиолетовый", 135, 115, 161),
        RalColor("RAL 4012", "Жемчужно-ежевичный", 107, 104, 128),
        RalColor("RAL 5000", "Фиолетово-синий", 56, 76, 112),
        RalColor("RAL 5001", "Зелено-синий", 31, 71, 100),
        RalColor("RAL 5002", "Ультрамариново-синий", 43, 44, 124),
        RalColor("RAL 5003", "Сапфирово-синий", 42, 55, 86),
        RalColor("RAL 5004", "Черно-синий", 29, 31, 42),
        RalColor("RAL 5005", "Сигнальный синий", 21, 72, 137),
        RalColor("RAL 5007", "Бриллиантово-синий", 65, 103, 141),
        RalColor("RAL 5008", "Серо-синий", 49, 60, 72),
        RalColor("RAL 5009", "Лазурно-синий", 46, 89, 120),
        RalColor("RAL 5010", "Горечавково-синий", 19, 68, 124),
        RalColor("RAL 5011", "Стально-синий", 35, 44, 63),
        RalColor("RAL 5012", "Голубой", 52, 129, 184),
        RalColor("RAL 5013", "Кобальтово-синий", 35, 45, 83),
        RalColor("RAL 5014", "Голубино-синий", 108, 124, 152),
        RalColor("RAL 5015", "Небесно-синий", 40, 116, 178),
        RalColor("RAL 5017", "Транспортный синий", 14, 81, 141),
        RalColor("RAL 5018", "Бирюзово-синий", 33, 136, 143),
        RalColor("RAL 5019", "Капри-синий", 26, 87, 132),
        RalColor("RAL 5020", "Океанский синий", 11, 65, 81),
        RalColor("RAL 5021", "Водно-синий", 7, 115, 122),
        RalColor("RAL 5022", "Ночной синий", 47, 42, 90),
        RalColor("RAL 5023", "Отдаленно-синий", 77, 102, 142),
        RalColor("RAL 5024", "Пастельно-синий", 106, 147, 176),
        RalColor("RAL 5025", "Жемчужный горечавково-синий", 41, 100, 120),
        RalColor("RAL 5026", "Жемчужный ночной синий", 16, 44, 84),
        RalColor("RAL 6000", "Патиново-зеленый", 50, 118, 98),
        RalColor("RAL 6001", "Изумрудно-зеленый", 40, 113, 62),
        RalColor("RAL 6002", "Лиственно-зеленый", 39, 98, 53),
        RalColor("RAL 6003", "Оливково-зеленый", 75, 87, 62),
        RalColor("RAL 6004", "Сине-зеленый", 14, 66, 67),
        RalColor("RAL 6005", "Мшисто-зеленый", 15, 67, 54),
        RalColor("RAL 6006", "Серо-оливковый", 64, 67, 59),
        RalColor("RAL 6007", "Бутылочно-зеленый", 40, 52, 36),
        RalColor("RAL 6008", "Коричнево-зеленый", 53, 56, 46),
        RalColor("RAL 6009", "Пихтовый зеленый", 38, 57, 47),
        RalColor("RAL 6010", "Травяной зеленый", 62, 117, 59),
        RalColor("RAL 6011", "Резедово-зеленый", 104, 130, 91),
        RalColor("RAL 6012", "Черно-зеленый", 49, 64, 61),
        RalColor("RAL 6013", "Камышово-зеленый", 121, 124, 90),
        RalColor("RAL 6014", "Желто-оливковый", 68, 67, 55),
        RalColor("RAL 6015", "Черно-оливковый", 61, 64, 58),
        RalColor("RAL 6016", "Бирюзово-зеленый", 2, 106, 82),
        RalColor("RAL 6017", "Майский зеленый", 70, 134, 65),
        RalColor("RAL 6018", "Желто-зеленый", 72, 164, 63),
        RalColor("RAL 6019", "Пастельно-зеленый", 183, 217, 177),
        RalColor("RAL 6020", "Хромово-зеленый", 53, 71, 51),
        RalColor("RAL 6021", "Бледно-зеленый", 134, 164, 124),
        RalColor("RAL 6022", "Коричнево-оливковый", 62, 60, 50),
        RalColor("RAL 6024", "Транспортный зеленый", 0, 135, 84),
        RalColor("RAL 6025", "Папоротниково-зеленый", 83, 117, 60),
        RalColor("RAL 6026", "Опаловый зеленый", 0, 93, 82),
        RalColor("RAL 6027", "Светло-зеленый", 129, 192, 187),
        RalColor("RAL 6028", "Сосново-зеленый", 45, 85, 70),
        RalColor("RAL 6029", "Мятно-зеленый", 0, 114, 67),
        RalColor("RAL 6032", "Сигнальный зеленый", 15, 133, 88),
        RalColor("RAL 6033", "Мятно-бирюзовый", 71, 138, 132),
        RalColor("RAL 6034", "Пастельно-бирюзовый", 127, 176, 178),
        RalColor("RAL 6035", "Жемчужно-зеленый", 27, 84, 44),
        RalColor("RAL 6036", "Жемчужно-опаловый зеленый", 0, 93, 76),
        RalColor("RAL 6037", "Чисто-зеленый", 37, 231, 18),
        RalColor("RAL 6038", "Люминесцентный зеленый", 0, 247, 0),
        RalColor("RAL 7000", "Серая белка", 126, 139, 146),
        RalColor("RAL 7001", "Серебристо-серый", 143, 153, 159),
        RalColor("RAL 7002", "Оливково-серый", 129, 127, 104),
        RalColor("RAL 7003", "Мшисто-серый", 122, 123, 109),
        RalColor("RAL 7004", "Сигнальный серый", 158, 160, 161),
        RalColor("RAL 7005", "Мышино-серый", 107, 113, 111),
        RalColor("RAL 7006", "Бежево-серый", 117, 111, 97),
        RalColor("RAL 7008", "Хаки серый", 116, 102, 67),
        RalColor("RAL 7009", "Зелено-серый", 91, 98, 89),
        RalColor("RAL 7010", "Брезентово-серый", 87, 93, 87),
        RalColor("RAL 7011", "Железно-серый", 85, 93, 97),
        RalColor("RAL 7012", "Базальтово-серый", 89, 97, 99),
        RalColor("RAL 7013", "Коричнево-серый", 85, 85, 72),
        RalColor("RAL 7015", "Сланцево-серый", 81, 86, 92),
        RalColor("RAL 7016", "Антрацитово-серый", 55, 63, 67),
        RalColor("RAL 7021", "Черно-серый", 46, 50, 52),
        RalColor("RAL 7022", "Умбра серый", 75, 77, 70),
        RalColor("RAL 7023", "Бетонно-серый", 129, 132, 121),
        RalColor("RAL 7024", "Графитовый серый", 71, 74, 80),
        RalColor("RAL 7026", "Гранитно-серый", 55, 68, 71),
        RalColor("RAL 7030", "Каменно-серый", 147, 147, 136),
        RalColor("RAL 7031", "Сине-серый", 93, 105, 112),
        RalColor("RAL 7032", "Галечный серый", 185, 185, 168),
        RalColor("RAL 7033", "Цементно-серый", 129, 137, 121),
        RalColor("RAL 7034", "Желто-серый", 147, 145, 118),
        RalColor("RAL 7035", "Светло-серый", 203, 208, 204),
        RalColor("RAL 7036", "Платиново-серый", 154, 150, 151),
        RalColor("RAL 7037", "Пыльно-серый", 124, 127, 126),
        RalColor("RAL 7038", "Агатовый серый", 180, 184, 176),
        RalColor("RAL 7039", "Кварцево-серый", 107, 105, 95),
        RalColor("RAL 7040", "Оконный серый", 157, 163, 166),
        RalColor("RAL 7042", "Транспортный серый А", 143, 150, 149),
        RalColor("RAL 7043", "Транспортный серый В", 78, 84, 81),
        RalColor("RAL 7044", "Шелково-серый", 189, 189, 178),
        RalColor("RAL 7045", "Телесерый 1", 145, 150, 154),
        RalColor("RAL 7046", "Телесерый 2", 130, 137, 142),
        RalColor("RAL 7047", "Телесерый 4", 207, 208, 207),
        RalColor("RAL 7048", "Жемчужно-мышиный серый", 136, 129, 117),
        RalColor("RAL 8000", "Зелено-коричневый", 136, 113, 66),
        RalColor("RAL 8001", "Охристо-коричневый", 156, 107, 48),
        RalColor("RAL 8002", "Сигнальный коричневый", 123, 81, 65),
        RalColor("RAL 8003", "Глиняный коричневый", 128, 84, 47),
        RalColor("RAL 8004", "Медно-коричневый", 143, 78, 53),
        RalColor("RAL 8007", "Олений коричневый", 111, 74, 47),
        RalColor("RAL 8008", "Оливково-коричневый", 111, 79, 40),
        RalColor("RAL 8011", "Орехово-коричневый", 90, 58, 41),
        RalColor("RAL 8012", "Красно-коричневый", 103, 56, 49),
        RalColor("RAL 8014", "Сепия коричневый", 73, 57, 45),
        RalColor("RAL 8015", "Каштаново-коричневый", 99, 58, 52),
        RalColor("RAL 8016", "Махагоновый коричневый", 76, 47, 38),
        RalColor("RAL 8017", "Шоколадно-коричневый", 68, 50, 45),
        RalColor("RAL 8019", "Серо-коричневый", 63, 58, 58),
        RalColor("RAL 8022", "Черно-коричневый", 33, 31, 32),
        RalColor("RAL 8023", "Оранжево-коричневый", 166, 94, 47),
        RalColor("RAL 8024", "Бежево-коричневый", 121, 85, 60),
        RalColor("RAL 8025", "Бледно-коричневый", 117, 92, 73),
        RalColor("RAL 8028", "Терракотовый", 78, 59, 43),
        RalColor("RAL 8029", "Жемчужно-медный", 119, 60, 39),
        RalColor("RAL 9001", "Кремово-белый", 239, 235, 220),
        RalColor("RAL 9002", "Серо-белый", 221, 222, 212),
        RalColor("RAL 9003", "Сигнальный белый", 244, 248, 244),
        RalColor("RAL 9004", "Сигнальный черный", 46, 48, 50),
        RalColor("RAL 9005", "Глубокий черный", 10, 10, 13),
        RalColor("RAL 9006", "Бело-алюминиевый", 165, 168, 166),
        RalColor("RAL 9007", "Серо-алюминиевый", 143, 143, 140),
        RalColor("RAL 9010", "Чисто-белый", 247, 249, 239),
        RalColor("RAL 9011", "Графитово-черный", 41, 44, 47),
        RalColor("RAL 9016", "Транспортный белый", 247, 251, 245),
        RalColor("RAL 9017", "Транспортный черный", 42, 45, 47),
        RalColor("RAL 9018", "Папирусно-белый", 207, 211, 205),
        RalColor("RAL 9022", "Жемчужный светло-серый", 156, 156, 156),
        RalColor("RAL 9023", "Жемчужный темно-серый", 126, 129, 130)
    )
}

@Composable
fun RalPalettePickerDialog(
    onDismiss: () -> Unit,
    onColorSelected: (RalColor) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }

    val filteredColors = remember(searchQuery) {
        if (searchQuery.isBlank()) {
            RalColorCatalog.colors
        } else {
            RalColorCatalog.colors.filter {
                it.code.contains(searchQuery, ignoreCase = true) ||
                        it.nameRu.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Каталог цветов RAL", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Поиск (например, 5015 или синий)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                )

                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filteredColors) { ral ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { onColorSelected(ral) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(Color(ral.r, ral.g, ral.b), CircleShape)
                                    .border(1.dp, Color.Gray, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = ral.code,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = ral.nameRu,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Закрыть")
            }
        }
    )
}
