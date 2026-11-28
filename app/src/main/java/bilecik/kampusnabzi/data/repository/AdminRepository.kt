package bilecik.kampusnabzi.data.repository

import bilecik.kampusnabzi.data.model.Report
import kotlinx.coroutines.flow.StateFlow

/**
 * Yönetici (moderasyon) işlemleri: uygulamadan eklenen kulüp ve etkinlikleri onaylamak,
 * uygunsuz içeriği kaldırmak ve kullanıcı bildirimlerini incelemek.
 *
 * Yönetici anahtarı uygulamanın içine yazılmaz; yönetici girer, yalnızca bellekte tutulur
 * ve doğrulamayı kaynak (backend) yapar. Oturum açılmadan yapılan işlemler
 * [IllegalStateException] fırlatır.
 */
interface AdminRepository {

    val isSignedIn: StateFlow<Boolean>

    /** Anahtar geçerliyse oturum açar ve `true` döner. */
    suspend fun signIn(key: String): Boolean

    fun signOut()

    /** Kulübü doğrulanmış yapar; "Doğrulanmamış" etiketi kalkar. */
    suspend fun verifyClub(id: String)

    /** Kulübü ve tüm etkinliklerini kaldırır. */
    suspend fun removeClub(id: String)

    suspend fun verifyEvent(id: String)

    suspend fun removeEvent(id: String)

    /** Uygunsuz ihtiyaç paylaşımını kaldırır. */
    suspend fun removeNeed(id: String)

    /** Açık (henüz ele alınmamış) bildirimler, en yeni önce. [refreshReports] ile doldurulur. */
    val reports: StateFlow<List<Report>>

    /** Bildirimleri kaynaktan yeniden çeker. */
    suspend fun refreshReports()

    /** Bildirimi kapatır ("Yok say" veya hata giderildi). İçerik kaldırılınca o içeriğin bildirimleri kendiliğinden kapanır. */
    suspend fun resolveReport(id: String)
}
