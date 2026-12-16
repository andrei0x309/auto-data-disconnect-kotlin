package eu.flashsoft.automatic_data_disconnect.ui.about
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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

@Composable
fun AboutScreen(
    faqs: List<FaqItem>,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val bgColor = if (isDark) Color(0xFF121212) else Color(0xFFFFFFFF)
    val textColor = if (isDark) Color(0xFFE0E0E0) else Color(0xFF212121)
    val linkColor = if (isDark) Color(0xFF64B5F6) else Color(0xFF1976D2)
    LazyColumn(
        modifier = modifier
        .fillMaxSize()
        .background(bgColor),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 88.dp)
    ) {
        item {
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