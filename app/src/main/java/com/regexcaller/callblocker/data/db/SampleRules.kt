package com.regexcaller.callblocker.data.db

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.regexcaller.callblocker.data.model.BlockAction

/**
 * Example rules inserted once, when the database is first created, so new users can see what
 * a rule looks like. All are disabled: nothing is blocked until the user turns one on.
 */
object SampleRules {

    val rules: List<BlockRule> = listOf(
        BlockRule(
            label = "Sample: telemarketing numbers",
            pattern = "140*",
            action = BlockAction.BLOCK,
            isEnabled = false
        ),
        BlockRule(
            label = "Sample: silence numbers ending in 0000",
            pattern = "0000$",
            isRegex = true,
            action = BlockAction.SILENCE,
            isEnabled = false
        ),
        BlockRule(
            label = "Sample: always allow toll-free numbers",
            pattern = "1800*",
            action = BlockAction.ALLOW,
            isEnabled = false
        )
    )

    fun insertInto(db: SupportSQLiteDatabase, now: Long = System.currentTimeMillis()) {
        // Newest first in the list, so give the first sample the latest timestamp.
        rules.forEachIndexed { index, rule ->
            val createdAt = now - index
            val values = ContentValues().apply {
                put("label", rule.label)
                put("pattern", rule.pattern)
                put("isRegex", if (rule.isRegex) 1 else 0)
                put("action", rule.action)
                put("isEnabled", 0)
                put("matchCount", 0)
                put("createdAt", createdAt)
                put("updatedAt", createdAt)
            }
            db.insert("block_rules", SQLiteDatabase.CONFLICT_IGNORE, values)
        }
    }
}
