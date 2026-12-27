package com.hovrah.filewander.ui.components

import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.hovrah.filewander.ui.theme.FileWanderTheme
import com.hovrah.filewander.ui.theme.LocalWarningBannerColors

private const val DEFAULT_WARNING_TEXT =
    "All files access (MANAGE_EXTERNAL_STORAGE) is disabled. Some files and folders may be hidden."

// предупреждающий баннер в виде бегущей строки при выключенном MANAGE_EXTERNAL_STORAGE
@Composable
fun StorageWarningBanner(
    text: String = DEFAULT_WARNING_TEXT,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalWarningBannerColors.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.background)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = text,
            color = colors.content,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            modifier = Modifier
                .fillMaxWidth()
                .basicMarquee(
                    iterations = Int.MAX_VALUE,
                    initialDelayMillis = 0,
                    spacing = MarqueeSpacing(24.dp)
                )
        )
    }
}

