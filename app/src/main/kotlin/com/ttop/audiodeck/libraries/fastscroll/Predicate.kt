package com.ttop.audiodeck.libraries.fastscroll

fun interface Predicate<T> {
    fun test(t: T): Boolean
}
