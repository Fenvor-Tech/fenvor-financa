package fenvor.financa.navigation

import fenvor.financa.FenvorApp
import fenvor.financa.core.data.NotificationAppEntity
import fenvor.financa.core.data.NotificationChannelEntity
import fenvor.financa.core.data.NotificationRepository
import fenvor.financa.core.data.NotificationRuleEntity
import fenvor.financa.core.data.NotificationRuleKind
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The "Leitura de notificações" settings. Lists are null until the database answers. */
class NotificationSettingsViewModel(private val repository: NotificationRepository) : ViewModel() {
    val apps: StateFlow<List<NotificationAppEntity>?> = repository.apps.state()
    val channels: StateFlow<List<NotificationChannelEntity>?> = repository.channels.state()
    val rules: StateFlow<List<NotificationRuleEntity>?> = repository.ruleRows.state()

    private fun <T> kotlinx.coroutines.flow.Flow<T>.state(): StateFlow<T?> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun saveApp(app: NotificationAppEntity) = launch { repository.saveApp(app) }

    fun removeApp(packageName: String) = launch { repository.removeApp(packageName) }

    fun setChannelEnabled(packageName: String, channelId: String, enabled: Boolean) =
        launch { repository.setChannelEnabled(packageName, channelId, enabled) }

    fun addRule(kind: NotificationRuleKind, text: String) = launch { repository.addRule(kind, text) }

    fun deleteRule(id: Long) = launch { repository.deleteRule(id) }

    fun restoreDefaultRules() = launch { repository.restoreDefaultRules() }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { NotificationSettingsViewModel((this[APPLICATION_KEY] as FenvorApp).notifications) }
        }
    }
}
