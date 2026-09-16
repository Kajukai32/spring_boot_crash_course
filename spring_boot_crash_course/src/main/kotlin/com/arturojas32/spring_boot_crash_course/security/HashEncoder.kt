package com.arturojas32.spring_boot_crash_course.security

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.stereotype.Component

@Component
class HashEncoder {

    private val bcrypt = BCryptPasswordEncoder()

    fun encode(raw: String): String {
        return bcrypt.encode(raw)!!
    }

    fun matches(raw: String, hash: String): Boolean {
        //        return bcrypt.encode(raw) == encoded
        return bcrypt.matches(raw, hash)
    }
}