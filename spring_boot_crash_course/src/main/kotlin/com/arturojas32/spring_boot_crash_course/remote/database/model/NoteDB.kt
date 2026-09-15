package com.arturojas32.spring_boot_crash_course.remote.database.model

import org.bson.types.ObjectId
import org.springframework.data.annotation.Id
import org.springframework.data.mongodb.core.mapping.Document
import java.time.Instant

@Document("notes")
data class NoteMDB(
    @Id val id: ObjectId = ObjectId.get(),
    val title: String,
    val content: String,
    val ownerId: ObjectId,
    val color: Long,
    val createdAt: Instant,
)
