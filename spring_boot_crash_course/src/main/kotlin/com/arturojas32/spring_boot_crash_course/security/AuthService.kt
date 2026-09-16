package com.arturojas32.spring_boot_crash_course.security

import com.arturojas32.spring_boot_crash_course.remote.database.model.UserDB
import com.arturojas32.spring_boot_crash_course.remote.database.repository.UserMDBRepository
import org.springframework.data.mongodb.core.ReactiveFindOperation
import org.springframework.security.authentication.BadCredentialsException
import org.springframework.stereotype.Service

@Service
class AuthService(
    private val jwtService: JwtService,
    private val userMDBRepository: UserMDBRepository,
    private val hashEncoder: HashEncoder,
    private val reactiveFindOperation: ReactiveFindOperation
) {
    fun registerUser(email: String, password: String): UserDB {
        return userMDBRepository.save(
            UserDB(
                email = email,
                hashedPassword = hashEncoder.encode(password)
            )
        )
    }

    fun logIn(email: String, password: String): TokenPair {

        val user = userMDBRepository.findByEmail(email) ?: throw BadCredentialsException("Invalid credentials")
        if (!hashEncoder.matches(password, user.hashedPassword)) {
            throw BadCredentialsException("Invalid credentials")
        }
        val newAccessToken = jwtService.generateAccessToken(user.id.toHexString())
        val newRefreshToken = jwtService.generateRefreshToken(user.id.toHexString())
        return TokenPair(
            accessToken = newAccessToken,
            refreshToken = newRefreshToken
        )
    }

    data class TokenPair(
        val accessToken: String,
        val refreshToken: String
    )
}









