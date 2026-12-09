package org.koitharu.bmslib.util

import kotlinx.collections.immutable.PersistentSet

fun <T> PersistentSet<T>.toggling(item: T): PersistentSet<T> = if (item in this) {
    removing(item)
} else {
    adding(item)
}

fun <T> MutableList<T>.setLast(value: T) {
    val index = lastIndex
    if (index < 0) {
        add(value)
    } else {
        set(index, value)
    }
}