package com.example.sample.domain

// Only this module uses the members of these interfaces, but the app implements them with a value
// class for Id, which renames the overrides in the bytecode: they need to be public.

interface Finder<Id> {
    fun find(id: Id): String
}

interface Keyed<Id> {
    val key: Id
}

fun <Id> found(finder: Finder<Id>, keyed: Keyed<Id>): String = finder.find(keyed.key)
