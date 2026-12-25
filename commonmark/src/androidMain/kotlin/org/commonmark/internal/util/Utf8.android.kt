package org.commonmark.internal.util

import okio.BufferedSource
import java.nio.ByteBuffer

// Not readUtf8: on Android 6 it replaces every byte of a truncated character instead of the character as a whole.
internal actual fun BufferedSource.readText(byteCount: Long): String =
    Charsets.UTF_8.decode(ByteBuffer.wrap(readByteArray(byteCount))).toString()
