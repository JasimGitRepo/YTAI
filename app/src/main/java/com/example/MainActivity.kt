package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.SavedScript
import com.example.ui.theme.*
import com.example.viewmodel.ScriptViewModel
import com.example.viewmodel.DEFAULT_PROMPT_TEMPLATE
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Surface(
                    color = Slate900,
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            // Top-left ambient glow
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(ModernIndigo.copy(alpha = 0.15f), Color.Transparent),
                                    center = Offset(0f, 0f),
                                    radius = size.minDimension * 0.8f
                                ),
                                radius = size.minDimension * 0.8f,
                                center = Offset(0f, 0f)
                            )
                            // Bottom-right ambient glow
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(ModernTeal.copy(alpha = 0.1f), Color.Transparent),
                                    center = Offset(size.width, size.height),
                                    radius = size.minDimension * 0.8f
                                ),
                                radius = size.minDimension * 0.8f,
                                center = Offset(size.width, size.height)
                            )
                        }
                ) {
                    MainScreen()
                }
            }
        }
    }
}

@Composable
fun MainScreen(viewModel: ScriptViewModel = viewModel()) {
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val errorMsg by viewModel.errorMessage.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Error notification handler
    LaunchedEffect(errorMsg) {
        errorMsg?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Slate900, Slate800)
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "YouTube Script Prep",
                            color = Slate50,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.SansSerif
                        )
                        Text(
                            text = "Draft, refine and polish Hinglish audio scripts",
                            color = Slate300,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.SansSerif
                        )
                    }

                    // Key rotation status indicator badge
                    val keys by viewModel.customApiKeysState.collectAsStateWithLifecycle()
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (keys.isNotEmpty()) ModernTeal.copy(alpha = 0.15f) else Slate700)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Rotation Status",
                                tint = if (keys.isNotEmpty()) ModernTeal else Slate300,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (keys.isNotEmpty()) "Rotating: ${keys.size} Keys" else "Default Key",
                                color = if (keys.isNotEmpty()) ModernTeal else Slate300,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = Slate800.copy(alpha = 0.85f),
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp, top = 4.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(BorderStroke(1.dp, CardBorder), RoundedCornerShape(24.dp)),
                tonalElevation = 0.dp
            ) {
                NavigationBarItem(
                    selected = activeTab == 0,
                    onClick = { viewModel.activeTab.value = 0 },
                    icon = { Icon(Icons.Default.Edit, contentDescription = "Generator") },
                    label = { Text("Generate") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = ModernIndigo,
                        selectedTextColor = ModernIndigo,
                        unselectedIconColor = Slate300,
                        unselectedTextColor = Slate300,
                        indicatorColor = Slate700
                    )
                )
                NavigationBarItem(
                    selected = activeTab == 1,
                    onClick = { viewModel.activeTab.value = 1 },
                    icon = { Icon(Icons.Default.List, contentDescription = "History") },
                    label = { Text("Archives") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = ModernIndigo,
                        selectedTextColor = ModernIndigo,
                        unselectedIconColor = Slate300,
                        unselectedTextColor = Slate300,
                        indicatorColor = Slate700
                    )
                )
                NavigationBarItem(
                    selected = activeTab == 2,
                    onClick = { viewModel.activeTab.value = 2 },
                    icon = { Icon(Icons.Default.Create, contentDescription = "Notes") },
                    label = { Text("Notes") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = ModernIndigo,
                        selectedTextColor = ModernIndigo,
                        unselectedIconColor = Slate300,
                        unselectedTextColor = Slate300,
                        indicatorColor = Slate700
                    )
                )
                NavigationBarItem(
                    selected = activeTab == 3,
                    onClick = { viewModel.activeTab.value = 3 },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                    label = { Text("Settings") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = ModernIndigo,
                        selectedTextColor = ModernIndigo,
                        unselectedIconColor = Slate300,
                        unselectedTextColor = Slate300,
                        indicatorColor = Slate700
                    )
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (activeTab) {
                0 -> GeneratorScreen(viewModel)
                1 -> ArchivesScreen(viewModel)
                2 -> NotesScreen(viewModel)
                3 -> SettingsScreen(viewModel)
            }
        }
    }
}

@Composable
fun GeneratorScreen(viewModel: ScriptViewModel) {
    val topic by viewModel.topic.collectAsStateWithLifecycle()
    val linesCount by viewModel.linesCount.collectAsStateWithLifecycle()
    val draftScript by viewModel.generatedScriptDraft.collectAsStateWithLifecycle()
    val polishedScript by viewModel.finalPolishedScript.collectAsStateWithLifecycle()
    val tweakMsg by viewModel.tweakMessage.collectAsStateWithLifecycle()
    
    val isGen by viewModel.isGenerating.collectAsStateWithLifecycle()
    val isAlt by viewModel.isAltering.collectAsStateWithLifecycle()
    val isFine by viewModel.isFinalizing.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // TOPIC INPUT CARD
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Slate800),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            border = BorderStroke(1.dp, CardBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "What is your video topic?",
                    color = Slate50,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Describe your concept in detail for scientific educational scripts",
                    color = Slate300,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = topic,
                    onValueChange = { viewModel.topic.value = it },
                    placeholder = { Text("e.g. Quantum tunneling, transistor configurations, artificial intelligence...", color = Slate300) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("topic_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Slate50,
                        unfocusedTextColor = Slate50,
                        focusedBorderColor = ModernIndigo,
                        unfocusedBorderColor = Slate700,
                        focusedContainerColor = Slate900,
                        unfocusedContainerColor = Slate900
                    ),
                    maxLines = 4,
                    singleLine = false
                )

                Spacer(modifier = Modifier.height(16.dp))

                // LINE COUNT SELECTOR (Steppers with beautiful target touch size >= 48.dp)
                Text(
                    text = "Lines Required: $linesCount sentences",
                    color = Slate50,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { if (linesCount > 5) viewModel.linesCount.value-- },
                        modifier = Modifier
                            .size(48.dp)
                            .background(Slate700, RoundedCornerShape(8.dp))
                            .testTag("decrement_lines"),
                    ) {
                        Text("-", color = Slate50, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }

                    Slider(
                        value = linesCount.toFloat(),
                        onValueChange = { viewModel.linesCount.value = it.toInt() },
                        valueRange = 5f..150f,
                        steps = 145,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 16.dp)
                            .testTag("lines_slider"),
                        colors = SliderDefaults.colors(
                            thumbColor = ModernIndigo,
                            activeTrackColor = ModernIndigo,
                            inactiveTrackColor = Slate700
                        )
                    )

                    IconButton(
                        onClick = { if (linesCount < 150) viewModel.linesCount.value++ },
                        modifier = Modifier
                            .size(48.dp)
                            .background(Slate700, RoundedCornerShape(8.dp))
                            .testTag("increment_lines"),
                    ) {
                        Text("+", color = Slate50, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // GENERATE ACTION
                Button(
                    onClick = {
                        keyboardController?.hide()
                        viewModel.generateFirstDraft()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("generate_draft_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = ModernIndigo),
                    enabled = !isGen && !isAlt && !isFine,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    if (isGen) {
                        CircularProgressIndicator(color = Slate50, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Drafting Script...", color = Slate50)
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Send, contentDescription = null, tint = Slate50)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Generate Script (Agent 1)", color = Slate50, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // AGENT 1 RESULT WORKSPACE - DRAFT SCRIPT
        if (draftScript.isNotEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = Slate800),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Draft YouTube Script (Agent 1)",
                            color = ModernAmber,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = "${draftScript.lines().filter { it.isNotBlank() }.size} Lines generated",
                            color = Slate300,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Normal
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp)
                            .background(Slate900, RoundedCornerShape(8.dp))
                            .border(1.dp, Slate700, RoundedCornerShape(8.dp))
                            .padding(12.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = draftScript,
                            color = Slate50,
                            fontSize = 13.sp,
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 20.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // REGENERATE & TWEAK CHAT CONTAINER
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.generateFirstDraft() },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("regenerate_button"),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Slate300),
                            border = BorderStroke(1.dp, Slate700),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Regenerate")
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Regenerate")
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = Slate700)
                    Spacer(modifier = Modifier.height(12.dp))

                    // CHAT TWEAK SECTION
                    Text(
                        text = "Need changes? Chat to adjust",
                        color = Slate50,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = tweakMsg,
                            onValueChange = { viewModel.tweakMessage.value = it },
                            placeholder = { Text("e.g. Make sentence 3 simpler, or add transistor definition...", color = Slate300, fontSize = 12.sp) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tweak_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Slate50,
                                unfocusedTextColor = Slate50,
                                focusedBorderColor = ModernIndigo,
                                unfocusedBorderColor = Slate700,
                                focusedContainerColor = Slate900,
                                unfocusedContainerColor = Slate900
                            ),
                            maxLines = 2,
                            singleLine = true
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        IconButton(
                            onClick = {
                                keyboardController?.hide()
                                viewModel.alterDraft()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .background(ModernIndigo, RoundedCornerShape(8.dp))
                                .testTag("tweak_submit_button"),
                            enabled = !isAlt && tweakMsg.trim().isNotEmpty()
                        ) {
                            if (isAlt) {
                                CircularProgressIndicator(color = Slate50, modifier = Modifier.size(20.dp))
                            } else {
                                Icon(Icons.Default.Send, contentDescription = "Tweak Action", tint = Slate50)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // FINALIZE & POLISH BUTTON
                    Button(
                        onClick = {
                            keyboardController?.hide()
                            viewModel.finalizeAndPolish()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("polish_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = ModernTeal),
                        enabled = !isFine,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        if (isFine) {
                            CircularProgressIndicator(color = Slate900, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Agent 2 Polishing...", color = Slate900)
                        } else {
                            Icon(Icons.Default.Check, contentDescription = "Check Icon", tint = Slate900)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Finalize & Tone Polish (Agent 2)", color = Slate900, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // FINALIZE DIRECTLY BUTTON (NO POLISH)
                    OutlinedButton(
                        onClick = {
                            keyboardController?.hide()
                            viewModel.finalizeDirectly()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("finalize_directly_button"),
                        border = BorderStroke(1.dp, ModernIndigo.copy(alpha = 0.8f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ModernIndigo),
                        enabled = !isFine && !isGen && !isAlt,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = "Check Icon", tint = ModernIndigo)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Finalize Directly (No Polish)",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // AGENT 2 FINAL SPLIT CARDS AREA
        if (polishedScript.isNotEmpty()) {
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "Polished & Segmented Output",
                color = ModernTeal,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Each card is under 950 characters. Tap directly on any block to manually edit.",
                color = Slate300,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(12.dp))

            val splitCards = viewModel.getSplitPolishedScriptCards(polishedScript)
            val editedCards = remember(polishedScript) {
                mutableStateListOf<String>().apply {
                    addAll(splitCards)
                }
            }

            editedCards.forEachIndexed { index, cardText ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = Slate800),
                    border = BorderStroke(1.dp, ModernTeal.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Card ${index + 1} of ${editedCards.size}",
                                color = ModernTeal,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )

                            // COPY SYSTEM BUTTON 
                            var copyIconState by remember { mutableStateOf(false) }
                            TextButton(
                                onClick = {
                                    val clip = ClipData.newPlainText("Script Segment", cardText)
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(clip)
                                    copyIconState = true
                                    Toast.makeText(context, "Card ${index + 1} copied to clipboard!", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.testTag("copy_card_${index + 1}")
                            ) {
                                Icon(
                                    imageVector = if (copyIconState) Icons.Default.Check else Icons.Default.Close,
                                    contentDescription = "Copy Element",
                                    tint = if (copyIconState) ModernTeal else Slate300,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (copyIconState) "Copied!" else "Copy Card",
                                    color = if (copyIconState) ModernTeal else Slate300,
                                    fontSize = 12.sp
                                )
                                LaunchedEffect(copyIconState) {
                                    if (copyIconState) {
                                        kotlinx.coroutines.delay(2000)
                                        copyIconState = false
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // EDITABLE SCRIPT TEXTFIELD AREA
                        OutlinedTextField(
                            value = cardText,
                            onValueChange = { newText ->
                                if (index < editedCards.size) {
                                    editedCards[index] = newText
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("card_edit_${index + 1}"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Slate50,
                                unfocusedTextColor = Slate50,
                                focusedBorderColor = ModernTeal,
                                unfocusedBorderColor = Slate700,
                                focusedContainerColor = Slate900,
                                unfocusedContainerColor = Slate900
                            ),
                            textStyle = LocalTextStyle.current.copy(
                                fontSize = 14.sp,
                                lineHeight = 21.sp,
                                fontFamily = FontFamily.SansSerif
                            ),
                            maxLines = 8,
                            singleLine = false
                        )
                        
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${cardText.length} / 950 characters max",
                            color = if (cardText.length > 950) Color.Red else Slate300,
                            fontSize = 11.sp,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.End
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // RE-SAVE OR COMMIT BULK MANUALLY BUTTON
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        val finalResult = editedCards.joinToString("\n")
                        viewModel.updateFinalScriptLocal(finalResult)
                        
                        // Overwrite/Save item
                        val matches = viewModel.savedScripts.value.filter { it.topic == topic }
                        if (matches.isNotEmpty()) {
                            val original = matches.first()
                            viewModel.editAndSaveScript(original.copy(finalScript = finalResult))
                            Toast.makeText(context, "Archive script updated successfully!", Toast.LENGTH_SHORT).show()
                        } else {
                            val freshSaved = SavedScript(
                                topic = topic.ifEmpty { "Manual Edit Topic" },
                                initialDraft = viewModel.generatedScriptDraft.value,
                                finalScript = finalResult,
                                linesCount = viewModel.linesCount.value,
                                promptUsed = viewModel.promptTemplateState.value.ifEmpty { DEFAULT_PROMPT_TEMPLATE }
                            )
                            viewModel.editAndSaveScript(freshSaved)
                            Toast.makeText(context, "Created new persistent database record!", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_edits_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = ModernTeal),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = "Save", tint = Slate900)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Changes", color = Slate900, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        viewModel.topic.value = ""
                        viewModel.generatedScriptDraft.value = ""
                        viewModel.finalPolishedScript.value = ""
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("reset_all_button"),
                    border = BorderStroke(1.dp, Slate700),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Slate300),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Reset Workspace")
                }
            }

            Spacer(modifier = Modifier.height(30.dp))
        }
    }
}

@Composable
fun ArchivesScreen(viewModel: ScriptViewModel) {
    val archives by viewModel.savedScripts.collectAsStateWithLifecycle()
    var searchQuery by remember { mutableStateOf("") }
    val selectedItem by viewModel.selectedHistoryScript.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var itemToDelete by remember { mutableStateOf<SavedScript?>(null) }
    var itemToEdit by remember { mutableStateOf<SavedScript?>(null) }

    // Filtered lists based on search topic query
    val filteredArchives = archives.filter {
        it.topic.contains(searchQuery, ignoreCase = true) || 
        it.finalScript.contains(searchQuery, ignoreCase = true)
    }

    if (selectedItem != null) {
        // DETAILED MODAL SHEET POPUP
        val item = selectedItem!!
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Slate900)
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Archive View",
                    color = ModernIndigo,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                IconButton(
                    onClick = { viewModel.selectedHistoryScript.value = null },
                    modifier = Modifier
                        .size(40.dp)
                        .background(Slate800, RoundedCornerShape(50))
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close View", tint = Slate50)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Topic / Description",
                color = Slate300,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = item.topic,
                color = Slate50,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Final Polished Output:",
                color = ModernTeal,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            // Scrollable view of text segments in cards
            val segments = viewModel.getSplitPolishedScriptCards(item.finalScript)
            segments.forEachIndexed { idx, segment ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    colors = CardDefaults.cardColors(containerColor = Slate800),
                    border = BorderStroke(1.dp, Slate700)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Segment ${idx + 1} of ${segments.size}",
                                color = ModernTeal,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            
                            IconButton(
                                onClick = {
                                    val clip = ClipData.newPlainText("Segment Script", segment)
                                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cb.setPrimaryClip(clip)
                                    Toast.makeText(context, "Segment copied!", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = "Copy Item", tint = Slate300, modifier = Modifier.size(16.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = segment,
                            color = Slate50,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Action options for archive detail
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        // Load historic to primary workspace
                        viewModel.topic.value = item.topic
                        viewModel.generatedScriptDraft.value = item.initialDraft
                        viewModel.finalPolishedScript.value = item.finalScript
                        viewModel.linesCount.value = item.linesCount
                        
                        viewModel.selectedHistoryScript.value = null
                        // Redirect to main Gen tab
                        viewModel.activeTab.value = 0
                        Toast.makeText(context, "Loaded into Generator Workspace!", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = ModernIndigo)
                ) {
                    Text("Load", color = Slate50, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        itemToEdit = item
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = ModernTeal)
                ) {
                    Text("Edit", color = Slate900, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        itemToDelete = item
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red.copy(alpha = 0.8f))
                ) {
                    Text("Delete", color = Slate50)
                }
            }

            Spacer(modifier = Modifier.height(30.dp))
        }
    } else {
        // PERSISTENT HISTORY LIST
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Text(
                text = "Saved Audio Scripts",
                color = Slate50,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Access previously polished scripts and load them directly into your active workspace.",
                color = Slate300,
                fontSize = 12.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search by topic...", color = Slate300, fontSize = 13.sp) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("archive_search"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Slate50,
                    unfocusedTextColor = Slate50,
                    focusedBorderColor = ModernIndigo,
                    unfocusedBorderColor = Slate700,
                    focusedContainerColor = Slate800,
                    unfocusedContainerColor = Slate800
                ),
                leadingIcon = { Icon(Icons.Default.Info, contentDescription = null, tint = Slate300) },
                singleLine = true
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (filteredArchives.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = Slate700,
                            modifier = Modifier.size(60.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (searchQuery.isNotEmpty()) "No matching archives found" else "No saved scripts yet",
                            color = Slate300,
                            fontSize = 14.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredArchives) { item ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.selectedHistoryScript.value = item
                                }
                                .testTag("archive_item_${item.id}"),
                            colors = CardDefaults.cardColors(containerColor = Slate800),
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.topic,
                                        color = Slate50,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )

                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Slate700)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "${item.linesCount} lines",
                                            color = Slate50,
                                            fontSize = 10.sp
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = item.finalScript,
                                    color = Slate300,
                                    fontSize = 12.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val formattedDate = remember(item.timestamp) {
                                        val date = Date(item.timestamp)
                                        val sdf = SimpleDateFormat("MMM d, yyyy h:mm a", Locale.getDefault())
                                        sdf.format(date)
                                    }
                                    Text(
                                        text = formattedDate,
                                        color = Slate300,
                                        fontSize = 11.sp
                                    )

                                    Row {
                                        IconButton(
                                            onClick = {
                                                itemToEdit = item
                                            },
                                            modifier = Modifier.size(32.dp).testTag("edit_script_${item.id}")
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit", tint = ModernTeal, modifier = Modifier.size(18.dp))
                                        }

                                        Spacer(modifier = Modifier.width(4.dp))

                                        IconButton(
                                            onClick = {
                                                itemToDelete = item
                                            },
                                            modifier = Modifier.size(32.dp).testTag("delete_script_${item.id}")
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                                        }

                                        Spacer(modifier = Modifier.width(4.dp))

                                        IconButton(
                                            onClick = {
                                                // Instant load
                                                viewModel.topic.value = item.topic
                                                viewModel.generatedScriptDraft.value = item.initialDraft
                                                viewModel.finalPolishedScript.value = item.finalScript
                                                viewModel.linesCount.value = item.linesCount
                                                viewModel.activeTab.value = 0
                                                Toast.makeText(context, "Workspace restoration success!", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.size(32.dp).testTag("load_script_${item.id}")
                                        ) {
                                            Icon(Icons.Default.Send, contentDescription = "Load", tint = ModernIndigo, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (itemToDelete != null) {
        val script = itemToDelete!!
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = { Text(text = "Delete Script", color = Slate50, fontWeight = FontWeight.Bold) },
            text = { Text(text = "Are you sure you want to permanently delete the script for topic:\n\"${script.topic}\"?", color = Slate200) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteScript(script)
                        if (selectedItem?.id == script.id) {
                            viewModel.selectedHistoryScript.value = null
                        }
                        itemToDelete = null
                        Toast.makeText(context, "Script deleted", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red.copy(alpha = 0.8f))
                ) {
                    Text("Delete", color = Slate50, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { itemToDelete = null },
                    border = BorderStroke(1.dp, Slate700),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Slate300)
                ) {
                    Text("Cancel")
                }
            },
            containerColor = Slate800,
            tonalElevation = 8.dp
        )
    }

    if (itemToEdit != null) {
        val originalScript = itemToEdit!!
        var editedTopic by remember(originalScript) { mutableStateOf(originalScript.topic) }
        var editedScriptText by remember(originalScript) { mutableStateOf(originalScript.finalScript) }

        AlertDialog(
            onDismissRequest = { itemToEdit = null },
            title = { Text(text = "Edit Saved Script", color = Slate50, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = "Topic / Title",
                        color = Slate300,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = editedTopic,
                        onValueChange = { editedTopic = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_script_topic_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Slate50,
                            unfocusedTextColor = Slate50,
                            focusedBorderColor = ModernIndigo,
                            unfocusedBorderColor = Slate700,
                            focusedContainerColor = Slate900,
                            unfocusedContainerColor = Slate900
                        ),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Script Copy / Text",
                        color = Slate300,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = editedScriptText,
                        onValueChange = { editedScriptText = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                            .testTag("edit_script_text_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Slate50,
                            unfocusedTextColor = Slate50,
                            focusedBorderColor = ModernIndigo,
                            unfocusedBorderColor = Slate700,
                            focusedContainerColor = Slate900,
                            unfocusedContainerColor = Slate900
                        ),
                        textStyle = LocalTextStyle.current.copy(
                            fontSize = 12.sp,
                            lineHeight = 18.sp
                        ),
                        singleLine = false
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editedTopic.trim().isEmpty()) {
                            Toast.makeText(context, "Topic cannot be empty", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val updated = originalScript.copy(
                            topic = editedTopic.trim(),
                            finalScript = editedScriptText
                        )
                        viewModel.editAndSaveScript(updated)
                        
                        if (selectedItem?.id == originalScript.id) {
                            viewModel.selectedHistoryScript.value = updated
                        }
                        itemToEdit = null
                        Toast.makeText(context, "Script updated successfully", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ModernIndigo)
                ) {
                    Text("Save", color = Slate50, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { itemToEdit = null },
                    border = BorderStroke(1.dp, Slate700),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Slate300)
                ) {
                    Text("Cancel")
                }
            },
            containerColor = Slate800,
            tonalElevation = 8.dp
        )
    }
}

@Composable
fun SettingsScreen(viewModel: ScriptViewModel) {
    val currentPrompt by viewModel.promptTemplateState.collectAsStateWithLifecycle()
    val keysList by viewModel.customApiKeysState.collectAsStateWithLifecycle()
    val currentModelName by viewModel.geminiModelNameState.collectAsStateWithLifecycle()

    var newKeyInput by remember { mutableStateOf("") }
    var tempPromptText by remember(currentPrompt) { mutableStateOf(currentPrompt.ifEmpty { DEFAULT_PROMPT_TEMPLATE }) }
    var modelNameInput by remember(currentModelName) { mutableStateOf(currentModelName) }
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // SECTION 0: GEMINI MODEL SETTINGS
        Text(
            text = "Gemini Model Configuration",
            color = Slate50,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Choose a default preset or specify a custom Google Gemini model for script requests.",
            color = Slate300,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(12.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Slate800),
            border = BorderStroke(1.dp, CardBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Active Gemini Model Name",
                    color = Slate50,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = modelNameInput,
                        onValueChange = { 
                            modelNameInput = it
                            viewModel.saveGeminiModelName(it)
                        },
                        placeholder = { Text("e.g. gemini-3.5-flash", color = Slate300, fontSize = 12.sp) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("gemini_model_name_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Slate50,
                            unfocusedTextColor = Slate50,
                            focusedBorderColor = ModernIndigo,
                            unfocusedBorderColor = Slate700,
                            focusedContainerColor = Slate900,
                            unfocusedContainerColor = Slate900
                        ),
                        singleLine = true
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Quick Presets:",
                    color = Slate300,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))

                val presets = listOf("gemini-3.5-flash", "gemini-3.1-pro-preview", "gemini-2.5-flash")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { preset ->
                        val isSelected = currentModelName == preset
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) ModernTeal.copy(alpha = 0.2f) else Slate700)
                                .border(
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isSelected) ModernTeal else Color.Transparent
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    modelNameInput = preset
                                    viewModel.saveGeminiModelName(preset)
                                    Toast.makeText(context, "Model configured as $preset", Toast.LENGTH_SHORT).show()
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("preset_model_$preset")
                        ) {
                            Text(
                                text = preset,
                                color = if (isSelected) ModernTeal else Slate50,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // SECTION 1: KEY ROTATION MANAGER
        Text(
            text = "Gemini API Keys Rotation",
            color = Slate50,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Rotate requests among multiple API keys to increase Gemini rate limits.",
            color = Slate300,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(12.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Slate800),
            border = BorderStroke(1.dp, CardBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Add Custom API Key",
                    color = Slate50,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newKeyInput,
                        onValueChange = { newKeyInput = it },
                        placeholder = { Text("AIzaSy...", color = Slate300, fontSize = 12.sp) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("api_key_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Slate50,
                            unfocusedTextColor = Slate50,
                            focusedBorderColor = ModernIndigo,
                            unfocusedBorderColor = Slate700,
                            focusedContainerColor = Slate900,
                            unfocusedContainerColor = Slate900
                        ),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = {
                            if (newKeyInput.trim().isNotEmpty()) {
                                viewModel.addApiKey(newKeyInput)
                                newKeyInput = ""
                                Toast.makeText(context, "API Key added to rotation!", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .background(ModernIndigo, RoundedCornerShape(8.dp))
                            .testTag("add_key_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add Key Code", tint = Slate50)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = Slate700)
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Configured API Rotation List:",
                    color = Slate50,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))

                if (keysList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Slate900, RoundedCornerShape(6.dp))
                            .border(1.dp, Slate700, RoundedCornerShape(6.dp))
                            .padding(12.dp)
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Info, contentDescription = null, tint = ModernAmber, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Rotation Offline", color = ModernAmber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Using platform default Gemini Key. Add premium custom keys above to implement round-robin key rotation.",
                                color = Slate300,
                                fontSize = 11.sp
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        keysList.forEachIndexed { index, k ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Slate900, RoundedCornerShape(6.dp))
                                    .border(1.dp, Slate700, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "${index + 1}.",
                                        color = ModernTeal,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    
                                    // Obfuscate secret API key
                                    val safeKeyRepresentation = remember(k) {
                                        if (k.length > 10) k.take(6) + "..." + k.takeLast(4) else k
                                    }
                                    Text(
                                        text = safeKeyRepresentation,
                                        color = Slate50,
                                        fontSize = 12.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        viewModel.removeApiKey(k)
                                        Toast.makeText(context, "Key removed.", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.size(32.dp).testTag("delete_key_$index")
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // SECTION 2: PROMPT WORKSPACE TEMPLATE
        Text(
            text = "Fine-Tune Prompt Template",
            color = Slate50,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Fully customizable directives for First-Agent drafting logic.",
            color = Slate300,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(12.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Slate800),
            border = BorderStroke(1.dp, CardBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Generator Agent 1 Prompt Workspace",
                    color = Slate50,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Ensure you include both `{topic}` and `{lines_count}` placeholders so inputs populate properly.",
                    color = Slate300,
                    fontSize = 11.sp
                )
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = tempPromptText,
                    onValueChange = { tempPromptText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .testTag("prompt_template_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Slate50,
                        unfocusedTextColor = Slate50,
                        focusedBorderColor = ModernIndigo,
                        unfocusedBorderColor = Slate700,
                        focusedContainerColor = Slate900,
                        unfocusedContainerColor = Slate900
                    ),
                    textStyle = LocalTextStyle.current.copy(
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        fontFamily = FontFamily.Monospace
                    ),
                    singleLine = false
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            viewModel.savePromptTemplate(tempPromptText)
                            Toast.makeText(context, "Custom prompt setting applied!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_prompt_custom"),
                        colors = ButtonDefaults.buttonColors(containerColor = ModernIndigo)
                    ) {
                        Text("Save Changes", color = Slate50, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            viewModel.resetPromptTemplate()
                            tempPromptText = DEFAULT_PROMPT_TEMPLATE
                            Toast.makeText(context, "System prompt reset to default values", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reset_prompt_custom"),
                        border = BorderStroke(1.dp, Slate700),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Slate300)
                    ) {
                        Text("Reset Default")
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))

        // SECTION 3: DATABASE BACKUP
        val exportLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("application/json"),
            onResult = { uri ->
                if (uri != null) {
                    try {
                        context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                            val json = viewModel.exportDatabaseToText()
                            outputStream.write(json.toByteArray())
                        }
                        Toast.makeText(context, "Database exported successfully!", Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Toast.makeText(context, "Export failed: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )

        val importLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument(),
            onResult = { uri ->
                if (uri != null) {
                    try {
                        context.contentResolver.openInputStream(uri)?.use { inputStream ->
                            val json = inputStream.bufferedReader().use { it.readText() }
                            val success = viewModel.importDatabaseFromJson(json)
                            if (success) {
                                Toast.makeText(context, "Database imported and merged successfully!", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Invalid backup JSON format.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    } catch (e: Exception) {
                        Toast.makeText(context, "Import failed: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )

        Text(
            text = "Database Backup & Portability",
            color = Slate50,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Export your saved video scripts and topic notes to JSON, or restore them from a previous backup file.",
            color = Slate300,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(12.dp))

        Card(
            modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
            colors = CardDefaults.cardColors(containerColor = Slate800),
            border = BorderStroke(1.dp, CardBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Backup Actions",
                    color = Slate50,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            try {
                                exportLauncher.launch("script_prep_backup.json")
                            } catch (e: Exception) {
                                Toast.makeText(context, "Picker launch failed. Copy backup text representation below instead.", Toast.LENGTH_LONG).show()
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("export_db_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = ModernIndigo)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = Slate50, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export JSON", color = Slate50, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }

                    Button(
                        onClick = {
                            try {
                                importLauncher.launch(arrayOf("application/json", "application/octet-stream", "*/*"))
                            } catch (e: Exception) {
                                Toast.makeText(context, "Picker launch failed. Paste backup text representation below instead.", Toast.LENGTH_LONG).show()
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("import_db_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = ModernTeal)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = Slate900, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Import JSON", color = Slate900, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = Slate700)
                Spacer(modifier = Modifier.height(12.dp))

                // Interactive Text Backup playground (fallback and super easy to use)
                var backupTextOpen by remember { mutableStateOf(false) }
                var textImportValue by remember { mutableStateOf("") }

                Text(
                    text = "Alternative Text Backup",
                    color = Slate300,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))

                if (!backupTextOpen) {
                    OutlinedButton(
                        onClick = { backupTextOpen = true },
                        border = BorderStroke(1.dp, Slate700),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Slate300),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open Text Backup Panel", fontSize = 11.sp)
                    }
                } else {
                    Column {
                        Text(
                            text = "To backup: Copy the JSON text below and save it as a text file.",
                            color = Slate300,
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        val currentJson = remember { viewModel.exportDatabaseToText() }
                        OutlinedTextField(
                            value = currentJson,
                            onValueChange = {},
                            modifier = Modifier.fillMaxWidth().height(120.dp),
                            readOnly = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Slate200,
                                unfocusedTextColor = Slate200,
                                focusedContainerColor = Slate900,
                                unfocusedContainerColor = Slate900
                            ),
                            textStyle = LocalTextStyle.current.copy(fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        
                        val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
                        Button(
                            onClick = {
                                clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(currentJson))
                                Toast.makeText(context, "Copied JSON backup text to clipboard!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = ModernIndigo)
                        ) {
                            Text("Copy Backup JSON Text", color = Slate50, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(color = Slate700)
                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "To restore: Paste backup JSON text below and click Import.",
                            color = Slate300,
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        OutlinedTextField(
                            value = textImportValue,
                            onValueChange = { textImportValue = it },
                            placeholder = { Text("Paste JSON here...", color = Slate300, fontSize = 12.sp) },
                            modifier = Modifier.fillMaxWidth().height(120.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Slate50,
                                unfocusedTextColor = Slate50,
                                focusedBorderColor = ModernTeal,
                                unfocusedBorderColor = Slate700,
                                focusedContainerColor = Slate900,
                                unfocusedContainerColor = Slate900
                            ),
                            textStyle = LocalTextStyle.current.copy(fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Button(
                            onClick = {
                                if (textImportValue.trim().isEmpty()) {
                                    Toast.makeText(context, "Please paste target JSON first", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                val success = viewModel.importDatabaseFromJson(textImportValue.trim())
                                if (success) {
                                    textImportValue = ""
                                    Toast.makeText(context, "Database imported and merged successfully!", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Invalid JSON format. Check text and try again.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = ModernTeal)
                        ) {
                            Text("Import Backup JSON Text", color = Slate900, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedButton(
                            onClick = { backupTextOpen = false },
                            border = BorderStroke(1.dp, Slate700),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Slate300),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Hide Text Backup Panel", fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        
        // SECURITY CARD WARNING NOTICE AS ENFORCED IN THE GUIDELINES
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Red.copy(alpha = 0.05f)),
            border = BorderStroke(1.dp, Color.Red.copy(alpha = 0.3f))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = Color.Red.copy(alpha = 0.8f))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Security Warning Context", color = Color.Red.copy(alpha = 0.8f), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "I have included your API keys in the generated APK file for this prototype. Please be aware that Android APKs can be easily decompiled, and these keys can be extracted by anyone who has access to the file. Do not share this APK file publicly or with unauthorized individuals to prevent potential misuse.",
                    color = Slate300,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

@Composable
fun NotesScreen(viewModel: ScriptViewModel) {
    val notes by viewModel.savedNotes.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current

    var newNoteTopic by remember { mutableStateOf("") }
    var newNoteContent by remember { mutableStateOf("") }
    var showAddNoteDialog by remember { mutableStateOf(false) }

    var selectedNoteForEdit by remember { mutableStateOf<com.example.data.SavedNote?>(null) }
    val sdf = remember { java.text.SimpleDateFormat("MMM d, yyyy • h:mm a", java.util.Locale.getDefault()) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 110.dp), // Spacious bottom margin for FAB
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Video Topic Notes",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Slate50,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Capture fresh ideas, concept references, and raw topics here before they fade away.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate300
                )
                Spacer(modifier = Modifier.height(20.dp))

                // Beautifully formatted header row as requested
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Saved Notes",
                        color = Slate200,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Box(
                        modifier = Modifier
                            .background(Slate800, shape = RoundedCornerShape(12.dp))
                            .border(BorderStroke(1.dp, Slate700), shape = RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${notes.size} ideas",
                            color = Slate300, // Dimmed, beautiful off-white/gray count label
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        )
                    }
                }

                HorizontalDivider(
                    color = Slate700,
                    thickness = 1.dp,
                    modifier = Modifier.padding(top = 10.dp, bottom = 12.dp)
                )
            }

            if (notes.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "No notes saved yet.",
                                color = Slate300,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Tap the float '+' button to quick sketch video concepts!",
                                color = Slate300,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(notes) { note ->
                    var menuExpanded by remember { mutableStateOf(false) }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedNoteForEdit = note }
                            .testTag("note_card_${note.id}"),
                        colors = CardDefaults.cardColors(containerColor = Slate800),
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Premium left-border vertical highlight tweak
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(IntrinsicSize.Max)
                                    .align(Alignment.CenterVertically)
                                    .background(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(ModernIndigo, ModernTeal)
                                        )
                                    )
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp, horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = note.topic,
                                        color = Slate50,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (note.content.isEmpty()) "No description added" else note.content,
                                        color = Slate300,
                                        fontSize = 12.sp,
                                        maxLines = 1, // Only visible as one-line in list representation as mandated
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = sdf.format(java.util.Date(note.timestamp)),
                                        color = Slate300,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Normal
                                    )
                                }

                                // Three-dot drop-down helper action
                                Box {
                                    IconButton(
                                        onClick = { menuExpanded = true },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .testTag("note_menu_btn_${note.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MoreVert,
                                            contentDescription = "Options",
                                            tint = Slate300,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    DropdownMenu(
                                        expanded = menuExpanded,
                                        onDismissRequest = { menuExpanded = false },
                                        modifier = Modifier
                                            .background(Slate800)
                                            .border(BorderStroke(1.dp, Slate700), shape = RoundedCornerShape(8.dp))
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Copy Note Copy", color = Slate50, fontSize = 13.sp) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.Share,
                                                    contentDescription = null,
                                                    tint = ModernTeal,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            onClick = {
                                                menuExpanded = false
                                                val copyText = "Topic: ${note.topic}\nContent: ${note.content}"
                                                clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(copyText))
                                                Toast.makeText(context, "Note copied to clipboard!", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Delete Note", color = Color.Red.copy(alpha = 0.8f), fontSize = 13.sp) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = null,
                                                    tint = Color.Red.copy(alpha = 0.8f),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            onClick = {
                                                menuExpanded = false
                                                viewModel.deleteNote(note)
                                                Toast.makeText(context, "Note deleted", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Hovering Floating Round "+" FAB at Bottom-Right of note tab
        FloatingActionButton(
            onClick = { showAddNoteDialog = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 24.dp, end = 16.dp)
                .testTag("add_note_fab"),
            containerColor = ModernIndigo,
            contentColor = Slate50,
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "New Note",
                modifier = Modifier.size(24.dp)
            )
        }
    }

    // Modal dialog for quick jotting down new Note
    if (showAddNoteDialog) {
        AlertDialog(
            onDismissRequest = { showAddNoteDialog = false },
            title = {
                Text(text = "Quick Jot Video Idea", color = Slate50, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = "Topic Title / Hook Reference",
                        color = Slate300,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = newNoteTopic,
                        onValueChange = { newNoteTopic = it },
                        placeholder = { Text("e.g. Speed of Light vs Gravity", color = Slate300, fontSize = 12.sp) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_note_topic_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Slate50,
                            unfocusedTextColor = Slate50,
                            focusedBorderColor = ModernIndigo,
                            unfocusedBorderColor = Slate700,
                            focusedContainerColor = Slate900,
                            unfocusedContainerColor = Slate900
                        ),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Topic Description / Reference Links / Concept details",
                        color = Slate300,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = newNoteContent,
                        onValueChange = { newNoteContent = it },
                        placeholder = { Text("Draft the hook ideas or references here...", color = Slate300, fontSize = 12.sp) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .testTag("new_note_content_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Slate50,
                            unfocusedTextColor = Slate50,
                            focusedBorderColor = ModernIndigo,
                            unfocusedBorderColor = Slate700,
                            focusedContainerColor = Slate900,
                            unfocusedContainerColor = Slate900
                        ),
                        singleLine = false
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newNoteTopic.trim().isEmpty()) {
                            Toast.makeText(context, "Topic cannot be empty", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val note = com.example.data.SavedNote(
                            topic = newNoteTopic.trim(),
                            content = newNoteContent.trim()
                        )
                        viewModel.insertNote(note)
                        newNoteTopic = ""
                        newNoteContent = ""
                        showAddNoteDialog = false
                        Toast.makeText(context, "Note saved successfully!", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ModernIndigo),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Save Note", color = Slate50, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showAddNoteDialog = false },
                    border = BorderStroke(1.dp, Slate700),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Slate300),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Cancel")
                }
            },
            containerColor = Slate800,
            tonalElevation = 8.dp
        )
    }

    // View & Edit detail Dialog
    if (selectedNoteForEdit != null) {
        val originalNote = selectedNoteForEdit!!
        var editedTopic by remember(originalNote) { mutableStateOf(originalNote.topic) }
        var editedContent by remember(originalNote) { mutableStateOf(originalNote.content) }

        AlertDialog(
            onDismissRequest = { selectedNoteForEdit = null },
            title = {
                Text(text = "View / Edit Topic Note", color = Slate50, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = "Topic Title",
                        color = Slate300,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = editedTopic,
                        onValueChange = { editedTopic = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_note_topic_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Slate50,
                            unfocusedTextColor = Slate50,
                            focusedBorderColor = ModernIndigo,
                            unfocusedBorderColor = Slate700,
                            focusedContainerColor = Slate900,
                            unfocusedContainerColor = Slate900
                        ),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Note Content / References",
                        color = Slate300,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = editedContent,
                        onValueChange = { editedContent = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .testTag("edit_note_content_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Slate50,
                            unfocusedTextColor = Slate50,
                            focusedBorderColor = ModernIndigo,
                            unfocusedBorderColor = Slate700,
                            focusedContainerColor = Slate900,
                            unfocusedContainerColor = Slate900
                        ),
                        singleLine = false
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editedTopic.trim().isEmpty()) {
                            Toast.makeText(context, "Topic title cannot be empty", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val updated = originalNote.copy(
                            topic = editedTopic.trim(),
                            content = editedContent.trim(),
                            timestamp = System.currentTimeMillis()
                        )
                        viewModel.insertNote(updated)
                        selectedNoteForEdit = null
                        Toast.makeText(context, "Note updated!", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ModernIndigo),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Save Changes", color = Slate50, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row {
                    OutlinedButton(
                        onClick = {
                            val copyText = "Topic: ${editedTopic}\nContent: ${editedContent}"
                            clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(copyText))
                            Toast.makeText(context, "Copied content!", Toast.LENGTH_SHORT).show()
                        },
                        border = BorderStroke(1.dp, ModernTeal),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ModernTeal),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text("Copy")
                    }

                    OutlinedButton(
                        onClick = { selectedNoteForEdit = null },
                        border = BorderStroke(1.dp, Slate700),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Slate300),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Close")
                    }
                }
            },
            containerColor = Slate800,
            tonalElevation = 8.dp
        )
    }
}
