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
        fun fromScore(score: Int): RankTier =
            entries.lastOrNull { score >= it.minScore } ?: WOOD
    }
}

enum class SetType(val label: String, val badgeColor: Color) {
    WORKING("W", Color(0xFF4CAF50)),
    WARMUP("WU", Color(0xFFFFB74D)),
    DROP("D", Color(0xFF29B6F6)),
    FAILURE("F", Color(0xFFEF5350))
}

data class ExerciseDef(
    val id: String,
    val name: String,
    val muscle: String,
    val bwMultiplierRef: Double,
    val isCustom: Boolean = false
)

data class LoggedSet(
    val id: Long = System.currentTimeMillis(),
    val exerciseName: String,
    val muscle: String,
    val weight: Double,
    val reps: Int,
    val rpe: Float,
    val setType: SetType,
    val est1RM: Double,
    val liftScore: Int,
    val timestamp: Long = System.currentTimeMillis()
)

data class WeightLog(
    val dateLabel: String,
    val weight: Double
)

data class QuestItem(
    val id: String,
    val title: String,
    val target: Int,
    val progress: Int,
    val rewardEggs: Int,
    val rewardXp: Int,
    val claimed: Boolean = false
)

data class ShopItem(
    val id: String,
    val name: String,
    val description: String,
    val costEggs: Int,
    val type: String,
    val owned: Boolean = false
)

data class MealEntry(
    val id: Long = System.currentTimeMillis(),
    val name: String,
    val calories: Int,
    val protein: Int,
    val carbs: Int,
    val fat: Int
)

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
    ExerciseDef("incline_bench", "Incline Barbell Bench Press", "Chest", 1.50),
    ExerciseDef("incline_db", "Incline Dumbbell Press", "Chest", 1.40),
    ExerciseDef("flat_db", "Flat Dumbbell Bench Press", "Chest", 1.55),
    ExerciseDef("chest_dip", "Weighted Chest Dips", "Chest", 1.65),
    ExerciseDef("pec_deck", "Pec Deck Machine Fly", "Chest", 1.25),
    ExerciseDef("cable_fly", "High-to-Low Cable Crossover", "Chest", 0.90),
    ExerciseDef("pushup_w", "Weighted Push-Up", "Chest", 1.45),
    ExerciseDef("deadlift", "Conventional Deadlift", "Back", 2.65),
    ExerciseDef("sumo_dl", "Sumo Deadlift", "Back", 2.65),
    ExerciseDef("pullup", "Weighted Pull-Up", "Back", 1.55),
    ExerciseDef("chinup", "Weighted Chin-Up", "Back", 1.60),
    ExerciseDef("barbell_row", "Barbell Bent-Over Row", "Back", 1.45),
    ExerciseDef("pendlay_row", "Pendlay Row", "Back", 1.40),
    ExerciseDef("lat_pulldown", "Wide-Grip Lat Pulldown", "Back", 1.35),
    ExerciseDef("seated_row", "Seated Cable Row", "Back", 1.40),
    ExerciseDef("db_row", "Single-Arm Dumbbell Row", "Back", 0.85),
    ExerciseDef("tbar_row", "Chest-Supported T-Bar Row", "Back", 1.35),
    ExerciseDef("squat", "Barbell Back Squat", "Quads", 2.25),
    ExerciseDef("front_squat", "Barbell Front Squat", "Quads", 1.85),
    ExerciseDef("hack_squat", "Hack Squat Machine", "Quads", 2.60),
    ExerciseDef("leg_press", "45-Degree Leg Press", "Quads", 3.50),
    ExerciseDef("bulgarian", "Bulgarian Split Squat", "Quads", 1.20),
    ExerciseDef("leg_ext", "Seated Leg Extension", "Quads", 1.35),
    ExerciseDef("goblet_squat", "Dumbbell Goblet Squat", "Quads", 0.90),
    ExerciseDef("rdl", "Romanian Deadlift", "Hamstrings", 2.00),
    ExerciseDef("lying_curl", "Lying Leg Curl", "Hamstrings", 1.05),
    ExerciseDef("seated_curl", "Seated Leg Curl", "Hamstrings", 1.15),
    ExerciseDef("hip_thrust", "Barbell Hip Thrust", "Hamstrings", 2.50),
    ExerciseDef("good_morning", "Barbell Good Morning", "Hamstrings", 1.35),
    ExerciseDef("ohp", "Overhead Barbell Press", "Shoulders", 1.15),
    ExerciseDef("db_shoulder", "Seated Dumbbell Shoulder Press", "Shoulders", 1.05),
    ExerciseDef("arnold_press", "Arnold Dumbbell Press", "Shoulders", 0.95),
    ExerciseDef("lat_raise", "Dumbbell Lateral Raise", "Shoulders", 0.45),
    ExerciseDef("cable_lat", "Cable Lateral Raise", "Shoulders", 0.40),
    ExerciseDef("face_pull", "Rope Face Pull", "Shoulders", 0.65),
    ExerciseDef("rev_pec", "Reverse Pec Deck Rear Delt", "Shoulders", 0.80),
    ExerciseDef("bicep_curl", "EZ-Bar Bicep Curl", "Arms", 0.85),
    ExerciseDef("bb_curl", "Standing Barbell Curl", "Arms", 0.85),
    ExerciseDef("incline_curl", "Incline Dumbbell Curl", "Arms", 0.60),
    ExerciseDef("hammer_curl", "Dumbbell Hammer Curl", "Arms", 0.70),
    ExerciseDef("preacher_curl", "Preacher Curl", "Arms", 0.75),
    ExerciseDef("tricep_push", "Cable Tricep Pushdown", "Arms", 0.90),
    ExerciseDef("skullcrusher", "EZ-Bar Skullcrusher", "Arms", 0.85),
    ExerciseDef("oh_tricep", "Overhead Cable Tricep Extension", "Arms", 0.80),
    ExerciseDef("close_bench", "Close-Grip Bench Press", "Arms", 1.50),
    ExerciseDef("calf_raise", "Standing Calf Raise", "Calves", 2.10),
    ExerciseDef("seated_calf", "Seated Calf Raise", "Calves", 1.40),
    ExerciseDef("cable_crunch", "Weighted Cable Crunch", "Core", 1.00),
    ExerciseDef("hanging_leg", "Hanging Leg Raise", "Core", 0.80),
    ExerciseDef("ab_wheel", "Ab Wheel Rollout", "Core", 0.85)
)

fun calculate1RM(weight: Double, reps: Int): Double {
    if (reps <= 1) return weight
    val clampedReps = min(reps, 30)
    return weight * (36.0 / (37.0 - clampedReps))
}

fun calculateLiftScore(est1RM: Double, bodyweight: Double, refMultiplier: Double, isMale: Boolean): Int {
    val safeBw = max(bodyweight, 35.0)
    val sexFactor = if (isMale) 1.0 else 0.72
    val targetElite = safeBw * refMultiplier * sexFactor
    val rawScore = (est1RM / targetElite) * 950.0
    return rawScore.roundToInt().coerceIn(1, 1000)
}

object StorageManager {
    private const val PREF_NAME = "liftforge_prefs"
    private const val KEY_STATE = "app_state_v2"
    val gson = Gson()

    fun load(context: Context): AppState {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val json = prefs.getString(KEY_STATE, null) ?: return AppState()
        return try {
            gson.fromJson(json, AppState::class.java) ?: AppState()
        } catch (e: Exception) {
            AppState()
        }
    }

    fun save(context: Context, state: AppState) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_STATE, gson.toJson(state)).apply()
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LiftForgeApp()
        }
    }
}

@Composable
fun LiftForgeApp() {
    val context = LocalContext.current
    var state by remember { mutableStateOf(StorageManager.load(context)) }
    var selectedTab by remember { mutableIntStateOf(0) }

    fun updateState(newState: AppState) {
        state = newState
        StorageManager.save(context, newState)
    }

    val themeAccents = listOf(
        Color(0xFF00E5FF),
        Color(0xFFFF3D00),
        Color(0xFF76FF03),
      
