package pl.cybercat.android

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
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
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.concurrent.Executors
import pl.cybercat.android.assistant.AssistantCommand
import pl.cybercat.android.assistant.AssistantCommandParser
import pl.cybercat.android.assistant.ConversationMemoryStore
import pl.cybercat.android.assistant.EmotionAwareReplyEngine
import pl.cybercat.android.assistant.EmotionIntentClassifier
import pl.cybercat.android.assistant.ModelReplyParser
import pl.cybercat.android.assistant.AssistantResponseEngine
import pl.cybercat.android.assistant.AssistantSettingsStore
import pl.cybercat.android.assistant.AssistantContextBuilder
import pl.cybercat.android.assistant.LocalModelEndpointValidator
import pl.cybercat.android.assistant.LocalOpenAiProvider
import pl.cybercat.android.backup.PetBackupCodec
import pl.cybercat.android.backup.PetBackupSnapshot
import pl.cybercat.android.behavior.CatAutonomySettingsStore
import pl.cybercat.android.behavior.CatRoamingSettingsStore
import pl.cybercat.android.behavior.CatEmotion
import pl.cybercat.android.overlay.LaserGameSettingsStore
import pl.cybercat.android.overlay.CyberCatOverlayService
import pl.cybercat.android.overlay.CatSpritePackStore
import pl.cybercat.android.pet.PetAction
import pl.cybercat.android.pet.PetStateStore
import pl.cybercat.android.pet.PetStatusFormatter
import pl.cybercat.android.personality.CatHabitEngine
import pl.cybercat.android.personality.PersonalityMemoryStore
import pl.cybercat.android.personality.PersonalityStatusFormatter
import pl.cybercat.android.world.CatWorldEngine
import pl.cybercat.android.world.CatWorldSettingsStore

class MainActivity : Activity() {

    private lateinit var statusView: TextView
    private lateinit var petStatsView: TextView
    private lateinit var personalityView: TextView
    private lateinit var memoryView: TextView
    private lateinit var conversationView: TextView
    private lateinit var conversationScroll: ScrollView
    private lateinit var assistantInput: EditText
    private lateinit var spritePackStatusView: TextView
    private lateinit var laserDifficultyView: TextView
    private lateinit var worldStatusView: TextView

    private val petStore by lazy { PetStateStore(applicationContext) }
    private val personalityStore by lazy { PersonalityMemoryStore(applicationContext) }
    private val assistantSettingsStore by lazy { AssistantSettingsStore(applicationContext) }
    private val conversationMemoryStore by lazy { ConversationMemoryStore(applicationContext) }
    private val autonomySettingsStore by lazy { CatAutonomySettingsStore(applicationContext) }
    private val roamingSettingsStore by lazy { CatRoamingSettingsStore(applicationContext) }
    private val laserSettingsStore by lazy { LaserGameSettingsStore(applicationContext) }
    private val catHabitEngine by lazy { CatHabitEngine() }
    private val worldEngine by lazy { CatWorldEngine() }
    private val worldSettingsStore by lazy { CatWorldSettingsStore(applicationContext) }
    private val assistantExecutor = Executors.newSingleThreadExecutor()

    private lateinit var modelEndpointInput: EditText
    private lateinit var modelNameInput: EditText
    private lateinit var modelStatusView: TextView
    private lateinit var conversationMemoryCheckBox: CheckBox
    private lateinit var autonomyEnabledCheckBox: CheckBox
    private lateinit var roamingEnabledCheckBox: CheckBox
    private var pendingBackupJson: String? = null

    private var textToSpeech: TextToSpeech? = null
    private var ttsReady = false
    private var lastAssistantReply = "Cześć! Jestem Cyber Kotek."
    private var lastAssistantEmotion = CatEmotion.CURIOSITY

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
            updateWorldStatus()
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

        conversationMemoryCheckBox = CheckBox(this).apply {
            text = "Zapamiętuj rozmowy lokalnie także po zamknięciu aplikacji"
            textSize = 13f
            setTextColor(Color.rgb(205, 215, 232))
            isChecked = conversationMemoryStore.isPersistentMemoryEnabled()
            setOnCheckedChangeListener { _, enabled ->
                conversationMemoryStore.setPersistentMemoryEnabled(enabled)
                Toast.makeText(
                    this@MainActivity,
                    if (enabled) "Pamięć rozmowy zapisywana lokalnie." else "Trwała pamięć rozmowy wyłączona i wyczyszczona.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
        root.addView(conversationMemoryCheckBox, matchWrap())

        addSpace(root, 12)
        addSectionTitle(root, "AUTONOMIA CYBER KOTKA")
        autonomyEnabledCheckBox = CheckBox(this).apply {
            text = "Pozwól kotkowi na samodzielne, drobne zachowania"
            textSize = 13f
            setTextColor(Color.rgb(205, 215, 232))
            isChecked = autonomySettingsStore.isEnabled()
            setOnCheckedChangeListener { _, enabled ->
                autonomySettingsStore.setEnabled(enabled)
                Toast.makeText(
                    this@MainActivity,
                    if (enabled) "Autonomia kotka włączona." else "Autonomia kotka wyłączona.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
        root.addView(autonomyEnabledCheckBox, matchWrap())
        val autonomyHint = TextView(this).apply {
            text = "Kotek może zareagować po około 90 sekundach bez kontaktu. Częstotliwość jest ograniczona. Zachowania nie zużywają energii ani innych zasobów gry."
            textSize = 12f
            setTextColor(Color.rgb(160, 180, 200))
            setPadding(0, 0, 0, dp(8))
        }
        root.addView(autonomyHint, matchWrap())

        addSpace(root, 18)
        addSectionTitle(root, "SWOBODNE WĘDROWANIE")
        roamingEnabledCheckBox = CheckBox(this).apply {
            text = "Pozwól kotkowi spacerować po całym ekranie"
            textSize = 13f
            setTextColor(Color.rgb(205, 215, 232))
            isChecked = roamingSettingsStore.isEnabled()
            setOnCheckedChangeListener { _, enabled ->
                roamingSettingsStore.setEnabled(enabled)
                Toast.makeText(
                    this@MainActivity,
                    if (enabled) "Swobodne wędrowanie włączone." else "Kotek pozostanie na obecnej wysokości.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
        root.addView(roamingEnabledCheckBox, matchWrap())
        val roamingHint = TextView(this).apply {
            text = "Kotek wybiera punkty na różnych wysokościach i przechodzi między nimi, spacerując lub biegnąc. Pasek stanu, wycięcie aparatu i dolna nawigacja pozostają wolne. Możesz go nadal przeciągać palcem."
            textSize = 12f
            setTextColor(Color.rgb(160, 180, 200))
            setPadding(0, 0, 0, dp(8))
        }
        root.addView(roamingHint, matchWrap())
        val gestureHint = TextView(this).apply {
            text = "DOTYK: głowa, policzki, grzbiet, łapki i ogon mają różne reakcje. Dwa szybkie dotknięcia — zabawa • przytrzymaj — czuła reakcja • przeciągnij i puść szybkim ruchem — Kotek pobiegnie w tym kierunku."
            textSize = 12f
            setTextColor(Color.rgb(160, 205, 225))
            setPadding(0, 0, 0, dp(8))
        }
        root.addView(gestureHint, matchWrap())

        addSpace(root, 18)
        addSectionTitle(root, "WYGLĄD CYBER KOTKA")
        spritePackStatusView = TextView(this).apply {
            text = spritePackStatusText()
            textSize = 12f
            setTextColor(Color.rgb(160, 205, 225))
            setPadding(0, 0, 0, dp(8))
        }
        root.addView(spritePackStatusView, matchWrap())
        addButton(root, "Importuj paczkę grafik Cyber Kotka (ZIP)") { importSpritePack() }
        val spritePackHint = TextView(this).apply {
            text = "Po imporcie Kotek użyje grafik emocji i będzie płynnie przechodził między nimi. Paczka jest zapisywana wyłącznie w danych aplikacji."
            textSize = 12f
            setTextColor(Color.rgb(160, 180, 200))
            setPadding(0, 0, 0, dp(8))
        }
        root.addView(spritePackHint, matchWrap())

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
        addButton(root, "Wyczyść rozmowę i pamięć konwersacji") {
            conversationView.text = ""
            conversationMemoryStore.clear()
            appendConversation(
                "CYBER CAT",
                "Rozmowa i pamięć konwersacji wyczyszczone. Dane Tamagotchi pozostały bez zmian."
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
        addButton(root, "Wskaźnik świetlny — Kotek będzie go gonił") {
            sendServiceAction(CyberCatOverlayService.ACTION_TOGGLE_LASER)
        }
        laserDifficultyView = TextView(this).apply {
            textSize = 12f
            setTextColor(Color.rgb(160, 205, 225))
            setPadding(0, 0, 0, dp(5))
            text = "Poziom polowania: ${laserSettingsStore.current().polishLabel}"
        }
        root.addView(laserDifficultyView, matchWrap())
        addButton(root, "Zmień poziom trudności polowania") {
            val next = laserSettingsStore.cycle()
            laserDifficultyView.text = "Poziom polowania: ${next.polishLabel}"
            Toast.makeText(this, "Poziom polowania: ${next.polishLabel}", Toast.LENGTH_SHORT).show()
        }
        addSpace(root, 12)
        addSectionTitle(root, "ŚWIAT CYBER KOTKA")
        worldStatusView = TextView(this).apply {
            textSize = 13f
            setTextColor(Color.rgb(160, 205, 225))
            setPadding(0, 0, 0, dp(7))
        }
        root.addView(worldStatusView, matchWrap())
        addButton(root, "Zmień pogodę świata") {
            val next = worldSettingsStore.cycleWeatherMode()
            updateWorldStatus()
            sendServiceAction(CyberCatOverlayService.ACTION_REFRESH_WORLD)
            Toast.makeText(this, "Pogoda świata: ${next.polishLabel}", Toast.LENGTH_SHORT).show()
        }
        addButton(root, "Czas na odpoczynek") { performCareAction(PetAction.REST) }
        addButton(root, "Eksportuj zapis Tamagotchi") { exportPetBackup() }
        addButton(root, "Importuj zapis Tamagotchi") { importPetBackup() }
        addButton(root, "Zatrzymaj kotka") {
            stopService(Intent(this, CyberCatOverlayService::class.java))
            Toast.makeText(this, "Cyber Kotek zatrzymany", Toast.LENGTH_SHORT).show()
            updateStatus()
        }

        val note = TextView(this).apply {
            text = "Mikrofon działa wyłącznie po naciśnięciu przycisku — bez nasłuchiwania w tle. Głos TTS można odczytać ręcznie, a tempo i ton są dopasowane do ostatniej emocji. Autonomiczne zachowania są lokalne i można je wyłączyć. Pamięć rozmowy jest opcjonalna."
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
        updateWorldStatus()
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
            val emotionalReply = EmotionAwareReplyEngine.respond(message)
            if (emotionalReply != null) {
                applyAssistantEmotion(emotionalReply.emotion)
                conversationMemoryStore.recordTurn(message, emotionalReply.text)
                showAssistantReply(emotionalReply.text)
            } else {
                showAssistantReply(AssistantResponseEngine.unknown())
            }
            return
        }
        if (!LocalModelEndpointValidator.isAllowed(settings.endpoint)) {
            showAssistantReply("Adres lokalnego modelu jest nieprawidłowy. Sprawdź ustawienia AI.")
            return
        }

        appendConversation("CYBER CAT", "Łączę się z lokalnym modelem…")
        val detectedEmotion = EmotionIntentClassifier.classify(message)
        val context = AssistantContextBuilder.build(
            PetStatusFormatter.summary(petStore.getState()),
            PersonalityStatusFormatter.profileText(personalityStore.snapshot()),
            detectedEmotion
        )
        val previousTurns = conversationMemoryStore.recentTurns()
        assistantExecutor.execute {
            val result = runCatching {
                val raw = LocalOpenAiProvider(settings).respond(message, context, previousTurns)
                ModelReplyParser.parse(raw, message)
            }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                val response = result.getOrElse { error ->
                    showAssistantReply(
                        "Nie udało się uzyskać odpowiedzi lokalnego modelu: " +
                            (error.message ?: "sprawdź serwer i połączenie Wi-Fi.")
                    )
                    return@runOnUiThread
                }
                applyAssistantEmotion(response.emotion)
                conversationMemoryStore.recordTurn(message, response.text)
                showAssistantReply(response.text)
            }
        }
    }

    private fun applyAssistantEmotion(emotion: CatEmotion) {
        lastAssistantEmotion = emotion
        if (!Settings.canDrawOverlays(this)) return
        val intent = Intent(this, CyberCatOverlayService::class.java).apply {
            action = CyberCatOverlayService.ACTION_SET_EMOTION
            putExtra(CyberCatOverlayService.EXTRA_EMOTION, emotion.name)
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(intent)
            else startService(intent)
        } catch (_: Exception) {
            // A missing overlay permission must not interrupt chat.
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

    private fun exportPetBackup() {
        val snapshot = PetBackupSnapshot(petStore.getState(), personalityStore.snapshot())
        pendingBackupJson = PetBackupCodec.encode(snapshot)
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
            putExtra(Intent.EXTRA_TITLE, "cyber-cat-backup.json")
        }
        try {
            startActivityForResult(intent, REQUEST_BACKUP_EXPORT)
        } catch (_: Exception) {
            pendingBackupJson = null
            Toast.makeText(this, "Nie udało się otworzyć wyboru miejsca zapisu.", Toast.LENGTH_LONG).show()
        }
    }

    private fun spritePackStatusText(): String =
        if (CatSpritePackStore(applicationContext).isInstalled()) {
            "GRAFIKI: paczka 16 przezroczystych grafik jest zainstalowana."
        } else {
            "GRAFIKI: aktywny renderer wektorowy. Możesz dołączyć paczkę PNG."
        }

    private fun importSpritePack() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/zip"
            putExtra(
                Intent.EXTRA_MIME_TYPES,
                arrayOf("application/x-zip-compressed", "application/octet-stream")
            )
        }
        try {
            startActivityForResult(intent, REQUEST_SPRITE_PACK_IMPORT)
        } catch (_: Exception) {
            Toast.makeText(this, "Nie udało się otworzyć wyboru paczki grafik.", Toast.LENGTH_LONG).show()
        }
    }

    private fun handleSpritePackImport(uri: Uri) {
        val installed = runCatching {
            contentResolver.openInputStream(uri)?.use { input ->
                CatSpritePackStore(applicationContext).install(input)
            } ?: throw IllegalStateException("Nie można odczytać wybranego pliku.")
        }
        installed.onSuccess {
            if (::spritePackStatusView.isInitialized) {
                spritePackStatusView.text = spritePackStatusText()
            }
            Toast.makeText(this, "Paczka 16 grafik Cyber Kotka została zainstalowana.", Toast.LENGTH_LONG).show()
            sendServiceAction(CyberCatOverlayService.ACTION_RELOAD_SPRITES)
        }.onFailure { error ->
            Toast.makeText(
                this,
                "Import grafik nie powiódł się: ${error.message ?: "nieprawidłowa paczka"}.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun importPetBackup() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
        }
        try {
            startActivityForResult(intent, REQUEST_BACKUP_IMPORT)
        } catch (_: Exception) {
            Toast.makeText(this, "Nie udało się otworzyć wyboru kopii.", Toast.LENGTH_LONG).show()
        }
    }

    private fun handleBackupImport(uri: Uri) {
        val parsed = runCatching {
            val bytes = contentResolver.openInputStream(uri)?.use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(4096)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    require(total <= PetBackupCodec.MAX_BACKUP_BYTES) { "Plik kopii jest zbyt duży." }
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            } ?: throw IllegalStateException("Nie można odczytać wybranego pliku.")
            PetBackupCodec.decode(String(bytes, StandardCharsets.UTF_8))
        }.getOrElse { error ->
            Toast.makeText(
                this,
                "Nieprawidłowa kopia: ${error.message ?: "błąd odczytu"}.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Przywrócić zapis Tamagotchi?")
            .setMessage(
                "Import zastąpi obecne parametry i osobowość kotka.\n\n" +
                    "Poziom: ${parsed.petState.level}\n" +
                    "Więź: ${parsed.petState.bond}%\n" +
                    "Wpisy pamięci: ${parsed.personality.recentMemories.size}\n\n" +
                    "Pamięć rozmowy i ustawienia AI nie są częścią kopii."
            )
            .setNegativeButton("Anuluj", null)
            .setPositiveButton("Przywróć") { _, _ ->
                petStore.restoreState(parsed.petState)
                personalityStore.restoreSnapshot(parsed.personality)
                updatePetStatus()
                sendServiceAction(CyberCatOverlayService.ACTION_REFRESH_PET)
                Toast.makeText(this, "Zapis Tamagotchi przywrócony.", Toast.LENGTH_SHORT).show()
            }
            .show()
    }

    @Deprecated("Handled for compatibility with the current minimum Android API.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK || data == null) {
            if (requestCode == REQUEST_BACKUP_EXPORT) pendingBackupJson = null
            return
        }
        when (requestCode) {
            REQUEST_BACKUP_EXPORT -> {
                val json = pendingBackupJson
                pendingBackupJson = null
                val uri = data.data
                if (json != null && uri != null) {
                    val saved = runCatching {
                        contentResolver.openOutputStream(uri)?.use { output ->
                            output.write(json.toByteArray(StandardCharsets.UTF_8))
                        } ?: throw IllegalStateException("Nie można zapisać wybranego pliku.")
                    }.isSuccess
                    Toast.makeText(
                        this,
                        if (saved) "Kopia Tamagotchi została zapisana." else "Nie udało się zapisać kopii.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
            REQUEST_BACKUP_IMPORT -> data.data?.let(::handleBackupImport)
            REQUEST_SPRITE_PACK_IMPORT -> data.data?.let(::handleSpritePackImport)
            REQUEST_VOICE -> {
                val recognized = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
                if (!recognized.isNullOrBlank()) handleAssistantMessage(recognized)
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
        val (speechRate, pitch) = when (lastAssistantEmotion) {
            CatEmotion.SLEEPINESS, CatEmotion.CALM, CatEmotion.RELIEF ->
                0.88f to 0.96f
            CatEmotion.JOY, CatEmotion.EXCITEMENT, CatEmotion.AMAZEMENT, CatEmotion.MISCHIEF ->
                1.06f to 1.06f
            CatEmotion.COMPASSION, CatEmotion.TENDERNESS, CatEmotion.LONGING ->
                0.92f to 0.94f
            CatEmotion.ANGER, CatEmotion.FRUSTRATION, CatEmotion.IRRITATION ->
                0.98f to 0.96f
            else -> 1.0f to 1.0f
        }
        textToSpeech?.setSpeechRate(speechRate)
        textToSpeech?.setPitch(pitch)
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
        val habits = catHabitEngine.evaluate(snapshot, personalityStore.touchZoneCounts())
        val worldHistory = snapshot.worldMemories.take(3).joinToString("\n") {
            "• ${it.type.polishLabel}"
        }
        val worldSummary = if (worldHistory.isBlank()) {
            ""
        } else {
            "\n\nOSTATNIE ODKRYCIA ŚWIATA:\n$worldHistory"
        }
        memoryView.text = PersonalityStatusFormatter.memoryText(snapshot) +
            "\n\n" + habits.summary() + worldSummary
    }

    private fun updateWorldStatus() {
        if (!::worldStatusView.isInitialized) return
        val state = worldEngine.stateAt(System.currentTimeMillis(), worldSettingsStore.weatherMode())
        worldStatusView.text = "${state.caption}\nPogoda: ${worldSettingsStore.weatherMode().polishLabel} • obiekty świata pojawiają się podczas spokojnych chwil."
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
        private const val REQUEST_BACKUP_EXPORT = 3004
        private const val REQUEST_BACKUP_IMPORT = 3005
        private const val REQUEST_SPRITE_PACK_IMPORT = 3006
    }
}
