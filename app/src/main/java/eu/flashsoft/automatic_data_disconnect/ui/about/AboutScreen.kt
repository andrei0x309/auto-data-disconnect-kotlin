package eu.flashsoft.automatic_data_disconnect.ui.about
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Card
import androidx.compose.material.OutlinedButton
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.flashsoft.automatic_data_disconnect.OemHelper

@Composable
fun AboutScreen(
    faqs: List<FaqItem>,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val bgColor = if (isDark) Color(0xFF121212) else Color(0xFFFFFFFF)
    val cardBgColor = if (isDark) Color(0xFF1E1E1E) else Color(0xFFF5F7FA)
    val borderColor = if (isDark) Color(0xFF333333) else Color(0xFFD0D7DE)
    val textColor = if (isDark) Color(0xFFE0E0E0) else Color(0xFF212121)
    val subTextColor = if (isDark) Color(0xFFB0B0B0) else Color(0xFF555555)
    val linkColor = if (isDark) Color(0xFF64B5F6) else Color(0xFF1976D2)
    val context = LocalContext.current
    LazyColumn(
        modifier = modifier
        .fillMaxSize()
        .background(bgColor),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 88.dp)
    ) {
        item {
            Card(
                backgroundColor = cardBgColor,
                border = BorderStroke(1.dp, borderColor),
                shape = RoundedCornerShape(10.dp),
                elevation = 0.dp,
                modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Keep Disconnect Timer Reliable",
                        color = textColor,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Some phones (especially Xiaomi/MIUI, Oppo, Vivo, Huawei, and Samsung) stop background timers to save battery. Enable Autostart and set Battery optimization to \"No restrictions\" so the countdown always finishes on time.",
                        color = subTextColor,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = { OemHelper.openAutostartSettings(context) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Autostart",
                                color = linkColor,
                                fontSize = 13.sp
                            )
                        }
                        OutlinedButton(
                            onClick = { OemHelper.openBatterySettings(context) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Battery Settings",
                                color = linkColor,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
            Text(
                text = "FAQ",
                color = textColor,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
        items(faqs) { faq ->
            Column(
                modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 18.dp)
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = textColor)) {
                            append("• Q: ")
                        }
                        withStyle(SpanStyle(color = textColor)) {
                            append(faq.question)
                        }
                    },
                    fontSize = 15.sp,
                    lineHeight = 21.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                val answerAnnotated = buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = textColor)) {
                        append("A: ")
                    }
                    for (seg in faq.answerSegments) {
                        val spanStyle = SpanStyle(
                            color = if (seg.url != null) linkColor else textColor,
                            textDecoration = if (seg.url != null) TextDecoration.Underline else TextDecoration.None,
                            fontWeight = if (seg.bold) FontWeight.Bold else FontWeight.Normal,
                            fontStyle = if (seg.italic) FontStyle.Italic else FontStyle.Normal
                        )
                        if (seg.url != null) {
                            withLink(
                                LinkAnnotation.Url(
                                    url = seg.url,
                                    styles = TextLinkStyles(style = spanStyle)
                                )
                            ) {
                                append(seg.text)
                            }
                        } else {
                            withStyle(spanStyle) {
                                append(seg.text)
                            }
                        }
                    }
                }
                Text(
                    text = answerAnnotated,
                    style = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
                    modifier = Modifier.padding(start = 12.dp)
                )
            }
        }
    }
}