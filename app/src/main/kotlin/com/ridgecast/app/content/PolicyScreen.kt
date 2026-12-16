package com.ridgecast.app.content

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ridgecast.app.R

/** The full text of a policy. */
@Composable
fun PolicyScreen(policy: Policy, onLink: (String) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val text = remember(policy) { readPolicy(context, policy) }
    BackHandler(onBack = onBack)
    Scaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            IconButton(onClick = onBack, modifier = Modifier.padding(4.dp)) {
                Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back))
            }
            MarkdownView(
                text,
                onLink,
                Modifier.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 32.dp),
            )
        }
    }
}
