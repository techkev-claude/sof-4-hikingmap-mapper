package de.techkev.hikingmapmapper.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.techkev.hikingmapmapper.data.model.Calibration
import de.techkev.hikingmapmapper.data.repository.CalibrationRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: CalibrationRepository
) : ViewModel() {

    val calibrations: StateFlow<List<Calibration>> = repository
        .getAllCalibrationsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun deleteCalibration(id: Long) {
        viewModelScope.launch { repository.deleteCalibration(id) }
    }
}
