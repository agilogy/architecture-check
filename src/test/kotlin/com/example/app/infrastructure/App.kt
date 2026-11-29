package com.example.app.infrastructure

import com.example.app.domain.Exclaimer
import com.example.app.domain.Greeter
import com.example.repository.domain.Item
import com.example.repository.domain.Key
import com.example.repository.domain.KeyFinder
import com.example.sample.cycle.a.A
import com.example.sample.domain.Decorator
import com.example.sample.domain.Report
import com.example.sample.domain.Wrapper
import com.example.sample.domain.formatted
import com.example.sample.domain.found
import com.example.sample.infrastructure.OnlyNeedsTheDomain
import com.example.sample.infrastructure.UsesAnUncataloguedLibrary

// Compiled into the `src/main` of the app `apps/app`.

object App {
    @JvmStatic
    fun main() {
        println(Report("Title").render())
        println(OnlyNeedsTheDomain().report().render() + UsesAnUncataloguedLibrary().checksum())
        println(A().b().a())
        println(Greeter().greet())
        println(
            formatted(
                Exclaimer(),
                object : Decorator {
                    override fun decorate(text: String): String = "[$text]"
                },
                Wrapper { "($it)" },
            ),
        )
        println(found(KeyFinder(), Item(Key("key"))))
    }
}
