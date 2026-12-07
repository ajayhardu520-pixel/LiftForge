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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
data class LoggedSet(val id: Long = System.currentTimeMillis(), val exerciseName: String, val muscle: String, val weight: Double, val reps: Int, val rpe: Float, val setType: SetType, val est1RM: Double, val liftScore: Int)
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

    MaterialTheme(colorScheme = darkColorScheme(primary = accent, background = Color(0xFF0B0E14), surface = Color(0xFF151A24), onBackground = Color.White, onSurface = Color.White)) {
        Scaffold(
            topBar = {
                Row(Modifier.fillMaxWidth().background(Color(0xFF11151E)).padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("LIFTFORGE", fontWeight = FontWeight.Black, fontSize = 18.sp, color = accent)
                            Spacer(Modifier.width(8.dp))
                            Text("${rank.title.uppercase()} • $overall LP", color = rank.color, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(rank.color.copy(0.2f)).padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                        Text("LVL ${(state.xp / 500) + 1} • ${state.equippedTitle}", color = Color.Gray, fontSize = 12.sp)
                    }
                    Row {
                    }
                }
            }
        }
        items(state.logs.take(15)) { s ->
            val rk = RankTier.fromScore(s.liftScore)
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF151A24))) {
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("${s.setType.label} • ${s.exerciseName}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("${s.weight}${state.unit} × ${s.reps} • RPE ${s.rpe.roundToInt()} • 1RM ${String.format(Locale.US, "%.1f", s.est1RM)}", fontSize = 11.sp, color = Color.Gray)
                    }
                    Text("${rk.title} (${s.liftScore})", color = rk.color, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
    if (customDlg) {
        var cn by remember { mutableStateOf("") }; var cm by remember { mutableStateOf("Chest") }
        AlertDialog(onDismissRequest = { customDlg = false }, title = { Text("New Exercise") }, text = {
            Column { OutlinedTextField(cn, { cn = it }, label = { Text("Name") }); OutlinedTextField(cm, { cm = it }, label = { Text("Muscle") }) }
        }, confirmButton = { Button(onClick = { if (cn.isNotBlank()) { val ex = ExerciseDef("c_${System.currentTimeMillis()}", cn.trim(), cm.trim(), 1.5); onUpdate(state.copy(customExercises = state.customExercises + ex)); selEx = ex; customDlg = false } }) { Text("Save") } })
    }
    if (aiDlg) {
        val weak = listOf("Chest", "Back", "Quads", "Shoulders", "Arms", "Hamstrings").minByOrNull { m -> state.logs.count { it.muscle == m } } ?: "Back"
        val sug = allEx.filter { it.muscle == weak }.take(3)
        AlertDialog(onDismissRequest = { aiDlg = false }, title = { Text("AI Weak-Point Coach: $weak") }, text = {
            Column { sug.forEach { Text("• ${it.name}: 4×8–12 (RPE 8)") } }
        }, confirmButton = { Button(onClick = { if (sug.isNotEmpty()) selEx = sug.first(); aiDlg = false }) { Text("Start") } })
    }
}

@Composable
fun BodyTab(state: AppState, accent: Color) {
    val muscles = listOf("Chest", "Back", "Shoulders", "Arms", "Quads", "Hamstrings", "Calves", "Core")
    val setsMap = muscles.associateWith { m -> state.logs.count { it.muscle.equals(m, true) } }
    LazyColumn(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF151A24))) {
                Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("MUSCLE HEATMAP & RECOVERY", fontWeight = FontWeight.Black)
                    Spacer(Modifier.height(8.dp))
                    Canvas(Modifier.size(180.dp, 230.dp)) {
                        fun c(m: String) = when (setsMap[m] ?: 0) { 0 -> Color(0xFF2E384D); in 1..3 -> Color(0xFF00E676); in 4..6 -> Color(0xFFFFD600); else -> Color(0xFFFF1744) }
                        val cx = size.width / 2f
                        drawCircle(Color(0xFF3E4A61), 18f, Offset(cx, 24f))
                        drawCircle(c("Shoulders"), 16f, Offset(cx - 44f, 60f)); drawCircle(c("Shoulders"), 16f, Offset(cx + 44f, 60f))
                        drawRect(c("Chest"), Offset(cx - 30f, 50f), Size(60f, 30f))
                        drawRect(c("Core"), Offset(cx - 24f, 84f), Size(48f, 40f))
                        drawRect(c("Arms"), Offset(cx - 54f, 80f), Size(16f, 54f)); drawRect(c("Arms"), Offset(cx + 38f, 80f), Size(16f, 54f))
                        drawRect(c("Quads"), Offset(cx - 28f, 130f), Size(24f, 50f)); drawRect(c("Quads"), Offset(cx + 4f, 130f), Size(24f, 50f))
                        drawRect(c("Calves"), Offset(cx - 24f, 186f), Size(18f, 40f)); drawRect(c("Calves"), Offset(cx + 6f, 186f), Size(18f, 40f))
                    }
                }
            }
        }
        items(muscles) { m ->
            val rec = (100 - ((setsMap[m] ?: 0) * 12)).coerceIn(15, 100)
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF151A24))) {
                Column(Modifier.padding(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(m, fontWeight = FontWeight.Bold); Text("Recovery: $rec%", color = accent, fontSize = 12.sp) }
                    LinearProgressIndicator(progress = { rec / 100f }, modifier = Modifier.fillMaxWidth().height(8.dp))
                }
            }
        }
    }
}

@Composable
fun RanksTab(state: AppState, accent: Color, onUpdate: (AppState) -> Unit) {
    val ctx = LocalContext.current
    var bwIn by remember { mutableStateOf(state.bodyweight.toString()) }
    var jsonIn by remember { mutableStateOf("") }
    var backupDlg by remember { mutableStateOf(false) }
    val score = if (state.logs.isEmpty()) 100 else state.logs.groupBy { it.exerciseName }.values.map { it.maxOf { s -> s.liftScore } }.average().roundToInt()
    val board = listOf(Triple("Atlas_99", 965, RankTier.OLYMPIAN), Triple("Valkyrie", 880, RankTier.TITAN), Triple("Kratos", 760, RankTier.CHAMPION), Triple("${state.userName} (You)", score, RankTier.fromScore(score)), Triple("GymShark", 410, RankTier.GOLD)).sortedByDescending { it.second }

    LazyColumn(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF151A24))) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("BODYWEIGHT & UNITS", fontWeight = FontWeight.Black)
                        IconButton(onClick = { backupDlg = true }) { Icon(Icons.Default.CloudSync, "Backup", tint = accent) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(bwIn, { bwIn = it }, label = { Text("Weight (${state.unit})") }, modifier = Modifier.weight(1f), singleLine = true)
                        Button(onClick = { bwIn.toDoubleOrNull()?.let { if (it > 20) { val d = SimpleDateFormat("dd MMM", Locale.US).format(Date()); onUpdate(state.copy(bodyweight = it, weightHistory = (state.weightHistory + WeightLog(d, it)).takeLast(12))) } } }) { Text("Save") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = state.unit == "kg", onClick = { onUpdate(state.copy(unit = if (state.unit == "kg") "lbs" else "kg")) }, label = { Text(state.unit.uppercase()) })
                        FilterChip(selected = state.isMale, onClick = { onUpdate(state.copy(isMale = !state.isMale)) }, label = { Text(if (state.isMale) "Male" else "Female") })
                    }
                    if (state.weightHistory.size >= 2) {
                        Canvas(Modifier.fillMaxWidth().height(80.dp)) {
                            val pts = state.weightHistory.map { it.weight.toFloat() }
                            val minW = (pts.minOrNull() ?: 50f) - 2f; val span = max((pts.maxOrNull() ?: 100f) + 2f - minW, 1f)
                            val dx = size.width / max(pts.size - 1, 1); val path = Path()
                            pts.forEachIndexed { i, w -> val x = i * dx; val y = size.height - ((w - minW) / span) * size.height; if (i == 0) path.moveTo(x, y) else path.lineTo(x, y); drawCircle(accent, 5f, Offset(x, y)) }
                            drawPath(path, accent, style = Stroke(3f))
                        }
                    }
                }
            }
        }
        items(board.indices.toList()) { i ->
            val (n, lp, t) = board[i]
            Card(colors = CardDefaults.cardColors(containerColor = if (n.contains("(You)")) accent.copy(0.2f) else Color(0xFF151A24))) {
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) { Text("#${i + 1} $n", fontWeight = FontWeight.Bold); Text("${t.title} • $lp LP", color = t.color, fontWeight = FontWeight.Bold) }
            }
        }
    }
    if (backupDlg) {
        AlertDialog(onDismissRequest = { backupDlg = false }, title = { Text("Backup & Restore") }, text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("LF", Store.gson.toJson(state))); Toast.makeText(ctx, "Copied!", Toast.LENGTH_SHORT).show() }) { Text("Copy Backup JSON") }
                OutlinedTextField(jsonIn, { jsonIn = it }, label = { Text("Paste Backup JSON") }, maxLines = 3)
            }
        }, confirmButton = { Button(onClick = { try { Store.gson.fromJson(jsonIn.trim(), AppState::class.java)?.let { onUpdate(it); backupDlg = false } } catch (_: Exception) {} }) { Text("Restore") } })
    }
}

@Composable
fun QuestsTab(state: AppState, accent: Color, onUpdate: (AppState) -> Unit) {
    LazyColumn(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("DAILY QUESTS & EGGS SHOP", fontWeight = FontWeight.Black, fontSize = 16.sp) }
        item {
            val done = state.logs.size >= 3
            val claimed = state.claimedQuestIds.contains("q1")
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF151A24))) {
                Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    
