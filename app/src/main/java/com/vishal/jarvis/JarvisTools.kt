package com.vishal.jarvis

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object JarvisTools {

    private fun prop(type: String, desc: String): JSONObject =
        JSONObject().put("type", type).put("description", desc)

    fun declarations(): JSONArray {
        val list = JSONArray()

        list.put(
            JSONObject().put("name", "open_app")
                .put("description", "Phone me kisi app ko naam se kholo.")
                .put(
                    "parameters", JSONObject()
                        .put("type", "OBJECT")
                        .put(
                            "properties",
                            JSONObject().put("app_name", prop("STRING", "App ka naam, jaise WhatsApp, YouTube, Chrome, Camera"))
                        )
                        .put("required", JSONArray().put("app_name"))
                )
        )

        list.put(
            JSONObject().put("name", "read_screen")
                .put("description", "Abhi screen par jo dikh raha hai uska text padho.")
        )

        list.put(
            JSONObject().put("name", "tap_text")
                .put("description", "Screen par diye gaye text ya label wale button/link par tap karo.")
                .put(
                    "parameters", JSONObject()
                        .put("type", "OBJECT")
                        .put("properties", JSONObject().put("text", prop("STRING", "Screen par dikhne wala text")))
                        .put("required", JSONArray().put("text"))
                )
        )

        list.put(
            JSONObject().put("name", "type_text")
                .put("description", "Abhi focus wale text box me text likho (search ya message).")
                .put(
                    "parameters", JSONObject()
                        .put("type", "OBJECT")
                        .put("properties", JSONObject().put("text", prop("STRING", "Jo likhna hai")))
                        .put("required", JSONArray().put("text"))
                )
        )

        list.put(
            JSONObject().put("name", "global_action")
                .put("description", "Phone ka system button dabao: back, home, recents, ya notifications kholo.")
                .put(
                    "parameters", JSONObject()
                        .put("type", "OBJECT")
                        .put(
                            "properties",
                            JSONObject().put(
                                "action",
                                JSONObject().put("type", "STRING")
                                    .put("description", "back | home | recents | notifications")
                                    .put("enum", JSONArray().put("back").put("home").put("recents").put("notifications"))
                            )
                        )
                        .put("required", JSONArray().put("action"))
                )
        )

        list.put(
            JSONObject().put("name", "scroll")
                .put("description", "Screen ko neeche ya upar scroll karo.")
                .put(
                    "parameters", JSONObject()
                        .put("type", "OBJECT")
                        .put(
                            "properties",
                            JSONObject().put(
                                "direction",
                                JSONObject().put("type", "STRING")
                                    .put("description", "down = neeche ka hissa dekho, up = upar jao")
                                    .put("enum", JSONArray().put("down").put("up"))
                            )
                        )
                        .put("required", JSONArray().put("direction"))
                )
        )

        list.put(
            JSONObject().put("name", "open_url")
                .put("description", "Browser me koi website kholo.")
                .put(
                    "parameters", JSONObject()
                        .put("type", "OBJECT")
                        .put("properties", JSONObject().put("url", prop("STRING", "https:// se shuru hone wala poora URL")))
                        .put("required", JSONArray().put("url"))
                )
        )

        return list
    }

    fun execute(name: String, args: JSONObject, ctx: Context): String {
        return try {
            when (name) {
                "open_app" -> AppLauncher.openApp(ctx, args.optString("app_name"))
                "read_screen" -> {
                    val s = PhoneController.readScreen()
                    if (s.isBlank()) "Screen khali hai, ya accessibility service band hai." else s.take(4000)
                }
                "tap_text" -> PhoneController.tapText(args.optString("text"))
                "type_text" -> PhoneController.typeText(args.optString("text"))
                "global_action" -> PhoneController.globalAction(args.optString("action"))
                "scroll" -> PhoneController.scroll(args.optString("direction", "down"))
                "open_url" -> AppLauncher.openUrl(ctx, args.optString("url"))
                else -> "Aisa koi tool nahi hai: " + name
            }
        } catch (e: Exception) {
            "Tool fail hua: " + (e.message ?: "")
        }
    }
}
