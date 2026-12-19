package com.etenoz.bilek.protocol

fun accepts(active:Hello?, command:Command, unlocked:Boolean) =
    unlocked && active?.control == true && active.epoch == command.epoch

fun pixel(normalized:Float, size:Int) = normalized * (size - 1)
