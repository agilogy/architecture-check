package com.example.app.domain

import com.example.sample.domain.Formatter

class Exclaimer : Formatter {
    override fun format(text: String): String = "$text!"
}
