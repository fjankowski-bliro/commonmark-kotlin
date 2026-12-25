package org.commonmark.internal.renderer

import org.commonmark.node.Node
import kotlin.reflect.KClass

internal actual fun typeKey(type: KClass<out Node>): Any = type

internal actual fun typeKey(node: Node): Any = node::class
