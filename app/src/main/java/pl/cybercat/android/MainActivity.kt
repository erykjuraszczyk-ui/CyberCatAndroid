package pl.cybercat.android

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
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
    private val petStore by lazy { PetStateStore(applicationContext) }
    private val personalityStore by lazy { PersonalityMemoryStore(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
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

        addSpace(root, 18)
        addButton(root, "1. Zezwól na wyświetlanie nad aplikacjami") {
            openOverlaySettings()
        }
        addButton(root, "2. Uruchom Cyber Kotka") {
            startCat()
        }
        addButton(root, "Zmień emocję kotka") {
            sendServiceAction(CyberCatOverlayService.ACTION_NEXT_EMOTION)
        }
        addButton(root, "Pogłaszcz kotka") {
            performCareAction(PetAction.PET)
        }
        addButton(root, "Daj wirtualną przekąskę") {
            performCareAction(PetAction.SNACK)
        }
        addButton(root, "Pobaw się z kotkiem") {
            performCareAction(PetAction.PLAY)
        }
        addButton(root, "Czas na odpoczynek") {
            performCareAction(PetAction.REST)
        }
        addButton(root, "Zatrzymaj kotka") {
            stopService(Intent(this, CyberCatOverlayService::class.java))
            Toast.makeText(this, "Cyber Kotek zatrzymany", Toast.LENGTH_SHORT).show()
            updateStatus()
        }

        val note = TextView(this).apply {
            text = "Wskazówka: pogłaszcz kotka dotykając go na ekranie. W panelu możesz też dać mu wirtualną przekąskę, pobawić się lub pomóc mu odpocząć. Postęp jest zapisywany lokalnie."
            textSize = 13f
            setTextColor(Color.rgb(180, 190, 210))
            setPadding(0, dp(20), 0, 0)
        }
        root.addView(note, matchWrap())

        val scroll = ScrollView(this).apply {
            addView(root)
            setBackgroundColor(Color.rgb(10, 15, 29))
        }
        setContentView(scroll)
        updateStatus()
        updatePetStatus()
    }

    private fun performCareAction(action: PetAction) {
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
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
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
            Uri.parse("package:$packageName")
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
            ).apply {
                bottomMargin = dp(8)
            }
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

    companion object {
        private const val REQUEST_NOTIFICATIONS = 3001
    }
}
