package ro.linden.diet

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class Goal(val title: String, val hint: String) {
    LOSE("Reducere", "Un deficit modest, cu farfurii sățioase"),
    MAINTAIN("Menținere", "Mănânci aproximativ cât consumi"),
    GAIN("Creștere", "Un surplus mic pentru a lua în greutate"),
}

enum class Sex { FEMALE, MALE }

enum class Activity(val title: String, val hint: String, val factor: Double) {
    SEDENTARY("La birou", "Puțină plimbare", 1.2),
    LIGHT("Ușor", "Mergi în majoritatea zilelor", 1.375),
    MODERATE("În mișcare", "Sau te antrenezi de aproximativ trei ori pe săptămână", 1.55),
    ACTIVE("Antrenament intens", "Majoritatea zilelor sau un job fizic", 1.725),
    ATHLETE("Atlet", "Două sesiuni pe zi sau muncă fizică grea", 1.9),
}

enum class FoodStyle(val title: String, val hint: String) {
    BALANCED("Echilibrat", "Fără reguli suplimentare"),
    MEDITERRANEAN("Mediteranean", "Pește, ulei de măsline și plante"),
    HIGH_PROTEIN("Ridicat în proteine", "Farfurii orientate spre proteină"),
    LOW_CARB("Cu puțini carbohidrați", "Mai puține amidonuri, mai multe grăsimi"),
    PESCATARIAN("Pescatarian", "Pește, fără carne"),
    VEGETARIAN("Vegetarian", "Ouăle și lactatele rămân"),
    VEGAN("Vegan", "Numai plante"),
}

enum class Allergen(val title: String) {
    DAIRY("Lactate"),
    EGGS("Ouă"),
    NUTS("Nuci"),
    GLUTEN("Gluten"),
    SOY("Soia"),
    FISH("Pește"),
    SHELLFISH("Crustacee"),
}

enum class MealSlot(val title: String, val shareThree: Double, val shareFour: Double) {
    BREAKFAST("Mic dejun", 0.30, 0.27),
    LUNCH("Prânz", 0.40, 0.36),
    DINNER("Cină", 0.30, 0.27),
    SNACK("Gustare", 0.0, 0.10),
}

data class Profile(
    val name: String,
    val goal: Goal,
    val sex: Sex,
    val age: Int,
    val heightCm: Int,
    val weightKg: Double,
    val activity: Activity,
    val style: FoodStyle,
    val exclusions: Set<Allergen>,
    val meals: Int,
)

data class Targets(
    val bmr: Int,
    val tdee: Int,
    val kcal: Int,
    val protein: Int,
    val carbs: Int,
    val fat: Int,
    val waterGlasses: Int,
)

data class Macros(val kcal: Int = 0, val protein: Int = 0, val carbs: Int = 0, val fat: Int = 0) {
    operator fun plus(other: Macros) = Macros(
        kcal + other.kcal,
        protein + other.protein,
        carbs + other.carbs,
        fat + other.fat,
    )
}

enum class FoodKind { PLANT, EGG, DAIRY, FISH, POULTRY, MEAT }

data class Food(
    val id: String,
    val name: String,
    val detail: String,
    val serving: String,
    val kind: FoodKind,
    val protein: Int,
    val carbs: Int,
    val fat: Int,
    val slots: Set<MealSlot>,
    val allergens: Set<Allergen> = emptySet(),
    val mediterranean: Boolean = false,
    val lowCarb: Boolean = false,
) {
    val kcal: Int get() = protein * 4 + carbs * 4 + fat * 9
}

data class Serving(val food: Food, val scale: Double)

data class PlannedMeal(
    val slot: MealSlot,
    val servings: List<Serving>,
    val macros: Macros,
    val optionCount: Int,
)

data class DayPlan(val date: LocalDate, val meals: List<PlannedMeal>, val totals: Macros)

data class ShopItem(
    val id: String,
    val name: String,
    val serving: String,
    val amount: Double,
    val group: String,
)

data class AppState(
    val profile: Profile? = null,
    val eaten: Set<String> = emptySet(),
    val swaps: Map<String, Int> = emptyMap(),
    val water: Map<String, Int> = emptyMap(),
    val shop: Set<String> = emptySet(),
    val weekSeed: Int = 1,
)

fun targets(profile: Profile): Targets {
    val sexConstant = if (profile.sex == Sex.MALE) 5 else -161
    val bmr = 10 * profile.weightKg + 6.25 * profile.heightCm - 5 * profile.age + sexConstant
    val tdee = bmr * profile.activity.factor
    val calories = when (profile.goal) {
        Goal.LOSE -> max(bmr, tdee * 0.82)
        Goal.MAINTAIN -> tdee
        Goal.GAIN -> tdee * 1.12
    }.div(10).roundToInt() * 10
    val protein = (profile.weightKg * if (profile.style == FoodStyle.HIGH_PROTEIN) 2.0 else if (profile.goal == Goal.GAIN) 1.6 else 1.8).roundToInt()
    val minimumFat = (profile.weightKg * 0.7).roundToInt()
    val proteinCalories = protein * 4
    var fat: Int
    var carbs: Int
    if (profile.style == FoodStyle.LOW_CARB) {
        val carbCap = min(100, (calories * 0.22 / 4).roundToInt())
        fat = max(minimumFat, ((calories - proteinCalories - carbCap * 4) / 9.0).roundToInt())
        carbs = max(0, ((calories - proteinCalories - fat * 9) / 4.0).roundToInt())
    } else {
        val fatRatio = if (profile.style == FoodStyle.HIGH_PROTEIN) 0.28 else 0.30
        fat = max(minimumFat, (calories * fatRatio / 9).roundToInt())
        carbs = ((calories - proteinCalories - fat * 9) / 4.0).roundToInt()
        if (carbs < 0) {
            fat = max(minimumFat, ((calories - proteinCalories) / 9.0).roundToInt())
            carbs = max(0, ((calories - proteinCalories - fat * 9) / 4.0).roundToInt())
        }
    }
    return Targets(
        bmr.roundToInt(),
        tdee.roundToInt(),
        calories,
        protein,
        carbs,
        fat,
        ((profile.weightKg * 35 / 250).roundToInt()).coerceIn(6, 12),
    )
}

private val foods = listOf(
    Food("oats", "Terci de ovăz cu fructe de pădure", "Fulgi de ovăz, lapte de ovăz și fructe", "1 bol", FoodKind.PLANT, 13, 58, 10, setOf(MealSlot.BREAKFAST), setOf(Allergen.GLUTEN), true),
    Food("yogurt", "Iaurt cu miere și semințe", "Iaurt grecesc, miere și semințe de dovleac", "1 bol", FoodKind.DAIRY, 26, 30, 10, setOf(MealSlot.BREAKFAST), setOf(Allergen.DAIRY), true),
    Food("omelette", "Omletă cu legume", "Ouă, ardei, verdețuri și ulei de măsline", "2 ouă", FoodKind.EGG, 24, 8, 22, setOf(MealSlot.BREAKFAST), setOf(Allergen.EGGS), true, true),
    Food("tofu-scramble", "Tofu jumări", "Tofu, spanac și turmeric", "1 tigaie", FoodKind.PLANT, 24, 11, 16, setOf(MealSlot.BREAKFAST), setOf(Allergen.SOY), false, true),
    Food("chia", "Budincă de chia", "Semințe de chia, lapte de cocos și fructe", "1 borcan", FoodKind.PLANT, 9, 28, 18, setOf(MealSlot.BREAKFAST), emptySet(), true),
    Food("skyr", "Skyr cu fructe de pădure", "Skyr simplu și fructe proaspete", "1 bol", FoodKind.DAIRY, 32, 22, 2, setOf(MealSlot.BREAKFAST), setOf(Allergen.DAIRY)),
    Food("polenta", "Mămăligă cu iaurt", "Mămăligă, iaurt și puțină miere", "1 bol", FoodKind.DAIRY, 14, 52, 10, setOf(MealSlot.BREAKFAST), setOf(Allergen.DAIRY)),
    Food("eggs-spinach", "Ouă cu spanac", "Ouă, spanac și ulei de măsline", "2 ouă", FoodKind.EGG, 20, 4, 22, setOf(MealSlot.BREAKFAST), setOf(Allergen.EGGS), true, true),
    Food("chicken-quinoa", "Pui cu quinoa", "Pui la grătar, quinoa și frunze verzi", "1 farfurie", FoodKind.POULTRY, 44, 40, 16, setOf(MealSlot.LUNCH, MealSlot.DINNER), emptySet(), true),
    Food("lentil-soup", "Supă de linte cu pâine", "Linte, legume și o felie de pâine", "1 bol", FoodKind.PLANT, 22, 64, 10, setOf(MealSlot.LUNCH), setOf(Allergen.GLUTEN), true),
    Food("salmon-beets", "Somon cu sfeclă", "Somon la cuptor, sfeclă și mărar", "1 farfurie", FoodKind.FISH, 38, 18, 30, setOf(MealSlot.LUNCH, MealSlot.DINNER), setOf(Allergen.FISH), true, true),
    Food("chickpea-feta", "Salată de năut cu feta", "Năut, feta, castravete și ulei de măsline", "1 bol", FoodKind.DAIRY, 20, 38, 26, setOf(MealSlot.LUNCH), setOf(Allergen.DAIRY), true),
    Food("turkey-zoodles", "Curcan cu dovlecel", "Curcan, dovlecel și roșii", "1 farfurie", FoodKind.POULTRY, 42, 12, 24, setOf(MealSlot.LUNCH, MealSlot.DINNER), emptySet(), false, true),
    Food("tofu-bowl", "Bol cu tofu și cereale", "Tofu, orez, varză și susan", "1 bol", FoodKind.PLANT, 26, 58, 16, setOf(MealSlot.LUNCH, MealSlot.DINNER), setOf(Allergen.SOY)),
    Food("steak-beans", "Friptură de vită cu fasole verde", "Friptură slabă, fasole verde și muștar", "1 farfurie", FoodKind.MEAT, 48, 10, 32, setOf(MealSlot.LUNCH, MealSlot.DINNER), emptySet(), false, true),
    Food("ciorba", "Ciorbă de legume", "Ciorbă de legume și mămăligă", "1 bol", FoodKind.PLANT, 12, 68, 12, setOf(MealSlot.LUNCH), emptySet(), true),
    Food("chicken-soup", "Supă de pui", "Pui, tăiței, smântână și mărar", "1 bol", FoodKind.POULTRY, 30, 40, 18, setOf(MealSlot.LUNCH), setOf(Allergen.GLUTEN, Allergen.DAIRY)),
    Food("tuna-salad", "Salată cu ton", "Ton, frunze verzi și ulei de măsline", "1 farfurie", FoodKind.FISH, 40, 6, 24, setOf(MealSlot.LUNCH, MealSlot.DINNER), setOf(Allergen.FISH), true, true),
    Food("cod-potato", "Cod cu cartofi", "Cod la cuptor, cartofi și mărar", "1 farfurie", FoodKind.FISH, 40, 44, 14, setOf(MealSlot.LUNCH, MealSlot.DINNER), setOf(Allergen.FISH), true),
    Food("roast-chicken", "Pui la cuptor cu morcovi", "Pui, morcovi și cimbru", "1 farfurie", FoodKind.POULTRY, 46, 22, 26, setOf(MealSlot.DINNER), emptySet(), true),
    Food("eggplant", "Vinete cu mămăligă", "Tocăniță de vinete și mămăligă", "1 farfurie", FoodKind.PLANT, 12, 66, 16, setOf(MealSlot.LUNCH, MealSlot.DINNER)),
    Food("pork-cabbage", "Porc cu varză", "Mușchiuleț de porc, varză și măr", "1 farfurie", FoodKind.MEAT, 44, 18, 28, setOf(MealSlot.DINNER), emptySet(), false, true),
    Food("chili", "Chili de curcan", "Curcan, ardei și fasole", "1 bol", FoodKind.POULTRY, 46, 28, 16, setOf(MealSlot.LUNCH, MealSlot.DINNER)),
    Food("stuffed-peppers", "Ardei umpluți", "Vită, orez și ardei", "1 farfurie", FoodKind.MEAT, 34, 48, 22, setOf(MealSlot.DINNER)),
    Food("mushrooms", "Ciuperci cu conopidă", "Ciuperci coapte, conopidă și ulei de măsline", "1 farfurie", FoodKind.PLANT, 12, 14, 26, setOf(MealSlot.LUNCH, MealSlot.DINNER), emptySet(), true, true),
    Food("chickpea-curry", "Curry de năut", "Năut, roșii și orez", "1 farfurie", FoodKind.PLANT, 18, 74, 16, setOf(MealSlot.LUNCH, MealSlot.DINNER)),
    Food("beans", "Iahnie de fasole", "Fasole, ceapă și boia", "1 bol", FoodKind.PLANT, 22, 58, 14, setOf(MealSlot.LUNCH, MealSlot.DINNER)),
    Food("berries", "Fructe de pădure", "O cană de fructe de pădure", "1 cană", FoodKind.PLANT, 1, 16, 0, setOf(MealSlot.BREAKFAST, MealSlot.SNACK), emptySet(), true),
    Food("boiled-eggs", "Ouă fierte", "Două ouă și puțină sare", "2 ouă", FoodKind.EGG, 13, 1, 11, setOf(MealSlot.BREAKFAST, MealSlot.SNACK), setOf(Allergen.EGGS), false, true),
    Food("walnuts", "Nuci", "Un pumn mic", "30 g", FoodKind.PLANT, 4, 4, 18, setOf(MealSlot.BREAKFAST, MealSlot.SNACK), setOf(Allergen.NUTS), true, true),
    Food("apple-almond", "Măr cu unt de migdale", "Măr proaspăt și unt de migdale", "1 măr", FoodKind.PLANT, 5, 24, 12, setOf(MealSlot.SNACK), setOf(Allergen.NUTS), true),
    Food("skyr-cup", "Pahar de skyr", "Skyr simplu", "1 pahar", FoodKind.DAIRY, 22, 6, 1, setOf(MealSlot.BREAKFAST, MealSlot.SNACK), setOf(Allergen.DAIRY), false, true),
    Food("hummus", "Hummus cu morcovi", "Hummus și bastonașe de morcov", "1 cană", FoodKind.PLANT, 6, 18, 10, setOf(MealSlot.LUNCH, MealSlot.SNACK), emptySet(), true),
    Food("edamame", "Edamame", "Edamame la abur", "1 bol", FoodKind.PLANT, 16, 10, 6, setOf(MealSlot.SNACK), setOf(Allergen.SOY), false, true),
    Food("apple", "Măr", "Un măr proaspăt", "1 măr", FoodKind.PLANT, 0, 22, 0, setOf(MealSlot.SNACK), emptySet(), true),
    Food("protein-shake", "Shake proteic cu lapte", "Lapte și pudră proteică", "1 pahar", FoodKind.DAIRY, 30, 8, 3, setOf(MealSlot.SNACK), setOf(Allergen.DAIRY), false, true),
)

fun planWeek(profile: Profile, anchor: LocalDate, state: AppState): List<DayPlan> {
    val goal = targets(profile)
    val weekStart = anchor.with(DayOfWeek.MONDAY)
    return (0..6).map { offset ->
        val date = weekStart.plusDays(offset.toLong())
        val used = mutableSetOf<String>()
        val slots = if (profile.meals == 4) MealSlot.entries else MealSlot.entries.filter { it != MealSlot.SNACK }
        val meals = slots.map { slot ->
            val candidates = candidates(profile, slot, goal)
            if (candidates.isEmpty()) return@map PlannedMeal(slot, emptyList(), Macros(), 0)
            val key = mealKey(date, slot)
            val baseIndex = Math.floorMod(date.toEpochDay().toInt() + state.weekSeed * 37 + slot.ordinal * 13, candidates.size)
            val swap = state.swaps[key] ?: 0
            val chosen = (0 until candidates.size)
                .map { candidates[(baseIndex + swap + it) % candidates.size] }
                .firstOrNull { it.id !in used } ?: candidates[(baseIndex + swap) % candidates.size]
            used += chosen.id
            val share = if (profile.meals == 4) slot.shareFour else slot.shareThree
            val mealTarget = goal.kcal * share
            val scale = (mealTarget / max(1, chosen.kcal)).coerceIn(0.75, 1.8)
            val macros = Macros(
                (chosen.kcal * scale).roundToInt(),
                (chosen.protein * scale).roundToInt(),
                (chosen.carbs * scale).roundToInt(),
                (chosen.fat * scale).roundToInt(),
            )
            PlannedMeal(slot, listOf(Serving(chosen, scale)), macros, candidates.size)
        }
        DayPlan(date, meals, meals.fold(Macros()) { total, meal -> total + meal.macros })
    }
}

private fun candidates(profile: Profile, slot: MealSlot, goal: Targets): List<Food> {
    val available = foods.filter { food ->
        slot in food.slots &&
            food.allergens.none { it in profile.exclusions } &&
            when (profile.style) {
                FoodStyle.VEGAN -> food.kind == FoodKind.PLANT
                FoodStyle.VEGETARIAN -> food.kind in setOf(FoodKind.PLANT, FoodKind.EGG, FoodKind.DAIRY)
                FoodStyle.PESCATARIAN -> food.kind !in setOf(FoodKind.POULTRY, FoodKind.MEAT)
                FoodStyle.MEDITERRANEAN -> food.kind != FoodKind.MEAT
                else -> true
            }
    }
    val strict = available.filter { food ->
        (profile.style != FoodStyle.LOW_CARB || food.lowCarb) &&
            (profile.style != FoodStyle.MEDITERRANEAN || food.mediterranean || slot == MealSlot.SNACK)
    }
    val options = if (strict.size >= 2) strict else available
    val idealCalories = goal.kcal * if (profile.meals == 4) slot.shareFour else slot.shareThree
    return options.sortedWith(
        compareBy<Food> { food ->
            abs(food.kcal - idealCalories).toDouble() -
                if (profile.style == FoodStyle.HIGH_PROTEIN) food.protein * 3.0 else 0.0
        }.thenBy { it.id },
    )
}

fun mealKey(date: LocalDate, slot: MealSlot) = "${date}:$slot"
fun formatAmount(amount: Double): String {
    val rounded = (amount * 10).roundToInt() / 10.0
    return if (rounded % 1.0 == 0.0) rounded.toInt().toString() else String.format(Locale.ROOT, "%.1f", rounded)
}

fun shoppingList(week: List<DayPlan>): List<ShopItem> {
    val groups = mapOf(
        FoodKind.PLANT to "Plante și produse de bază",
        FoodKind.EGG to "Ouă și lactate",
        FoodKind.DAIRY to "Ouă și lactate",
        FoodKind.FISH to "Pește",
        FoodKind.POULTRY to "Pui și carne",
        FoodKind.MEAT to "Pui și carne",
    )
    val totals = linkedMapOf<String, ShopItem>()
    week.flatMap { it.meals }.flatMap { it.servings }.forEach { serving ->
        val food = serving.food
        val existing = totals[food.id]
        totals[food.id] = if (existing == null) {
            ShopItem(food.id, food.name, food.serving, serving.scale, groups.getValue(food.kind))
        } else existing.copy(amount = existing.amount + serving.scale)
    }
    val groupOrder = listOf("Plante și produse de bază", "Ouă și lactate", "Pește", "Pui și carne")
    return totals.values.sortedWith(
        compareBy<ShopItem> { groupOrder.indexOf(it.group) }.thenBy { it.name },
    )
}

fun dateLabel(date: LocalDate, pattern: String = "EEEE, d MMMM"): String =
    date.format(DateTimeFormatter.ofPattern(pattern, Locale("ro", "RO")))

private const val PREFS = "linden-diet"
private const val STATE_KEY = "state"

fun loadAppState(context: Context): AppState {
    val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(STATE_KEY, null) ?: return AppState()
    return try {
        val root = JSONObject(raw)
        val profileJson = root.optJSONObject("profile")
        val profile = profileJson?.let {
            Profile(
                name = it.getString("name"),
                goal = Goal.valueOf(it.getString("goal")),
                sex = Sex.valueOf(it.getString("sex")),
                age = it.getInt("age"),
                heightCm = it.getInt("heightCm"),
                weightKg = it.getDouble("weightKg"),
                activity = Activity.valueOf(it.getString("activity")),
                style = FoodStyle.valueOf(it.getString("style")),
                exclusions = it.getJSONArray("exclusions").toStringSet().map { id -> Allergen.valueOf(id) }.toSet(),
                meals = it.getInt("meals"),
            )
        }
        AppState(
            profile = profile,
            eaten = root.optJSONArray("eaten").toStringSet(),
            swaps = root.optJSONObject("swaps").toIntMap(),
            water = root.optJSONObject("water").toIntMap(),
            shop = root.optJSONArray("shop").toStringSet(),
            weekSeed = root.optInt("weekSeed", 1),
        )
    } catch (error: JSONException) {
        Log.e("Linden", "Nu s-au putut citi datele salvate.", error)
        AppState()
    } catch (error: IllegalArgumentException) {
        Log.e("Linden", "Datele salvate conțin opțiuni necunoscute.", error)
        AppState()
    }
}

fun saveAppState(context: Context, state: AppState) {
    val root = JSONObject()
    val profile = state.profile
    if (profile != null) {
        root.put("profile", JSONObject()
            .put("name", profile.name)
            .put("goal", profile.goal.name)
            .put("sex", profile.sex.name)
            .put("age", profile.age)
            .put("heightCm", profile.heightCm)
            .put("weightKg", profile.weightKg)
            .put("activity", profile.activity.name)
            .put("style", profile.style.name)
            .put("exclusions", JSONArray(profile.exclusions.map { it.name }))
            .put("meals", profile.meals))
    } else {
        root.put("profile", JSONObject.NULL)
    }
    root.put("eaten", JSONArray(state.eaten))
        .put("swaps", JSONObject(state.swaps))
        .put("water", JSONObject(state.water))
        .put("shop", JSONArray(state.shop))
        .put("weekSeed", state.weekSeed)
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(STATE_KEY, root.toString()).apply()
}

private fun JSONArray?.toStringSet(): Set<String> =
    if (this == null) emptySet() else (0 until length()).mapNotNull { optString(it).takeIf(String::isNotBlank) }.toSet()

private fun JSONObject?.toIntMap(): Map<String, Int> {
    if (this == null) return emptyMap()
    return keys().asSequence().associateWith { key -> optInt(key) }
}

fun toggleKey(keys: Set<String>, key: String): Set<String> =
    if (key in keys) keys - key else keys + key

fun defaultProfile(label: String): Profile = when (label) {
    "Mihai" -> Profile(
        "Mihai", Goal.MAINTAIN, Sex.MALE, 41, 182, 88.0, Activity.ACTIVE,
        FoodStyle.HIGH_PROTEIN, setOf(Allergen.GLUTEN), 4,
    )
    else -> Profile(
        "Ana", Goal.LOSE, Sex.FEMALE, 34, 168, 74.0, Activity.MODERATE,
        FoodStyle.MEDITERRANEAN, emptySet(), 4,
    )
}
