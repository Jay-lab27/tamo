package com.example.tamo

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
