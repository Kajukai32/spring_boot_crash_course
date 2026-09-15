package com.arturojas32.spring_boot_crash_course.remote.database.model

import org.bson.types.ObjectId
import org.springframework.data.annotation.Id
import org.springframework.data.mongodb.core.mapping.Document

@Document(collection = "users")
data class UserDB(
    @Id val id: ObjectId = ObjectId.get(),
    val email: String,
    val hashedPassword: String,
)