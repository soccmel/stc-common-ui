package com.stc.common.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stc.common.ui.theme.LocalStcColors
import com.stc.common.ui.theme.StcBrandDotBlue
import com.stc.common.ui.theme.StcBrandDotBordeaux

/**
 * Quiet, refined "STC" + 3 deeper signature dots colophon for in-app branding.
 * Each letter and its dot share a centred Column so dots align dead-centre under S, T, and C.
 */
@Composable
fun StcSignatureMark(
    modifier: Modifier = Modifier,
    letterColor: Color = LocalStcColors.current.textSecondary.copy(alpha = 0.85f)
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LetterWithDot(letter = "S", dotColor = StcBrandDotBlue, letterColor = letterColor)
        LetterWithDot(letter = "T", dotColor = StcBrandDotBordeaux, letterColor = letterColor)
        LetterWithDot(letter = "C", dotColor = StcBrandDotBlue, letterColor = letterColor)
    }
}

@Composable
private fun LetterWithDot(
    letter: String,
    dotColor: Color,
    letterColor: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = letter,
            fontSize = 13.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            color = letterColor
        )
        Spacer(modifier = Modifier.height(1.5.dp))
        Box(
            modifier = Modifier
                .size(4.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
    }
}
