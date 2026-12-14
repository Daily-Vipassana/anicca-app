package com.dalmia.vipassana.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import com.dalmia.vipassana.R

/** Temporary first screen until slice 1 (skeleton) replaces it. */
@Composable
fun PlaceholderScreen(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize().background(Color(0xFFF2F1EE)),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = stringResource(R.string.placeholder_title), color = Color(0xFF21211F), fontSize = 28.sp)
    }
}

@Preview
@Composable
private fun PlaceholderScreenPreview() {
    PlaceholderScreen()
}
