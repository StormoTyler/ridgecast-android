package com.ridgecast.app.request.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.ridgecast.app.R
import com.ridgecast.app.content.MarkdownView
import com.ridgecast.app.request.FormField
import com.ridgecast.app.request.RequestEntry
import com.ridgecast.app.request.withFocus
import com.ridgecast.app.send.DEFAULT_PHONE_NUMBER
import com.ridgecast.core.phone.PhoneNumberText
import com.ridgecast.core.phone.parsePhoneNumber

/** The number to send to, with a button that brings the default back once it has been changed. */
@Composable
fun DestinationSection(
    entry: RequestEntry,
    problem: PhoneNumberText?,
    update: (RequestEntry.() -> RequestEntry) -> Unit,
    choose: (RequestEntry.() -> RequestEntry) -> Unit,
) {
    FormTextField(
        label = stringResource(R.string.phone_number),
        value = entry.phoneNumber,
        onChange = { update { copy(phoneNumber = it) } },
        onFocus = { update { withFocus(FormField.PHONE_NUMBER, it) } },
        problem = problem?.let { phoneProblemText(it) },
        hint = stringResource(R.string.phone_number_hint),
        keyboardType = KeyboardType.Phone,
        modifier = Modifier.fillMaxWidth(),
        trailingIcon = if (entry.phoneNumber == DEFAULT_PHONE_NUMBER) null else {
            {
                TextButton(onClick = { choose { copy(phoneNumber = DEFAULT_PHONE_NUMBER) } }) {
                    Text(stringResource(R.string.phone_number_reset))
                }
            }
        },
    )
}

/**
 * What the user agrees to by sending the message.
 *
 * Those terms are only for the RidgeCast server, not for another one the user has chosen.
 */
@Composable
fun SmsTerms(phoneNumber: String, onLink: (String) -> Unit) {
    val isRidgeCast = parsePhoneNumber(phoneNumber) == parsePhoneNumber(DEFAULT_PHONE_NUMBER)
    MarkdownView(stringResource(if (isRidgeCast) R.string.sms_terms else R.string.sms_terms_other_server), onLink)
}
