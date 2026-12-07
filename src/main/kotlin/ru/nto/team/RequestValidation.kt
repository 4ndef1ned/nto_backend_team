package ru.nto.team

import java.time.Clock
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle

// TODO: normalization, strict date parsing and collecting all available field errors.
object RequestValidation {
    private val CODE_REGEX = Regex("^[A-Za-z0-9]{4}$")
    private val PHONE_REGEX = Regex("^\\+7[0-9]{10}$")
    private val DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ss")
        .withResolverStyle(ResolverStyle.STRICT)

    fun validateCodeFormat(code: String) {
        if (!CODE_REGEX.matches(code)) {
            throw ApiException(400, "Invalid code format")
        }
    }

    fun parseStatusFilter(rawStatus: String?): RequestStatus? {
        if (rawStatus == null) return null
        return RequestStatus.entries.firstOrNull { it.name == rawStatus }
            ?: throw ApiException(400, "Invalid status")
    }

    data class ValidatedCreateData(
        val fullName: String,
        val phone: String,
        val organization: String?,
        val purpose: String,
        val validFrom: LocalDateTime,
        val validTo: LocalDateTime,
    )

    fun validateCreate(body: CreateRequestBody, clock: Clock): ValidatedCreateData {
        val errors = linkedMapOf<String, String>()

        val fullName = body.fullName?.trim()
        if (fullName == null || fullName.length !in 5..150) {
            errors["fullName"] = "Full name must be between 5 and 150 characters"
        }

        val phone = body.phone?.trim()
        if (phone == null || !PHONE_REGEX.matches(phone)) {
            errors["phone"] = "Phone must match +7 followed by 10 digits"
        }

        val trimmedOrg = body.organization?.trim()
        val organization = if (trimmedOrg.isNullOrEmpty()) null else trimmedOrg
        if (organization != null && organization.length > 150) {
            errors["organization"] = "Organization must not exceed 150 characters"
        }

        val purpose = body.purpose?.trim()
        if (purpose == null || purpose.length !in 5..200) {
            errors["purpose"] = "Purpose must be between 5 and 200 characters"
        }

        val now = LocalDateTime.now(clock)

        val validFrom = parseStrictDateTime(body.validFrom?.trim())
        if (validFrom == null) {
            errors["validFrom"] = "Invalid validFrom format"
        } else if (validFrom.isBefore(now)) {
            errors["validFrom"] = "validFrom must not be in the past"
        }

        val validTo = parseStrictDateTime(body.validTo?.trim())
        if (validTo == null) {
            errors["validTo"] = "Invalid validTo format"
        } else if (validFrom != null) {
            if (!validTo.isAfter(validFrom) || validTo.toLocalDate() != validFrom.toLocalDate()) {
                errors["validTo"] = "validTo must be after validFrom on the same calendar day"
            }
        }

        if (errors.isNotEmpty()) {
            throw ValidationException(errors)
        }

        return ValidatedCreateData(
            fullName = fullName!!,
            phone = phone!!,
            organization = organization,
            purpose = purpose!!,
            validFrom = validFrom!!,
            validTo = validTo!!,
        )
    }

    data class ValidatedDecisionData(
        val targetStatus: RequestStatus,
        val comment: String?,
    )

    fun validateDecision(body: DecisionBody): ValidatedDecisionData {
        val errors = linkedMapOf<String, String>()

        val trimmedStatus = body.status?.trim()
        val targetStatus = when (trimmedStatus) {
            "APPROVED" -> RequestStatus.APPROVED
            "REJECTED" -> RequestStatus.REJECTED
            else -> {
                errors["status"] = "Status must be APPROVED or REJECTED"
                null
            }
        }

        val trimmedComment = body.comment?.trim()
        val finalComment = when (targetStatus) {
            RequestStatus.REJECTED -> {
                if (trimmedComment == null || trimmedComment.length !in 1..500) {
                    errors["comment"] = "Comment is required for REJECTED and must be 1 to 500 characters"
                    null
                } else {
                    trimmedComment
                }
            }
            RequestStatus.APPROVED -> null
            else -> {
                if (trimmedComment != null && trimmedComment.length > 500) {
                    errors["comment"] = "Comment must not exceed 500 characters"
                }
                null
            }
        }

        if (errors.isNotEmpty()) {
            throw ValidationException(errors)
        }

        return ValidatedDecisionData(
            targetStatus = targetStatus!!,
            comment = finalComment,
        )
    }

    private fun parseStrictDateTime(raw: String?): LocalDateTime? {
        if (raw.isNullOrEmpty()) return null
        return try {
            LocalDateTime.parse(raw, DATE_FORMATTER)
        } catch (_: DateTimeParseException) {
            null
        }
    }
}