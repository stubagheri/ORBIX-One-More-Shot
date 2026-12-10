package com.example.ui.components

import android.content.Context
import android.content.Intent
import com.example.R

object OrbixShareHelper {
    fun shareScore(
        context: Context,
        levelReached: Int,
        score: Int,
        isDaily: Boolean
    ) {
        val shareText = if (isDaily) {
            context.getString(R.string.share_text_daily)
        } else {
            context.getString(R.string.share_text_level, levelReached, score)
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        val chooser = Intent.createChooser(
            intent,
            context.getString(R.string.share_chooser_title)
        )
        context.startActivity(chooser)
    }
}
