package com.example.data

import org.json.JSONArray
import org.json.JSONObject

data class Scene(
    val sceneNumber: Int,
    val title: String,
    val visualDescription: String,
    val narratorText: String,
    val characterDialogue: String? = null,
    val bgmTrack: String = "Eerie Drone",
    val sfxTrack: String = "Wind Howl"
) {
    fun toJsonObject(): JSONObject {
        val obj = JSONObject()
        obj.put("sceneNumber", sceneNumber)
        obj.put("title", title)
        obj.put("visualDescription", visualDescription)
        obj.put("narratorText", narratorText)
        obj.put("characterDialogue", characterDialogue ?: "")
        obj.put("bgmTrack", bgmTrack)
        obj.put("sfxTrack", sfxTrack)
        return obj
    }

    companion object {
        fun fromJsonObject(obj: JSONObject): Scene {
            return Scene(
                sceneNumber = obj.optInt("sceneNumber", 1),
                title = obj.optString("title", "Scary Scene"),
                visualDescription = obj.optString("visualDescription", ""),
                narratorText = obj.optString("narratorText", ""),
                characterDialogue = obj.optString("characterDialogue", null).takeIf { !it.isNullOrEmpty() },
                bgmTrack = obj.optString("bgmTrack", "Eerie Drone"),
                sfxTrack = obj.optString("sfxTrack", "Wind Howl")
            )
        }
    }
}

data class Screenplay(
    val title: String,
    val description: String,
    val characterVoiceDescriptions: String,
    val scenes: List<Scene>
) {
    fun toJsonString(): String {
        val obj = JSONObject()
        obj.put("title", title)
        obj.put("description", description)
        obj.put("characterVoiceDescriptions", characterVoiceDescriptions)
        
        val arr = JSONArray()
        scenes.forEach { arr.put(it.toJsonObject()) }
        obj.put("scenes", arr)
        
        return obj.toString()
    }

    companion object {
        fun fromJsonString(jsonStr: String): Screenplay {
            if (jsonStr.isEmpty()) return getFallbackScreenplay()
            try {
                val obj = JSONObject(jsonStr)
                val title = obj.optString("title", "Unnamed Horror Story")
                val description = obj.optString("description", "")
                val characterVoiceDescriptions = obj.optString("characterVoiceDescriptions", "")
                
                val arr = obj.optJSONArray("scenes")
                val scenesList = mutableListOf<Scene>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val sceneObj = arr.getJSONObject(i)
                        scenesList.add(Scene.fromJsonObject(sceneObj))
                    }
                }
                return Screenplay(title, description, characterVoiceDescriptions, scenesList)
            } catch (e: Exception) {
                return getFallbackScreenplay()
            }
        }

        fun getFallbackScreenplay(userPrompt: String = "An ancient haveli with a secret basement"): Screenplay {
            return Screenplay(
                title = "Mera Saya: The Haunting",
                description = "An original horror narrative based on prompt: $userPrompt",
                characterVoiceDescriptions = "Deep Urdu Narrator (Kabir), Creepy Ghoul (Zameer)",
                scenes = listOf(
                    Scene(
                        sceneNumber = 1,
                        title = "Dahliz Ka Khauf",
                        visualDescription = "A decaying wooden cabin in a dense forest, creepy foggy background, cinematic 3D style",
                        narratorText = "Sannaata thaa... par tabhi, us purane darwaaze par kisi ne dastak di. Lekin baahar koi nahi thaa...",
                        characterDialogue = "Kaun hai wahan? Mujhe tang mat karo!",
                        bgmTrack = "Eerie Drone",
                        sfxTrack = "Wind Howl"
                    ),
                    Scene(
                        sceneNumber = 2,
                        title = "Basement Ka Saaya",
                        visualDescription = "An eerie dark decaying Indian haveli corridor at night, flickering green and yellow lanterns, atmospheric mist, cinematic 3D horror style",
                        narratorText = "Haveli ke tah-khaane se sarr-sarahat ki aawaaz aa rahi thi. Woh aahista se niche utra...",
                        characterDialogue = "Niche mat jaao! Wahan woh rehta hai...",
                        bgmTrack = "Heartbeat Tension",
                        sfxTrack = "Door Creak"
                    ),
                    Scene(
                        sceneNumber = 3,
                        title = "La-pata Insaan",
                        visualDescription = "A terrifying dark shadowed figure with faint white glowing eyes standing in a foggy dense forest, spooky gothic digital art",
                        narratorText = "Achanak, chiraag gul ho gaya! Aur andhere se do surkh aankhein chamkeen!",
                        characterDialogue = "Tum ab kabhi baahar nahi jaa sakoge!",
                        bgmTrack = "Spooky Violins",
                        sfxTrack = "Sudden Screech"
                    )
                )
            )
        }
    }
}
