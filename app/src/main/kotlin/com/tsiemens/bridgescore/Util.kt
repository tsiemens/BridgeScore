package com.tsiemens.bridgescore

fun doAssert(b: Boolean) {
    if(!b) {
        throw AssertionError()
    }
}