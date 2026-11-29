package com.example.repository.domain

import com.example.sample.domain.Finder
import com.example.sample.domain.Keyed

@JvmInline value class Key(val value: String)

class KeyFinder : Finder<Key> {
    override fun find(id: Key): String = id.value
}

data class Item(override val key: Key) : Keyed<Key>
