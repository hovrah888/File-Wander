package com.hovrah.filewander.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.hovrah.filewander.data.filesystem.FileItem
import com.hovrah.filewander.ui.theme.FileWanderTheme
import java.io.File


// файл для отрисовки в ui
@Composable
fun FileItemTile(
    fileItem: FileItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)

    Surface(
        modifier = modifier
            .aspectRatio(1f)
            .clip(shape),
        shape = shape,
        color = Color.Transparent,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // иконка
            FileTypeBadge(
                isDirectory = fileItem.isDirectory,
                extension = fileItem.extension
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = fileItem.name,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.MiddleEllipsis // обрезание текста с "..." в конце
            )
        }
    }
}

// бейджик для иконки файла
@Composable
private fun FileTypeBadge(
    isDirectory: Boolean,
    extension: String,
    modifier: Modifier = Modifier
) {
    val containerColor = if (isDirectory) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = if (isDirectory) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val label = when { // пока что, самих картинок иконки нет, использовал обычный текст
        isDirectory -> "DIR"
        extension.isNotBlank() -> extension.take(4).uppercase() // первые 4 символа формата
        else -> "FILE"
    }

    Surface(
        modifier = modifier.size(48.dp),
        shape = RoundedCornerShape(12.dp),
        color = containerColor
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

// в превью может не отображаться темный фон!
@Preview(showBackground = true, fontScale = 3.5f)
@Composable
private fun FileItemTilePreview() {
    FileWanderTheme {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FileItemTile(
                fileItem = FileItem(
                    file = File("/storage/emulated/0/Documents"),
                    name = "Documents",
                    size = 0L,
                    extension = "",
                    lastModified = 0L,
                    isDirectory = true
                ),
                onClick = {},
                modifier = Modifier.width(120.dp)
            )
            FileItemTile(
                fileItem = FileItem(
                    file = File("/storage/emulated/0/Documents/report_2026_final_version.pdf"),
                    name = "report_2026_final_version.pdf",
                    size = 0L,
                    extension = "pdf",
                    lastModified = 0L,
                    isDirectory = false
                ),
                onClick = {},
                modifier = Modifier.width(120.dp)
            )
        }
    }
}
