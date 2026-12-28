package com.lvl3234.material4.phone

import android.app.ActivityOptions
import android.app.Notification
import android.content.Context
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Notificação que está agora na barra do Android. */
data class PhoneNotification(
    val key: String,
    val packageName: String,
    val title: String,
    val body: String,
    val postedAt: Long,
    /** Falso para as que só o app dono pode tirar, como uma chamada em andamento. */
    val isClearable: Boolean
)

/**
 * Notificações do aparelho, só em memória: nada é guardado nem enviado.
 * Fica vazio enquanto a pessoa não liberar o acesso a uma classe filha de [M4NotificationService].
 */
object PhoneNotifications {
    private val _items = MutableStateFlow<List<PhoneNotification>>(emptyList())
    val items: StateFlow<List<PhoneNotification>> = _items.asStateFlow()

    @Volatile private var service: M4NotificationService? = null

    fun isAllowed(context: Context): Boolean = context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context)

    /** Abre o que a notificação abriria na barra do Android. */
    fun open(context: Context, key: String): Boolean = service?.open(context, key) ?: false

    fun dismiss(key: String) {
        runCatching { service?.cancelNotification(key) }
    }

    /** Tira todas as que podem ser tiradas. */
    fun dismissAll() {
        runCatching { service?.cancelAllNotifications() }
    }

    internal fun connect(from: M4NotificationService) {
        service = from
        publish()
    }

    internal fun disconnect() {
        service = null
        _items.value = emptyList()
    }

    internal fun publish() {
        val active = runCatching { service?.activeNotifications }.getOrNull().orEmpty()
        _items.value = toPhoneNotifications(active.toList(), service?.packageName)
    }
}

/** Mais novas primeiro, sem os resumos de grupo, que repetiriam o conteúdo dos itens, e sem as do próprio app. */
internal fun toPhoneNotifications(active: List<StatusBarNotification>, ownPackage: String?): List<PhoneNotification> {
    val groups = active.groupBy { it.groupKey }
    return active.filter { item ->
        val isSummary = item.notification.flags and Notification.FLAG_GROUP_SUMMARY != 0
        item.packageName != ownPackage && !(isSummary && groups.getValue(item.groupKey).size > 1)
    }.mapNotNull { item ->
        val extras = item.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val body = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        if (title.isBlank() && body.isBlank()) return@mapNotNull null
        PhoneNotification(item.key, item.packageName, title.ifBlank { body }, if (title.isBlank()) "" else body, item.postTime, item.isClearable)
    }.sortedByDescending { it.postedAt }
}

/**
 * Liga [PhoneNotifications] ao Android. O app declara uma classe filha no manifesto, com a permissão
 * `BIND_NOTIFICATION_LISTENER_SERVICE` e a ação `android.service.notification.NotificationListenerService`.
 */
abstract class M4NotificationService : NotificationListenerService() {
    override fun onListenerConnected() = PhoneNotifications.connect(this)
    override fun onListenerDisconnected() = PhoneNotifications.disconnect()
    override fun onNotificationPosted(sbn: StatusBarNotification?) = PhoneNotifications.publish()
    override fun onNotificationRemoved(sbn: StatusBarNotification?) = PhoneNotifications.publish()

    override fun onDestroy() {
        PhoneNotifications.disconnect()
        super.onDestroy()
    }

    internal fun open(context: Context, key: String): Boolean {
        val item = runCatching { activeNotifications }.getOrNull()?.find { it.key == key } ?: return false
        val action = item.notification.contentIntent ?: return false
        // Quem toca é a pessoa, com o app à vista, então ele pode emprestar o direito de abrir uma tela.
        val options = if (Build.VERSION.SDK_INT >= 34) {
            ActivityOptions.makeBasic()
                .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED).toBundle()
        } else {
            null
        }
        val opened = runCatching { action.send(context, 0, null, null, null, null, options) }.isSuccess
        if (opened && item.notification.flags and Notification.FLAG_AUTO_CANCEL != 0) runCatching { cancelNotification(key) }
        return opened
    }
}
