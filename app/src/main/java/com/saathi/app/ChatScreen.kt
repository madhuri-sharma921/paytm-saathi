package com.saathi.app

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saathi.core.ChatItem
import com.saathi.core.Engine
import com.saathi.core.Lang

@Composable
fun ChatScreen(vm: SaathiViewModel, voice: VoiceIO, onMicClick: () -> Unit) {
    val s = vm.state
    val lang = s.lang
    val listState = rememberLazyListState()
    var input by remember { mutableStateOf("") }

    LaunchedEffect(s.chat.size) {
        if (s.chat.isNotEmpty()) listState.animateScrollToItem(s.chat.size - 1)
    }

    Column(Modifier.fillMaxSize().background(Brand.Bg)) {
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)
        ) {
            itemsIndexed(s.chat) { _, item ->
                when (item) {
                    is ChatItem.Bot -> Bubble(item.text, mine = false)
                    is ChatItem.User -> Bubble(item.text, mine = true)
                    is ChatItem.Card -> AccentCard(item.title, item.lines, item.kind)
                }
            }
        }

        // Quick replies
        Row(
            Modifier.fillMaxWidth().background(Color.White).horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Engine.quickReplies(s).forEach { q ->
                GhostButton(q.label) { vm.act(q.action) }
            }
        }

        // Voice / text input
        Column(Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 12.dp, vertical = 8.dp)) {
            val note = voice.notice
            if (note != null) {
                Text(note.get(lang), color = Brand.Warn, fontSize = 12.sp, modifier = Modifier.padding(bottom = 4.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MicButton(listening = voice.listening, onClick = {
                    voice.clearNotice()
                    onMicClick()
                })
                OutlinedTextField(
                    value = if (voice.listening && voice.partial.isNotEmpty()) voice.partial else input,
                    onValueChange = { input = it },
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                    singleLine = true,
                    placeholder = {
                        Text(
                            if (voice.listening) tr(lang, "Listening…", "सुन रही हूं…")
                            else tr(lang, "Tap the mic and speak, or type", "माइक दबाकर बोलें, या लिखें"),
                            fontSize = 13.sp
                        )
                    },
                    shape = RoundedCornerShape(24.dp)
                )
                Button(
                    onClick = {
                        if (input.isNotBlank()) { vm.say(input); input = "" }
                    },
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Brand.Cyan),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp)
                ) { Text(tr(lang, "Send", "भेजें"), fontSize = 13.sp) }
            }
        }
    }
}

@Composable
fun Bubble(text: String, mine: Boolean) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
        Box(
            Modifier
                .widthIn(max = 300.dp)
                .background(if (mine) Brand.Navy else Color.White, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(text, color = if (mine) Color.White else Color(0xFF14213D), fontSize = 14.sp, lineHeight = 20.sp)
        }
    }
}

@Composable
fun MicButton(listening: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.size(52.dp),
        shape = CircleShape,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(containerColor = if (listening) Brand.Warn else Brand.Navy)
    ) { Text(if (listening) "■" else "🎤", fontSize = 20.sp, fontWeight = FontWeight.Bold) }
}
