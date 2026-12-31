package de.fgseraser.wosfarm.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Eis-Design: dunkles Blau, helles Eisblau, Feuer-Orange als Akzent. – FGSeRaser */
object Farbe {
    val Hintergrund = Color(0xFF0E1720)
    val Karte = Color(0xFF16232F)
    val KarteHell = Color(0xFF1D2E3D)
    val Eis = Color(0xFF66C0F4)
    val EisHell = Color(0xFFB8E4FF)
    val Feuer = Color(0xFFFF8A3D)
    val Gruen = Color(0xFF4CD38A)
    val Rot = Color(0xFFFF6B6B)
    val Text = Color(0xFFE6F1F8)
    val Grau = Color(0xFF8FA6B8)
}

private val Schema = darkColorScheme(
    primary = Farbe.Eis,
    onPrimary = Color(0xFF06131D),
    secondary = Farbe.Feuer,
    onSecondary = Color.Black,
    background = Farbe.Hintergrund,
    onBackground = Farbe.Text,
    surface = Farbe.Karte,
    onSurface = Farbe.Text,
    surfaceVariant = Farbe.KarteHell,
    onSurfaceVariant = Farbe.Grau,
    surfaceContainer = Farbe.Karte,
    error = Farbe.Rot,
)

@Composable
fun WosTheme(inhalt: @Composable () -> Unit) = MaterialTheme(colorScheme = Schema, content = inhalt)

@Composable
fun Karte(modifier: Modifier = Modifier, akzent: Color? = null, inhalt: @Composable ColumnScope.() -> Unit) {
    val form = RoundedCornerShape(18.dp)
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .background(Brush.verticalGradient(listOf(Farbe.KarteHell, Farbe.Karte)), form)
            .border(1.dp, (akzent ?: Farbe.Eis).copy(alpha = if (akzent != null) 0.7f else 0.18f), form)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = inhalt
    )
}

@Composable
fun Titel(text: String, symbol: String = "") {
    Text((if (symbol.isNotEmpty()) "$symbol  " else "") + text, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Farbe.EisHell)
}

@Composable
fun Klein(text: String, farbe: Color = Farbe.Grau) { Text(text, fontSize = 13.sp, color = farbe, lineHeight = 18.sp) }

@Composable
fun GrosserKnopf(text: String, modifier: Modifier = Modifier, farbe: Color = Farbe.Eis, aktiv: Boolean = true, klick: () -> Unit) {
    Button(
        onClick = klick, enabled = aktiv, modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = farbe, contentColor = Color(0xFF06131D))
    ) { Text(text, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 2) }
}

@Composable
fun FlacherKnopf(text: String, modifier: Modifier = Modifier, klick: () -> Unit) {
    OutlinedButton(onClick = klick, modifier = modifier, shape = RoundedCornerShape(12.dp)) { Text(text, color = Farbe.EisHell) }
}

@Composable
fun Wert(beschriftung: String, wert: String, farbe: Color = Farbe.EisHell) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(beschriftung, color = Farbe.Grau, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Text(wert, color = farbe, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

fun Int.punkte(): String = "%,d".format(this).replace(',', '.')

fun Modifier.clickableOhneWelle(klick: () -> Unit): Modifier = this.clickable(onClick = klick)
