package com.innovify.skillswap.iam.presentation

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavHostController
import com.innovify.skillswap.R
import com.innovify.skillswap.iam.domain.SignUpProblem
import com.innovify.skillswap.iam.domain.SignUpValidator
import com.innovify.skillswap.iam.application.SessionViewModel
import com.innovify.skillswap.shared.application.Texts
import com.innovify.skillswap.shared.application.texts
import com.innovify.skillswap.shared.presentation.theme.SkillBlueDark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.innovify.skillswap.shared.presentation.components.ScreenTopBar
import com.innovify.skillswap.shared.presentation.components.OfflineBanner

// Terms and Conditions and Privacy Policy published on the SkillSwap landing page (GitHub Pages).
const val TERMS_URL = "https://aplicaciones-dispositivos-moviles.github.io/SkillSwap-LandingPage/sites/terms.html"
const val PRIVACY_URL = "https://aplicaciones-dispositivos-moviles.github.io/SkillSwap-LandingPage/archivos/PoliticaPrivacidad.pdf"

/** Message of a sign-up problem in the phone's language. */
fun signUpProblemMessage(texts: Texts, problem: SignUpProblem): String = when (problem) {
    SignUpProblem.BlankUsername -> texts.get(R.string.register_error_blank_username)
    SignUpProblem.UsernameWithSpaces -> texts.get(R.string.register_error_username_spaces)
    SignUpProblem.NonInstitutionalEmail -> texts.get(R.string.register_error_institutional_email)
    SignUpProblem.ShortPassword -> texts.get(R.string.register_error_short_password, SignUpValidator.MIN_PASSWORD)
    SignUpProblem.PasswordMismatch -> texts.get(R.string.register_error_password_mismatch)
    SignUpProblem.TermsNotAccepted -> texts.get(R.string.register_error_terms)
}

// WF-01 · Registro de nuevo usuario (correo institucional .edu.pe)
@Composable
fun Register(viewModel: SessionViewModel, context: Context, nav: NavHostController) {

    var username by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var termsAccepted by rememberSaveable { mutableStateOf(false) }
    var showPassword by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 40.dp, bottom = 32.dp, start = 16.dp, end = 24.dp)
    ) {
        ScreenTopBar(title = stringResource(R.string.register_title), onBack = { nav.popBackStack() })
        OfflineBanner(viewModel.connectivity, viewModel.showingCache)

        Text(
            text = stringResource(R.string.register_headline),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(start = 8.dp, top = 8.dp)
        )
        Text(
            text = stringResource(R.string.register_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp, top = 4.dp, bottom = 24.dp)
        )

        Text(
            text = stringResource(R.string.iam_username),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(start = 8.dp, bottom = 8.dp)
        )
        OutlinedTextField(
            value = username,
            singleLine = true,
            enabled = !loading,
            leadingIcon = { Icon(imageVector = Icons.Filled.Person, contentDescription = null) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp),
            onValueChange = { username = it }
        )

        Text(
            text = stringResource(R.string.register_email),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(start = 8.dp, top = 20.dp, bottom = 8.dp)
        )
        OutlinedTextField(
            value = email,
            singleLine = true,
            enabled = !loading,
            placeholder = { Text(text = stringResource(R.string.register_email_placeholder)) },
            leadingIcon = { Icon(imageVector = Icons.Filled.Email, contentDescription = null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp),
            onValueChange = { email = it }
        )

        Text(
            text = stringResource(R.string.iam_password),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(start = 8.dp, top = 20.dp, bottom = 8.dp)
        )
        OutlinedTextField(
            value = password,
            singleLine = true,
            enabled = !loading,
            supportingText = { Text(text = stringResource(R.string.register_password_hint, SignUpValidator.MIN_PASSWORD)) },
            leadingIcon = { Icon(imageVector = Icons.Filled.Lock, contentDescription = null) },
            trailingIcon = {
                TextButton(onClick = { showPassword = !showPassword }) {
                    Text(text = stringResource(if (showPassword) R.string.iam_hide_password else R.string.iam_show_password))
                }
            },
            visualTransformation = if (showPassword) VisualTransformation.None
            else PasswordVisualTransformation(),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp),
            onValueChange = { password = it }
        )

        Text(
            text = stringResource(R.string.register_confirm_password),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(start = 8.dp, top = 12.dp, bottom = 8.dp)
        )
        OutlinedTextField(
            value = confirm,
            singleLine = true,
            enabled = !loading,
            leadingIcon = { Icon(imageVector = Icons.Filled.Lock, contentDescription = null) },
            visualTransformation = if (showPassword) VisualTransformation.None
            else PasswordVisualTransformation(),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp),
            onValueChange = { confirm = it }
        )

        TermsConsent(
            accepted = termsAccepted,
            enabled = !loading,
            onAcceptedChange = { termsAccepted = it },
            modifier = Modifier.padding(top = 20.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))
        Button(
            // The account cannot be created until the Student accepts the terms
            enabled = !loading && termsAccepted,
            onClick = {
                val problem = SignUpValidator.validate(username, email, password, confirm, termsAccepted)
                if (problem != null) {
                    Toast.makeText(context, signUpProblemMessage(context.texts(), problem), Toast.LENGTH_LONG).show()
                } else {
                    loading = true
                    // La red va en hilo IO (como en la plantilla del profe)
                    viewModel.viewModelScope.launch(Dispatchers.IO) {
                        val ok = viewModel.signUp(username.trim(), email.trim().lowercase(), password)
                        withContext(Dispatchers.Main) {
                            loading = false
                            if (ok) {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.register_success),
                                    Toast.LENGTH_LONG
                                ).show()
                                nav.popBackStack() // vuelve al Login, que muestra el usuario ya escrito
                            } else {
                                Toast.makeText(context, viewModel.errorMessage, Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp)
                .height(52.dp)
        ) {
            Text(
                text = stringResource(if (loading) R.string.register_creating else R.string.register_title),
                style = MaterialTheme.typography.labelLarge
            )
        }
        if (!termsAccepted) {
            Text(
                text = stringResource(R.string.register_terms_required),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp, top = 8.dp)
            )
        }
        if (loading) {
            Text(
                text = stringResource(R.string.common_server_waking_up),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp, top = 12.dp)
            )
        }
    }

}

/**
 * Mandatory consent: a checkbox and a sentence whose "Terms and Conditions" and "Privacy Policy" open the
 * documents of the landing page in the browser. TalkBack reads the checkbox with the whole sentence.
 */
@Composable
private fun TermsConsent(
    accepted: Boolean,
    enabled: Boolean,
    onAcceptedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val terms = stringResource(R.string.register_terms_link)
    val privacy = stringResource(R.string.register_privacy_link)
    val sentence = stringResource(R.string.register_terms_accept, terms, privacy)
    val checkboxLabel = stringResource(R.string.register_terms_checkbox)
    val state = stringResource(if (accepted) R.string.register_terms_state_accepted else R.string.register_terms_state_pending)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth()) {
        Checkbox(
            checked = accepted,
            enabled = enabled,
            onCheckedChange = onAcceptedChange,
            modifier = Modifier.semantics {
                contentDescription = checkboxLabel
                stateDescription = state
            }
        )
        Text(
            text = consentText(sentence, terms to TERMS_URL, privacy to PRIVACY_URL),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
    }
}

// The sentence with each document name turned into a link (works in both languages because the names are
// placed with the same resources).
private fun consentText(sentence: String, vararg links: Pair<String, String>): AnnotatedString = buildAnnotatedString {
    append(sentence)
    val style = TextLinkStyles(
        style = SpanStyle(color = SkillBlueDark, fontWeight = FontWeight.SemiBold, textDecoration = TextDecoration.Underline)
    )
    links.forEach { (label, url) ->
        val start = sentence.indexOf(label)
        if (start >= 0) addLink(LinkAnnotation.Url(url, style), start, start + label.length)
    }
}
