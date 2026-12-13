package com.livetranslate.app.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.TextUnit
import com.livetranslate.app.bible.BibleReference
import com.livetranslate.app.bible.BibleReferenceDetector
import com.livetranslate.app.ui.theme.LocalLiveColors

/**
 * Renders English transcript text with any detected Bible references highlighted in a distinct
 * clickable accent color so interpreters can tap them immediately to open the translated verse.
 */
@Composable
fun AnnotatedTranscriptText(
    text: String,
    color: Color,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    fontWeight: FontWeight = FontWeight.Normal,
    onBibleReferenceClick: (BibleReference) -> Unit,
    modifier: Modifier = Modifier
) {
    val liveColors = LocalLiveColors.current
    val refs = remember(text) { BibleReferenceDetector.findReferences(text) }

    val annotated = remember(text, refs, liveColors.bibleHighlight, liveColors.bibleChipBg) {
        buildAnnotatedString {
            append(text)
            refs.forEach { ref ->
                addLink(
                    clickable = LinkAnnotation.Clickable(
                        tag = ref.displayLabel(),
                        styles = TextLinkStyles(
                            style = SpanStyle(
                                color = liveColors.bibleHighlight,
                                background = liveColors.bibleChipBg,
                                fontWeight = FontWeight.Bold,
                                textDecoration = TextDecoration.Underline
                            )
                        ),
                        linkInteractionListener = {
                            onBibleReferenceClick(ref)
                        }
                    ),
                    start = ref.startIndex,
                    end = ref.endIndex
                )
            }
        }
    }

    Text(
        text = annotated,
        color = color,
        fontSize = fontSize,
        lineHeight = lineHeight,
        fontWeight = fontWeight,
        modifier = modifier
    )
}
