package com.example.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.AppCatalog
import com.example.data.model.AuthResult
import com.example.data.model.ConnectedAppRecord
import com.example.data.model.CreateDevAppResult
import com.example.data.model.DeveloperApp
import com.example.data.model.GLIDER_DOMAIN
import com.example.data.model.GliderAccount
import com.example.data.model.InboxFilter
import com.example.data.model.MailCategory
import com.example.data.model.MailMessage
import com.example.data.model.OtpRequestResult
import com.example.data.model.OtpVerifyResult
import com.example.data.model.SendMailResult
import com.example.data.model.StoreApp
import com.example.data.model.ThemeMode
import com.example.data.model.TokenOtpTestResult
import com.example.data.model.UsernameCheck
import com.example.data.model.UsernameValidator
import com.example.data.repository.GliderAuthRepository
import com.example.util.MailChime
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AuthTab {
  SIGN_IN,
  SIGN_UP,
}

enum class OtpStep {
  ENTER_EMAIL,
  ENTER_CODE,
  VERIFIED,
}

data class OtpFlowState(
  val app: StoreApp,
  val step: OtpStep = OtpStep.ENTER_EMAIL,
  val targetEmail: String = "",
  val enteredCode: String = "",
  val errorMessage: String? = null,
  val isLoading: Boolean = false,
  val sentAtMillis: Long? = null,
)

data class GliderUiState(
  val currentAccount: GliderAccount? = null,
  val savedAccounts: List<GliderAccount> = emptyList(),
  val connectedApps: List<ConnectedAppRecord> = emptyList(),
  val connectedAppIds: Set<String> = emptySet(),
  val inboxMessages: List<MailMessage> = emptyList(),
  val filteredMessages: List<MailMessage> = emptyList(),
  val unreadCount: Int = 0,
  val verifiedOtpCount: Int = 0,
  val mailSearchQuery: String = "",
  val inboxFilter: InboxFilter = InboxFilter.ALL,
  val selectedMessageId: String? = null,
  val incomingMailAlert: MailMessage? = null,
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val allApps: List<StoreApp> = AppCatalog.items,
  val splitTestMode: Boolean = false,
  val otpFlow: OtpFlowState? = null,
  val launchedApp: StoreApp? = null,
  val showAuthSheet: Boolean = false,
  val authTab: AuthTab = AuthTab.SIGN_UP,
  val authError: String? = null,
  val authLoading: Boolean = false,
  val usernameCheck: UsernameCheck = UsernameCheck.Idle,
  val showComposeSheet: Boolean = false,
  val composeError: String? = null,
  val copiedOtpHint: String? = null,
  val developerApps: List<DeveloperApp> = emptyList(),
  val issuedDevToken: IssuedDevToken? = null,
  val tokenTestError: String? = null,
  val tokenTestSuccess: String? = null,
  val tokenActionLoading: Boolean = false,
) {
  val selectedMessage: MailMessage?
    get() = selectedMessageId?.let { id -> inboxMessages.firstOrNull { it.id == id } }

  fun connectionRecord(appId: String): ConnectedAppRecord? =
    connectedApps.firstOrNull { it.appId == appId }

  fun isConnected(appId: String): Boolean = appId in connectedAppIds
}

private data class MailUiState(
  val mailSearchQuery: String = "",
  val inboxFilter: InboxFilter = InboxFilter.ALL,
  val selectedMessageId: String? = null,
  val incomingMailAlert: MailMessage? = null,
  val showComposeSheet: Boolean = false,
  val composeError: String? = null,
  val copiedOtpHint: String? = null,
)

data class IssuedDevToken(
  val app: DeveloperApp,
  val rawToken: String,
  val rotated: Boolean = false,
)

private data class DevTokenUiState(
  val issuedDevToken: IssuedDevToken? = null,
  val testError: String? = null,
  val testSuccess: String? = null,
  val isLoading: Boolean = false,
)

private data class OverlayUiState(
  val splitTestMode: Boolean = false,
  val otpFlow: OtpFlowState? = null,
  val launchedApp: StoreApp? = null,
  val showAuthSheet: Boolean = false,
  val authTab: AuthTab = AuthTab.SIGN_UP,
  val authError: String? = null,
  val authLoading: Boolean = false,
  val usernameCheck: UsernameCheck = UsernameCheck.Idle,
)

class GliderViewModel(private val repository: GliderAuthRepository) : ViewModel() {

  private val mailState = MutableStateFlow(MailUiState())
  private val overlayState = MutableStateFlow(OverlayUiState())
  private val devTokenState = MutableStateFlow(DevTokenUiState())
  private val _events = MutableSharedFlow<String>(extraBufferCapacity = 6)
  val events: SharedFlow<String> = _events.asSharedFlow()

  private var usernameCheckJob: Job? = null
  private var alertDismissJob: Job? = null
  private var hasLoadedInitialMail = false
  private val seenMessageIds = mutableSetOf<String>()

  init {
    viewModelScope.launch {
      repository.inboxMessages.collect { messages ->
        val currentIds = messages.mapTo(mutableSetOf()) { it.id }
        if (!hasLoadedInitialMail) {
          seenMessageIds.addAll(currentIds)
          hasLoadedInitialMail = true
        } else {
          val newlyArrived =
            messages.filter { it.id !in seenMessageIds && !it.isRead }
          seenMessageIds.addAll(currentIds)
          val topNew = newlyArrived.firstOrNull { !it.otpCode.isNullOrBlank() } ?: newlyArrived.firstOrNull()
          if (topNew != null) {
            MailChime.playIncomingOtpTone()
            showIncomingMailAlert(topNew)
          }
        }
      }
    }
  }

  private val repoState =
    combine(
      repository.currentAccount,
      repository.savedAccounts,
      repository.connectedApps,
      repository.inboxMessages,
      repository.verifiedOtpCount,
    ) { account, saved, connected, messages, verifiedCount ->
      RepoSnapshot(account, saved, connected, messages, verifiedCount)
    }

  val uiState: StateFlow<GliderUiState> =
    combine(
        repoState,
        combine(repository.developerApps, repository.themeMode) { apps, theme -> apps to theme },
        mailState,
        overlayState,
        devTokenState,
      ) { repo, (devApps, theme), mail, ov, dev ->
        val connectedIds = repo.connected.map { it.appId }.toSet()
        val unread = repo.messages.count { !it.isRead }
        val q = mail.mailSearchQuery.trim().lowercase()

        val filtered =
          repo.messages.filter { msg ->
            val matchesFilter =
              when (mail.inboxFilter) {
                InboxFilter.ALL -> true
                InboxFilter.OTP -> msg.category == MailCategory.OTP || !msg.otpCode.isNullOrBlank()
                InboxFilter.SECURITY -> msg.category == MailCategory.SECURITY
                InboxFilter.STARRED -> msg.isStarred
              }
            val matchesQuery =
              q.isEmpty() ||
                msg.subject.lowercase().contains(q) ||
                msg.senderName.lowercase().contains(q) ||
                msg.senderEmail.lowercase().contains(q) ||
                msg.body.lowercase().contains(q) ||
                (msg.otpCode?.contains(q) == true)
            matchesFilter && matchesQuery
          }

        GliderUiState(
          currentAccount = repo.account,
          savedAccounts = repo.saved,
          connectedApps = repo.connected,
          connectedAppIds = connectedIds,
          inboxMessages = repo.messages,
          filteredMessages = filtered,
          unreadCount = unread,
          verifiedOtpCount = repo.verifiedCount,
          mailSearchQuery = mail.mailSearchQuery,
          inboxFilter = mail.inboxFilter,
          selectedMessageId = mail.selectedMessageId,
          incomingMailAlert = mail.incomingMailAlert,
          themeMode = theme,
          allApps = AppCatalog.items,
          splitTestMode = ov.splitTestMode,
          otpFlow = ov.otpFlow,
          launchedApp = ov.launchedApp,
          showAuthSheet = ov.showAuthSheet,
          authTab = ov.authTab,
          authError = ov.authError,
          authLoading = ov.authLoading,
          usernameCheck = ov.usernameCheck,
          showComposeSheet = mail.showComposeSheet,
          composeError = mail.composeError,
          copiedOtpHint = mail.copiedOtpHint,
          developerApps = devApps,
          issuedDevToken = dev.issuedDevToken,
          tokenTestError = dev.testError,
          tokenTestSuccess = dev.testSuccess,
          tokenActionLoading = dev.isLoading,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = GliderUiState(),
      )

  private data class RepoSnapshot(
    val account: GliderAccount?,
    val saved: List<GliderAccount>,
    val connected: List<ConnectedAppRecord>,
    val messages: List<MailMessage>,
    val verifiedCount: Int,
  )

  // --- Mail Inbox Actions ---
  fun onMailSearchChange(query: String) {
    mailState.value = mailState.value.copy(mailSearchQuery = query)
  }

  fun onInboxFilterSelected(filter: InboxFilter) {
    mailState.value = mailState.value.copy(inboxFilter = filter)
  }

  fun openMessage(message: MailMessage) {
    mailState.value = mailState.value.copy(selectedMessageId = message.id, incomingMailAlert = null)
    if (!message.isRead) {
      viewModelScope.launch { repository.markMessageRead(message.id, true) }
    }
  }

  fun closeMessageDetail() {
    mailState.value = mailState.value.copy(selectedMessageId = null)
  }

  fun markMessageUnreadAndClose(messageId: String) {
    viewModelScope.launch { repository.markMessageRead(messageId, false) }
    mailState.value = mailState.value.copy(selectedMessageId = null)
    _events.tryEmit("Marked as unread")
  }

  fun markAllRead() {
    viewModelScope.launch { repository.markAllMessagesRead() }
    _events.tryEmit("All mail marked as read")
  }

  fun toggleStar(messageId: String) {
    viewModelScope.launch { repository.toggleMessageStar(messageId) }
  }

  fun deleteMessage(messageId: String) {
    viewModelScope.launch { repository.deleteMessage(messageId) }
    if (mailState.value.selectedMessageId == messageId) {
      mailState.value = mailState.value.copy(selectedMessageId = null)
    }
    _events.tryEmit("Email deleted")
  }

  fun dismissIncomingAlert() {
    alertDismissJob?.cancel()
    mailState.value = mailState.value.copy(incomingMailAlert = null)
  }

  fun onOtpCopied(code: String) {
    mailState.value = mailState.value.copy(copiedOtpHint = code)
    _events.tryEmit("Copied 6-digit code: $code")
  }

  fun openComposeSheet() {
    if (uiState.value.currentAccount == null) {
      openAuthSheet(AuthTab.SIGN_UP)
      return
    }
    mailState.value = mailState.value.copy(showComposeSheet = true, composeError = null)
  }

  fun dismissComposeSheet() {
    mailState.value = mailState.value.copy(showComposeSheet = false, composeError = null)
  }

  fun sendLocalEmail(recipient: String, subject: String, body: String) {
    viewModelScope.launch {
      when (val result = repository.sendLocalEmail(recipient, subject, body)) {
        is SendMailResult.Sent -> {
          mailState.value = mailState.value.copy(showComposeSheet = false, composeError = null)
          _events.tryEmit("Delivered in real time to ${result.recipientEmail}")
        }
        is SendMailResult.Error -> {
          mailState.value = mailState.value.copy(composeError = result.message)
        }
      }
    }
  }

  // --- Theme & Split View ---
  fun cycleThemeMode(currentlyDark: Boolean) {
    val next = if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK
    viewModelScope.launch { repository.setThemeMode(next) }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { repository.setThemeMode(mode) }
  }

  fun setSplitTestMode(enabled: Boolean) {
    val currentFlow = overlayState.value.otpFlow
    val nextFlow =
      if (enabled && currentFlow == null) {
        val defaultApp = AppCatalog.items.first()
        OtpFlowState(
          app = defaultApp,
          targetEmail = uiState.value.currentAccount?.gliderEmail.orEmpty(),
        )
      } else {
        currentFlow
      }
    overlayState.value = overlayState.value.copy(splitTestMode = enabled, otpFlow = nextFlow)
  }

  // --- App Launcher & 6-Digit OTP Flow ---
  fun startAppOtpFlow(app: StoreApp, preserveIfSame: Boolean = false) {
    val existing = overlayState.value.otpFlow
    if (preserveIfSame && existing?.app?.id == app.id) return
    val defaultEmail = uiState.value.currentAccount?.gliderEmail.orEmpty()
    overlayState.value =
      overlayState.value.copy(
        otpFlow =
          OtpFlowState(
            app = app,
            step = OtpStep.ENTER_EMAIL,
            targetEmail = defaultEmail,
          )
      )
  }

  fun onAppCardAction(app: StoreApp) {
    val state = uiState.value
    if (state.isConnected(app.id) && state.currentAccount != null) {
      viewModelScope.launch { repository.recordAppLaunch(app.id) }
      overlayState.value = overlayState.value.copy(launchedApp = app)
    } else {
      startAppOtpFlow(app)
    }
  }

  fun dismissOtpFlow() {
    overlayState.value = overlayState.value.copy(otpFlow = null)
  }

  fun updateOtpTargetEmail(email: String) {
    val flow = overlayState.value.otpFlow ?: return
    overlayState.value =
      overlayState.value.copy(otpFlow = flow.copy(targetEmail = email, errorMessage = null))
  }

  fun updateOtpEnteredCode(raw: String) {
    val flow = overlayState.value.otpFlow ?: return
    val digits = raw.filter { it.isDigit() }.take(6)
    overlayState.value =
      overlayState.value.copy(otpFlow = flow.copy(enteredCode = digits, errorMessage = null))
  }

  fun requestOtpCode() {
    val flow = overlayState.value.otpFlow ?: return
    viewModelScope.launch {
      overlayState.value =
        overlayState.value.copy(otpFlow = flow.copy(isLoading = true, errorMessage = null))
      when (val result = repository.requestOtpForApp(flow.app.id, flow.targetEmail)) {
        is OtpRequestResult.Sent -> {
          val isSelfMailbox = result.message.otpCode != null
          overlayState.value =
            overlayState.value.copy(
              otpFlow =
                flow.copy(
                  step = OtpStep.ENTER_CODE,
                  targetEmail = result.challenge.targetEmail,
                  enteredCode = "",
                  errorMessage = null,
                  isLoading = false,
                  sentAtMillis = System.currentTimeMillis(),
                )
            )
          if (!isSelfMailbox) {
            _events.tryEmit("Real-time 6-digit OTP sent to ${result.challenge.targetEmail}!")
          }
        }
        is OtpRequestResult.Error -> {
          overlayState.value =
            overlayState.value.copy(
              otpFlow = flow.copy(isLoading = false, errorMessage = result.message)
            )
        }
      }
    }
  }

  fun verifyOtpCode(overrideCode: String? = null) {
    val flow = overlayState.value.otpFlow ?: return
    val codeToVerify = overrideCode ?: flow.enteredCode
    viewModelScope.launch {
      overlayState.value =
        overlayState.value.copy(otpFlow = flow.copy(isLoading = true, errorMessage = null))
      when (val result = repository.verifyOtpAndConnect(flow.app.id, flow.targetEmail, codeToVerify)) {
        is OtpVerifyResult.Verified -> {
          MailChime.playIncomingOtpTone()
          overlayState.value =
            overlayState.value.copy(
              otpFlow =
                flow.copy(
                  step = OtpStep.VERIFIED,
                  enteredCode = codeToVerify,
                  isLoading = false,
                  errorMessage = null,
                )
            )
          mailState.value = mailState.value.copy(copiedOtpHint = null, incomingMailAlert = null)
          _events.tryEmit("${flow.app.name} connected to ${result.account.gliderEmail}!")
        }
        is OtpVerifyResult.Error -> {
          overlayState.value =
            overlayState.value.copy(
              otpFlow = flow.copy(isLoading = false, errorMessage = result.message)
            )
        }
      }
    }
  }

  fun openAppAfterVerify() {
    val app = overlayState.value.otpFlow?.app ?: return
    overlayState.value = overlayState.value.copy(otpFlow = null, launchedApp = app)
  }

  fun jumpFromMailToOtp(message: MailMessage) {
    val app = message.appId?.let { AppCatalog.findById(it) } ?: AppCatalog.items.first()
    val code = message.otpCode.orEmpty()
    val targetEmail = uiState.value.currentAccount?.gliderEmail.orEmpty()
    mailState.value = mailState.value.copy(selectedMessageId = null, incomingMailAlert = null)
    overlayState.value =
      overlayState.value.copy(
        otpFlow =
          OtpFlowState(
            app = app,
            step = if (code.length == 6) OtpStep.ENTER_CODE else OtpStep.ENTER_EMAIL,
            targetEmail = targetEmail,
            enteredCode = code,
            sentAtMillis = message.createdAt,
          )
      )
  }

  fun dismissLaunchedApp() {
    overlayState.value = overlayState.value.copy(launchedApp = null)
  }

  fun revokeAppAccess(appId: String) {
    viewModelScope.launch {
      val name = AppCatalog.findById(appId)?.name ?: "app"
      repository.disconnectApp(appId)
      if (overlayState.value.launchedApp?.id == appId) {
        overlayState.value = overlayState.value.copy(launchedApp = null)
      }
      _events.tryEmit("Disconnected $name")
    }
  }

  // --- Auth Sheet Actions ---
  fun openAuthSheet(tab: AuthTab = AuthTab.SIGN_UP) {
    overlayState.value =
      overlayState.value.copy(
        showAuthSheet = true,
        authTab = tab,
        authError = null,
        usernameCheck = UsernameCheck.Idle,
      )
  }

  fun dismissAuthSheet() {
    overlayState.value =
      overlayState.value.copy(
        showAuthSheet = false,
        authError = null,
        authLoading = false,
      )
  }

  fun setAuthTab(tab: AuthTab) {
    overlayState.value = overlayState.value.copy(authTab = tab, authError = null)
  }

  fun checkUsernameAvailability(rawUsername: String) {
    usernameCheckJob?.cancel()
    val clean = UsernameValidator.normalize(rawUsername)
    if (clean.isEmpty()) {
      overlayState.value = overlayState.value.copy(usernameCheck = UsernameCheck.Idle)
      return
    }
    val validationError = UsernameValidator.validate(clean)
    if (validationError != null) {
      overlayState.value = overlayState.value.copy(usernameCheck = UsernameCheck.Unavailable(validationError))
      return
    }
    overlayState.value = overlayState.value.copy(usernameCheck = UsernameCheck.Checking)
    usernameCheckJob =
      viewModelScope.launch {
        delay(180)
        val available = repository.isUsernameAvailable(clean)
        overlayState.value =
          overlayState.value.copy(
            usernameCheck =
              if (available) {
                UsernameCheck.Available("$clean$GLIDER_DOMAIN")
              } else {
                UsernameCheck.Unavailable("$clean$GLIDER_DOMAIN is already taken.")
              }
          )
      }
  }

  fun signUp(rawUsername: String, displayName: String, password: String) {
    viewModelScope.launch {
      overlayState.value = overlayState.value.copy(authLoading = true, authError = null)
      when (val result = repository.signUp(rawUsername, displayName, password)) {
        is AuthResult.Success -> {
          overlayState.value =
            overlayState.value.copy(
              showAuthSheet = false,
              authLoading = false,
              authError = null,
            )
          mailState.value = mailState.value.copy(selectedMessageId = null)
          _events.tryEmit("Reserved ${result.account.gliderEmail} exclusively for you!")
        }
        is AuthResult.Error -> {
          overlayState.value = overlayState.value.copy(authLoading = false, authError = result.message)
        }
      }
    }
  }

  fun signIn(usernameOrEmail: String, password: String) {
    viewModelScope.launch {
      overlayState.value = overlayState.value.copy(authLoading = true, authError = null)
      when (val result = repository.signIn(usernameOrEmail, password)) {
        is AuthResult.Success -> {
          overlayState.value =
            overlayState.value.copy(
              showAuthSheet = false,
              authLoading = false,
              authError = null,
            )
          mailState.value = mailState.value.copy(selectedMessageId = null)
          _events.tryEmit("Opened inbox: ${result.account.gliderEmail}")
        }
        is AuthResult.Error -> {
          overlayState.value = overlayState.value.copy(authLoading = false, authError = result.message)
        }
      }
    }
  }

  fun quickSwitchAccount(accountId: String) {
    viewModelScope.launch {
      repository.switchAccount(accountId)
      val target = uiState.value.savedAccounts.firstOrNull { it.id == accountId }
      overlayState.value = overlayState.value.copy(showAuthSheet = false, authError = null)
      mailState.value = mailState.value.copy(selectedMessageId = null, incomingMailAlert = null)
      if (target != null) {
        _events.tryEmit("Switched to ${target.gliderEmail}")
      }
    }
  }

  fun signOut() {
    viewModelScope.launch {
      repository.signOut()
      overlayState.value = overlayState.value.copy(otpFlow = null, launchedApp = null)
      mailState.value = mailState.value.copy(selectedMessageId = null, incomingMailAlert = null)
      _events.tryEmit("Signed out")
    }
  }

  fun updateDisplayName(newName: String) {
    viewModelScope.launch {
      when (val result = repository.updateDisplayName(newName)) {
        is AuthResult.Success -> _events.tryEmit("Display name updated")
        is AuthResult.Error -> _events.tryEmit(result.message)
      }
    }
  }

  fun deleteCurrentAccount() {
    viewModelScope.launch {
      val email = uiState.value.currentAccount?.gliderEmail
      repository.deleteCurrentAccount()
      overlayState.value = overlayState.value.copy(otpFlow = null, launchedApp = null)
      mailState.value = mailState.value.copy(selectedMessageId = null, incomingMailAlert = null)
      _events.tryEmit(if (email != null) "Deleted $email" else "Account deleted")
    }
  }

  // --- Developer Apps & API Token Hub ---
  fun createDeveloperApp(name: String) {
    viewModelScope.launch {
      devTokenState.value = devTokenState.value.copy(isLoading = true, testError = null)
      when (val result = repository.createDeveloperApp(name)) {
        is CreateDevAppResult.Success -> {
          devTokenState.value =
            devTokenState.value.copy(
              isLoading = false,
              issuedDevToken = IssuedDevToken(result.app, result.rawToken, rotated = false),
            )
          _events.tryEmit("API token created for ${result.app.name}")
        }
        is CreateDevAppResult.Error -> {
          devTokenState.value = devTokenState.value.copy(isLoading = false, testError = result.message)
        }
      }
    }
  }

  fun rotateDeveloperAppToken(appId: String) {
    viewModelScope.launch {
      devTokenState.value = devTokenState.value.copy(isLoading = true, testError = null)
      when (val result = repository.rotateDeveloperAppToken(appId)) {
        is CreateDevAppResult.Success -> {
          devTokenState.value =
            devTokenState.value.copy(
              isLoading = false,
              issuedDevToken = IssuedDevToken(result.app, result.rawToken, rotated = true),
            )
          _events.tryEmit("New token generated for ${result.app.name}")
        }
        is CreateDevAppResult.Error -> {
          devTokenState.value = devTokenState.value.copy(isLoading = false)
          _events.tryEmit(result.message)
        }
      }
    }
  }

  fun toggleDeveloperAppActive(appId: String, active: Boolean) {
    viewModelScope.launch {
      repository.setDeveloperAppActive(appId, active)
      _events.tryEmit(if (active) "App token resumed" else "App token paused")
    }
  }

  fun deleteDeveloperApp(appId: String) {
    viewModelScope.launch {
      repository.deleteDeveloperApp(appId)
      _events.tryEmit("Developer app removed")
    }
  }

  fun dismissIssuedDevToken() {
    devTokenState.value = devTokenState.value.copy(issuedDevToken = null)
  }

  fun clearTokenTestFeedback() {
    devTokenState.value = devTokenState.value.copy(testError = null, testSuccess = null)
  }

  fun sendOtpWithToken(appId: String, rawToken: String, targetEmail: String) {
    viewModelScope.launch {
      devTokenState.value = devTokenState.value.copy(isLoading = true, testError = null, testSuccess = null)
      when (val result = repository.sendOtpWithToken(appId, rawToken, targetEmail)) {
        is TokenOtpTestResult.Sent -> {
          devTokenState.value =
            devTokenState.value.copy(
              isLoading = false,
              testError = null,
              testSuccess = "6-digit OTP sent to ${result.targetEmail}!",
            )
          _events.tryEmit("Token verified! OTP sent to ${result.targetEmail}")
        }
        is TokenOtpTestResult.Error -> {
          devTokenState.value =
            devTokenState.value.copy(isLoading = false, testError = result.message, testSuccess = null)
        }
      }
    }
  }

  private fun showIncomingMailAlert(message: MailMessage) {
    alertDismissJob?.cancel()
    mailState.value = mailState.value.copy(incomingMailAlert = message)
    alertDismissJob =
      viewModelScope.launch {
        delay(8000)
        if (mailState.value.incomingMailAlert?.id == message.id) {
          mailState.value = mailState.value.copy(incomingMailAlert = null)
        }
      }
  }

  class Factory(private val repository: GliderAuthRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return GliderViewModel(repository) as T
    }
  }
}
