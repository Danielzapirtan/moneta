package ro.linden.diet

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForwardIos
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowBackIosNew
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.ShoppingBasket
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private val Ink = Color(0xFF141611)
private val Panel = Color(0xFF1C1F1A)
private val PanelRaised = Color(0xFF262A22)
private val Cream = Color(0xFFF3EADF)
private val Mist = Color(0xFFC2BAAD)
private val Leaf = Color(0xFFC5D86D)
private val InkOnLeaf = Color(0xFF1A1E12)
private val Clay = Color(0xFFE07A4C)
private val Line = Color(0xFF34392F)

private enum class Tab(val title: String) {
    TODAY("Azi"),
    WEEK("Săptămâna"),
    SHOP("Cumpărături"),
    YOU("Tu"),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LindenTheme {
                LindenApp()
            }
        }
    }
}

@Composable
private fun LindenTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Leaf,
            onPrimary = InkOnLeaf,
            secondary = Cream,
            background = Ink,
            onBackground = Cream,
            surface = Panel,
            onSurface = Cream,
            surfaceVariant = PanelRaised,
            onSurfaceVariant = Mist,
            outline = Line,
            error = Clay,
            onError = Ink,
        ),
        content = content,
    )
}

@Composable
private fun LindenApp() {
    val context = LocalContext.current
    var state by remember { mutableStateOf(loadAppState(context)) }
    var tab by remember { mutableStateOf(Tab.TODAY) }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var editing by remember { mutableStateOf(false) }

    LaunchedEffect(state) {
        saveAppState(context, state)
    }

    val profile = state.profile
    if (profile == null || editing) {
        OnboardingScreen(
            initial = profile,
            onCancel = if (profile != null) ({ editing = false }) else null,
            onDone = { next ->
                state = state.copy(profile = next)
                editing = false
                tab = Tab.TODAY
            },
        )
        return
    }

    val goal = remember(profile) { targets(profile) }
    val week = remember(profile, date, state.swaps, state.weekSeed) { planWeek(profile, date, state) }
    val today = week.firstOrNull { it.date == date } ?: week.first()
    val shopping = remember(week) { shoppingList(week) }
    val weekStart = date.with(java.time.DayOfWeek.MONDAY)

    Scaffold(
        containerColor = Ink,
        bottomBar = {
            NavigationBar(
                containerColor = Ink,
                contentColor = Mist,
                tonalElevation = 0.dp,
                windowInsets = WindowInsets.navigationBars,
            ) {
                Tab.entries.forEach { item ->
                    val icon = when (item) {
                        Tab.TODAY -> Icons.Outlined.Restaurant
                        Tab.WEEK -> Icons.Outlined.CalendarMonth
                        Tab.SHOP -> Icons.Outlined.ShoppingBasket
                        Tab.YOU -> Icons.Outlined.PersonOutline
                    }
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = { tab = item },
                        icon = { androidx.compose.material3.Icon(icon, contentDescription = null) },
                        label = { Text(item.title, maxLines = 1, fontSize = 10.sp) },
                        colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                            selectedIconColor = Leaf,
                            selectedTextColor = Leaf,
                            unselectedIconColor = Mist,
                            unselectedTextColor = Mist,
                            indicatorColor = PanelRaised,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when (tab) {
                Tab.TODAY -> TodayScreen(
                    profile = profile,
                    date = date,
                    day = today,
                    target = goal,
                    state = state,
                    onDate = { date = it },
                    onToggleMeal = { slot ->
                        state = state.copy(eaten = toggleKey(state.eaten, mealKey(date, slot)))
                    },
                    onSwap = { slot ->
                        val key = mealKey(date, slot)
                        state = state.copy(swaps = state.swaps + (key to ((state.swaps[key] ?: 0) + 1)))
                    },
                    onWater = { count ->
                        state = state.copy(water = state.water + (date.toString() to count))
                    },
                )
                Tab.WEEK -> WeekScreen(
                    selectedDate = date,
                    week = week,
                    goal = goal,
                    state = state,
                    onOpen = { next ->
                        date = next
                        tab = Tab.TODAY
                    },
                    onShuffle = {
                        state = state.copy(weekSeed = state.weekSeed + 1, swaps = emptyMap(), shop = emptySet())
                    },
                )
                Tab.SHOP -> ShopScreen(
                    date = date,
                    items = shopping,
                    state = state,
                    weekStart = weekStart,
                    onToggle = { id ->
                        val key = "${state.weekSeed}:$weekStart:$id"
                        state = state.copy(shop = toggleKey(state.shop, key))
                    },
                )
                Tab.YOU -> YouScreen(
                    profile = profile,
                    goal = goal,
                    onWeight = { kg -> state = state.copy(profile = profile.copy(weightKg = kg)) },
                    onEdit = { editing = true },
                    onClear = {
                        state = AppState()
                        editing = false
                    },
                )
            }
        }
    }
}

@Composable
private fun OnboardingScreen(
    initial: Profile?,
    onCancel: (() -> Unit)?,
    onDone: (Profile) -> Unit,
) {
    var step by remember(initial) { mutableIntStateOf(0) }
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var goal by remember(initial) { mutableStateOf(initial?.goal) }
    var sex by remember(initial) { mutableStateOf(initial?.sex ?: Sex.FEMALE) }
    var age by remember(initial) { mutableStateOf((initial?.age ?: 34).toString()) }
    var height by remember(initial) { mutableStateOf((initial?.heightCm ?: 168).toString()) }
    var weight by remember(initial) { mutableStateOf((initial?.weightKg ?: 70.0).toString()) }
    var activity by remember(initial) { mutableStateOf(initial?.activity ?: Activity.MODERATE) }
    var style by remember(initial) { mutableStateOf(initial?.style ?: FoodStyle.BALANCED) }
    var exclusions by remember(initial) { mutableStateOf(initial?.exclusions ?: emptySet()) }
    var meals by remember(initial) { mutableIntStateOf(initial?.meals ?: 4) }
    var error by remember { mutableStateOf<String?>(null) }
    val titles = listOf("Cine mănâncă?", "Calculele", "Bucătăria ta")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Brand()
            Text("${step + 1} / 3", color = Mist, fontSize = 14.sp)
        }
        Spacer(Modifier.height(4.dp))
        Text(titles[step], color = Cream, fontSize = 34.sp, fontWeight = FontWeight.Medium)
        Text(
            when (step) {
                0 -> "Construim o săptămână de farfurii în jurul preferințelor tale, nu un meniu generic."
                1 -> "Estimăm necesarul cu formula Mifflin–St Jeor. Poți schimba oricând aceste valori."
                else -> "Alege stilul alimentar, ingredientele de evitat și numărul de mese."
            },
            color = Mist,
            lineHeight = 22.sp,
        )

        when (step) {
            0 -> {
                LabeledField("Nume", name, { name = it }, "Prenumele tău")
                SectionTitle("Ce vrei să obții?")
                Goal.entries.forEach { option ->
                    SelectCard(
                        selected = goal == option,
                        title = option.title,
                        subtitle = option.hint,
                        onClick = { goal = option },
                    )
                }
                if (initial == null) {
                    SectionTitle("Sau începe cu un profil exemplu")
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf("Ana", "Mihai").forEach { label ->
                            OutlinedButton(onClick = { onDone(defaultProfile(label)) }, modifier = Modifier.weight(1f)) {
                                Text(label)
                            }
                        }
                    }
                }
            }
            1 -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LabeledField("Vârstă", age, { age = it }, keyboard = KeyboardType.Number, modifier = Modifier.weight(1f))
                    LabeledField("Înălțime (cm)", height, { height = it }, keyboard = KeyboardType.Number, modifier = Modifier.weight(1f))
                    LabeledField("Greutate (kg)", weight, { weight = it }, keyboard = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                }
                SectionTitle("Formulă corporală")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Sex.entries.forEach { option ->
                        SelectPill(
                            selected = sex == option,
                            title = if (option == Sex.FEMALE) "Femeie" else "Bărbat",
                            modifier = Modifier.weight(1f),
                            onClick = { sex = option },
                        )
                    }
                }
                SectionTitle("Cum arată o zi obișnuită?")
                Activity.entries.forEach { option ->
                    SelectCard(
                        selected = activity == option,
                        title = option.title,
                        subtitle = option.hint,
                        onClick = { activity = option },
                    )
                }
            }
            else -> {
                SectionTitle("Mod de alimentație")
                FoodStyle.entries.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { option ->
                            SelectCard(
                                selected = style == option,
                                title = option.title,
                                subtitle = option.hint,
                                onClick = { style = option },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                SectionTitle("Exclude din meniu")
                val hidden = when (style) {
                    FoodStyle.VEGAN -> setOf(Allergen.DAIRY, Allergen.EGGS, Allergen.FISH, Allergen.SHELLFISH)
                    FoodStyle.VEGETARIAN -> setOf(Allergen.FISH, Allergen.SHELLFISH)
                    else -> emptySet()
                }
                FlowChips(
                    items = Allergen.entries.filterNot { it in hidden },
                    selected = exclusions,
                    label = { it.title },
                    onToggle = { item -> exclusions = toggleEnum(exclusions, item) },
                )
                SectionTitle("Farfurii pe zi")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3, 4).forEach { count ->
                        SelectPill(
                            selected = meals == count,
                            title = if (count == 3) "Trei farfurii" else "Trei și o gustare",
                            modifier = Modifier.weight(1f),
                            onClick = { meals = count },
                        )
                    }
                }
            }
        }

        if (error != null) Text(error.orEmpty(), color = Clay, fontSize = 14.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            if (step > 0) {
                OutlinedButton(
                    onClick = { error = null; step-- },
                    modifier = Modifier.height(52.dp),
                ) { Text("Înapoi") }
            } else if (onCancel != null) {
                OutlinedButton(onClick = onCancel, modifier = Modifier.height(52.dp)) { Text("Anulează") }
            }
            Button(
                onClick = {
                    error = when (step) {
                        0 -> when {
                            !Regex("^[\\p{L}][\\p{L}\\s'’\\-]{1,31}$").matches(name.trim()) -> "Introdu un prenume de cel puțin două litere."
                            goal == null -> "Alege un obiectiv pentru săptămână."
                            else -> null
                        }
                        1 -> {
                            val ageValue = age.toIntOrNull()
                            val heightValue = height.toIntOrNull()
                            val weightValue = weight.replace(',', '.').toDoubleOrNull()
                            when {
                                ageValue == null || ageValue !in 16..90 -> "Vârsta trebuie să fie între 16 și 90."
                                heightValue == null || heightValue !in 140..220 -> "Înălțimea trebuie să fie între 140 și 220 cm."
                                weightValue == null || weightValue !in 40.0..220.0 -> "Greutatea trebuie să fie între 40 și 220 kg."
                                else -> null
                            }
                        }
                        else -> null
                    }
                    if (error == null && step < 2) {
                        step++
                    } else if (error == null) {
                        val safeName = name.trim()
                        onDone(
                            Profile(
                                safeName,
                                goal ?: Goal.MAINTAIN,
                                sex,
                                age.toInt(),
                                height.toInt(),
                                weight.replace(',', '.').toDouble(),
                                activity,
                                style,
                                exclusions - when (style) {
                                    FoodStyle.VEGAN -> setOf(Allergen.DAIRY, Allergen.EGGS, Allergen.FISH, Allergen.SHELLFISH)
                                    FoodStyle.VEGETARIAN -> setOf(Allergen.FISH, Allergen.SHELLFISH)
                                    else -> emptySet()
                                },
                                meals,
                            ),
                        )
                    }
                },
                modifier = Modifier.weight(1f).height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Leaf, contentColor = InkOnLeaf),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text(if (step < 2) "Continuă" else if (initial == null) "Construiește săptămâna" else "Salvează regulile")
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun TodayScreen(
    profile: Profile,
    date: LocalDate,
    day: DayPlan,
    target: Targets,
    state: AppState,
    onDate: (LocalDate) -> Unit,
    onToggleMeal: (MealSlot) -> Unit,
    onSwap: (MealSlot) -> Unit,
    onWater: (Int) -> Unit,
) {
    val logged = day.meals.filter { mealKey(date, it.slot) in state.eaten }
        .fold(Macros()) { total, meal -> total + meal.macros }
    val loggedCount = day.meals.count { mealKey(date, it.slot) in state.eaten }
    val water = (state.water[date.toString()] ?: 0).coerceIn(0, 16)
    val today = LocalDate.now()
    val greeting = when (LocalTime.now().hour) {
        in 0..10 -> "Bună dimineața"
        in 11..16 -> "Bună ziua"
        else -> "Bună seara"
    }
    val title = if (date == today) "$greeting, ${profile.name.substringBefore(' ')}." else dateLabel(date, "EEEE")

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        PageBrand()
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text(dateLabel(date), color = Mist, fontSize = 14.sp)
                Text(title.replaceFirstChar { it.titlecase(Locale("ro", "RO")) }, color = Cream, fontSize = 30.sp, fontWeight = FontWeight.Medium, lineHeight = 36.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButtonSurface("Ziua anterioară", Icons.Outlined.ArrowBackIosNew) { onDate(date.minusDays(1)) }
                if (date != today) {
                    TextButton(onClick = { onDate(today) }) { Text("Azi", color = Leaf) }
                }
                IconButtonSurface("Ziua următoare", Icons.AutoMirrored.Outlined.ArrowForwardIos) { onDate(date.plusDays(1)) }
            }
        }

        SurfaceCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Box(contentAlignment = Alignment.Center,                 modifier = Modifier.size(112.dp)) {
                    CircularProgressIndicator(
                        progress = { (logged.kcal.toFloat() / target.kcal).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxSize(),
                        color = if (logged.kcal > target.kcal) Clay else Leaf,
                        trackColor = PanelRaised,
                        strokeWidth = 8.dp,
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val remaining = if (logged.kcal > target.kcal) logged.kcal - target.kcal else target.kcal - logged.kcal
                        Text("$remaining", fontSize = 22.sp, fontWeight = FontWeight.Medium, color = if (logged.kcal > target.kcal) Clay else Cream)
                        Text(if (logged.kcal > target.kcal) "peste" else "rămas", fontSize = 12.sp, color = Mist)
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Înregistrat", color = Mist, fontSize = 13.sp)
                    Text("${logged.kcal} / ${target.kcal}", fontSize = 25.sp, fontWeight = FontWeight.Medium)
                    Text("Plan ${day.totals.kcal} kcal", color = Mist, fontSize = 13.sp)
                    Text("$loggedCount din ${day.meals.size} farfurii", color = Mist, fontSize = 13.sp)
                }
            }
            Spacer(Modifier.height(18.dp))
            MacroBar("Proteine", logged.protein, target.protein, Leaf)
            Spacer(Modifier.height(10.dp))
            MacroBar("Carbohidrați", logged.carbs, target.carbs, Cream)
            Spacer(Modifier.height(10.dp))
            MacroBar("Grăsimi", logged.fat, target.fat, Clay)
            HorizontalDivider(color = Line, modifier = Modifier.padding(vertical = 16.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Icon(Icons.Outlined.WaterDrop, contentDescription = null, tint = Leaf, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Apă", color = Mist)
                }
                Text("${water * 250} / ${target.waterGlasses * 250} ml", color = Mist, fontSize = 13.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.padding(top = 12.dp)) {
                repeat(target.waterGlasses) { index ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (index < water) Leaf else Ink)
                            .clickable { onWater(if (water == index + 1) index else index + 1) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (index < water) androidx.compose.material3.Icon(Icons.Outlined.WaterDrop, null, tint = InkOnLeaf, modifier = Modifier.size(17.dp))
                    }
                }
            }
        }

        day.meals.forEach { meal ->
            val isLogged = mealKey(date, meal.slot) in state.eaten
            val swapCount = state.swaps[mealKey(date, meal.slot)] ?: 0
            SurfaceCard(borderColor = if (isLogged) Leaf else Line) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(meal.slot.title, fontSize = 22.sp, fontWeight = FontWeight.Medium)
                        if (meal.optionCount > 1) Text("Farfurie ${swapCount % meal.optionCount + 1} din ${meal.optionCount}", color = Mist, fontSize = 13.sp)
                    }
                    if (meal.optionCount > 1) {
                        IconButtonSurface("Altă opțiune pentru ${meal.slot.title.lowercase()}", Icons.Outlined.SwapHoriz, onSwap = { onSwap(meal.slot) })
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (meal.servings.isEmpty()) {
                    Text("Nicio farfurie nu se potrivește preferințelor selectate. Poți ajusta regulile din profil.", color = Mist, fontSize = 14.sp)
                } else {
                    meal.servings.forEach { serving ->
                        Text(serving.food.name, fontWeight = FontWeight.Medium, fontSize = 17.sp)
                        Text(
                            "${serving.food.detail} · ${formatAmount(serving.scale)}× · ${serving.food.serving}",
                            color = Mist,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                        )
                    }
                }
                Text(
                    "${meal.macros.kcal} kcal · ${meal.macros.protein} g proteine · ${meal.macros.carbs} g carbohidrați · ${meal.macros.fat} g grăsimi",
                    color = Mist,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 12.dp),
                )
                Button(
                    onClick = { onToggleMeal(meal.slot) },
                    enabled = meal.servings.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().padding(top = 14.dp).height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (isLogged) Leaf else PanelRaised, contentColor = if (isLogged) InkOnLeaf else Cream),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    androidx.compose.material3.Icon(Icons.Outlined.Check, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isLogged) "Înregistrat" else "Înregistrează farfuria")
                }
            }
        }
        Text(kitchenNote(profile.goal, date), color = Mist, fontSize = 14.sp, lineHeight = 21.sp, modifier = Modifier.padding(horizontal = 4.dp))
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun WeekScreen(
    selectedDate: LocalDate,
    week: List<DayPlan>,
    goal: Targets,
    state: AppState,
    onOpen: (LocalDate) -> Unit,
    onShuffle: () -> Unit,
) {
    var confirmShuffle by remember { mutableStateOf(false) }
    val start = week.firstOrNull()?.date ?: selectedDate
    val end = week.lastOrNull()?.date ?: selectedDate
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        PageBrand()
        Text("${dateLabel(start, "d MMM")} – ${dateLabel(end, "d MMM")}", color = Mist, fontSize = 14.sp)
        Text("Săptămâna aceasta", color = Cream, fontSize = 30.sp, fontWeight = FontWeight.Medium)
        Text("Șapte zile cu aceleași reguli. Deschide o zi pentru a o înregistra sau schimbă farfuriile.", color = Mist, lineHeight = 21.sp)
        OutlinedButton(onClick = { confirmShuffle = true }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
            androidx.compose.material3.Icon(Icons.Outlined.Refresh, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Amestecă farfuriile")
        }
        week.forEach { day ->
            val active = day.date == selectedDate
            val logged = day.meals.count { mealKey(day.date, it.slot) in state.eaten }
            val dishes = day.meals.flatMap { it.servings }.joinToString(" · ") { it.food.name }
            val percent = (day.totals.kcal.toFloat() / goal.kcal).coerceIn(0f, 1f)
            SurfaceCard(
                modifier = Modifier.fillMaxWidth().clickable { onOpen(day.date) },
                borderColor = if (active) Leaf else Line,
                background = if (active) PanelRaised else Panel,
            ) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(dateLabel(day.date, "EEE d").replaceFirstChar { it.titlecase(Locale("ro", "RO")) }, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                    Text("${day.totals.kcal} kcal", color = Mist, fontSize = 14.sp)
                }
                Text(dishes.ifBlank { "Nicio farfurie disponibilă" }, color = Mist, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 18.sp)
                LinearProgressIndicator(
                    progress = { percent },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                    color = if (day.totals.kcal > goal.kcal * 1.05) Clay else Leaf,
                    trackColor = Ink,
                )
                Text("$logged din ${day.meals.size} înregistrate · ${plateFit(day, goal)}% potrivire", color = Mist, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
    if (confirmShuffle) {
        AlertDialog(
            onDismissRequest = { confirmShuffle = false },
            title = { Text("Schimbi farfuriile acestei săptămâni?") },
            text = { Text("Înlocuirile și bifările din lista de cumpărături vor fi resetate.") },
            confirmButton = {
                TextButton(onClick = { onShuffle(); confirmShuffle = false }) { Text("Schimbă") }
            },
            dismissButton = {
                TextButton(onClick = { confirmShuffle = false }) { Text("Păstrează") }
            },
            containerColor = PanelRaised,
            titleContentColor = Cream,
            textContentColor = Mist,
        )
    }
}

@Composable
private fun ShopScreen(
    date: LocalDate,
    items: List<ShopItem>,
    state: AppState,
    weekStart: LocalDate,
    onToggle: (String) -> Unit,
) {
    val done = items.count { item -> "${state.weekSeed}:$weekStart:${item.id}" in state.shop }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PageBrand()
        Text("${dateLabel(weekStart, "d MMM")} – ${dateLabel(weekStart.plusDays(6), "d MMM")}", color = Mist, fontSize = 14.sp)
        Text("Cumpărături", color = Cream, fontSize = 30.sp, fontWeight = FontWeight.Medium)
        Text("Cantitățile sunt calculate pentru porțiile din planul săptămânal.", color = Mist, lineHeight = 21.sp)
        Text("$done din ${items.size} cumpărate", color = Mist, fontSize = 14.sp)
        if (items.isEmpty()) {
            SurfaceCard { Text("Lista este goală. Ajustează preferințele sau planul pentru a adăuga produse.", color = Mist) }
        } else {
            items.groupBy { it.group }.forEach { (group, grouped) ->
                Text(group, color = Mist, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp, start = 4.dp))
                grouped.forEach { item ->
                    val key = "${state.weekSeed}:$weekStart:${item.id}"
                    val checked = key in state.shop
                    SurfaceCard(modifier = Modifier.fillMaxWidth().clickable { onToggle(item.id) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { onToggle(item.id) },
                                colors = androidx.compose.material3.CheckboxDefaults.colors(
                                    checkedColor = Leaf,
                                    uncheckedColor = Mist,
                                    checkmarkColor = InkOnLeaf,
                                ),
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    item.name,
                                    color = if (checked) Mist else Cream,
                                    textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
                                    fontSize = 15.sp,
                                )
                                Text("${formatAmount(item.amount)} × ${item.serving}", color = Mist, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun YouScreen(
    profile: Profile,
    goal: Targets,
    onWeight: (Double) -> Unit,
    onEdit: () -> Unit,
    onClear: () -> Unit,
) {
    var confirmClear by remember { mutableStateOf(false) }
    val delta = goal.tdee - goal.kcal
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        PageBrand()
        Text("Păstrat pe acest dispozitiv", color = Mist, fontSize = 14.sp)
        Text(profile.name, color = Cream, fontSize = 30.sp, fontWeight = FontWeight.Medium)
        Text(
            "${profile.goal.title} · ${profile.style.title} · ${profile.activity.title} · ${if (profile.meals == 4) "gustare inclusă" else "trei farfurii"}" +
                if (profile.exclusions.isEmpty()) "" else " · fără ${profile.exclusions.joinToString { it.title.lowercase() }}",
            color = Mist,
            lineHeight = 21.sp,
        )
        SurfaceCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text("Greutate", color = Mist, fontSize = 14.sp)
                    Text("${formatAmount(profile.weightKg)} kg", fontSize = 30.sp, fontWeight = FontWeight.Medium)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    IconButtonSurface("Scade jumătate de kilogram", Icons.Outlined.Remove) {
                        onWeight((profile.weightKg - 0.5).coerceAtLeast(40.0))
                    }
                    IconButtonSurface("Crește jumătate de kilogram", Icons.Outlined.Add) {
                        onWeight((profile.weightKg + 0.5).coerceAtMost(220.0))
                    }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("Metabolism de repaus", goal.bmr.toString(), "kcal", Modifier.weight(1f))
                StatCard("Cu activitate", goal.tdee.toString(), "kcal", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("Ținta zilei", goal.kcal.toString(), "kcal", Modifier.weight(1f))
                StatCard("Proteine", goal.protein.toString(), "grame", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("Carbohidrați", goal.carbs.toString(), "grame", Modifier.weight(1f))
                StatCard("Grăsimi", goal.fat.toString(), "grame", Modifier.weight(1f))
            }
        }
        Text(
            when (profile.goal) {
                Goal.LOSE -> "Aproximativ $delta kcal sub nivelul de menținere."
                Goal.GAIN -> "Aproximativ ${-delta} kcal peste nivelul de menținere."
                Goal.MAINTAIN -> "Estimare calculată pentru menținerea greutății."
            } + " Formula Mifflin–St Jeor. Aceste valori sunt orientative, nu o prescripție.",
            color = Mist,
            fontSize = 13.sp,
            lineHeight = 20.sp,
        )
        Button(
            onClick = onEdit,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Leaf, contentColor = InkOnLeaf),
            shape = RoundedCornerShape(14.dp),
        ) {
            androidx.compose.material3.Icon(Icons.Outlined.Edit, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Editează regulile")
        }
        OutlinedButton(
            onClick = { confirmClear = true },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            border = BorderStroke(1.dp, Line),
            shape = RoundedCornerShape(14.dp),
        ) {
            androidx.compose.material3.Icon(Icons.Outlined.DeleteOutline, null, tint = Clay, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Golește datele de pe dispozitiv", color = Clay)
        }
        Spacer(Modifier.height(8.dp))
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Ștergi toate datele?") },
            text = { Text("Profilul, progresul și lista de cumpărături vor fi eliminate de pe acest dispozitiv.") },
            confirmButton = {
                TextButton(onClick = { onClear(); confirmClear = false }) { Text("Șterge") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Anulează") }
            },
            containerColor = PanelRaised,
            titleContentColor = Cream,
            textContentColor = Mist,
        )
    }
}

@Composable
private fun ColumnScope.MacroBar(label: String, value: Int, target: Int, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text(label, color = Mist, fontSize = 13.sp)
        Text("$value / $target g", color = Cream, fontSize = 13.sp)
    }
    LinearProgressIndicator(
        progress = { (value.toFloat() / max(1, target)).coerceIn(0f, 1f) },
        modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
        color = color,
        trackColor = PanelRaised,
    )
}

@Composable
private fun SurfaceCard(
    modifier: Modifier = Modifier,
    borderColor: Color = Line,
    background: Color = Panel,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = background),
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
            content = content,
        )
    }
}

@Composable
private fun PageBrand() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Brand()
        Text("Planifică cu blândețe", color = Mist, fontSize = 12.sp)
    }
}

@Composable
private fun Brand() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier.size(34.dp).clip(CircleShape).background(Leaf),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.material3.Icon(Icons.Outlined.Eco, contentDescription = null, tint = InkOnLeaf, modifier = Modifier.size(19.dp))
        }
        Text("Linden", color = Cream, fontSize = 23.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun IconButtonSurface(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onSwap: () -> Unit,
) {
    Box(
        modifier = Modifier.size(44.dp).clip(CircleShape).background(PanelRaised).clickable(onClick = onSwap),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.material3.Icon(icon, contentDescription = label, tint = Cream, modifier = Modifier.size(17.dp))
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, color = Mist, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 6.dp))
}

@Composable
private fun LabeledField(
    label: String,
    value: String,
    onValue: (String) -> Unit,
    placeholder: String = "",
    keyboard: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(label, color = Mist, fontSize = 13.sp, modifier = Modifier.padding(bottom = 5.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValue,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { if (placeholder.isNotEmpty()) Text(placeholder, color = Mist) },
            keyboardOptions = KeyboardOptions(keyboardType = keyboard),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
        )
    }
}

@Composable
private fun SelectCard(
    selected: Boolean,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = if (selected) PanelRaised else Panel),
        border = BorderStroke(1.dp, if (selected) Leaf else Line),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = Cream, fontWeight = FontWeight.Medium, fontSize = 14.sp)
            Text(subtitle, color = Mist, fontSize = 12.sp, lineHeight = 16.sp)
        }
    }
}

@Composable
private fun SelectPill(selected: Boolean, title: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(
        modifier = modifier.height(48.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = if (selected) PanelRaised else Panel),
        border = BorderStroke(1.dp, if (selected) Leaf else Line),
    ) {
        Box(Modifier.fillMaxSize().padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
            Text(title, color = Cream, fontSize = 13.sp, maxLines = 2)
        }
    }
}

@Composable
private fun <T> FlowChips(
    items: List<T>,
    selected: Set<T>,
    label: (T) -> String,
    onToggle: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
        items.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                row.forEach { item ->
                    FilterChip(
                        selected = item in selected,
                        onClick = { onToggle(item) },
                        label = { Text(label(item), fontSize = 12.sp) },
                    )
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, unit: String, modifier: Modifier = Modifier) {
    SurfaceCard(modifier = modifier) {
        Text(label, color = Mist, fontSize = 12.sp, minLines = 1, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(value, color = Cream, fontSize = 25.sp, fontWeight = FontWeight.Medium)
        Text(unit, color = Mist, fontSize = 12.sp)
    }
}

private fun <T> toggleEnum(values: Set<T>, item: T): Set<T> =
    if (item in values) values - item else values + item

private fun plateFit(day: DayPlan, goal: Targets): Int {
    val calorieFit = 1 - min(1.0, kotlin.math.abs(day.totals.kcal - goal.kcal).toDouble() / max(1, goal.kcal))
    val proteinFit = min(1.0, day.totals.protein.toDouble() / max(1, goal.protein))
    val carbFit = 1 - min(1.0, kotlin.math.abs(day.totals.carbs - goal.carbs).toDouble() / max(40, goal.carbs))
    return (0.5 * calorieFit + 0.3 * proteinFit + 0.2 * carbFit).times(100).roundToInt()
}

private fun kitchenNote(goal: Goal, date: LocalDate): String {
    val notes = when (goal) {
        Goal.LOSE -> listOf(
            "Deficitul este modest. O farfurie sărită face adesea următoarea masă mai dificilă.",
            "Foamea dinaintea unei mese planificate este un semnal, nu un test de voință.",
            "Privește tendința săptămânii — o singură dimineață nu spune toată povestea.",
        )
        Goal.MAINTAIN -> listOf(
            "Menținerea înseamnă farfurii adevărate, nu gustări pe fugă.",
            "Dacă prânzul se mută, mută și gustarea. Ziua se adună în continuare.",
            "Repetarea unei farfurii care ți-a plăcut este întotdeauna în regulă.",
        )
        Goal.GAIN -> listOf(
            "Surplusul vine dintr-o porție în plus, nu dintr-un obicei separat.",
            "Dacă farfuria pare mare, împarte-o în două și termin-o mai târziu.",
            "Somnul este cealaltă jumătate a progresului.",
        )
    }
    return notes[Math.floorMod(date.dayOfYear + goal.ordinal * 17, notes.size)]
}
