// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.utils

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.provider.UserDictionary
import helium314.keyboard.keyboard.KeyboardSwitcher
import helium314.keyboard.latin.R
import java.util.Locale

/** Adds the word to the device personal dictionary (same call and weight as the automatic adding) and shows a toast. */
fun addWordToPersonalDictionary(context: Context, word: String, locale: Locale) {
    val appContext = context.applicationContext
    ExecutorUtils.getBackgroundExecutor(ExecutorUtils.KEYBOARD).execute {
        // addWord can throw IllegalArgumentException: Unknown URL content://user_dictionary/words on some devices
        val added = runCatching { UserDictionary.Words.addWord(appContext, word, 250, null, locale) }
            .onFailure { Log.w("PersonalDictionary", "could not add $word", it) }
            .isSuccess
        val text = if (added) appContext.getString(R.string.word_added_to_personal_dictionary, word)
            else appContext.getString(R.string.word_not_added_to_personal_dictionary, word)
        Handler(Looper.getMainLooper()).post { KeyboardSwitcher.getInstance().showToast(text, true) }
    }
}
