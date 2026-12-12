package com.ultron.app

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.*
import android.text.InputType
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
import android.speech.tts.TextToSpeech
import java.util.Locale

class MainActivity : Activity() {

    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var tts: TextToSpeech
    private lateinit var chat: LinearLayout
    private lateinit var ultronCore: UltronCoreView
    private lateinit var input: EditText
    private lateinit var apiKey: String

    private val history = JSONArray()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this) { status ->
    if (status == TextToSpeech.SUCCESS) {
        tts.language = Locale("en", "IN")
        tts.setPitch(0.55f)
        tts.setSpeechRate(0.82f)
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
    speak("Systems online. Welcome back, sir. I am ULTRON. All systems are operational. How may I assist you today.")
}, 10000)
    }
        }

        apiKey = getPreferences(0)
            .getString("gemini_key", "") ?: ""

        createUI()
    }

    private fun createUI() {

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(20, 35, 20, 15)
        root.setBackgroundColor(Color.rgb(8, 13, 22))

        val title = TextView(this)
        title.text = "ULTRON"
        title.textSize = 30f
        title.gravity = Gravity.CENTER
        title.setTextColor(Color.CYAN)

        root.addView(title)

        val subtitle = TextView(this)
        subtitle.text = "PERSONAL AI ASSISTANT"
        subtitle.gravity = Gravity.CENTER
        subtitle.setTextColor(Color.LTGRAY)

        root.addView(subtitle)
        ultronCore = UltronCoreView(this)

root.addView(
    ultronCore,
    LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        420
    )        
)


        val settings = Button(this)
        settings.text = "⚙ Settings"
        settings.setOnClickListener { openSettings() }
        root.addView(settings)

        val scroll = ScrollView(this)

        chat = LinearLayout(this)
        chat.orientation = LinearLayout.VERTICAL
        chat.setPadding(5, 15, 5, 15)

        scroll.addView(chat)

        root.addView(
            scroll,
            LinearLayout.LayoutParams(0, 0, 1f)
        )

        input = EditText(this)
        input.hint = "Ask Ultron anything..."
        input.setTextColor(Color.WHITE)
        input.setHintTextColor(Color.GRAY)
        input.setSingleLine(true)

        val row = LinearLayout(this)

        row.addView(
            input,
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        val send = Button(this)
        send.text = "SEND"
        send.setOnClickListener { sendMessage() }

        row.addView(send)

        root.addView(row)

        val voice = Button(this)
        voice.text = "🎙 SPEAK TO ULTRON"
        voice.setOnClickListener { startVoice() }

        root.addView(voice)

        setContentView(root)

        addMessage("ULTRON", "Systems online. Welcome, sir.")
    }

    private fun addMessage(sender: String, message: String) {

        val text = TextView(this)
        text.text = "$sender:\n$message"
        text.textSize = 16f
        text.setTextColor(
            if (sender == "ULTRON") Color.CYAN
            else Color.WHITE
        )
        text.setPadding(12, 12, 12, 12)

        chat.addView(text)
    }
private fun speak(text: String) {
    if (::tts.isInitialized) {
        tts.speak(
            text,
            TextToSpeech.QUEUE_FLUSH,
            null,
            "ULTRON_VOICE"
        )
    }
}
    private fun openSettings() {

        val field = EditText(this)
        field.hint = "Paste Gemini API key"
        field.inputType =
            InputType.TYPE_CLASS_TEXT or
            InputType.TYPE_TEXT_VARIATION_PASSWORD

        field.setText(apiKey)

        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(25, 15, 25, 10)
        box.addView(field)

        android.app.AlertDialog.Builder(this)
            .setTitle("Ultron Settings")
            .setView(box)
            .setPositiveButton("SAVE") { _, _ ->

                apiKey = field.text.toString().trim()

                getPreferences(0).edit()
                    .putString("gemini_key", apiKey)
                    .apply()

                addMessage("ULTRON", "API settings saved.")
            }
            .setNegativeButton("CANCEL", null)
            .show()
    }

    private fun sendMessage() {

        val message = input.text.toString().trim()

        if (message.isEmpty()) return

        if (apiKey.isEmpty()) {
            addMessage("ULTRON", "Please add your Gemini API key in Settings.")
            return
        }

        input.setText("")
        addMessage("YOU", message)

        executor.execute {

            try {

                val contents = JSONArray()

                val userMessage = JSONObject()
                    .put("role", "user")
                    .put(
                        "parts",
                        JSONArray().put(
                            JSONObject().put("text", message)
                        )
                    )

                contents.put(userMessage)

                val body = JSONObject()
                    .put("contents", contents)

                val url = URL(
                    "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent?key=$apiKey"
                )

                val connection =
                    url.openConnection() as HttpURLConnection

                connection.requestMethod = "POST"
                connection.connectTimeout = 20000
                connection.readTimeout = 30000
                connection.doOutput = true

                connection.setRequestProperty(
                    "Content-Type",
                    "application/json"
                )

                connection.outputStream.use {
                    it.write(body.toString().toByteArray(Charsets.UTF_8))
                }

                val code = connection.responseCode

                val stream =
                    if (code in 200..299) connection.inputStream
                    else connection.errorStream

                val response = stream.bufferedReader().use {
                    it.readText()
                }

                connection.disconnect()

                val json = JSONObject(response)

                val answer = if (code in 200..299) {
                    json.getJSONArray("candidates")
                        .getJSONObject(0)
                        .getJSONObject("content")
                        .getJSONArray("parts")
                        .getJSONObject(0)
                        .getString("text")
                } else {
                    "API error ($code): " +
                        json.optJSONObject("error")
                            ?.optString("message", "Unknown error")
                }

                runOnUiThread {
    addMessage("ULTRON", answer)
    speak(answer)
                }

            } catch (e: Exception) {

                runOnUiThread {
                    addMessage(
                        "ULTRON",
                        "Connection error: ${e.message}"
                    )
                }
            }
        }
    }

    private fun startVoice() {

        try {

            val intent = android.content.Intent(
                android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH
            )

            intent.putExtra(
                android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )

            intent.putExtra(
                android.speech.RecognizerIntent.EXTRA_LANGUAGE,
                "en-IN"
            )

            startActivityForResult(intent, 100)

        } catch (e: Exception) {
            addMessage("ULTRON", "Voice recognition unavailable.")
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: android.content.Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == 100 && resultCode == RESULT_OK) {

            val result = data?.getStringArrayListExtra(
                android.speech.RecognizerIntent.EXTRA_RESULTS
            )

            input.setText(result?.firstOrNull() ?: "")
            sendMessage()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        executor.shutdown()
    }
}
