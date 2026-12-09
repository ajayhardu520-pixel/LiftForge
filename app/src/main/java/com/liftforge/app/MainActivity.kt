package com.liftforge.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.gson.Gson
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class RankTier(val title: String, val minScore: Int, val color: Color) {
    WOOD("Wood", 0, Color(0xFF8D6E63)),
    BRONZE("Bronze", 120, Color(0xFFCD7F32)),
    SILVER("Silver", 240, Color(0xFFB0BEC5)),
    GOLD("Gold", 360, Color(0xFFFFD54F)),
    PLATINUM("Platinum", 480, Color(0xFF4DD0E1)),
    DIAMOND("Diamond", 600, Color(0xFF42A5F5)),
    CHAMPION("Champion", 720, Color(0xFFAB47BC)),
    TITAN("Titan", 840, Color(0xFFFF7043)),
    OLYMPIAN("Olympian", 940, Color(0xFFFF1744));

    companion object {
        fun fromScore(score: Int): RankTier = entries.lastOrNull { score >= it.minScore } ?: WOOD
    }
}

enum class SetType(val label: String, val badgeColor: Color) {
    WORKING("W", Color(0xFF4CAF50)),
    WARMUP("WU", Color(0xFFFFB74D)),
    DROP("D", Color(0xFF29B6F6)),
    FAILURE("F", Color(0xFFEF5350))
}

data class ExerciseDef(val id: String, val name: String, val muscle: String, val bwRef: Double)
data class LoggedSet(
    val id: Long = System.currentTimeMillis(),
    val exerciseName: String,
    val muscle: String,
    val weight: Double,
    val reps: Int,
    val rpe: Float,
    val setType: SetType,
    val est1RM: Double,
    val liftScore: Int
)
data class WeightLog(val dateLabel: String, val weight: Double)
data class MealEntry(val id: Long = System.currentTimeMillis(), val name: String, val calories: Int, val protein: Int)

data class AppState(
    val userName: String = "Athlete",
    val unit: String = "kg",
    val bodyweight: Double = 75.0,
    val isMale: Boolean = true,
    val xp: Int = 450,
    val eggs: Int = 120,
    val streakDays: Int = 5,
    val streakShields: Int = 1,
    val equippedTitle: String = "Iron Novice",
    val activeThemeIndex: Int = 0,
    val calorieGoal: Int = 2500,
    val proteinGoal: Int = 160,
    val waterGlasses: Int = 4,
    val logs: List<LoggedSet> = emptyList(),
    val weightHistory: List<WeightLog> = listOf(WeightLog("Start", 75.0)),
    val customExercises: List<ExerciseDef> = emptyList(),
    val meals: List<MealEntry> = emptyList(),
    val ownedShopIds: List<String> = listOf("title_novice"),
    val claimedQuestIds: List<String> = emptyList()
)

val DEFAULT_EXERCISES = listOf(
    ExerciseDef("bench", "Barbell Bench Press", "Chest", 1.75),
    ExerciseDef("inc_bench", "Incline Barbell Bench", "Chest", 1.50),
    ExerciseDef("inc_db", "Incline Dumbbell Press", "Chest", 1.40),
    ExerciseDef("flat_db", "Flat Dumbbell Press", "Chest", 1.55),
    ExerciseDef("dip", "Weighted Chest Dips", "Chest", 1.65),
    ExerciseDef("pec_deck", "Pec Deck Fly", "Chest", 1.25),
    ExerciseDef("cable_fly", "Cable Crossover", "Chest", 0.90),
    ExerciseDef("pushup", "Weighted Push-Up", "Chest", 1.45),
    ExerciseDef("dl", "Conventional Deadlift", "Back", 2.65),
    ExerciseDef("sumo", "Sumo Deadlift", "Back", 2.65),
    ExerciseDef("pullup", "Weighted Pull-Up", "Back", 1.55),
    ExerciseDef("chinup", "Weighted Chin-Up", "Back", 1.60),
    ExerciseDef("bb_row", "Barbell Bent-Over Row", "Back", 1.45),
    ExerciseDef("pendlay", "Pendlay Row", "Back", 1.40),
    ExerciseDef("lat_pull", "Wide Lat Pulldown", "Back", 1.35),
    ExerciseDef("seat_row", "Seated Cable Row", "Back", 1.40),
    ExerciseDef("db_row", "Single-Arm DB Row", "Back", 0.85),
    ExerciseDef("tbar", "T-Bar Row", "Back", 1.35),
    ExerciseDef("squat", "Barbell Back Squat", "Quads", 2.25),
    ExerciseDef("front_sq", "Barbell Front Squat", "Quads", 1.85),
    ExerciseDef("hack_sq", "Hack Squat Machine", "Quads", 2.60),
    ExerciseDef("leg_press", "45-Deg Leg Press", "Quads", 3.50),
    ExerciseDef("bulgarian", "Bulgarian Split Squat", "Quads", 1.20),
    ExerciseDef("leg_ext", "Leg Extension", "Quads", 1.35),
    ExerciseDef("goblet", "Goblet Squat", "Quads", 0.90),
    ExerciseDef("rdl", "Romanian Deadlift", "Hamstrings", 2.00),
    ExerciseDef("ly_curl", "Lying Leg Curl", "Hamstrings", 1.05),
    ExerciseDef("seat_curl", "Seated Leg Curl", "Hamstrings", 1.15),
    ExerciseDef("thrust", "Barbell Hip Thrust", "Hamstrings", 2.50),
    ExerciseDef("gm", "Barbell Good Morning", "Hamstrings", 1.35),
    ExerciseDef("ohp", "Overhead Barbell Press", "Shoulders", 1.15),
    ExerciseDef("db_ohp", "Seated DB Shoulder Press", "Shoulders", 1.05),
    ExerciseDef("arnold", "Arnold Press", "Shoulders", 0.95),
    ExerciseDef("lat_raise", "Dumbbell Lateral Raise", "Shoulders", 0.45),
    ExerciseDef("cab_lat", "Cable Lateral Raise", "Shoulders", 0.40),
    ExerciseDef("face_pull", "Rope Face Pull", "Shoulders", 0.65),
    ExerciseDef("rev_pec", "Reverse Pec Deck", "Shoulders", 0.80),
    ExerciseDef("ez_curl", "EZ-Bar Bicep Curl", "Arms", 0.85),
    ExerciseDef("bb_curl", "Standing Barbell Curl", "Arms", 0.85),
    ExerciseDef("inc_curl", "Incline Dumbbell Curl", "Arms", 0.60),
    ExerciseDef("hammer", "Hammer Curl", "Arms", 0.70),
    ExerciseDef("preacher", "Preacher Curl", "Arms", 0.75),
    ExerciseDef("tri_push", "Cable Tricep Pushdown", "Arms", 0.90),
    ExerciseDef("skull", "EZ-Bar Skullcrusher", "Arms", 0.85),
    ExerciseDef("oh_tri", "Overhead Tricep Ext", "Arms", 0.80),
    ExerciseDef("cg_bench", "Close-Grip Bench Press", "Arms", 1.50),
    ExerciseDef("calf", "Standing Calf Raise", "Calves", 2.10),
    ExerciseDef("seat_calf", "Seated Calf Raise", "Calves", 1.40),
    ExerciseDef("crunch", "Weighted Cable Crunch", "Core", 1.00),
    ExerciseDef("leg_raise", "Hanging Leg Raise", "Core", 0.80),
    ExerciseDef("ab_wheel", "Ab Wheel Rollout", "Core", 0.85)
)

fun calc1RM(w: Double, r: Int): Double = if (r <= 1) w else w * (36.0 / (37.0 - min(r, 30)))

fun calcScore(est1RM: Double, bw: Double, ref: Double, male: Boolean): Int {
    val target = max(bw, 35.0) * ref * (if (male) 1.0 else 0.72)
    return ((est1RM / target) * 950.0).roundToInt().coerceIn(1, 1000)
}

object Store {
    val gson = Gson()
    fun load(ctx: Context): AppState = try {
        val j = ctx.getSharedPreferences("lf", Context.MODE_PRIVATE).getString("s", null)
        if (j != null) gson.fromJson(j, AppState::class.java) ?: AppState() else AppState()
    } catch (_: Exception) { AppState() }

    fun save(ctx: Context, s: AppState) {
        ctx.getSharedPreferences("lf", Context.MODE_PRIVATE).edit().putString("s", gson.toJson(s)).apply()
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { LiftForgeApp() }
    }
}

@Composable
fun LiftForgeApp() {
    val ctx = LocalContext.current
    var state by remember { mutableStateOf(Store.load(ctx)) }
    var tab by remember { mutableIntStateOf(0) }
    fun update(s: AppState) { state = s; Store.save(ctx, s) }

    val accents = listOf(Color(0xFF00E5FF), Color(0xFFFF3D00), Color(0xFF76FF03), Color(0xFFD500F9))
    val accent = accents[state.activeThemeIndex % accents.size]
    val overall = if (state.logs.isEmpty()) 100 else state.logs.groupBy { it.exerciseName }.values.map { it.maxOf { s -> s.liftScore } }.average().roundToInt()
    val rank = RankTier.fromScore(overall)

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = accent,
            background = Color(0xFF0B0E14),
            surface = Color(0xFF151A24),
            onBackground = Color.White,
            onSurface = Color.White
        )
    ) {
        Scaffold(
            topBar = {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF11151E))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("LIFTFORGE", fontWeight = FontWeight.Black, fontSize = 18.sp, color = accent)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "${rank.title.uppercase()} • $overall LP",
                                color = rank.color,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                                                  .clip(RoundedCornerShape(6.dp))
                                    .background(rank.color.copy(0.2f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text("LVL ${(state.xp / 500) + 1} • ${state.equippedTitle}", color = Color.Gray, fontSize = 12.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("🔥 ${state.streakDays}d", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("🥚 ${state.eggs}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFFFFD54F))
                    }
                }
            },
            bottomBar = {
                NavigationBar(containerColor = Color(0xFF11151E)) {
                    val items = listOf(
                        "Train" to Icons.Default.FitnessCenter,
                        "Body" to Icons.Default.AccessibilityNew,
                        "Ranks" to Icons.Default.EmojiEvents,
                        "Quests" to Icons.Default.Star,
                        "Fuel" to Icons.Default.LocalFireDepartment
                    )
                    items.forEachIndexed { idx, (label, icon) ->
                        NavigationBarItem(
                            selected = tab == idx,
                            onClick = { tab = idx },
                            icon = { Icon(icon, label) },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }
            }
        ) { pad ->
            Box(Modifier.padding(pad).fillMaxSize().background(Color(0xFF0B0E14))) {
                when (tab) {
                    0 -> WorkoutTab(state, accent, ::update)
                    1 -> BodyTab(state, accent)
                    2 -> RanksTab(state, accent, ::update)
                    3 -> QuestsTab(state, accent, ::update)
                    4 -> FuelTab(state, accent, ::update)
                }
            }
        }
    }
}

@Composable
fun WorkoutTab(state: AppState, accent: Color, onUpdate: (AppState) -> Unit) {
    val allEx = remember(state.customExercises) { DEFAULT_EXERCISES + state.customExercises }
    var selMuscle by remember { mutableStateOf("All") }
    var selEx by remember { mutableStateOf(allEx.first()) }
    var weightIn by remember { mutableStateOf("60") }
    var repsIn by remember { mutableStateOf("8") }
    var rpe by remember { mutableFloatStateOf(8f) }
    var setType by remember { mutableStateOf(SetType.WORKING) }
    var timerSec by remember { mutableIntStateOf(0) }
    var timerRunning by remember { mutableStateOf(false) }
    var customDlg by remember { mutableStateOf(false) }
    var aiDlg by remember { mutableStateOf(false) }

    LaunchedEffect(timerRunning) {
        while (timerRunning && timerSec > 0) {
            delay(1000L)
            timerSec--
            if (timerSec == 0) timerRunning = false
        }
    }

    val filtered = if (selMuscle == "All") allEx else allEx.filter { it.muscle == selMuscle }
    val muscles = listOf("All", "Chest", "Back", "Quads", "Hamstrings", "Shoulders", "Arms", "Calves", "Core")

    LazyColumn(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { aiDlg = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Star, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("AI Coach", fontSize = 12.sp)
                }
                OutlinedButton(onClick = { customDlg = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Add, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Custom Exercise", fontSize = 12.sp)
                }
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(muscles) { m ->
                    FilterChip(selected = selMuscle == m, onClick = { selMuscle = m }, label = { Text(m, fontSize = 12.sp) })
                }
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(filtered) { ex ->
                    FilterChip(
                        selected = selEx.id == ex.id,
                        onClick = { selEx = ex },
                        label = { Text(ex.name, fontSize = 12.sp) }
                    )
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF151A24))) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(selEx.name, fontWeight = FontWeight.Black, fontSize = 16.sp, color = accent)
                        Text(selEx.muscle, color = Color.Gray, fontSize = 12.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SetType.entries.forEach { st ->
                            FilterChip(
                                selected = setType == st,
                                onClick = { setType = st },
                                label = { Text(st.label, fontWeight = FontWeight.Bold) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = weightIn,
                            onValueChange = { weightIn = it },
                            label = { Text("Weight (${state.unit})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = repsIn,
                            onValueChange = { repsIn = it },
                            label = { Text("Reps") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                    Column {
                        Text("RPE: ${rpe.roundToInt()} / 10", fontSize = 12.sp, color = Color.Gray)
                        Slider(value = rpe, onValueChange = { rpe = it }, valueRange = 5f..10f, steps = 4)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = {
                                val w = weightIn.toDoubleOrNull() ?: 0.0
                                val r = repsIn.toIntOrNull() ?: 0
                                if (w > 0 && r > 0) {
                                    val e1rm = calc1RM(w, r)
                                    val sc = calcScore(e1rm, state.bodyweight, selEx.bwRef, state.isMale)
                                    val entry = LoggedSet(
                                        exerciseName = selEx.name,
                                        muscle = selEx.muscle,
                                        weight = w,
                                        reps = r,
                                        rpe = rpe,
                                        setType = setType,
                                        est1RM = e1rm,
                                        liftScore = sc
                                    )
                                    onUpdate(
                                        state.copy(
                                            logs = listOf(entry) + state.logs,
                                            xp = state.xp + 35,
                                            eggs = state.eggs + 10
                                        )
                                    )
                                    timerSec = 90
                                    timerRunning = true
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("LOG SET (+35 XP)", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(onClick = {
                            if (timerRunning) timerRunning = false else { timerSec = 90; timerRunning = true }
                        }) {
                            Text(if (timerRunning) "⏱ ${timerSec}s" else "Rest 90s", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
        items(state.logs.take(15)) { s ->
            val rk = RankTier.fromScore(s.liftScore)
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF151A24))) {
                Row(
                    Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("${s.setType.label} • ${s.exerciseName}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(
  
