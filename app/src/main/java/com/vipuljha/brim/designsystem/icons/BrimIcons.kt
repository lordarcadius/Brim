package com.vipuljha.brim.designsystem.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** Line icons on a 24 dp grid with round caps (DESIGN.md §6). Paths come from the design canvas. */
object BrimIcons {
    val Home = line("home", "M3 10.5 12 3l9 7.5", "M5 9.5V20h5v-6h4v6h5V9.5")
    val Dashboard = line("dashboard", "M5 20V11", "M12 20V5", "M19 20v-6")
    val History = line("history", "M3.5 12a8.5 8.5 0 1 0 2.6-6.1", "M3.5 4.5v4h4", "M12 8v4.5l3 1.8")
    val Settings = line(
        "settings",
        "M4 7h9",
        "M17 7h3",
        "M17 7a2 2 0 1 1-4 0a2 2 0 1 1 4 0",
        "M4 17h3",
        "M11 17h9",
        "M11 17a2 2 0 1 1-4 0a2 2 0 1 1 4 0"
    )
    val Plus = line("plus", "M12 5v14M5 12h14", width = 2.2f)
    val Minus = line("minus", "M5 12h14", width = 2.2f)
    val Close = line("close", "M6 6l12 12M18 6 6 18", width = 2.2f)
    val Back = line("back", "M15 5l-7 7 7 7")
    val Forward = line("forward", "M9 5l7 7-7 7")
    val Chevron = line("chevron", "M9 6l6 6-6 6")
    val Check = line("check", "M5 12.5 10 17l9-10", width = 2.4f)
    val Clock = line("clock", "M21 12a9 9 0 1 1-18 0a9 9 0 1 1 18 0", "M12 7v5l3 2")
    val Bell = line("bell", "M6 16V11a6 6 0 1 1 12 0v5l1.5 2h-15z", "M10 20.5a2 2 0 0 0 4 0")
    val Warning = line("warning", "M12 3.5 2.5 20h19z", "M12 10v4.5", "M12 17.5h.01")
    val Info = line("info", "M21 12a9 9 0 1 1-18 0a9 9 0 1 1 18 0", "M12 11v5", "M12 7.5h.01")
    val Trash = line("trash", "M4 7h16", "M9 7V4.5h6V7", "M6.5 7l1 13h9l1-13")
    val Keyboard = line(
        "keyboard",
        "M6 6h12a3 3 0 0 1 3 3v6a3 3 0 0 1-3 3H6a3 3 0 0 1-3-3V9a3 3 0 0 1 3-3z",
        "M7 10h.01M11 10h.01M15 10h.01M8 14h8"
    )
    val Battery = line("battery", "M4 8h13a1 1 0 0 1 1 1v6a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1V9a1 1 0 0 1 1-1z", "M21 11v2")
    val Shield = line("shield", "M12 3l7 3v5c0 4.5-3 8-7 10-4-2-7-5.5-7-10V6z")
    val Lock =
        line(
            "lock",
            "M7 11h10a1 1 0 0 1 1 1v7a1 1 0 0 1-1 1H7a1 1 0 0 1-1-1v-7a1 1 0 0 1 1-1z",
            "M8.5 11V8a3.5 3.5 0 0 1 7 0v3"
        )
    val Moon = line("moon", "M20 13.5A8 8 0 1 1 10.5 4a6.5 6.5 0 0 0 9.5 9.5z")
    val Download = line("download", "M12 4v11", "M7 10l5 5 5-5", "M5 20h14")
    val Upload = line("upload", "M12 20V9", "M7 14l5-5 5 5", "M5 4h14")
    val Vibrate =
        line("vibrate", "M8 4h8a1 1 0 0 1 1 1v14a1 1 0 0 1-1 1H8a1 1 0 0 1-1-1V5a1 1 0 0 1 1-1z", "M3 9v6", "M21 9v6")
    val Sound = line("sound", "M4 9v6h4l5 4V5L8 9z", "M16.5 8.5a5 5 0 0 1 0 7")
    val Calendar = line(
        "calendar",
        "M5 5h14a1 1 0 0 1 1 1v13a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V6a1 1 0 0 1 1-1z",
        "M4 10h16",
        "M8 3v4",
        "M16 3v4"
    )
    val Undo = line("undo", "M8 7l-4 4 4 4", "M4 11h10a6 6 0 0 1 6 6v1")
    val Glass = line("glass", "M5 4h14l-1.6 15a2 2 0 0 1-2 1.8H8.6a2 2 0 0 1-2-1.8z", "M6 9h12")
    val FullScreen =
        line("full-screen", "M8 3h8a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z", "M10 18h4")

    val Drop = filled("drop", "M12 3.5c3.5 4.2 6 7.4 6 10.5a6 6 0 0 1-12 0c0-3.1 2.5-6.3 6-10.5z")
    val Pause =
        filled(
            "pause",
            "M7.5 5h2a1.5 1.5 0 0 1 1.5 1.5v11a1.5 1.5 0 0 1-1.5 1.5h-2A1.5 1.5 0 0 1 6 17.5v-11A1.5 1.5 0 0 1 7.5 5zM14.5 5h2A1.5 1.5 0 0 1 18 6.5v11a1.5 1.5 0 0 1-1.5 1.5h-2a1.5 1.5 0 0 1-1.5-1.5v-11A1.5 1.5 0 0 1 14.5 5z"
        )
    val Play = filled("play", "M8 5.5v13l10-6.5z")

    private fun builder(name: String) = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    )

    private fun line(name: String, vararg paths: String, width: Float = 2f): ImageVector = builder(name).apply {
        paths.forEach { d ->
            addPath(
                pathData = PathParser().parsePathString(d).toNodes(),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = width,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            )
        }
    }.build()

    private fun filled(name: String, d: String): ImageVector = builder(name).apply {
        addPath(pathData = PathParser().parsePathString(d).toNodes(), fill = SolidColor(Color.Black))
    }.build()
}
