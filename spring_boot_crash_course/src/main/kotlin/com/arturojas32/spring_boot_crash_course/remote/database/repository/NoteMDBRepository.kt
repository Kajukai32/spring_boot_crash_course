package com.arturojas32.spring_boot_crash_course.remote.database.repository

import com.arturojas32.spring_boot_crash_course.remote.database.model.NoteMDB
import org.bson.types.ObjectId
import org.springframework.data.mongodb.repository.MongoRepository

interface NoteMDBRepository : MongoRepository<NoteMDB, ObjectId> {

    fun findNoteByOwnerId(ownerId: ObjectId): List<NoteMDB>

}