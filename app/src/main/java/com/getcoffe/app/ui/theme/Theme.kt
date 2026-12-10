package com.getcoffe.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val GetcoffeLightColors = lightColorScheme(
    primary = Espresso,
    onPrimary = Cream,
    secondary = Taupe,
    onSecondary = Cream,
    background = Cream,
    onBackground = Espresso,
    surface = WhiteCream,
    onSurface = Espresso,
    outline = Taupe
)

private val GetcoffeDarkColors = darkColorScheme(
    primary = Cream,
    onPrimary = Espresso,
    secondary = SoftTaupe,
    onSecondary = DarkEspresso,
    background = DarkEspresso,
    onBackground = Cream,
    surface = Espresso,
    onSurface = Cream,
    outline = Taupe
)

@Composable
fun GetcoffeTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) GetcoffeDarkColors else GetcoffeLightColors,
        typography = GetcoffeTypography,
        content = content
    )
}
