package com.example.ui.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.widget.Toast
import androidx.core.net.toUri
import com.example.domain.SpindleSpec

object ExternalActions {

    fun openDeveloperFacebook(context: Context) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, SpindleSpec.DEVELOPER_FACEBOOK_URL.toUri()).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            Toast.makeText(
                context,
                "Unable to open link. Visit: ${SpindleSpec.DEVELOPER_FACEBOOK_URL}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun Context.findActivity(): Activity? {
        var ctx: Context? = this
        while (ctx is ContextWrapper) {
            if (ctx is Activity) return ctx
            ctx = ctx.baseContext
        }
        return null
    }

    fun setLandscapePreferred(activity: Activity?, enabled: Boolean) {
        activity?.requestedOrientation = if (enabled) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }
}
