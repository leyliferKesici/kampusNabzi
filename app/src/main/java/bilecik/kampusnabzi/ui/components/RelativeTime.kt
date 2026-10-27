package bilecik.kampusnabzi.ui.components

import android.text.format.DateUtils
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/** "3 saat önce", "2 gün önce" gibi cihaz diline uygun göreli zaman metni. */
@Composable
fun rememberRelativeTime(timeMillis: Long): String = remember(timeMillis) {
    DateUtils.getRelativeTimeSpanString(
        timeMillis,
        System.currentTimeMillis(),
        DateUtils.MINUTE_IN_MILLIS,
    ).toString()
}
