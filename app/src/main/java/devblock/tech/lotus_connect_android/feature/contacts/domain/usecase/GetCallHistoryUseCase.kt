package devblock.tech.lotus_connect_android.feature.contacts.domain.usecase

import devblock.tech.lotus_connect_android.feature.contacts.domain.entities.CallLogEntity
import devblock.tech.lotus_connect_android.feature.contacts.domain.repositories.ContactsRepository

class GetCallHistoryUseCase(
    private val repository: ContactsRepository
) {
    suspend operator fun invoke(): Result<List<CallLogEntity>> {
        return repository.getCallHistory()
    }
}
