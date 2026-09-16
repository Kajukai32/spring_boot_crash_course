package com.arturojas32.spring_boot_crash_course.remote.database.repository

import com.arturojas32.spring_boot_crash_course.remote.database.model.UserDB
import org.bson.types.ObjectId
import org.springframework.data.mongodb.repository.MongoRepository

interface UserMDBRepository : MongoRepository<UserDB, ObjectId> {

    fun findByEmail(email: String): UserDB?

}