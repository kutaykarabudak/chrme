package com.example.chromeredirect.ui

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.chromeredirect.R
import com.example.chromeredirect.data.RedirectDomainLogic
import com.example.chromeredirect.data.RedirectRepository
import com.example.chromeredirect.data.RedirectRule
import com.example.chromeredirect.data.RuleValidationResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

data class RedirectUiState(
    val isRedirectEnabled: Boolean = true,
    val isAccessibilityServiceActive: Boolean = false,
    val sourceInput: String = "",
    val destinationInput: String = "",
    @param:StringRes val validationErrorResId: Int? = null,
    val rules: List<RedirectRule> = emptyList(),
    val rulePendingDeletion: RedirectRule? = null
)

private data class FormInputState(
    val sourceInput: String = "",
    val destinationInput: String = "",
    @param:StringRes val validationErrorResId: Int? = null,
    val rulePendingDeletion: RedirectRule? = null,
    val isAccessibilityServiceActive: Boolean = false
)

class RedirectViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = RedirectRepository(application)

    private val formState = MutableStateFlow(
        FormInputState(
            isAccessibilityServiceActive = repository.isAccessibilityServiceEnabled()
        )
    )

    val uiState: StateFlow<RedirectUiState> = combine(
        repository.isEnabled,
        repository.rules,
        formState
    ) { enabled, rules, form ->
        RedirectUiState(
            isRedirectEnabled = enabled,
            isAccessibilityServiceActive = form.isAccessibilityServiceActive,
            sourceInput = form.sourceInput,
            destinationInput = form.destinationInput,
            validationErrorResId = form.validationErrorResId,
            rules = rules,
            rulePendingDeletion = form.rulePendingDeletion
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RedirectUiState(
            isRedirectEnabled = repository.isRedirectEnabled(),
            isAccessibilityServiceActive = repository.isAccessibilityServiceEnabled(),
            rules = repository.rules.value
        )
    )

    fun refreshAccessibilityStatus() {
        val active = repository.isAccessibilityServiceEnabled()
        formState.update { it.copy(isAccessibilityServiceActive = active) }
    }

    fun onToggleRedirectEnabled(enabled: Boolean) {
        repository.setRedirectEnabled(enabled)
    }

    fun onSourceInputChange(value: String) {
        formState.update {
            it.copy(sourceInput = value, validationErrorResId = null)
        }
    }

    fun onDestinationInputChange(value: String) {
        formState.update {
            it.copy(destinationInput = value, validationErrorResId = null)
        }
    }

    fun onAddRule() {
        val current = formState.value
        when (val result = RedirectDomainLogic.validateRule(current.sourceInput, current.destinationInput)) {
            is RuleValidationResult.InvalidOrSameAddress -> {
                formState.update {
                    it.copy(validationErrorResId = R.string.error_invalid_or_same_https)
                }
            }
            is RuleValidationResult.Valid -> {
                repository.addOrUpdateRule(result.rule)
                formState.update {
                    it.copy(
                        sourceInput = "",
                        destinationInput = "",
                        validationErrorResId = null
                    )
                }
            }
        }
    }

    fun onRequestDeleteRule(rule: RedirectRule) {
        formState.update { it.copy(rulePendingDeletion = rule) }
    }

    fun onConfirmDeleteRule() {
        val pending = formState.value.rulePendingDeletion ?: return
        repository.deleteRule(pending.sourceHost)
        formState.update { it.copy(rulePendingDeletion = null) }
    }

    fun onDismissDeleteRule() {
        formState.update { it.copy(rulePendingDeletion = null) }
    }
}
