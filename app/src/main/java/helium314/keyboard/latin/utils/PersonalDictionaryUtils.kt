// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.utils

import android.content.ContentValues
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.provider.UserDictionary
import helium314.keyboard.keyboard.KeyboardSwitcher
import helium314.keyboard.latin.R
import java.util.Locale

/** Adds the word to the device personal dictionary in the background and shows whether it was saved. */
fun addWordToPersonalDictionary(context: Context, word: String, locale: Locale) {
    val appContext = context.applicationContext
    ExecutorUtils.getBackgroundExecutor(ExecutorUtils.KEYBOARD).execute {
        val saved = insertIntoPersonalDictionary(appContext, word, locale)
        val text = if (saved) appContext.getString(R.string.word_added_to_personal_dictionary, word)
            else appContext.getString(R.string.word_not_added_to_personal_dictionary, word)
        Handler(Looper.getMainLooper()).post { KeyboardSwitcher.getInstance().showToast(text, true) }
    }
}

/**
 * Same values as [UserDictionary.Words.addWord], which discards the result: the provider returns null
 * when it refuses the caller (only enabled IMEs and spell checkers may write) and throws if the insert fails.
 * The locale must be one that [helium314.keyboard.latin.dictionary.UserBinaryDictionary] queries
 * ("zz" is read as "all languages", i.e. null).
 */
private fun insertIntoPersonalDictionary(context: Context, word: String, locale: Locale): Boolean {
    val localeString = locale.toString().takeIf { it != SubtypeLocaleUtils.NO_LANGUAGE }
    val values = ContentValues(5).apply {
        put(UserDictionary.Words.WORD, word)
        put(UserDictionary.Words.FREQUENCY, 250)
        put(UserDictionary.Words.LOCALE, localeString)
        put(UserDictionary.Words.APP_ID, 0)
        putNull(UserDictionary.Words.SHORTCUT)
    }
    return runCatching { context.contentResolver.insert(UserDictionary.Words.CONTENT_URI, values) }
        .onFailure { Log.w("PersonalDictionary", "could not add $word", it) }
        .getOrNull() != null
}
