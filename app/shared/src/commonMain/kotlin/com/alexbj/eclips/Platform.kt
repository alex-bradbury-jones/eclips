package com.alexbj.eclips

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform