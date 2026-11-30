package com.app.tixelise.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.app.tixelise.R

/**
 * The Tixelise lockup used by every screen header. Drawn from the brand PNG
 * (2000x732) at a fixed height so the wordmark keeps its proportions.
 */
@Composable
fun TixeliseLogo(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.tixelise_logo),
        contentDescription = "Tixelise",
        modifier = modifier.height(44.dp),
        contentScale = ContentScale.Fit
    )
}
