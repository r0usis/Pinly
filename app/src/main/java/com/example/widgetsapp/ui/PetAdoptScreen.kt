package com.example.widgetsapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.widgetsapp.model.PetKind
import com.example.widgetsapp.widget.PetLogic
import com.example.widgetsapp.widget.PetMood
import com.example.widgetsapp.widget.petTheme

/** Cabeçalho com seta, igual ao do editor. */
@Composable
fun PetHeader(title: String, onBack: () -> Unit, sub: String? = null, trailing: (@Composable () -> Unit)? = null) {
    val c = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onBack).padding(10.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
        }
        Column(Modifier.weight(1f).padding(start = 4.dp)) {
            Text(title, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            if (sub != null) Text(sub, fontSize = 12.sp, color = c.onSurfaceVariant, maxLines = 1)
        }
        if (trailing != null) Box(Modifier.padding(end = 8.dp)) { trailing() }
    }
}

/** Adotar: escolher a espécie e o nome. */
@Composable
fun PetAdoptScreen(onBack: () -> Unit, onAdopt: (PetKind, String) -> Unit) {
    val c = MaterialTheme.colorScheme
    var kind by rememberSaveable { mutableStateOf(PetKind.CAT) }
    var name by rememberSaveable { mutableStateOf(PetKind.CAT.defaultName) }
    val shown = PetLogic.cleanName(name, kind)

    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding().imePadding()) {
        PetHeader("Novo bichinho", onBack)
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        ) {
            Text("Quem vai morar na sua tela?", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.6).sp, lineHeight = 32.sp)
            Spacer(Modifier.height(8.dp))
            Text("Ele vive no widget. Pra dar comida e brincar, é aqui no app.", fontSize = 15.sp, lineHeight = 22.sp, color = c.onSurfaceVariant)
            Spacer(Modifier.height(20.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PetKind.entries.forEach { k ->
                    val on = k == kind
                    val shape = RoundedCornerShape(24.dp)
                    Row(
                        Modifier.fillMaxWidth().clip(shape).background(c.surface)
                            .border(if (on) 2.dp else 1.dp, if (on) c.primary else c.outline, shape)
                            .clickable {
                                // troca o nome junto só se ainda é o nome padrão (ou vazio)
                                if (name.isBlank() || PetKind.entries.any { it.defaultName == name.trim() }) name = k.defaultName
                                kind = k
                            }
                            .padding(start = 10.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier.size(76.dp).clip(RoundedCornerShape(20.dp)).background(Tk.c(petTheme(k).bg)),
                            contentAlignment = Alignment.Center,
                        ) { PetArt(k, if (on) PetMood.HAPPY else PetMood.NORMAL, 66.dp) }
                        Column(Modifier.weight(1f).padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(k.label, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                            Text(PetLogic.personality(k), fontSize = 13.sp, lineHeight = 18.sp, color = c.onSurfaceVariant)
                        }
                        Box(
                            Modifier.size(24.dp).clip(CircleShape)
                                .then(if (on) Modifier.background(c.primary) else Modifier.border(1.5.dp, c.outline, CircleShape)),
                            contentAlignment = Alignment.Center,
                        ) { if (on) Icon(Icons.Rounded.Check, contentDescription = "Escolhido", tint = c.onPrimary, modifier = Modifier.size(16.dp)) }
                    }
                }
            }
            SectionLabel("nome", Modifier.padding(start = 4.dp, top = 20.dp, bottom = 8.dp))
            QTextField(name, { if (it.length <= PetLogic.NAME_MAX) name = it }, hint = kind.defaultName)
            Spacer(Modifier.height(16.dp))
        }
        QButton(
            "Adotar o $shown",
            onClick = { onAdopt(kind, shown) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp).navigationBarsPadding(),
        )
    }
}
