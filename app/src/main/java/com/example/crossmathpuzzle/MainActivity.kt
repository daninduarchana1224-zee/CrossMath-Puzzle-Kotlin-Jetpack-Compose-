// Video Link: [https://drive.google.com/file/d/13GyoQygj6HScQZa6-_LpBR1tQhc8z9lO/view?usp=sharing]
//
// Author: Danindu Archana
// Student ID: W2157801
// I confirm that I understand what plagiarism is and have read and understood
// the section on Assessment Offences in the Essential Information for Students.
// The work that I have submitted is entirely my own. Any work from other authors
// is duly referenced and acknowledged.
//
//
// // Task 8 - Advanced Level
//// Strategy: First create a fully solved grid, then remove as many numbers as possible
//// while keeping the puzzle solvable. Each blank can be calculated using the remaining
//// values in the equation.

package com.example.crossmathpuzzle

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import kotlin.random.Random


// Data Models


data class CellPos(val row: Int, val col: Int)

enum class CellType { NUMBER, OPERATOR, EQUALS, EMPTY_SPACE }

enum class Screen { MENU, GAME, ADVANCED, ABOUT }

data class GridCell(
    val row: Int,
    val col: Int,
    val type: CellType,
    val fixedValue: String = "",
    val isBlank: Boolean = false,
    val correctValue: String = "",
    val equationIds: List<Int> = emptyList()
)

data class PuzzleEquation(
    val id: Int,
    val cells: List<CellPos>
)

data class PuzzleState(
    val grid: List<List<GridCell>>,
    val equations: List<PuzzleEquation>,
    val rows: Int,
    val cols: Int
)


// Puzzle Genarator


object PuzzleGenerator {
    private val ops = listOf("+", "-", "×", "÷")

    private fun applyOp(a: Int, op: String, b: Int): Int? = when (op) {
        "+" -> a + b
        "-" -> if (a >= b) a - b else null
        "×" -> a * b
        "÷" -> if (b != 0 && a % b == 0) a / b else null
        else -> null
    }

    private fun createEquationCells(
        positions: List<CellPos>, op: String,
        a: Int, b: Int, result: Int, eqId: Int
    ): List<GridCell> = listOf(
        GridCell(positions[0].row, positions[0].col, CellType.NUMBER,   a.toString(),      false, a.toString(),      listOf(eqId)),
        GridCell(positions[1].row, positions[1].col, CellType.OPERATOR, op,                false, op,                listOf(eqId)),
        GridCell(positions[2].row, positions[2].col, CellType.NUMBER,   b.toString(),      false, b.toString(),      listOf(eqId)),
        GridCell(positions[3].row, positions[3].col, CellType.EQUALS,   "=",               false, "=",               listOf(eqId)),
        GridCell(positions[4].row, positions[4].col, CellType.NUMBER,   result.toString(), false, result.toString(), listOf(eqId))
    )

    private fun makeHorizEq(
        row: Int, startCol: Int, eqId: Int,
        existingValues: Map<CellPos, Int>, maxVal: Int
    ): List<GridCell>? {
        val positions = listOf(
            CellPos(row, startCol), CellPos(row, startCol + 1), CellPos(row, startCol + 2),
            CellPos(row, startCol + 3), CellPos(row, startCol + 4)
        )
        val op = ops.random()
        val a = existingValues[positions[0]] ?: Random.nextInt(1, maxVal + 1)
        val b = existingValues[positions[2]] ?: Random.nextInt(1, maxVal + 1)
        val result = applyOp(a, op, b) ?: return null
        if (result <= 0 || result > maxVal * maxVal) return null
        val preR = existingValues[positions[4]]
        if (preR != null && preR != result) return null
        return createEquationCells(positions, op, a, b, result, eqId)
    }

    private fun makeVertEq(
        startRow: Int, col: Int, eqId: Int,
        existingValues: Map<CellPos, Int>, maxVal: Int
    ): List<GridCell>? {
        val positions = listOf(
            CellPos(startRow, col), CellPos(startRow + 1, col), CellPos(startRow + 2, col),
            CellPos(startRow + 3, col), CellPos(startRow + 4, col)
        )
        val op = ops.random()
        val a = existingValues[positions[0]] ?: Random.nextInt(1, maxVal + 1)
        val b = existingValues[positions[2]] ?: Random.nextInt(1, maxVal + 1)
        val result = applyOp(a, op, b) ?: return null
        if (result <= 0 || result > maxVal * maxVal) return null
        val preR = existingValues[positions[4]]
        if (preR != null && preR != result) return null
        return createEquationCells(positions, op, a, b, result, eqId)
    }

    fun generate(isAdvanced: Boolean): PuzzleState {
        val rows   = if (isAdvanced) 13 else 11
        val cols   = if (isAdvanced) 13 else 11
        val maxVal = if (isAdvanced) 20 else 12

        val grid = Array(rows) { r -> Array(cols) { c -> GridCell(r, c, CellType.EMPTY_SPACE) } }
        val equations    = mutableListOf<PuzzleEquation>()
        val numberValues = mutableMapOf<CellPos, Int>()
        var eqId = 0

        // Horizontal equations
        for (r in 0 until rows step 2) {
            for (c in 0 until cols - 4 step 6) {
                val existing = listOf(CellPos(r, c), CellPos(r, c + 2), CellPos(r, c + 4))
                    .mapNotNull { pos -> numberValues[pos]?.let { pos to it } }.toMap()
                val cells = makeHorizEq(r, c, eqId, existing, maxVal) ?: continue
                cells.forEach { cell ->
                    grid[cell.row][cell.col] = cell
                    if (cell.type == CellType.NUMBER)
                        numberValues[CellPos(cell.row, cell.col)] = cell.fixedValue.toInt()
                }
                equations.add(PuzzleEquation(eqId, cells.map { CellPos(it.row, it.col) }))
                eqId++
            }
        }

        // Vertical equations
        for (c in 2 until cols step 6) {
            for (r in 0 until rows - 4 step 2) {
                val existing = listOf(CellPos(r, c), CellPos(r + 2, c), CellPos(r + 4, c))
                    .mapNotNull { pos -> numberValues[pos]?.let { pos to it } }.toMap()
                val cells = makeVertEq(r, c, eqId, existing, maxVal) ?: continue

                val conflict = cells.any { cell ->
                    val cur = grid[cell.row][cell.col]
                    cur.type != CellType.EMPTY_SPACE &&
                            cur.type != cell.type &&
                            cur.fixedValue.isNotEmpty()
                }
                if (conflict) continue

                cells.forEach { cell ->
                    val cur = grid[cell.row][cell.col]
                    val mergedEqIds = (cur.equationIds + eqId).distinct()
                    grid[cell.row][cell.col] = if (cur.type == CellType.EMPTY_SPACE)
                        cell.copy(equationIds = mergedEqIds)
                    else
                        cur.copy(equationIds = mergedEqIds)
                    if (cell.type == CellType.NUMBER)
                        numberValues[CellPos(cell.row, cell.col)] = cell.fixedValue.toInt()
                }
                equations.add(PuzzleEquation(eqId, cells.map { CellPos(it.row, it.col) }))
                eqId++
            }
        }

        val finalGrid = Array(rows) { r -> Array(cols) { c -> grid[r][c] } }

        if (!isAdvanced) {
            equations.forEach { eq ->
                val numCells = eq.cells.filter { pos ->
                    finalGrid[pos.row][pos.col].type == CellType.NUMBER
                }
                if (numCells.isNotEmpty()) {
                    val blank = numCells.random()
                    finalGrid[blank.row][blank.col] =
                        finalGrid[blank.row][blank.col].copy(isBlank = true, fixedValue = "")
                }
            }
        } else {
            val blankable = mutableSetOf<CellPos>()
            // Advanced: maximise blanks via constraint propagation
            repeat(5) {
                equations.forEach { eq ->
                    val numCells = eq.cells.filter { pos ->
                        finalGrid[pos.row][pos.col].type == CellType.NUMBER
                    }
                    val known = numCells.filter { !blankable.contains(it) }
                    if (known.size >= 2) {
                        val unknown = numCells.firstOrNull { blankable.contains(it) }
                            ?: numCells.lastOrNull { !blankable.contains(it) }
                        unknown?.let { blankable.add(it) }
                    }
                }
            }
            blankable.forEach { pos ->
                if (finalGrid[pos.row][pos.col].type == CellType.NUMBER)
                    finalGrid[pos.row][pos.col] =
                        finalGrid[pos.row][pos.col].copy(isBlank = true, fixedValue = "")
            }
        }

        return PuzzleState(
            grid = finalGrid.map { row -> row.toList() },
            equations = equations,
            rows = rows,
            cols = cols
        )
    }
}

// Main Activity


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF0D1B2A)) {
                    App()
                }
            }
        }
    }
}

// App Root

@Composable
fun App() {
    var screen by remember { mutableStateOf(Screen.MENU) }
    when (screen) {
        Screen.MENU     -> MainMenu(
            onNewGame  = { screen = Screen.GAME },
            onAdvanced = { screen = Screen.ADVANCED },
            onAbout    = { screen = Screen.ABOUT }
        )
        Screen.GAME     -> GameScreen(isAdvanced = false) { screen = Screen.MENU }
        Screen.ADVANCED -> GameScreen(isAdvanced = true)  { screen = Screen.MENU }
        Screen.ABOUT    -> AboutPopup                     { screen = Screen.MENU }
    }
}


// Main Menu


@Composable
fun MainMenu(onNewGame: () -> Unit, onAdvanced: () -> Unit, onAbout: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D1B2A))
            .padding(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Cross Math\nPuzzle",
            fontSize = 40.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFF00E5FF),
            textAlign = TextAlign.Center,
            lineHeight = 48.sp
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(text = "Improve Your Brain", fontSize = 16.sp, color = Color(0xFF546E7A), letterSpacing = 3.sp)
        Spacer(modifier = Modifier.height(52.dp))
        MenuBtn(" New Game",        Color(0xFF1565C0), onNewGame)
        Spacer(modifier = Modifier.height(14.dp))
        MenuBtn(" Advanced Level", Color(0xFF6A1B9A), onAdvanced)
        Spacer(modifier = Modifier.height(14.dp))
        MenuBtn(" About",           Color(0xFF2E7D32), onAbout)
    }
}

@Composable
fun MenuBtn(label: String, color: Color, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(56.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color)
    ) {
        Text(text = label, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
    }
}


// About Screen


@Composable
fun AboutPopup(onBack: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().background(Color(0xCC000000)),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(0.9f).wrapContentHeight(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1A2A3A))
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("About", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF00E5FF))
                HorizontalDivider(color = Color(0xFF37474F))
                Text("Danindu Archana", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text("Student ID: W2157801", fontSize = 16.sp, color = Color(0xFF90A4AE))
                HorizontalDivider(color = Color(0xFF37474F))
                Text(
                    text = "I confirm that I understand what plagiarism is and have read and understood " +
                            "the section on Assessment Offences in the Essential Information for Students. " +
                            "The work that I have submitted is entirely my own. Any work from other authors " +
                            "is duly referenced and acknowledged.",
                    fontSize = 13.sp, color = Color(0xFFCFD8DC),
                    textAlign = TextAlign.Center, lineHeight = 20.sp
                )
                Button(
                    onClick = onBack,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565C0))
                ) { Text("Back to Menu", fontWeight = FontWeight.Bold) }
            }
        }
    }
}


// Game Screen


@Composable
fun GameScreen(isAdvanced: Boolean, onBack: () -> Unit) {

    var puzzleState   by remember { mutableStateOf(PuzzleGenerator.generate(isAdvanced)) }
    var userInputs    by remember { mutableStateOf(mapOf<String, String>()) }
    var selectedKey   by remember { mutableStateOf<String?>(null) }
    var dialogInput   by remember { mutableStateOf("") }
    var showDialog    by remember { mutableStateOf(false) }
    var score         by remember { mutableStateOf(0) }
    var timerOn       by remember { mutableStateOf(false) }
    var timeLeft      by remember { mutableStateOf(60) }
    var gameOver      by remember { mutableStateOf(false) }
    var previousScore by remember { mutableStateOf(0) }

    LaunchedEffect(timerOn, gameOver) {
        if (timerOn && !gameOver) {
            while (timeLeft > 0 && timerOn && !gameOver) {
                delay(1000L)
                timeLeft--
            }
            if (timeLeft <= 0) gameOver = true
        }
    }

    fun cellKey(r: Int, c: Int) = "$r,$c"

    fun getEquationState(eq: PuzzleEquation): Boolean? {
        val numCells = eq.cells.filter { pos ->
            puzzleState.grid[pos.row][pos.col].type == CellType.NUMBER
        }
        val opCell = eq.cells.firstOrNull { pos ->
            puzzleState.grid[pos.row][pos.col].type == CellType.OPERATOR
        } ?: return null
        if (numCells.size < 3) return null

        fun getValue(pos: CellPos): Int? {
            val cell = puzzleState.grid[pos.row][pos.col]
            return if (cell.isBlank) userInputs[cellKey(pos.row, pos.col)]?.toIntOrNull()
            else cell.correctValue.toIntOrNull()
        }

        val a      = getValue(numCells[0]) ?: return null
        val b      = getValue(numCells[1]) ?: return null
        val result = getValue(numCells[2]) ?: return null
        val op     = puzzleState.grid[opCell.row][opCell.col].correctValue

        return when (op) {
            "+"  -> a + b == result
            "-"  -> a - b == result
            "×"  -> a * b == result
            "÷"  -> b != 0 && a % b == 0 && a / b == result
            else -> false
        }
    }

    fun getCellColor(r: Int, c: Int): Color {
        val cell = puzzleState.grid[r][c]
        if (cell.type == CellType.EMPTY_SPACE) return Color.Transparent
        val eqStates = cell.equationIds.mapNotNull { eqId ->
            puzzleState.equations.find { it.id == eqId }?.let { getEquationState(it) }
        }
        return when {
            eqStates.any { it }           -> Color(0xFF1B5E20)
            eqStates.any { it == false }  -> Color(0xFF7F0000)
            else                          -> Color(0xFF1A2A3A)
        }
    }

    fun updateScore() {
        val correctCount = puzzleState.equations.count { getEquationState(it) == true }
        val gained = correctCount - previousScore
        if (gained > 0) score += gained
        previousScore = correctCount
    }

    val isPuzzleComplete = puzzleState.equations.isNotEmpty() &&
            puzzleState.equations.all { getEquationState(it) == true }

    Column(
        modifier = Modifier.fillMaxSize().background(Color(0xFF0D1B2A))
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0A1520))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (timerOn || gameOver) {
                    Text(
                        text = if (gameOver && timeLeft <= 0) "⏱ 0" else "⏱ $timeLeft",
                        fontSize = 18.sp, fontWeight = FontWeight.Bold,
                        color = if (timeLeft <= 10) Color(0xFFEF5350) else Color(0xFF00E5FF)
                    )
                }
            }
            Text(
                text = if (isAdvanced) "Advanced" else "Math Puzzle",
                fontSize = 18.sp, fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF00E5FF),
                modifier = Modifier.weight(2f),
                textAlign = TextAlign.Center
            )
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                Text(text = "Score: $score", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFEB3B))
            }
        }

        // Timer Switch
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0F1F2F))
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("60s Timer", fontSize = 13.sp, color = Color(0xFF90A4AE))
            Switch(
                checked = timerOn,
                onCheckedChange = {
                    if (!gameOver) {
                        timerOn = it
                        if (it) timeLeft = 60
                    }
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFF00E5FF),
                    checkedTrackColor = Color(0xFF1565C0)
                )
            )
        }

        // Game Over Banner
        if (gameOver && timeLeft <= 0) {
            Box(
                modifier = Modifier.fillMaxWidth().background(Color(0xFF7F0000)).padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("GAME OVER!", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            }
        }

        // Puzzle Complete Banner
        if (isPuzzleComplete) {
            Box(
                modifier = Modifier.fillMaxWidth().background(Color(0xFF1B5E20)).padding(10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("🎉 Puzzle Complete! Score: $score", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }

        // Grid
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .verticalScroll(rememberScrollState())
                .padding(8.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                for (r in 0 until puzzleState.rows) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        for (c in 0 until puzzleState.cols) {
                            val cell    = puzzleState.grid[r][c]
                            val key     = cellKey(r, c)
                            val bgColor = getCellColor(r, c)
                            val userVal = userInputs[key]

                            if (cell.type == CellType.EMPTY_SPACE) {
                                Spacer(modifier = Modifier.size(40.dp))
                            } else {
                                val displayText = if (cell.isBlank) userVal ?: "?" else cell.correctValue
                                val isClickable = cell.isBlank && !gameOver && !isPuzzleComplete

                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(bgColor, RoundedCornerShape(6.dp))
                                        .then(
                                            if (cell.isBlank) Modifier.border(1.5.dp, Color(0xFF00E5FF), RoundedCornerShape(6.dp))
                                            else Modifier
                                        )
                                        .then(
                                            if (isClickable) Modifier.clickable {
                                                selectedKey = key
                                                dialogInput = userVal ?: ""
                                                showDialog  = true
                                            } else Modifier
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = displayText,
                                        fontSize = 13.sp,
                                        fontWeight = if (cell.isBlank) FontWeight.Bold else FontWeight.Normal,
                                        color = when {
                                            cell.type == CellType.OPERATOR -> Color(0xFFFFAB40)
                                            cell.type == CellType.EQUALS   -> Color(0xFF90A4AE)
                                            cell.isBlank -> if (userVal != null) Color(0xFFFFEB3B) else Color(0xFF546E7A)
                                            else         -> Color.White
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0A1520))
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    puzzleState   = PuzzleGenerator.generate(isAdvanced)
                    userInputs    = emptyMap()
                    score         = 0
                    previousScore = 0
                    timerOn       = false
                    timeLeft      = 60
                    gameOver      = false
                },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6A1B9A))
            ) { Text("New Game", fontWeight = FontWeight.Bold, fontSize = 14.sp) }

            Button(
                onClick = onBack,
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF37474F))
            ) { Text("← Menu", fontWeight = FontWeight.Bold, fontSize = 14.sp) }
        }
    }

    // Number Input Dialog
    if (showDialog && selectedKey != null) {
        Dialog(onDismissRequest = { showDialog = false }) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1A2A3A))
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text("Enter Number", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFF00E5FF))

                    OutlinedTextField(
                        value = dialogInput,
                        onValueChange = { value -> dialogInput = value.filter { it.isDigit() } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        placeholder = { Text("Type a number...", color = Color(0xFF546E7A)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor   = Color(0xFF00E5FF),
                            unfocusedBorderColor = Color(0xFF37474F),
                            focusedTextColor     = Color.White,
                            unfocusedTextColor   = Color.White,
                            cursorColor          = Color(0xFF00E5FF)
                        )
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { showDialog = false },
                            shape = RoundedCornerShape(10.dp)
                        ) { Text("Cancel", color = Color(0xFF90A4AE)) }

                        Button(
                            onClick = {
                                selectedKey?.let { k ->
                                    val newMap = userInputs.toMutableMap()
                                    if (dialogInput.isBlank()) newMap.remove(k) else newMap[k] = dialogInput
                                    userInputs = newMap
                                    updateScore()
                                }
                                showDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565C0)),
                            shape = RoundedCornerShape(10.dp)
                        ) { Text("OK", fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}