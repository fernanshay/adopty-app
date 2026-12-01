package com.adopty.app.feature.notifications

sealed interface NotificationsContent {
    data object Loading : NotificationsContent
    data object Empty : NotificationsContent
    data object Error : NotificationsContent
    data class Success(val notifications: List<AppNotification>) : NotificationsContent
}

data class NotificationsUiState(val content: NotificationsContent = NotificationsContent.Loading) {
    val unreadCount: Int
        get() = (content as? NotificationsContent.Success)?.notifications.orEmpty().count { !it.read }
}
