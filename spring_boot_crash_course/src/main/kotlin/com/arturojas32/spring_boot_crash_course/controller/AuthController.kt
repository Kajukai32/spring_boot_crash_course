package com.arturojas32.spring_boot_crash_course.controller

import com.arturojas32.spring_boot_crash_course.security.AuthService
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/auth")
class AuthController(
    private val authService: AuthService,
) {
    data class AuthRequest(val email: String, val password: String)
    data class RefreshRequest(val refreshToken: String)

    @PostMapping("/register")
    fun register(@RequestBody body: AuthRequest) {
        authService.registerUser(body.email, body.password)
    }

    @PostMapping("/login")
    fun login(@RequestBody body: AuthRequest): AuthService.TokenPair {
        return authService.logIn(body.email, body.password)
    }

    @PostMapping("/refresh")
    fun refreshToken(@RequestBody body: RefreshRequest): AuthService.TokenPair {
        return authService.refresh(body.refreshToken)
    }

}