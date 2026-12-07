package ru.nto.team

import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

// TODO: implement domain errors and validation errors. This only makes unfinished routes usable.
class ApiException(val status: Int, message: String) : RuntimeException(message)

class ValidationException(val errors: Map<String, String>) : RuntimeException("Validation failed")

@RestControllerAdvice
class ApiExceptionHandler {
    @ExceptionHandler(ApiException::class)
    fun handleApi(error: ApiException): ResponseEntity<Map<String, String>> =
        ResponseEntity.status(error.status).body(mapOf("error" to (error.message ?: "Error")))

    @ExceptionHandler(ValidationException::class)
    fun handleValidation(error: ValidationException): ResponseEntity<Map<String, Map<String, String>>> =
        ResponseEntity.badRequest().body(mapOf("errors" to error.errors))
}