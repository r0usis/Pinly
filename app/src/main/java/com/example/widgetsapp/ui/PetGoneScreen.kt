package com.example.widgetsapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.widgetsapp.model.PetContent
import com.example.widgetsapp.widget.PetLogic

/** O bichinho desapareceu: aviso, lembrete e "Adotar outro". */
@Composable
fun PetGoneScreen(pet: PetContent, reminders: Boolean, onReminders: (Boolean) -> Unit, onBack: () -> Unit, onAdoptAnother: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val name = pet.name.ifEmpty { pet.kind.defaultName }
    val days = PetLogic.daysTogether(pet, System.currentTimeMillis())
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        PetHeader("Bichinho virtual", onBack)
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Box(
                Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(Tk.RADIUS_CARD.dp))
                    .background(Tk.c(Tk.PET_GONE_BG)).dashedBorder(Tk.c(Tk.PET_GONE_BORDER), Tk.RADIUS_CARD.dp),
                contentAlignment = Alignment.Center,
            ) { PetArt(pet.kind, null, 170.dp) }
            Spacer(Modifier.height(22.dp))
            Text("$name desapareceu.", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.6).sp, lineHeight = 32.sp)
            Spacer(Modifier.height(10.dp))
            Text(
                "Ficou 2 dias sem comida e foi procurar outro cantinho. Vocês passaram $days ${if (days > 1) "dias" else "dia"} juntos.",
                fontSize = 15.sp, lineHeight = 22.sp, color = c.onSurfaceVariant,
            )
            Spacer(Modifier.height(18.dp))
            QSwitchRow("Me lembrar de alimentar o próximo", reminders, onReminders, hint = "aviso quando a barriga ficar vazia")
            Spacer(Modifier.height(16.dp))
        }
        QButton(
            "Adotar outro bichinho", onClick = onAdoptAnother,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp).navigationBarsPadding(),
        )
    }
}
