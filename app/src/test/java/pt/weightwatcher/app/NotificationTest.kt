package pt.weightwatcher.app

import android.Manifest
import android.app.NotificationManager
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode
import pt.weightwatcher.app.notify.ReminderLogic
import pt.weightwatcher.app.notify.ReminderType
import pt.weightwatcher.app.notify.Reminders

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class NotificationTest {
    @Test fun postsWithPermissionOnly() {
        val app = RuntimeEnvironment.getApplication()
        val nm = app.getSystemService(NotificationManager::class.java)
        Reminders.post(app, ReminderType.TREINO, ReminderLogic.Message("Hoje é dia de treino", "Bora"))
        assertEquals(0, shadowOf(nm).allNotifications.size)
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        Reminders.post(app, ReminderType.TREINO, ReminderLogic.Message("Hoje é dia de treino", "Bora"))
        val n = shadowOf(nm).allNotifications.single()
        assertEquals("Hoje é dia de treino", shadowOf(n).contentTitle)
        assertEquals("lembretes", n.channelId)
    }
}
