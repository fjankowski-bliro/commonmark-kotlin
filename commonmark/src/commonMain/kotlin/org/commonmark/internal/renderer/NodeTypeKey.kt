package org.commonmark.internal.renderer

import org.commonmark.node.Node
import kotlin.reflect.KClass

/** The map key for a node type. On the JVM and Android it isn't the [KClass], because `node::class` allocates a new object. */
internal expect fun typeKey(type: KClass<out Node>): Any

/** Same as `typeKey(node::class)`. */
internal expect fun typeKey(node: Node): Any
