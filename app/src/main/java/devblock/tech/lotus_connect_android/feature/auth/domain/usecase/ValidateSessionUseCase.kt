package devblock.tech.lotus_connect_android.feature.auth.domain.usecase

import devblock.tech.lotus_connect_android.feature.auth.domain.repository.AuthRepository

class ValidateSessionUseCase(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(): Boolean = authRepository.ensureValidSession()
}
