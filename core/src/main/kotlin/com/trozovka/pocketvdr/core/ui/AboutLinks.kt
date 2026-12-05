package com.trozovka.pocketvdr.core.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp

/**
 * One line of the About text that can be tapped: "Website: captainmunar.com" opens the browser,
 * "Email: hello@captainmunar.com" opens the mail app. If the phone has no app for it, nothing happens.
 */
@Composable
fun AboutLink(label: String, shown: String, uri: String, style: TextStyle = LocalTextStyle.current) {
    val context = LocalContext.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("$label ", style = style)
        Text(
            shown,
            style = style,
            color = MaterialTheme.colorScheme.primary,
            textDecoration = TextDecoration.Underline,
            modifier = Modifier
                .clickable {
                    val action = if (uri.startsWith("mailto:")) Intent.ACTION_SENDTO else Intent.ACTION_VIEW
                    runCatching {
                        context.startActivity(Intent(action, Uri.parse(uri)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }
                .padding(vertical = 6.dp),
        )
    }
}

@Composable
fun AboutWebsiteAndEmail(style: TextStyle = LocalTextStyle.current) {
    AboutLink("Website:", "captainmunar.com", "https://captainmunar.com", style)
    AboutLink("Email:", "hello@captainmunar.com", "mailto:hello@captainmunar.com", style)
}
