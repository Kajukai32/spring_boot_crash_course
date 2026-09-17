package com.arturojas32.spring_boot_crash_course.security

import com.arturojas32.spring_boot_crash_course.remote.database.model.RefreshToken
import com.arturojas32.spring_boot_crash_course.remote.database.model.UserDB
import com.arturojas32.spring_boot_crash_course.remote.database.repository.RefreshTokenRepository
import com.arturojas32.spring_boot_crash_course.remote.database.repository.UserMDBRepository
import org.bson.types.ObjectId
import org.springframework.data.mongodb.core.ReactiveFindOperation
import org.springframework.http.HttpStatusCode
import org.springframework.security.authentication.BadCredentialsException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.security.MessageDigest
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Base64

@Service
class AuthService(
    private val jwtService: JwtService,
    private val userMDBRepository: UserMDBRepository,
    private val hashEncoder: HashEncoder,
    private val reactiveFindOperation: ReactiveFindOperation,
    private val refreshTokenRepository: RefreshTokenRepository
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

        storeRefreshToken(
            userId = user.id,
            rawRefreshToken = newRefreshToken
        )


        return TokenPair(
            accessToken = newAccessToken,
            refreshToken = newRefreshToken
        )
    }

    data class TokenPair(
        val accessToken: String,
        val refreshToken: String
    )

    private fun storeRefreshToken(userId: ObjectId, rawRefreshToken: String) {
//        val hashedRefreshToken = hashEncoder.encode(rawRefreshToken)
        val hashedRefreshToken = hashToken(rawRefreshToken)
        val expiryMs = jwtService.refreshTokenValidityInMs
        val expiresAt = Instant.now().plus(expiryMs, ChronoUnit.MILLIS)
        refreshTokenRepository.save(
            RefreshToken(
                userId = userId,
                hashedToken = hashedRefreshToken,
                expiresAt = expiresAt,
                createdAt = Instant.now()
            )
        )

    }

    private fun hashToken(rawToken: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hashBytes = digest.digest(rawToken.encodeToByteArray())

        return Base64.getEncoder().encodeToString(hashBytes)
    }

    @Transactional
    fun refresh(refreshToken: String): TokenPair {
        if (!jwtService.validateRefreshToken(refreshToken)) {
            throw ResponseStatusException(HttpStatusCode.valueOf(401), "Invalid refresh token.")
        }
        val userId =
            jwtService.getUserIdFromToken(refreshToken) ?: throw ResponseStatusException(
                HttpStatusCode.valueOf(401),
                "Invalid user id."
            )

        val user =
            userMDBRepository.findById(ObjectId(userId))
                .orElseThrow {
                    ResponseStatusException(
                        HttpStatusCode.valueOf(401),
                        "Invalid user id."
                    )
                }
        val hashed = hashToken(refreshToken)
        refreshTokenRepository.findByUserIdAndHashedToken(
            userId = user.id,
            hashedToken = hashed
        ) ?: throw ResponseStatusException(
            HttpStatusCode.valueOf(401), "Refresh token not recognized(maybe expired or used)."
        )

        refreshTokenRepository.deleteByUserIdAndHashedToken(
            userId = user.id,
            hashedToken = hashed
        )
        val newRefreshToken = jwtService.generateRefreshToken(userId)
        val newAccessToken = jwtService.generateAccessToken(userId)
        storeRefreshToken(
            userId = user.id,
            rawRefreshToken = newRefreshToken
        )
        return TokenPair(
            accessToken = newAccessToken,
            refreshToken = newRefreshToken
        )
    }
}

















