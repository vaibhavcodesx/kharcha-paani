package com.vaibhav.kharchapaani.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.vaibhav.kharchapaani.R
import com.vaibhav.kharchapaani.domain.UpiReturn
import com.vaibhav.kharchapaani.ui.theme.CharcoalSurface
import com.vaibhav.kharchapaani.ui.theme.KpShapes
import com.vaibhav.kharchapaani.ui.theme.OffWhiteText

/** Asked on the way back from a UPI app. */
@Composable
fun UpiReturnDialog(amount: String, onAnswer: (UpiReturn.Answer) -> Unit) {
    @Composable
    fun choice(answer: UpiReturn.Answer, label: Int) {
        TextButton(onClick = { onAnswer(answer) }, modifier = Modifier.testTag("upi_return_${answer.name.lowercase()}")) {
            Text(stringResource(label), style = MaterialTheme.typography.labelLarge, color = OffWhiteText)
        }
    }
    AlertDialog(
        onDismissRequest = { onAnswer(UpiReturn.Answer.No) },
        containerColor = CharcoalSurface,
        shape = KpShapes.large,
        title = { Text(stringResource(R.string.upi_return_title), style = MaterialTheme.typography.headlineMedium) },
        text = { Text(stringResource(R.string.upi_return_body, amount), style = MaterialTheme.typography.bodyMedium) },
        confirmButton = { choice(UpiReturn.Answer.Yes, R.string.upi_return_yes) },
        dismissButton = {
            Row {
                choice(UpiReturn.Answer.Later, R.string.upi_return_later)
                choice(UpiReturn.Answer.No, R.string.upi_return_no)
            }
        },
        titleContentColor = OffWhiteText,
    )
}
