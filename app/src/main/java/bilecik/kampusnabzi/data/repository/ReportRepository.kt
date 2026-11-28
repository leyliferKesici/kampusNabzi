package bilecik.kampusnabzi.data.repository

import bilecik.kampusnabzi.data.model.ReportDraft

/** Kullanıcının içerik ya da uygulama hatası bildirmesi. Bildirimleri yönetici [AdminRepository] üzerinden görür. */
interface ReportRepository {

    /**
     * Bildirimi gönderir. Aynı içeriği ikinci kez bildirmek veya kendi içeriğini bildirmek
     * reddedilir; hata mesajı kullanıcıya gösterilebilir.
     */
    suspend fun submit(draft: ReportDraft)
}
