package com.app.tixelise.feature.license

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.app.tixelise.ui.components.TixeliseLogo

private val BrandGreen = Color(0xFF00A878)
private val BorderGreen = Color(0xFF008F6B)
private val FieldColor = Color(0xFFF0F3F6)
private val PlaceholderColor = Color(0xFF62666A)
private val SecondaryTextColor = Color(0xFF45484B)
private val ErrorRed = Color(0xFFD32F2F)

@Composable
fun LicenseActivationScreen(
    modifier: Modifier = Modifier,
    onActivated: () -> Unit = {}
) {
    val viewModel: LicenseViewModel = viewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.activated) {
        if (state.activated != null) onActivated()
    }

    LicenseContent(
        state = state,
        modifier = modifier,
        onKeyChange = viewModel::onKeyChange,
        onSubmit = viewModel::submit
    )
}

@Composable
private fun LicenseContent(
    state: LicenseUiState,
    modifier: Modifier = Modifier,
    onKeyChange: (String) -> Unit = {},
    onSubmit: () -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .border(1.dp, BorderGreen)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(top = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TixeliseLogo()
            Spacer(modifier = Modifier.height(30.dp))

            Text(
                text = "License Activation",
                color = Color(0xFF171A19),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Enter the license key provided with your Tixelise purchase.",
                color = SecondaryTextColor,
                fontSize = 10.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(22.dp))

            BasicTextField(
                // Selection is forced to the end: the ViewModel inserts the dashes,
                // and without this the caret would jump behind the new separator.
                value = TextFieldValue(state.key, TextRange(state.key.length)),
                onValueChange = { onKeyChange(it.text) },
                singleLine = true,
                enabled = !state.loading,
                textStyle = TextStyle(
                    color = Color(0xFF171A19),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                ),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Done
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(FieldColor)
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (state.key.isEmpty()) {
                            Text(
                                text = "XXXX-XXXX-XXXX-XXXX",
                                color = PlaceholderColor,
                                fontSize = 15.sp
                            )
                        }
                        innerTextField()
                    }
                }
            )

            if (state.error.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = state.error,
                    modifier = Modifier.fillMaxWidth(),
                    color = ErrorRed,
                    fontSize = 10.sp
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = onSubmit,
            enabled = state.canSubmit,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 44.dp)
                .height(49.dp),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = BrandGreen,
                contentColor = Color.White,
                disabledContainerColor = Color(0xFFCBD5CF),
                disabledContentColor = Color.White
            )
        ) {
            if (state.loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            } else {
                Text(text = "Activate", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 318, heightDp = 700)
@Composable
private fun LicenseContentPreview() {
    LicenseContent(state = LicenseUiState(key = "V6S5-1E9L-33H1-BHC6"))
}
