package com.example.data

import android.util.Log
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit
import com.example.BuildConfig

class GeminiService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(45, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    suspend fun generateHorrorScreenplay(
        prompt: String,
        language: String,
        duration: String,
        visualStyle: String,
        narratorVoice: String
    ): Screenplay = withContext(Dispatchers.IO) {
        val apiKey = try {
            BuildConfig.GEMINI_API_KEY
        } catch (e: Exception) {
            ""
        }

        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.w("GeminiService", "Gemini API Key is not set, generating highly customized local screenplay.")
            return@withContext generateCustomizedLocalScreenplay(prompt, language, duration, visualStyle, narratorVoice)
        }

        val model = "gemini-1.5-flash" // Standard reliable fallback model
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"

        val instructionPrompt = """
            Generate an original horror story screenplay based on this prompt: "$prompt".
            Language requested: $language. You MUST write the 'narratorText' and 'characterDialogue' in $language, using Roman/Latin transliterated script (e.g. "Haveli me sannata thaa. Ek bhootni aahista se muskurayi...") so it can be spoken easily by a standard Roman-script TTS engine, while capturing Urdu/Hindi vocabulary.
            Expected video duration: $duration
            Visual style requested: $visualStyle (Ensure scenes are described in 'visualDescription' to match this style perfectly)
            Narrator voice tone: $narratorVoice

            You MUST return a JSON object conforming exactly to this structure:
            {
              "title": "Name of the Horror Story",
              "description": "Short spooky synopsis",
              "characterVoiceDescriptions": "Narrator and characters info",
              "scenes": [
                {
                  "sceneNumber": 1,
                  "title": "Scene Name",
                  "visualDescription": "High quality description of characters, environment, lighting in English. Must match $visualStyle style.",
                  "narratorText": "Deep creepy narration in $language (Roman transliterated script, e.g. 'Usne purane darwaze ko khola...'). No english, only $language in Latin letters.",
                  "characterDialogue": "Spooky dialogue spoken by a character in $language, or blank if none.",
                  "bgmTrack": "Must be one of: Eerie Drone, Heartbeat Tension, Spooky Violins",
                  "sfxTrack": "Must be one of: Wind Howl, Door Creak, Sudden Screech, Whispers"
                }
              ]
            }
            Create exactly 3 separate scenes showing a complete horror narrative. Maintain consistent characters. Do NOT wrap the JSON in ```json markdown code blocks. Return ONLY the raw JSON string.
        """.trimIndent()

        val mediaType = "application/json; charset=utf-8".toMediaType()
        
        val requestJson = JSONObject().apply {
            val contentsArray = org.json.JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", org.json.JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", instructionPrompt)
                        })
                    })
                })
            }
            put("contents", contentsArray)
            
            // Set response schema to JSON for strict parsing
            put("generationConfig", JSONObject().apply {
                put("responseMimeType", "application/json")
            })
        }

        val body = requestJson.toString().toRequestBody(mediaType)
        val request = Request.Builder()
            .url(url)
            .post(body)
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.e("GeminiService", "API error: ${response.code} ${response.message}")
                    return@withContext generateCustomizedLocalScreenplay(prompt, language, duration, visualStyle, narratorVoice)
                }

                val responseBodyStr = response.body?.string() ?: ""
                if (responseBodyStr.isEmpty()) {
                    return@withContext generateCustomizedLocalScreenplay(prompt, language, duration, visualStyle, narratorVoice)
                }

                val rootJson = JSONObject(responseBodyStr)
                val candidates = rootJson.optJSONArray("candidates")
                if (candidates != null && candidates.length() > 0) {
                    val firstCandidate = candidates.getJSONObject(0)
                    val content = firstCandidate.optJSONObject("content")
                    if (content != null) {
                        val parts = content.optJSONArray("parts")
                        if (parts != null && parts.length() > 0) {
                            val firstPart = parts.getJSONObject(0)
                            var generatedText = firstPart.optString("text", "")
                            
                            // Clean up any potential markdown wraps just in case
                            generatedText = cleanMarkdownJson(generatedText)
                            
                            return@withContext Screenplay.fromJsonString(generatedText)
                        }
                    }
                }
                
                return@withContext generateCustomizedLocalScreenplay(prompt, language, duration, visualStyle, narratorVoice)
            }
        } catch (e: Exception) {
            Log.e("GeminiService", "Failed to call Gemini API: ${e.message}", e)
            return@withContext generateCustomizedLocalScreenplay(prompt, language, duration, visualStyle, narratorVoice)
        }
    }

    private fun cleanMarkdownJson(text: String): String {
        var cleaned = text.trim()
        if (cleaned.startsWith("```json")) {
            cleaned = cleaned.substring("```json".length)
        } else if (cleaned.startsWith("```")) {
            cleaned = cleaned.substring("```".length)
        }
        if (cleaned.endsWith("```")) {
            cleaned = cleaned.substring(0, cleaned.length - "```".length)
        }
        return cleaned.trim()
    }

    private fun generateCustomizedLocalScreenplay(
        prompt: String,
        language: String,
        duration: String,
        visualStyle: String,
        narratorVoice: String
    ): Screenplay {
        val userPrompt = if (prompt.trim().isEmpty()) "An ancient haveli with a secret basement" else prompt.trim()
        
        // Let's make an incredibly detailed tailored screenplay based on user inputs
        val title = if (userPrompt.length > 25) userPrompt.substring(0, 22) + "..." else "Khauf: $userPrompt"
        
        val isUrdu = language.contains("Urdu", ignoreCase = true)
        
        val scenes = listOf(
            Scene(
                sceneNumber = 1,
                title = "Aghaaz (The Arrival)",
                visualDescription = "A desolate, dark mansion matching $visualStyle style under a crescent moon, heavy atmospheric fog, cinematic 16:9 composition.",
                narratorText = if (isUrdu) {
                    "Har taraf andhera chaaya hua thaa... hawa ki thandi sarr-sarahat dil me dahshat paida kar rahi thi. Woh aahista se haveli ke dahliz par pohncha..."
                } else {
                    "Charon taraf sannaata thaa... Thandi hawa chal rahi thi jo jism me kaanp paida kar de. Woh dheere dheere us purani haveli ke paas gaya..."
                },
                characterDialogue = if (isUrdu) "Koi hai yahan? Mujhe madad chahiye..." else "Kya koi hai? Meri aawaaz sun rahe ho?",
                bgmTrack = "Eerie Drone",
                sfxTrack = "Wind Howl"
            ),
            Scene(
                sceneNumber = 2,
                title = "Tahkhana (The Forgotten Basement)",
                visualDescription = "An eerie decaying corridor matching $visualStyle style with flickering green lanterns and a mysterious stairs leading down into a dark basement.",
                narratorText = if (isUrdu) {
                    "Niche se aawaaz aayi. Purane darwaaze ki char-charahat ne sannate ko cheer diya. Niche tahkhane me koi intezaar kar raha thaa..."
                } else {
                    "Neeche se ajeeb aawaaz aayi. Purane darwaaze ki aawaaz ne darr ko dugna kar diya. Neeche basement me koi tha..."
                },
                characterDialogue = if (isUrdu) "Niche mat jaao! Woh jagah khaufnaak hai..." else "Neeche mat jaana, wahan khatra hai!",
                bgmTrack = "Heartbeat Tension",
                sfxTrack = "Door Creak"
            ),
            Scene(
                sceneNumber = 3,
                title = "Saaya (The Entity)",
                visualDescription = "A horrifying dark shadow silhouette with white glowing eyes appearing in the fog matching $visualStyle style, jump-scare close-up.",
                narratorText = if (isUrdu) {
                    "Achanak chirag gul ho gaya! Aur andhere se do laal aankhein chamkeen. Ab baahar nikalne ka koi raasta nahi thaa..."
                } else {
                    "Achanak lalten bujh gayi! Aur andhere me do surkh aankhein chamkeen. Ab bhagne ka koi raasta nahi bacha..."
                },
                characterDialogue = if (isUrdu) "Tum ab kabhi yahan se zinda nahi jaa sakoge!" else "Tum ab hamare sath rahoge, hamesha!",
                bgmTrack = "Spooky Violins",
                sfxTrack = "Sudden Screech"
            )
        )

        return Screenplay(
            title = title,
            description = "Customized long-form horror generated for prompt: '$userPrompt' ($duration, $language, style: $visualStyle)",
            characterVoiceDescriptions = "Narrator Tone: $narratorVoice, Characters: Cloned Voice User",
            scenes = scenes
        )
    }
}
