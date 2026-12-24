package org.commonmark.ext

// Not named putIfAbsent: on the JVM and Android the member java.util.Map.putIfAbsent would be called instead, which
// Android only has from API 24.
internal fun <K, V> MutableMap<K, V>.putIfAbsent2(key: K, value: V): V? {
    val v = get(key)
    if (v == null) {
        put(key, value)
    }
    return v
}
