package org.commonmark.internal

import org.commonmark.node.DefinitionMap
import kotlin.reflect.KClass

/**
 * @param finished definitions of the text before, which take precedence
 */
internal class Definitions(private val finished: Definitions? = null) {
    private val definitionsByType = hashMapOf<KClass<*>, DefinitionMap<*>>()

    fun <D : Any> addDefinitions(definitionMap: DefinitionMap<D>) {
        val existingMap = getMap(definitionMap.type)
        if (existingMap == null) {
            definitionsByType.put(definitionMap.type, definitionMap)
        } else {
            existingMap.addAll(definitionMap)
        }
    }

    fun <V : Any> getDefinition(type: KClass<V>, label: String): V? {
        return finished?.getDefinition(type, label) ?: getMap(type)?.get(label)
    }

    /** Moves all definitions to the finished ones. */
    fun finish() {
        for (definitionMap in definitionsByType.values) {
            finished?.addDefinitions(definitionMap)
        }
        definitionsByType.clear()
    }

    @Suppress("UNCHECKED_CAST")
    private fun <V : Any> getMap(type: KClass<V>): DefinitionMap<V>? {
        return definitionsByType[type] as DefinitionMap<V>?
    }
}
