package com.trozovka.pocketvdr.core.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.net.URLEncoder

/**
 * Where "Check for updates" and "Suggest an improvement" lead. The app itself never goes on the
 * internet for this: it only asks the phone to open a page in another app (Google Play, the
 * browser, the mail app).
 */
object AppPages {
    /** The public GitHub repository with the direct-download files. */
    const val GITHUB_REPO = "pocketvdr"
    const val SUGGESTION_ADDRESS = "hello@captainmunar.com"

    /** The Google Play build is the one whose package name ends in ".play". */
    fun isPlayBuild(packageName: String): Boolean = packageName.endsWith(".play")

    /** The pages to try, in order. The first one the phone can open is used. */
    fun updatePages(packageName: String): List<String> =
        if (isPlayBuild(packageName)) {
            listOf(
                "market://details?id=$packageName",
                "https://play.google.com/store/apps/details?id=$packageName",
            )
        } else {
            listOf("https://github.com/Trozovka/$GITHUB_REPO/releases/latest")
        }

    fun suggestionSubject(appName: String, version: String): String = "$appName v$version: suggestion"

    fun suggestionMail(appName: String, version: String): String =
        "mailto:$SUGGESTION_ADDRESS?subject=" +
            URLEncoder.encode(suggestionSubject(appName, version), "UTF-8").replace("+", "%20")
}

/** Opens the first address that some app on the phone accepts. False when none does. */
private fun openOutside(context: Context, action: String, addresses: List<String>): Boolean =
    addresses.any { address ->
        runCatching {
            context.startActivity(Intent(action, Uri.parse(address)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.isSuccess
    }

/** A full-width Settings row that looks and acts like a button: easy to tap. */
@Composable
fun SettingsRowButton(text: String, onClick: () -> Unit) {
    androidx.compose.material3.Button(
        onClick = onClick,
        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = QuietButton, contentColor = androidx.compose.ui.graphics.Color.White),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(vertical = 4.dp),
    ) {
        Text(text, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
    }
}

/** The two Settings rows between "How to use" and "About". */
@Composable
fun UpdateAndSuggestRows(appName: String, version: String) {
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxWidth()) {
        SettingsRowButton("Check for updates") {
            if (openOutside(context, Intent.ACTION_VIEW, AppPages.updatePages(context.packageName))) {
                Toast.makeText(context, "Opening the app page", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "No browser found", Toast.LENGTH_SHORT).show()
            }
        }
        Text(
            "You have v$version",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
        )
        SettingsRowButton("Suggest an improvement") {
            if (!openOutside(context, Intent.ACTION_SENDTO, listOf(AppPages.suggestionMail(appName, version)))) {
                Toast.makeText(context, "No mail app found", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
