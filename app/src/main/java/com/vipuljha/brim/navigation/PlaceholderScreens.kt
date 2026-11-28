package com.vipuljha.brim.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.vipuljha.brim.R
import com.vipuljha.brim.designsystem.theme.BrimTheme

@Composable
internal fun PlaceholderScreen(
    @StringRes title: Int,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit = {}
) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(title),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() }
        )
        content()
    }
}

@Composable
internal fun OnboardingPlaceholder(onGetStarted: () -> Unit) {
    PlaceholderScreen(R.string.onboarding_title) {
        Button(onClick = onGetStarted) {
            Text(stringResource(R.string.onboarding_get_started))
        }
    }
}

@PreviewLightDark
@Composable
private fun OnboardingPlaceholderPreview() {
    BrimTheme {
        Surface {
            OnboardingPlaceholder(onGetStarted = {})
        }
    }
}
