package com.arturojas32.spring_boot_crash_course.controller

import com.arturojas32.spring_boot_crash_course.mappers.toNoteResponse
import com.arturojas32.spring_boot_crash_course.remote.database.model.NoteMDB
import com.arturojas32.spring_boot_crash_course.remote.database.repository.NoteMDBRepository
import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import org.bson.types.ObjectId
import org.springframework.http.HttpStatusCode
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.authentication.BadCredentialsException
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.bind.annotation.*
import java.time.Instant

@RestController
@RequestMapping("/notes")
class NoteController(
    private val noteMDBRepository: NoteMDBRepository
) {

    data class NoteRequest(
        val id: String?,
        @field:NotBlank(message = "Untitled notes are not allowed.")
        val title: String,
        val content: String,
        val color: Long,
        val ownerId: String?,
    )

    data class NoteResponse(
        val id: String,
        val title: String,
        val content: String,
        val color: Long,
        val createdAt: Instant
    )

    //POST https://localhost:8085/notes
    @PostMapping
    fun saveNote(
        @Valid @RequestBody
        body: NoteRequest
    ): NoteResponse {
        val ownerId = SecurityContextHolder.getContext().authentication?.principal as String
        val note = noteMDBRepository.save(
            NoteMDB(
                id = ObjectId(),
                title = body.title,
                content = body.content,
                ownerId = ObjectId(ownerId),
                color = body.color,
                createdAt = Instant.now()
            )
        )
        return note.toNoteResponse()
    }


    //GET https://localhost:8085/notes?ownerId=01 -> the request without security would be like this one(anyone who has access to another user id could fake a post or even delete or edit)
    @GetMapping
    fun findByOwnerId(): List<NoteResponse> {

        val ownerId = SecurityContextHolder.getContext().authentication?.let { it.principal as String }
        if (ownerId == null) {
            throw BadCredentialsException("Invalid credentials.")
        }
        val notes = noteMDBRepository.findNoteByOwnerId(ownerId = ObjectId(ownerId))

        return notes.map { note ->
            note.toNoteResponse()
        }
    }

    //DELETE http://localhost:8085/notes/123
    @DeleteMapping(path = ["/{id}"])
    fun deleteNote(@PathVariable id: String) {
        val note = noteMDBRepository.findById(ObjectId(id))
            .orElseThrow { IllegalArgumentException("No note found with id $id") }
        val ownerId = SecurityContextHolder.getContext().authentication?.principal as String
        if (note.ownerId == ObjectId(ownerId)) {
            noteMDBRepository.deleteById(ObjectId(id))
        } else {
            throw AccessDeniedException("Access denied")
        }
    }

    @PutMapping(path = ["/{id}"])
    fun updateNote(
        @PathVariable id: String,
        @Valid @RequestBody body: NoteRequest
    ): NoteResponse {
        val note = findNoteById(id)
        val ownerId = SecurityContextHolder.getContext().authentication?.principal as String
        return if (note.ownerId == ObjectId(ownerId)) {
            noteMDBRepository.save(
                NoteMDB(
                    id = note.id,
                    title = body.title,
                    content = body.content,
                    ownerId = ObjectId(ownerId),
                    color = body.color,
                    createdAt = note.createdAt
                )
            )
        } else {
            throw AccessDeniedException("Access denied")
        }.toNoteResponse()


    }

    private fun findNoteById(id: String): NoteMDB {

        return noteMDBRepository.findById(ObjectId(id))
            .orElseThrow { IllegalArgumentException("No note found with id $id") }
    }
}



























