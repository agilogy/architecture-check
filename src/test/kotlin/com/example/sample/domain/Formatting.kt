package com.example.sample.domain

// Only this module calls the members of these interfaces, but the app implements them: they need
// to be public.

/** Implemented by a class of the app. */
interface Formatter {
    fun format(text: String): String
}

/** Implemented by an object expression of the app. */
interface Decorator {
    fun decorate(text: String): String
}

/** Implemented by a lambda of the app. */
fun interface Wrapper {
    fun wrap(text: String): String
}

fun formatted(formatter: Formatter, decorator: Decorator, wrapper: Wrapper): String =
    wrapper.wrap(decorator.decorate(formatter.format("text")))
