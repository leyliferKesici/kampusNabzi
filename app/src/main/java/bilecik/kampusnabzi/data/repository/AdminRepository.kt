package bilecik.kampusnabzi.data.repository

import kotlinx.coroutines.flow.StateFlow

/**
 * Yönetici (moderasyon) işlemleri: uygulamadan eklenen kulüp ve etkinlikleri onaylamak,
 * uygunsuz içeriği kaldırmak.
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
}
