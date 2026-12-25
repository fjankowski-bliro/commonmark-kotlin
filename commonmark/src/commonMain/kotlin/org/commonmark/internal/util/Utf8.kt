package org.commonmark.internal.util

import okio.BufferedSource

/** Reads [byteCount] bytes as UTF-8, with malformed input replaced by U+FFFD. */
internal expect fun BufferedSource.readText(byteCount: Long): String
