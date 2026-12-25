package org.commonmark.internal.util

import okio.BufferedSource

internal actual fun BufferedSource.readText(byteCount: Long): String = readUtf8(byteCount)
