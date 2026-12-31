package pl.cybercat.android

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.provider.MediaStore
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.Settings
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.util.Locale
import java.util.concurrent.Executors
import pl.cybercat.android.assistant.AssistantCommand
import pl.cybercat.android.assistant.AssistantCommandParser
import pl.cybercat.android.assistant.AssistantResponseEngine
import pl.cybercat.android.assistant.AssistantSettingsStore
import pl.cybercat.android.assistant.AssistantContextBuilder
import pl.cybercat.android.assistant.LocalModelEndpointValidator
import pl.cybercat.android.assistant.LocalOpenAiProvider
import pl.cybercat.android.overlay.CyberCatOverlayService
import pl.cybercat.android.pet.PetAction
import pl.cybercat.android.pet.PetStateStore
import pl.cybercat.android.pet.PetStatusFormatter
import pl.cybercat.android.personality.PersonalityMemoryStore
import pl.cybercat.android.personality.PersonalityStatusFormatter

class MainActivity : Activity() {

    private lateinit var statusView: TextView
    private lateinit var petStatsView: TextView
    private lateinit var personalityView: TextView
    private lateinit var memoryView: TextView
    private lateinit var conversationView: TextView
    private lateinit var conversationScroll: ScrollView
    private lateinit var assistantInput: EditText

    private val petStore by lazy { PetStateStore(applicationContext) }
    private val personalityStore by lazy { PersonalityMemoryStore(applicationContext) }
    private val assistantSettingsStore by lazy { AssistantSettingsStore(applicationContext) }
    private val assistantExecutor = Executors.newSingleThreadExecutor()

    private lateinit var modelEndpointInput: EditText
    private lateinit var modelNameInput: EditText
    private lateinit var modelStatusView: TextView

    private var textToSpeech: TextToSpeech? = null
    private var ttsReady = false
    private var lastAssistantReply = "Cześć! Jestem Cyber Kotek."

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
        initializeTextToSpeech()
        appendConversation(
            "CYBER CAT",
            "Cześć! Jestem Cyber Kotek. Możesz do mnie napisać lub nacisnąć przycisk mikrofonu."
        )
    }

    override fun onResume() {
        super.onResume()
        if (::statusView.isInitialized) {
            updateStatus()
            updatePetStatus()
        }
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP
            setPadding(dp(22), dp(28), dp(22), dp(24))
            setBackgroundColor(Color.rgb(10, 15, 29))
        }

        val title = TextView(this).apply {
            text = "CYBER CAT"
            textSize = 30f
            setTextColor(Color.rgb(0, 225, 255))
            letterSpacing = 0.12f
        }
        root.addView(title, matchWrap())

        val subtitle = TextView(this).apply {
            text = "Wirtualny kotek • Tamagotchi • Asystent"
            textSize = 14f
            setTextColor(Color.LTGRAY)
            setPadding(0, dp(7), 0, dp(20))
        }
        root.addView(subtitle, matchWrap())

        statusView = TextView(this).apply {
            textSize = 15f
            setTextColor(Color.WHITE)
            setPadding(dp(14), dp(14), dp(14), dp(14))
            setBackgroundColor(Color.rgb(25, 34, 52))
        }
        root.addView(statusView, matchWrap())

        petStatsView = TextView(this).apply {
            textSize = 15f
            setTextColor(Color.WHITE)
            setPadding(dp(14), dp(14), dp(14), dp(14))
            setBackgroundColor(Color.rgb(25, 34, 52))
        }
        root.addView(petStatsView, matchWrap())

        personalityView = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.WHITE)
            setPadding(dp(14), dp(14), dp(14), dp(14))
            setBackgroundColor(Color.rgb(25, 34, 52))
        }
        root.addView(personalityView, matchWrap())

        memoryView = TextView(this).apply {
            textSize = 13f
            setTextColor(Color.rgb(205, 215, 232))
            setPadding(dp(14), dp(14), dp(14), dp(14))
            setBackgroundColor(Color.rgb(20, 28, 44))
        }
        root.addView(memoryView, matchWrap())

        addSpace(root, 14)
        addSectionTitle(root, "LOKALNY AI BRAIN")
        modelStatusView = TextView(this).apply {
            textSize = 13f
            setTextColor(Color.rgb(180, 220, 235))
            setPadding(0, 0, 0, dp(8))
        }
        root.addView(modelStatusView, matchWrap())

        val savedModelSettings = assistantSettingsStore.load()
        modelEndpointInput = EditText(this).apply {
            hint = "http://192.168.1.20:8080/v1/chat/completions"
            setText(savedModelSettings.endpoint)
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
            textSize = 13f
            setSingleLine(true)
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_VARIATION_URI
        }
        root.addView(modelEndpointInput, matchWrap())

        modelNameInput = EditText(this).apply {
            hint = "Nazwa modelu, np. qwen2.5:3b"
            setText(savedModelSettings.model)
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
            textSize = 13f
            setSingleLine(true)
        }
        root.addView(modelNameInput, matchWrap())

        addButton(root, "Zapisz i włącz lokalny AI") { saveLocalModelSettings(enable = true) }
        addButton(root, "Wyłącz lokalny AI (tryb offline)") { saveLocalModelSettings(enable = false) }

        addSpace(root, 18)
        addSectionTitle(root, "ROZMOWA Z CYBER KOTKIEM")

        conversationView = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.WHITE)
            setPadding(dp(12), dp(12), dp(12), dp(12))
            setBackgroundColor(Color.rgb(20, 28, 44))
        }
        conversationScroll = ScrollView(this).apply {
            isFillViewport = true
            addView(conversationView)
        }
        root.addView(
            conversationScroll,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(180)
            ).apply { bottomMargin = dp(8) }
        )

        assistantInput = EditText(this).apply {
            hint = "Napisz do kotka, np. otwórz YouTube..."
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
            textSize = 14f
            setSingleLine(true)
            imeOptions = EditorInfo.IME_ACTION_SEND
            setPadding(dp(12), dp(8), dp(12), dp(8))
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_SEND) {
                    processAssistantInput()
                    true
                } else false
            }
        }
        root.addView(assistantInput, matchWrap())

        addButton(root, "Wyślij wiadomość") { processAssistantInput() }
        addButton(root, "Mów do Cyber Kotka") { startVoiceRecognition() }
        addButton(root, "Odczytaj ostatnią odpowiedź") { speakLatestReply() }
        addButton(root, "Pomoc – dostępne komendy") { handleAssistantMessage("pomoc") }
        addButton(root, "Wyczyść rozmowę") {
            conversationView.text = ""
            appendConversation(
                "CYBER CAT",
                "Rozmowa wyczyszczona. Pamięć Tamagotchi pozostała bez zmian."
            )
        }

        addSpace(root, 18)
        addSectionTitle(root, "OPIEKA NAD TAMAGOTCHI")

        addButton(root, "1. Zezwól na wyświetlanie nad aplikacjami") { openOverlaySettings() }
        addButton(root, "2. Uruchom Cyber Kotka") { startCat() }
        addButton(root, "Zmień emocję kotka") {
            sendServiceAction(CyberCatOverlayService.ACTION_NEXT_EMOTION)
        }
        addButton(root, "Pogłaszcz kotka") { performCareAction(PetAction.PET) }
        addButton(root, "Daj wirtualną przekąskę") { performCareAction(PetAction.SNACK) }
        addButton(root, "Pobaw się z kotkiem") { performCareAction(PetAction.PLAY) }
        addButton(root, "Czas na odpoczynek") { performCareAction(PetAction.REST) }
        addButton(root, "Zatrzymaj kotka") {
            stopService(Intent(this, CyberCatOverlayService::class.java))
            Toast.makeText(this, "Cyber Kotek zatrzymany", Toast.LENGTH_SHORT).show()
            updateStatus()
        }

        val note = TextView(this).apply {
            text = "Mikrofon działa wyłącznie po naciśnięciu przycisku. Rozmowa tekstowa jest tymczasowa i znika po zamknięciu aplikacji. Stan Tamagotchi i osobowość pozostają zapisane lokalnie. Lokalny AI jest opcjonalny i domyślnie wyłączony; po włączeniu wysyłana jest bieżąca wiadomość do wskazanego serwera w prywatnej sieci."
            textSize = 13f
            setTextColor(Color.rgb(180, 190, 210))
            setPadding(0, dp(20), 0, 0)
        }
        root.addView(note, matchWrap())

        val outerScroll = ScrollView(this).apply {
            addView(root)
            setBackgroundColor(Color.rgb(10, 15, 29))
        }
        setContentView(outerScroll)
        updateStatus()
        updatePetStatus()
        updateLocalModelStatus()
    }

    private fun addSectionTitle(root: LinearLayout, label: String) {
        root.addView(TextView(this).apply {
            text = label
            textSize = 13f
            setTextColor(Color.rgb(0, 225, 255))
            setPadding(0, dp(6), 0, dp(8))
            letterSpacing = 0.08f
        }, matchWrap())
    }

    private fun processAssistantInput() {
        val message = assistantInput.text?.toString().orEmpty().trim()
        if (message.isBlank()) return
        assistantInput.setText("")
        handleAssistantMessage(message)
    }

    private fun handleAssistantMessage(message: String) {
        appendConversation("TY", message)
        val command = AssistantCommandParser.parse(message)
        if (command !is AssistantCommand.Unknown) {
            showAssistantReply(executeAssistantCommand(command))
            return
        }

        val settings = assistantSettingsStore.load()
        if (!settings.enabled) {
            showAssistantReply(AssistantResponseEngine.unknown())
            return
        }
        if (!LocalModelEndpointValidator.isAllowed(settings.endpoint)) {
            showAssistantReply("Adres lokalnego modelu jest nieprawidłowy. Sprawdź ustawienia AI.")
            return
        }

        appendConversation("CYBER CAT", "Łączę się z lokalnym modelem…")
        val context = AssistantContextBuilder.build(
            PetStatusFormatter.summary(petStore.getState()),
            PersonalityStatusFormatter.profileText(personalityStore.snapshot())
        )
        assistantExecutor.execute {
            val result = runCatching {
                LocalOpenAiProvider(settings).respond(message, context)
            }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                val reply = result.getOrElse { error ->
                    "Nie udało się uzyskać odpowiedzi lokalnego modelu: " +
                        (error.message ?: "sprawdź serwer i połączenie Wi-Fi.")
                }
                showAssistantReply(reply)
            }
        }
    }

    private fun showAssistantReply(reply: String) {
        lastAssistantReply = reply
        appendConversation("CYBER CAT", reply)
    }

    private fun saveLocalModelSettings(enable: Boolean) {
        val endpoint = modelEndpointInput.text?.toString()?.trim().orEmpty()
        val model = modelNameInput.text?.toString()?.trim().orEmpty()

        if (model.isBlank() || model.length > 80) {
            Toast.makeText(this, "Podaj prawidłową nazwę modelu (1–80 znaków).", Toast.LENGTH_LONG).show()
            return
        }
        if (enable && !LocalModelEndpointValidator.isAllowed(endpoint)) {
            Toast.makeText(
                this,
                "Dozwolony jest tylko adres HTTP/HTTPS lokalnej sieci IPv4 lub localhost z trasą /v1/chat/completions.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        assistantSettingsStore.save(endpoint, model, enable)
        updateLocalModelStatus()
        Toast.makeText(
            this,
            if (enable) "Lokalny AI włączony." else "Lokalny AI wyłączony. Kotek działa offline.",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun updateLocalModelStatus() {
        if (!::modelStatusView.isInitialized) return
        val settings = assistantSettingsStore.load()
        modelStatusView.text = when {
            !settings.enabled ->
                "STATUS: OFFLINE • rozmowa i komendy działają bez wysyłania tekstu do sieci."
            !LocalModelEndpointValidator.isAllowed(settings.endpoint) ->
                "STATUS: BŁĘDNY ADRES • lokalny model nie zostanie użyty."
            else ->
                "STATUS: LOKALNY MODEL WŁĄCZONY • ${settings.model}\n" +
                    "Wiadomości będą wysyłane do skonfigurowanego serwera LAN."
        }
    }

    private fun executeAssistantCommand(command: AssistantCommand): String =
        when (command) {
            AssistantCommand.OpenSettings ->
                launchIntent(Intent(Settings.ACTION_SETTINGS), "Otwieram ustawienia telefonu.")

            AssistantCommand.OpenYouTube ->
                launchIntent(
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com")),
                    "Otwieram YouTube."
                )

            AssistantCommand.OpenCamera ->
                launchIntent(
                    Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
                    "Otwieram aparat."
                )

            AssistantCommand.OpenCalendar ->
                launchIntent(
                    Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR),
                    "Otwieram kalendarz."
                )

            AssistantCommand.OpenBrowser ->
                launchIntent(
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com")),
                    "Otwieram przeglądarkę."
                )

            AssistantCommand.ShowPetStatus -> {
                val pet = PetStatusFormatter.summary(petStore.getState())
                val personality = PersonalityStatusFormatter.profileText(personalityStore.snapshot())
                "$pet\n\n$personality"
            }

            AssistantCommand.Help -> AssistantResponseEngine.help()

            AssistantCommand.Greeting ->
                AssistantResponseEngine.greeting(personalityStore.snapshot().profile)

            is AssistantCommand.Care ->
                performCareAction(command.action, showToast = false)

            is AssistantCommand.SetTimer -> {
                val intent = Intent(AlarmClock.ACTION_SET_TIMER)
                    .putExtra(AlarmClock.EXTRA_LENGTH, command.seconds)
                    .putExtra(AlarmClock.EXTRA_MESSAGE, "Cyber Cat")
                    .putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                launchIntent(
                    intent,
                    "Ustawiam minutnik na ${formatDuration(command.seconds)}."
                )
            }

            AssistantCommand.Unknown -> AssistantResponseEngine.unknown()
        }

    private fun launchIntent(intent: Intent, successMessage: String): String =
        try {
            startActivity(intent)
            successMessage
        } catch (_: ActivityNotFoundException) {
            "Nie znalazłem aplikacji, która mogłaby wykonać tę czynność."
        } catch (_: Exception) {
            "Android nie pozwolił uruchomić tej funkcji."
        }

    private fun formatDuration(seconds: Int): String =
        if (seconds % 60 == 0) {
            "${seconds / 60} min"
        } else {
            "${seconds} s"
        }

    private fun appendConversation(speaker: String, message: String) {
        val existing = conversationView.text?.toString().orEmpty()
        val newText = if (existing.isBlank()) {
            "$speaker: $message"
        } else {
            "$existing\n\n$speaker: $message"
        }
        val lines = newText.split("\n")
        conversationView.text = lines.takeLast(48).joinToString("\n")
        conversationScroll.post { conversationScroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun startVoiceRecognition() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), REQUEST_AUDIO)
            return
        }
        launchVoiceRecognition()
    }

    private fun launchVoiceRecognition() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pl-PL")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "pl-PL")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Powiedz, co mam zrobić")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        try {
            if (intent.resolveActivity(packageManager) == null) {
                Toast.makeText(this, "Brak zainstalowanej usługi rozpoznawania mowy.", Toast.LENGTH_LONG).show()
            } else {
                startActivityForResult(intent, REQUEST_VOICE)
            }
        } catch (_: Exception) {
            Toast.makeText(this, "Nie udało się uruchomić rozpoznawania mowy.", Toast.LENGTH_LONG).show()
        }
    }

    @Deprecated("Handled for compatibility with the current minimum Android API.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_VOICE && resultCode == RESULT_OK) {
            val recognized = data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!recognized.isNullOrBlank()) {
                handleAssistantMessage(recognized)
            }
        }
    }

    @Deprecated("Handled for compatibility with the current minimum Android API.")
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_AUDIO) {
            if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
                launchVoiceRecognition()
            } else {
                Toast.makeText(this, "Mikrofon nie został udostępniony.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun initializeTextToSpeech() {
        textToSpeech = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val result = textToSpeech?.setLanguage(Locale("pl", "PL"))
                ttsReady = result != TextToSpeech.LANG_MISSING_DATA &&
                    result != TextToSpeech.LANG_NOT_SUPPORTED
                if (!ttsReady) {
                    Toast.makeText(
                        this,
                        "Silnik TTS nie ma polskiego głosu. Zainstaluj polski głos w ustawieniach syntezy mowy Androida.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun speakLatestReply() {
        if (!ttsReady || textToSpeech == null) {
            Toast.makeText(this, "Polski głos TTS nie jest jeszcze dostępny.", Toast.LENGTH_SHORT).show()
            return
        }
        textToSpeech?.speak(
            lastAssistantReply,
            TextToSpeech.QUEUE_FLUSH,
            null,
            "cyber_cat_reply"
        )
    }

    private fun performCareAction(action: PetAction, showToast: Boolean = true): String {
        val state = petStore.perform(action)
        personalityStore.recordAction(action)
        petStatsView.text = PetStatusFormatter.summary(state)
        updatePersonalityViews()
        sendServiceAction(CyberCatOverlayService.ACTION_REFRESH_PET)

        val message = when (action) {
            PetAction.PET -> "Kotek mruczy z zadowolenia."
            PetAction.SNACK -> "Wirtualna przekąska podana."
            PetAction.PLAY -> "Świetna zabawa!"
            PetAction.REST -> "Czas na regenerację."
        }
        if (showToast) Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        return message
    }

    private fun updatePetStatus() {
        if (::petStatsView.isInitialized) {
            petStatsView.text = PetStatusFormatter.summary(petStore.getState())
            updatePersonalityViews()
        }
    }

    private fun updatePersonalityViews() {
        if (!::personalityView.isInitialized || !::memoryView.isInitialized) return
        val snapshot = personalityStore.snapshot()
        personalityView.text = PersonalityStatusFormatter.profileText(snapshot)
        memoryView.text = PersonalityStatusFormatter.memoryText(snapshot)
    }

    private fun startCat() {
        if (!Settings.canDrawOverlays(this)) {
            openOverlaySettings()
            Toast.makeText(
                this,
                "Włącz zgodę na wyświetlanie nad innymi aplikacjami i wróć tutaj.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                REQUEST_NOTIFICATIONS
            )
        }

        sendServiceAction(CyberCatOverlayService.ACTION_SHOW)
        Toast.makeText(this, "Uruchamiam Cyber Kotka", Toast.LENGTH_SHORT).show()
        updateStatus()
    }

    private fun sendServiceAction(action: String) {
        val intent = Intent(this, CyberCatOverlayService::class.java).apply {
            this.action = action
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }
        } catch (error: Exception) {
            Toast.makeText(
                this,
                "Nie udało się uruchomić usługi: ${error.localizedMessage ?: "błąd"}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun openOverlaySettings() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${packageName}")
        )
        startActivity(intent)
    }

    private fun updateStatus() {
        val granted = Settings.canDrawOverlays(this)
        statusView.text = if (granted) {
            "NAKŁADKA: ZEZWOLONO\nMożesz uruchomić kotka."
        } else {
            "NAKŁADKA: BRAK ZGODY\nNajpierw przyznaj uprawnienie w ustawieniach Androida."
        }
        statusView.setTextColor(
            if (granted) Color.rgb(115, 245, 180) else Color.rgb(255, 190, 110)
        )
    }

    private fun addButton(root: LinearLayout, label: String, action: () -> Unit) {
        val button = Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 14f
            setOnClickListener { action() }
        }
        root.addView(
            button,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8) }
        )
    }

    private fun addSpace(root: LinearLayout, heightDp: Int) {
        root.addView(View(this), LinearLayout.LayoutParams(1, dp(heightDp)))
    }

    private fun matchWrap() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    )

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        textToSpeech = null
        assistantExecutor.shutdownNow()
        super.onDestroy()
    }

    companion object {
        private const val REQUEST_NOTIFICATIONS = 3001
        private const val REQUEST_AUDIO = 3002
        private const val REQUEST_VOICE = 3003
    }
}
