package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.SavedScript
import com.example.data.SavedNote
import com.example.data.ScriptRepository
import com.example.network.GeminiContent
import com.example.network.GeminiGenerationConfig
import com.example.network.GeminiNetwork
import com.example.network.GeminiPart
import com.example.network.GeminiRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

const val DEFAULT_PROMPT_TEMPLATE = """You are a specialized science script writer for an educational Hindi/Hinglish YouTube channel.
Your task is to write an initial draft YouTube script on the following topic.

Topic: {topic}
Lines required: {lines_count}

STYLE & TONE REFERENCE:
- Style Reference 1 (Quantum Entanglement): "क्वांटम एंटेंगलमेंट एक ऐसा फिनोमिना है जिसमें दो या ज्यादा क्वांटम पार्टिकल्स जैसे इलेक्ट्रॉन्स, फोटॉन्स एक दूसरे से इतने डीपली कनेक्टेड हो जाते हैं कि उनका स्टेट अलग-अलग डिस्क्राइब ही नहीं किया जा सकता।"
- Style Reference 2 (AI): "एआई यानी आर्टिफिशियल इंटेलिजेंस एक मैथमेटिकल टूल है जो नंबर्स का कैलकुलेशन करके आपको final result देता है... वो बस नंबर्स को स्टैटिस्टिक्स और प्रोबेबिलिटी के हिसाब से कुछ सीक्वेंशियल नंबर्स प्रेडिक्ट करता है।"

CRITICAL RULES:
1. It must be exactly {lines_count} lines long. Each line must be a separate sentence.
2. Language: Hinglish (conversational Hindi with technical English terms left as-is, e.g., 'Phenomenon', 'Calculations', 'Correlation'). Do not translate technical terms into obscure Hindi.
3. Hook: In the first 2-3 lines, include a subtle, unrecognizable hook. Start with a surprising, concrete scientific fact related to the topic instead of asking a generic question.
4. Depth: Avoid generic "AI-ish" summaries. Provide real scientific details, but explain them simply."""

class ScriptViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getDatabase(application)
    private val repository = ScriptRepository(database.scriptDao())
    private val prefs = application.getSharedPreferences("script_prep_prefs", Context.MODE_PRIVATE)

    // Room observable historical list
    val savedScripts: StateFlow<List<SavedScript>> = repository.allScripts
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Notes list flow
    val savedNotes: StateFlow<List<SavedNote>> = repository.allNotes
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // App Navigation tabs: 0 - Generate, 1 - History Dashboard, 2 - Settings
    val activeTab = MutableStateFlow(0)

    // Settings States
    val promptTemplateState = MutableStateFlow(prefs.getString("prompt_template", "") ?: "")
    val customApiKeysState = MutableStateFlow(getCustomApiKeysList())
    val geminiModelNameState = MutableStateFlow(prefs.getString("gemini_model_name", "gemini-3.5-flash") ?: "gemini-3.5-flash")

    // Script generation inputs & outputs
    val topic = MutableStateFlow("")
    val linesCount = MutableStateFlow(10)
    
    val isGenerating = MutableStateFlow(false)
    val generatedScriptDraft = MutableStateFlow("")
    
    val tweakMessage = MutableStateFlow("")
    val isAltering = MutableStateFlow(false)
    
    val isFinalizing = MutableStateFlow(false)
    val finalPolishedScript = MutableStateFlow("")
    
    val errorMessage = MutableStateFlow<String?>(null)

    // Dashboard Detail item selection
    val selectedHistoryScript = MutableStateFlow<SavedScript?>(null)

    private fun getCustomApiKeysList(): List<String> {
        val raw = prefs.getString("custom_api_keys", "") ?: ""
        return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    }

    fun savePromptTemplate(template: String) {
        prefs.edit().putString("prompt_template", template).apply()
        promptTemplateState.value = template
    }

    fun saveGeminiModelName(modelName: String) {
        val trimmed = modelName.trim()
        if (trimmed.isNotEmpty()) {
            prefs.edit().putString("gemini_model_name", trimmed).apply()
            geminiModelNameState.value = trimmed
        }
    }

    private fun getModelUrl(): String {
        val model = geminiModelNameState.value.trim().ifEmpty { "gemini-3.5-flash" }
        return "v1beta/models/$model:generateContent"
    }

    fun resetPromptTemplate() {
        prefs.edit().remove("prompt_template").apply()
        promptTemplateState.value = ""
    }

    fun addApiKey(key: String) {
        val trimmed = key.trim()
        if (trimmed.isEmpty()) return
        val current = getCustomApiKeysList().toMutableList()
        if (!current.contains(trimmed)) {
            current.add(trimmed)
            val raw = current.joinToString(",")
            prefs.edit().putString("custom_api_keys", raw).apply()
            customApiKeysState.value = current
        }
    }

    fun removeApiKey(key: String) {
        val current = getCustomApiKeysList().toMutableList()
        if (current.contains(key)) {
            current.remove(key)
            val raw = current.joinToString(",")
            prefs.edit().putString("custom_api_keys", raw).apply()
            customApiKeysState.value = current
        }
    }

    fun getNextRotatedApiKey(): String {
        val currentKeys = customApiKeysState.value
        if (currentKeys.isEmpty()) {
            // Use BuildConfig fallback
            return com.example.BuildConfig.GEMINI_API_KEY
        }

        val index = prefs.getInt("last_key_index", 0)
        val safeIndex = if (index >= currentKeys.size) 0 else index
        val activeKey = currentKeys[safeIndex]

        // Rotate index
        val nextIndex = (safeIndex + 1) % currentKeys.size
        prefs.edit().putInt("last_key_index", nextIndex).apply()

        return activeKey
    }

    fun generateFirstDraft() {
        val currentTopic = topic.value.trim()
        val lines = linesCount.value
        if (currentTopic.isEmpty()) {
            errorMessage.value = "Please enter a valid topic / description first."
            return
        }

        viewModelScope.launch {
            isGenerating.value = true
            errorMessage.value = null
            try {
                val key = getNextRotatedApiKey()
                if (key.trim().isEmpty() || key == "MY_GEMINI_API_KEY") {
                    errorMessage.value = "No Gemini API Key found. Provide an API key under settings or standard environment!"
                    isGenerating.value = false
                    return@launch
                }

                val currentCustomPrompt = promptTemplateState.value.ifEmpty { DEFAULT_PROMPT_TEMPLATE }
                val formattedPrompt = currentCustomPrompt
                    .replace("{topic}", currentTopic)
                    .replace("{lines_count}", lines.toString())

                val request = GeminiRequest(
                    contents = listOf(
                        GeminiContent(
                            parts = listOf(GeminiPart(text = formattedPrompt))
                        )
                    ),
                    generationConfig = GeminiGenerationConfig(temperature = 0.7f)
                )

                val modelUrl = getModelUrl()
                val response = GeminiNetwork.api.generateContent(modelUrl, key, request)
                
                val contentText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                if (contentText != null) {
                    generatedScriptDraft.value = contentText
                    finalPolishedScript.value = "" // clear previous finalized scripts
                } else {
                    errorMessage.value = "Gemini returned an empty response. Let's try again."
                }
            } catch (e: Exception) {
                errorMessage.value = "Draft Generation failed: ${e.message}"
            } finally {
                isGenerating.value = false
            }
        }
    }

    fun alterDraft() {
        val currentTopic = topic.value.trim()
        val lines = linesCount.value
        val currentDraft = generatedScriptDraft.value
        val tweak = tweakMessage.value.trim()

        if (tweak.isEmpty()) {
            errorMessage.value = "Please describe the edits you wish to execute."
            return
        }
        if (currentDraft.isEmpty()) {
            errorMessage.value = "No script draft found to edit. Generate first!"
            return
        }

        viewModelScope.launch {
            isAltering.value = true
            errorMessage.value = null
            try {
                val key = getNextRotatedApiKey()
                if (key.trim().isEmpty() || key == "MY_GEMINI_API_KEY") {
                    errorMessage.value = "No Gemini API Key found."
                    isAltering.value = false
                    return@launch
                }

                val queryMsg = """You are an expert YouTube Script Alteration Assistant.
Your task is to modify the existing script draft based on the user's tweak instruction.

Original Topic: $currentTopic
Lines Required: $lines

Current Script Draft:
$currentDraft

Tweak Instruction from User: $tweak

Important Guidelines:
- Maintain Hinglish as the language (conversational Hindi with technical English terms left as-is).
- Please keep the draft at approximately $lines lines (each line as a separate sentence).
- Adhere strictly to the requested tweak while preserving the technical scientific depth.
- Respond ONLY with the modified script draft. No metadata, no explanations, no greetings."""

                val request = GeminiRequest(
                    contents = listOf(
                        GeminiContent(
                            parts = listOf(GeminiPart(text = queryMsg))
                        )
                    ),
                    generationConfig = GeminiGenerationConfig(temperature = 0.7f)
                )

                val modelUrl = getModelUrl()
                val response = GeminiNetwork.api.generateContent(modelUrl, key, request)
                val contentText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                if (contentText != null) {
                    generatedScriptDraft.value = contentText
                    tweakMessage.value = "" // clear adjustment text
                } else {
                    errorMessage.value = "No changes returned from Gemini."
                }
            } catch (e: Exception) {
                errorMessage.value = "Alteration failed: ${e.message}"
            } finally {
                isAltering.value = false
            }
        }
    }

    fun finalizeAndPolish() {
        val currentDraft = generatedScriptDraft.value
        if (currentDraft.isEmpty()) {
            errorMessage.value = "No draft script to polish."
            return
        }

        viewModelScope.launch {
            isFinalizing.value = true
            errorMessage.value = null
            try {
                val key = getNextRotatedApiKey()
                if (key.trim().isEmpty() || key == "MY_GEMINI_API_KEY") {
                    errorMessage.value = "No Gemini API Key found."
                    isFinalizing.value = false
                    return@launch
                }

                val queryMsg = """You are a YouTube Script Polishing Expert. Your job is to take the following Hindi/Hinglish script draft and add a final high-impact professional polish to its tone. Ensure it sounds exceptionally engaging, matches the Hinglish style references, has a natural flow for narration, and retains the exact core scientific details. Do not change the general line count significantly or erase technical terms. Give only the polished script as output, without any metadata or preamble.

Style References:
1. "क्वांटम एंटेंगलमेंट एक ऐसा फिनोमिना है जिसमें दो या ज्यादा क्वांटम पार्टिकल्स जैसे इलेक्ट्रॉन्स, फोटॉन्स एक दूसरे से इतने डीपली कनेक्टेड हो जाते हैं कि उनका स्टेट अलग-अलग डिस्क्राइब ही नहीं किया जा सकता।"
2. "एआई यानी आर्टिफिशियल इंटेलिजेंस एक मैथमेटिकल टूल है जो नंबर्स का कैलकुलेशन करके आपको फाइनल रिजल्ट देता है... वो बस नंबर्स को स्टैटिस्टिक्स और प्रोबेबिलिटी के हिसाब से कुछ सीक्वेंशियल नंबर्स प्रेडिक्ट करता है।"

Current Script Draft:
$currentDraft"""

                val request = GeminiRequest(
                    contents = listOf(
                        GeminiContent(
                            parts = listOf(GeminiPart(text = queryMsg))
                        )
                    ),
                    generationConfig = GeminiGenerationConfig(temperature = 0.7f)
                )

                val modelUrl = getModelUrl()
                val response = GeminiNetwork.api.generateContent(modelUrl, key, request)
                val contentText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                if (contentText != null) {
                    finalPolishedScript.value = contentText
                    
                    // Automatically save detailed draft history to Database!
                    val item = SavedScript(
                        topic = topic.value.ifEmpty { "Script on " + currentTopicLabel(currentDraft) },
                        initialDraft = currentDraft,
                        finalScript = contentText,
                        linesCount = linesCount.value,
                        promptUsed = promptTemplateState.value.ifEmpty { DEFAULT_PROMPT_TEMPLATE }
                    )
                    repository.insertScript(item)
                } else {
                    errorMessage.value = "Polishing returned an empty body from Gemini."
                }
            } catch (e: Exception) {
                errorMessage.value = "Polishing failed: ${e.message}"
            } finally {
                isFinalizing.value = false
            }
        }
    }

    fun finalizeDirectly() {
        val currentDraft = generatedScriptDraft.value
        if (currentDraft.isEmpty()) {
            errorMessage.value = "No draft script to finalize."
            return
        }

        viewModelScope.launch {
            isFinalizing.value = true
            errorMessage.value = null
            try {
                finalPolishedScript.value = currentDraft
                
                // Automatically save detailed draft history to Database!
                val item = SavedScript(
                    topic = topic.value.ifEmpty { "Script on " + currentTopicLabel(currentDraft) },
                    initialDraft = currentDraft,
                    finalScript = currentDraft,
                    linesCount = linesCount.value,
                    promptUsed = promptTemplateState.value.ifEmpty { DEFAULT_PROMPT_TEMPLATE }
                )
                repository.insertScript(item)
            } catch (e: Exception) {
                errorMessage.value = "Finalize failed: ${e.message}"
            } finally {
                isFinalizing.value = false
            }
        }
    }

    private fun currentTopicLabel(draft: String): String {
        return draft.lines().firstOrNull { it.isNotBlank() }?.take(30) ?: "Untagged"
    }

    // Manual Updates to active polished script card
    fun updateFinalScriptLocal(newText: String) {
        finalPolishedScript.value = newText
    }

    fun deleteScript(script: SavedScript) {
        viewModelScope.launch {
            repository.deleteScript(script)
        }
    }

    fun deleteScriptById(id: Int) {
        viewModelScope.launch {
            repository.deleteScriptById(id)
        }
    }

    fun editAndSaveScript(script: SavedScript) {
        viewModelScope.launch {
            repository.insertScript(script)
        }
    }

    // Notes Database operations
    fun insertNote(note: SavedNote) {
        viewModelScope.launch {
            repository.insertNote(note)
        }
    }

    fun deleteNote(note: SavedNote) {
        viewModelScope.launch {
            repository.deleteNote(note)
        }
    }

    fun deleteNoteById(id: Int) {
        viewModelScope.launch {
            repository.deleteNoteById(id)
        }
    }

    // JSON Export / Import backup operations
    fun exportDatabaseToText(): String {
        return try {
            val root = org.json.JSONObject()
            
            // Scripts array
            val scriptsArray = org.json.JSONArray()
            savedScripts.value.forEach { script ->
                val scriptObj = org.json.JSONObject()
                scriptObj.put("topic", script.topic)
                scriptObj.put("initialDraft", script.initialDraft)
                scriptObj.put("finalScript", script.finalScript)
                scriptObj.put("linesCount", script.linesCount)
                scriptObj.put("promptUsed", script.promptUsed)
                scriptObj.put("timestamp", script.timestamp)
                scriptsArray.put(scriptObj)
            }
            root.put("saved_scripts", scriptsArray)
            
            // Notes array
            val notesArray = org.json.JSONArray()
            savedNotes.value.forEach { note ->
                val noteObj = org.json.JSONObject()
                noteObj.put("topic", note.topic)
                noteObj.put("content", note.content)
                noteObj.put("timestamp", note.timestamp)
                notesArray.put(noteObj)
            }
            root.put("saved_notes", notesArray)
            
            root.toString(4) // human-readable indent
        } catch (e: Exception) {
            e.printStackTrace()
            ""
        }
    }

    fun importDatabaseFromJson(jsonString: String): Boolean {
        return try {
            val root = org.json.JSONObject(jsonString)
            
            // Import scripts
            val scriptsArray = root.optJSONArray("saved_scripts")
            if (scriptsArray != null) {
                viewModelScope.launch {
                    for (i in 0 until scriptsArray.length()) {
                        val obj = scriptsArray.getJSONObject(i)
                        val script = SavedScript(
                            topic = obj.optString("topic", ""),
                            initialDraft = obj.optString("initialDraft", ""),
                            finalScript = obj.optString("finalScript", ""),
                            linesCount = obj.optInt("linesCount", 10),
                            promptUsed = obj.optString("promptUsed", ""),
                            timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                        )
                        repository.insertScript(script)
                    }
                }
            }
            
            // Import notes
            val notesArray = root.optJSONArray("saved_notes")
            if (notesArray != null) {
                viewModelScope.launch {
                    for (i in 0 until notesArray.length()) {
                        val obj = notesArray.getJSONObject(i)
                        val note = SavedNote(
                            topic = obj.optString("topic", ""),
                            content = obj.optString("content", ""),
                            timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                        )
                        repository.insertNote(note)
                    }
                }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    // Programmable sentence splitter limit 950
    fun getSplitPolishedScriptCards(text: String = finalPolishedScript.value): List<String> {
        if (text.isEmpty()) return emptyList()
        return splitScriptText(text)
    }

    private fun splitScriptText(text: String): List<String> {
        if (text.length <= 950) return listOf(text)

        val result = mutableListOf<String>()
        var remaining = text

        while (remaining.length > 950) {
            val chunk = remaining.substring(0, 950)
            // Backtrack search for '.' or '।' or '\n' 
            var lastSplitIdx = -1
            for (i in 949 downTo 0) {
                val c = chunk[i]
                if (c == '।' || c == '.' || c == '\n') {
                    lastSplitIdx = i
                    break
                }
            }

            if (lastSplitIdx != -1) {
                val sentenceEnd = lastSplitIdx + 1
                val part = remaining.substring(0, sentenceEnd).trim()
                if (part.isNotEmpty()) {
                    result.add(part)
                }
                remaining = remaining.substring(sentenceEnd).trim()
            } else {
                // Hard 950 fallback split
                val part = remaining.substring(0, 950).trim()
                result.add(part)
                remaining = remaining.substring(950).trim()
            }
        }
        if (remaining.isNotEmpty()) {
            result.add(remaining)
        }
        return result
    }
}
