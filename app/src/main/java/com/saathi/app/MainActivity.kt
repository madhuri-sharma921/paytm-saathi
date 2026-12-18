package com.saathi.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.saathi.core.ChatItem
import com.saathi.core.Lang

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { SaathiTheme { SaathiApp() } }
    }
}

@Composable
fun SaathiApp(vm: SaathiViewModel = viewModel()) {
    val ctx = LocalContext.current
    val voice = remember { VoiceIO(ctx.applicationContext) }
    DisposableEffect(Unit) { onDispose { voice.shutdown() } }

    var tab by rememberSaveable { mutableStateOf(0) }
    var voiceReplies by rememberSaveable { mutableStateOf(true) }
    val s = vm.state
    val lang = s.lang

    // Speak new bot messages (and payout-day reminders) in the worker's language.
    var spoken by remember { mutableStateOf(s.chat.size) }
    LaunchedEffect(s.chat.size, s.lang) {
        if (s.chat.size < spoken) spoken = 0
        if (voiceReplies) {
            for (i in spoken until s.chat.size) {
                val item = s.chat[i]
                if (item is ChatItem.Bot) voice.speak(item.text, s.lang)
            }
        }
        spoken = s.chat.size
    }

    // Microphone permission, then listen.
    fun listen() { voice.startListening(vm.state.lang) { heard -> vm.say(heard) } }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) listen()
    }
    val onMic: () -> Unit = {
        if (voice.listening) voice.stopListening()
        else if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) listen()
        else permission.launch(Manifest.permission.RECORD_AUDIO)
    }

    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    Scaffold(
        modifier = Modifier.imePadding(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Header(
                lang = lang,
                voiceReplies = voiceReplies,
                onVoiceToggle = { voiceReplies = !voiceReplies; if (!voiceReplies) voice.stopSpeaking() },
                onLang = { vm.setLang(it) }
            )
        },
        bottomBar = {
            if (!imeVisible) {
                NavigationBar(containerColor = Color.White) {
                    val items = listOf(
                        Triple("💬", tr(lang, "Saathi", "साथी"), 0),
                        Triple("💰", tr(lang, "Money", "पैसे"), 1),
                        Triple("🛡️", tr(lang, "Shield", "शील्ड"), 2),
                        Triple("🎫", tr(lang, "Help", "मदद"), 3)
                    )
                    items.forEach { (icon, label, idx) ->
                        NavigationBarItem(
                            selected = tab == idx,
                            onClick = { tab = idx },
                            icon = { Text(icon, fontSize = 20.sp) },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }
            }
        }
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (tab) {
                0 -> ChatScreen(vm, voice, onMic)
                1 -> MoneyScreen(vm, voice)
                2 -> ShieldScreen(vm)
                else -> HelpScreen(vm)
            }
        }
    }
}

@Composable
fun Header(lang: Lang, voiceReplies: Boolean, onVoiceToggle: () -> Unit, onLang: (Lang) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Brand.Cyan)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text("Paytm Saathi", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(
                tr(lang, "Voice-first money help for gig workers", "गिग वर्कर्स के लिए बोलकर पैसों की मदद"),
                color = Color.White.copy(alpha = 0.92f), fontSize = 12.sp
            )
        }
        Text(
            if (voiceReplies) "🔊" else "🔇",
            fontSize = 20.sp,
            modifier = Modifier.padding(end = 10.dp).clickable { onVoiceToggle() }
        )
        LangChip("EN", lang == Lang.EN) { onLang(Lang.EN) }
        LangChip("हिं", lang == Lang.HI) { onLang(Lang.HI) }
    }
}

@Composable
fun LangChip(label: String, on: Boolean, onClick: () -> Unit) {
    Text(
        label,
        color = if (on) Color(0xFF0078A8) else Color.White,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .padding(start = 6.dp)
            .background(if (on) Color.White else Color.Transparent, RoundedCornerShape(50))
            .clickable { onClick() }
            .padding(horizontal = 11.dp, vertical = 5.dp)
    )
}
