package com.tavla.tavlapp

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp

/**
 * Pes edilmeseydi sirayla atilacak zarlar.
 * Ilk atan [first] (katlamayi teklif eden), sonra taraflar sirayla; bir tarafin zari bitince durur.
 */
fun upcomingRolls(first: List<Pair<Int, Int>>, second: List<Pair<Int, Int>>): List<Pair<Int, Int>> {
    val rolls = mutableListOf<Pair<Int, Int>>()
    for (i in first.indices) {
        rolls += first[i]
        rolls += second.getOrNull(i) ?: break
    }
    return rolls
}

/**
 * Pes sonrasi "ileriki zarlar": once sorar, istenirse zar ekraninin biraz kucugunde kalan zarlari oynatir.
 * Hicbir sey kaydetmez. Kapatilinca [onFinish] cagrilir ve pes islemi kaldigi yerden devam eder.
 *
 * @param leftDice soldaki oyuncunun henuz kullanilmamis zarlari
 * @param rightDice sagdaki oyuncunun henuz kullanilmamis zarlari
 * @param leftRollsFirst katlamayi soldaki oyuncu mu teklif etti
 */
@Composable
fun FutureDiceOverlay(
    leftPlayerName: String,
    rightPlayerName: String,
    leftDice: List<Pair<Int, Int>>,
    rightDice: List<Pair<Int, Int>>,
    leftRollsFirst: Boolean,
    onFinish: () -> Unit
) {
    var showDice by remember { mutableStateOf(false) }

    BackHandler { onFinish() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.7f))
            // Arkadaki ekrana dokunulamasin
            .clickable(remember { MutableInteractionSource() }, indication = null) { },
        contentAlignment = Alignment.Center
    ) {
        if (showDice) {
            FutureDiceWindow(leftPlayerName, rightPlayerName, leftDice, rightDice, leftRollsFirst, onFinish)
        } else {
            Column(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .background(Color(0xFF263238), RoundedCornerShape(16.dp))
                    .border(2.dp, Color(0xFF546E7A), RoundedCornerShape(16.dp))
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "${if (leftRollsFirst) rightPlayerName else leftPlayerName} pes etti",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 15.sp
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "İleriki zarları görmek ister misiniz?",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = onFinish,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF616161)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp).widthIn(min = 130.dp)
                    ) { Text("Hayır", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                    Button(
                        onClick = { showDice = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp).widthIn(min = 130.dp)
                    ) { Text("Evet, Göster", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
private fun FutureDiceWindow(
    leftPlayerName: String,
    rightPlayerName: String,
    leftDice: List<Pair<Int, Int>>,
    rightDice: List<Pair<Int, Int>>,
    leftRollsFirst: Boolean,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val rolls = remember(leftDice, rightDice, leftRollsFirst) {
        if (leftRollsFirst) upcomingRolls(leftDice, rightDice) else upcomingRolls(rightDice, leftDice)
    }
    var shown by remember { mutableIntStateOf(0) } // Kac atis gosterildi

    val firstCount = (shown + 1) / 2
    val secondCount = shown / 2
    val leftCount = if (leftRollsFirst) firstCount else secondCount
    val rightCount = if (leftRollsFirst) secondCount else firstCount

    val nextIsLeft = (shown % 2 == 0) == leftRollsFirst
    // Ekrandaki zarin sahibi; henuz atilmadiysa ilk atacak olan
    val activeIsLeft = if (shown == 0) leftRollsFirst else !nextIsLeft
    val blue = Color(0xFF1565C0)
    val red = Color(0xFFC62828)
    val finished = shown >= rolls.size

    @Composable
    fun RollButton(isLeft: Boolean) {
        val color = if (isLeft) blue else red
        val isNext = nextIsLeft == isLeft
        Button(
            onClick = {
                if (isNext) {
                    shown++
                } else {
                    val name = if (nextIsLeft) leftPlayerName else rightPlayerName
                    Toast.makeText(context, "Sıra $name oyuncusunda", Toast.LENGTH_SHORT).show()
                }
            },
            enabled = !finished,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isNext) color else color.copy(alpha = 0.5f),
                disabledContainerColor = color.copy(alpha = 0.3f)
            ),
            shape = RoundedCornerShape(0.dp),
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier.fillMaxHeight().width(58.dp)
        ) {
            Text(
                text = when {
                    finished -> "B\nİ\nT\nT\nİ"
                    isNext -> "Z\nA\nR\n\nA\nT"
                    else -> "B\nE\nK\nL\nE"
                },
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center
            )
        }
    }

    @Composable
    fun NameTag(isLeft: Boolean, modifier: Modifier) {
        val active = activeIsLeft == isLeft
        Text(
            text = if (isLeft) leftPlayerName else rightPlayerName,
            color = Color.White.copy(alpha = if (active) 1f else 0.4f),
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = if (isLeft) TextAlign.Start else TextAlign.End,
            modifier = modifier
                .background(
                    if (active) (if (isLeft) blue else red) else Color(0xFF37474F).copy(alpha = 0.5f),
                    RoundedCornerShape(6.dp)
                )
                .padding(horizontal = 12.dp, vertical = 4.dp)
        )
    }

    Row(
        modifier = Modifier
            .fillMaxSize(0.88f) // Ana zar ekranindan bir tik kucuk
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF1A1A1A))
            .border(3.dp, Color(0xFFFFB300), RoundedCornerShape(14.dp))
    ) {
        RollButton(isLeft = true)

        Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "İLERİKİ ZARLAR • kaydedilmez",
                color = Color(0xFFFFB300),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) { NameTag(true, Modifier) }
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { NameTag(false, Modifier) }
            }

            BoxWithConstraints(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val diceSize = min(min(maxHeight - 16.dp, (maxWidth - 60.dp) / 2), 160.dp)
                val roll = if (shown > 0) rolls[shown - 1] else null
                Row(
                    horizontalArrangement = Arrangement.spacedBy(32.dp),
                    modifier = Modifier.semantics {
                        contentDescription = roll?.let { "Zar ${it.first}-${it.second}" } ?: "Zar bekleniyor"
                    }
                ) {
                    DiceBox(roll?.first ?: 0, diceSize)
                    DiceBox(roll?.second ?: 0, diceSize)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { shown-- },
                    enabled = shown > 0,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White.copy(alpha = 0.15f),
                        disabledContainerColor = Color.White.copy(alpha = 0.05f)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.weight(1f).height(42.dp)
                ) { Text("◀ ÖNCEKİ", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                Text(
                    "$leftPlayerName $leftCount • $rightPlayerName $rightCount",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1.3f)
                )
                Button(
                    onClick = onClose,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6A1B9A)),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.weight(1f).height(42.dp)
                ) { Text("KAPAT", fontSize = 13.sp, fontWeight = FontWeight.Bold) }
            }
        }

        RollButton(isLeft = false)
    }
}
