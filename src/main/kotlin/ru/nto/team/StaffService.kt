package ru.nto.team

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class StaffService(
    private val staffRepository: StaffRepository,
) {
    @Transactional(readOnly = true)
    fun profile(code: String): ProfileDto {
        val staff = requireStaff(code)
        return ProfileDto(name = staff.fullName)
    }

    @Transactional(readOnly = true)
    fun requireStaff(code: String): Staff {
        RequestValidation.validateCodeFormat(code)
        return staffRepository.findByCode(code)
            ?: throw ApiException(401, "Unauthorized")
    }
}