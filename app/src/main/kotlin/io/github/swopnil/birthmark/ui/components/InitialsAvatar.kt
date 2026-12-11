package io.github.swopnil.birthmark.ui.components

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.provider.ContactsContract
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun InitialsAvatar(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    contactId: Long? = null,
) {
    val context = LocalContext.current
    val targetPx = with(LocalDensity.current) { size.roundToPx() }.coerceAtLeast(1)
    val cached = remember(contactId, targetPx) {
        contactId?.let { ContactPhotoLoader.peek(it, targetPx) } ?: PhotoState.Missing
    }
    val photo by produceState<ImageBitmap?>(
        initialValue = (cached as? PhotoState.Loaded)?.image,
        key1 = contactId,
        key2 = targetPx,
    ) {
        if (cached == PhotoState.Unknown && contactId != null) {
            value = withContext(Dispatchers.IO) {
                ContactPhotoLoader.load(context, contactId, targetPx)
            }
        }
    }

    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Box(contentAlignment = Alignment.Center) {
            val image = photo
            if (image != null) {
                Image(
                    bitmap = image,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape),
                )
            } else {
                Text(
                    text = name.initials(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

private data class ContactPhotoKey(
    val contactId: Long,
    val targetPx: Int,
)

private sealed interface PhotoState {
    data class Loaded(val image: ImageBitmap) : PhotoState
    data object Missing : PhotoState
    data object Unknown : PhotoState
}

private object ContactPhotoLoader {
    private val cache = object : LruCache<ContactPhotoKey, ImageBitmap>(8 * 1024 * 1024) {
        override fun sizeOf(key: ContactPhotoKey, value: ImageBitmap): Int =
            value.width * value.height * 4
    }
    private val missing = LruCache<ContactPhotoKey, Boolean>(256)

    fun peek(contactId: Long, targetPx: Int): PhotoState {
        if (contactId <= 0L) return PhotoState.Missing
        val key = ContactPhotoKey(contactId, targetPx)
        cache.get(key)?.let { return PhotoState.Loaded(it) }
        return if (missing.get(key) == true) PhotoState.Missing else PhotoState.Unknown
    }

    fun load(context: Context, contactId: Long, targetPx: Int): ImageBitmap? {
        if (contactId <= 0L) return null
        val key = ContactPhotoKey(contactId, targetPx)
        cache.get(key)?.let { return it }
        if (missing.get(key) == true) return null
        val image = runCatching {
            val bytes = ContactsContract.Contacts.openContactPhotoInputStream(
                context.contentResolver,
                ContentUris.withAppendedId(
                    ContactsContract.Contacts.CONTENT_URI,
                    contactId,
                ),
                false,
            )?.use { stream -> stream.readBytes() } ?: return@runCatching null

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val options = BitmapFactory.Options().apply {
                inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, targetPx)
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
                ?.let { decoded ->
                    if (decoded.width == targetPx && decoded.height == targetPx) {
                        decoded
                    } else {
                        Bitmap.createScaledBitmap(decoded, targetPx, targetPx, true)
                            .also { decoded.recycle() }
                    }
                }
                ?.asImageBitmap()
        }.getOrNull()
        if (image != null) {
            cache.put(key, image)
        } else {
            missing.put(key, true)
        }
        return image
    }

    private fun sampleSize(width: Int, height: Int, targetPx: Int): Int {
        if (width <= 0 || height <= 0) return 1
        var sample = 1
        while (width / (sample * 2) >= targetPx && height / (sample * 2) >= targetPx) {
            sample *= 2
        }
        return sample
    }
}

fun String.initials(): String {
    var first: Char? = null
    var second: Char? = null
    var atWordStart = true
    for (character in this) {
        if (character.isWhitespace()) {
            atWordStart = true
            continue
        }
        if (atWordStart) {
            when {
                first == null -> first = character.uppercaseChar()
                else -> {
                    second = character.uppercaseChar()
                    break
                }
            }
            atWordStart = false
        }
    }
    return when {
        first == null -> "?"
        second == null -> first.toString()
        else -> "$first$second"
    }
}
