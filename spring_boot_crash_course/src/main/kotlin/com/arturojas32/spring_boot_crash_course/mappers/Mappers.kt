package com.arturojas32.spring_boot_crash_course.mappers

import com.arturojas32.spring_boot_crash_course.controller.NoteController.NoteResponse
import com.arturojas32.spring_boot_crash_course.remote.database.model.NoteMDB
import org.bson.types.ObjectId

fun NoteMDB.toNoteResponse(): NoteResponse {
    return NoteResponse(
        id = id.toHexString(),
        title = title,
        content = content,
        color = color,
        createdAt = createdAt
    )
}

fun NoteResponse.toNoteMDB(): NoteMDB {
    return NoteMDB(
        id = ObjectId(id),
        title = title,
        content = content,
        ownerId = ObjectId.get(),
        color = color,
        createdAt = createdAt
    )
}