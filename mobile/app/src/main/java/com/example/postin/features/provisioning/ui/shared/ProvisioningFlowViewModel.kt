package com.example.postin.features.provisioning.ui.shared

import androidx.lifecycle.ViewModel
import com.example.postin.features.provisioning.domain.repository.ProvisioningRepository
import com.example.postin.features.provisioning.domain.repository.ProvisioningSessionRepository
import kotlinx.coroutines.Job

class ProvisioningFlowViewModel(
    private val sessionRepository: ProvisioningSessionRepository,
    private val provisioningRepository: ProvisioningRepository,
) : ViewModel() {

    private var activeConnectionJob: Job? = null

    fun setActiveConnectionJob(job: Job) {
        activeConnectionJob = job
    }

    fun cancelAndCleanup() {
        activeConnectionJob?.cancel()
        provisioningRepository.disconnectCurrentDevice()
        sessionRepository.clear()
    }

    override fun onCleared() {
        super.onCleared()
        cancelAndCleanup()
    }
}
