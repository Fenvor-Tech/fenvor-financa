package fenvor.financa.core.notification

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecentNotificationsTest {
    private fun purchase(key: String, at: Long) =
        IncomingNotification("com.nu.production", "compras", "Compra aprovada", "R$ 5,00 em CAFE", at, key)

    @Test
    fun `a re-posted notification is seen once, two equal purchases are both kept`() {
        val recent = RecentNotifications(windowMs = 600_000)
        val first = purchase("0|com.nu.production|101|null|0", at = 0)
        recent.add(first.dedupKey, first.postedAtMillis)
        // The bank re-posts the same notification a minute later.
        assertTrue(recent.contains(purchase(first.key, at = 60_000).dedupKey, 60_000))
        // A second coffee, same text, is a new notification.
        val second = purchase("0|com.nu.production|102|null|0", at = 90_000)
        assertNotEquals(first.dedupKey, second.dedupKey)
        assertFalse(recent.contains(second.dedupKey, second.postedAtMillis))
        // After the window the first is forgotten.
        assertFalse(recent.contains(first.dedupKey, 700_000))
    }
}
