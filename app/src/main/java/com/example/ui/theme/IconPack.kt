package com.example.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.sharp.ArrowBack
import androidx.compose.material.icons.automirrored.sharp.Redo
import androidx.compose.material.icons.automirrored.sharp.ShowChart
import androidx.compose.material.icons.automirrored.sharp.Undo
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CandlestickChart
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.FastRewind
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewColumn
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraEnhance
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HistoryToggleOff
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.sharp.AutoGraph
import androidx.compose.material.icons.sharp.Bookmarks
import androidx.compose.material.icons.sharp.CalendarMonth
import androidx.compose.material.icons.sharp.CameraAlt
import androidx.compose.material.icons.sharp.CandlestickChart
import androidx.compose.material.icons.sharp.Close
import androidx.compose.material.icons.sharp.Code
import androidx.compose.material.icons.sharp.Draw
import androidx.compose.material.icons.sharp.FastRewind
import androidx.compose.material.icons.sharp.Fullscreen
import androidx.compose.material.icons.sharp.FullscreenExit
import androidx.compose.material.icons.sharp.GridView
import androidx.compose.material.icons.sharp.History
import androidx.compose.material.icons.sharp.Hub
import androidx.compose.material.icons.sharp.MoreHoriz
import androidx.compose.material.icons.sharp.Notifications
import androidx.compose.material.icons.sharp.Palette
import androidx.compose.material.icons.sharp.Save
import androidx.compose.material.icons.sharp.Search
import androidx.compose.material.icons.sharp.Share
import androidx.compose.material.icons.sharp.Straighten
import androidx.compose.material.icons.sharp.Terminal
import androidx.compose.material.icons.sharp.Tune
import androidx.compose.material.icons.sharp.ViewColumn
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.sharp.FormatListBulleted
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.sharp.DarkMode
import androidx.compose.material.icons.sharp.Explore
import androidx.compose.material.icons.sharp.LightMode
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class IconPackStyle(
    val id: String,
    val labelEs: String,
    val labelEn: String,
    val subtitleEs: String,
    val subtitleEn: String,
    val cornerRadius: Dp,
    val softTint: Color? = null
) {
    MATERIAL_EXPRESSIVE(
        id = "MATERIAL_EXPRESSIVE",
        labelEs = "Material Expressive",
        labelEn = "Material Expressive",
        subtitleEs = "Redondeado moderno",
        subtitleEn = "Modern rounded",
        cornerRadius = 12.dp
    ),
    IOS_STYLE(
        id = "IOS_STYLE",
        labelEs = "iOS Style",
        labelEn = "iOS Style",
        subtitleEs = "Trazo fino SF Symbols",
        subtitleEn = "Thin SF Symbols stroke",
        cornerRadius = 15.dp
    ),
    HYPER_OS(
        id = "HYPER_OS",
        labelEs = "HyperOS / Xiaomi",
        labelEn = "HyperOS / Xiaomi",
        subtitleEs = "Geométrico suave",
        subtitleEn = "Soft squircle geometry",
        cornerRadius = 9.dp
    ),
    SOFT_CHIC(
        id = "SOFT_CHIC",
        labelEs = "Soft Pastel / Chic",
        labelEn = "Soft Pastel / Chic",
        subtitleEs = "Trazos delicados y estilizados",
        subtitleEn = "Delicate pastel & chic details",
        cornerRadius = 18.dp,
        softTint = Color(0xFFF5A7D1)
    );

    companion object {
        fun fromId(id: String?): IconPackStyle =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: MATERIAL_EXPRESSIVE
    }
}

data class AppIconPack(
    val style: IconPackStyle,
    val navWatchlistSelected: ImageVector,
    val navWatchlistUnselected: ImageVector,
    val navChartSelected: ImageVector,
    val navChartUnselected: ImageVector,
    val navMenuSelected: ImageVector,
    val navMenuUnselected: ImageVector,
    val drawTool: ImageVector,
    val indicators: ImageVector,
    val moreTools: ImageVector,
    val undo: ImageVector,
    val redo: ImageVector,
    val save: ImageVector,
    val fullscreenEnter: ImageVector,
    val fullscreenExit: ImageVector,
    val snapshot: ImageVector,
    val alerts: ImageVector,
    val ruler: ImageVector,
    val replay: ImageVector,
    val goToDate: ImageVector,
    val terminalLog: ImageVector,
    val pineCode: ImageVector,
    val brokersHub: ImageVector,
    val multiChart: ImageVector,
    val lineChart: ImageVector,
    val candleChart: ImageVector,
    val search: ImageVector,
    val back: ImageVector,
    val close: ImageVector,
    val palette: ImageVector,
    val typography: ImageVector,
    val autosave: ImageVector,
    val aiSparkle: ImageVector,
    val tune: ImageVector,
    val prevArrow: ImageVector,
    val nextArrow: ImageVector,
    val navExploreSelected: ImageVector,
    val navExploreUnselected: ImageVector,
    val lightMode: ImageVector,
    val darkMode: ImageVector
) {
    companion object {
        fun fromStyle(style: IconPackStyle): AppIconPack = when (style) {
            IconPackStyle.MATERIAL_EXPRESSIVE -> AppIconPack(
                style = style,
                navWatchlistSelected = Icons.Rounded.Bookmarks,
                navWatchlistUnselected = Icons.Outlined.Bookmarks,
                navChartSelected = Icons.Rounded.CandlestickChart,
                navChartUnselected = Icons.Outlined.CandlestickChart,
                navMenuSelected = Icons.Rounded.Widgets,
                navMenuUnselected = Icons.Outlined.Widgets,
                drawTool = Icons.Rounded.Draw,
                indicators = Icons.Rounded.AutoGraph,
                moreTools = Icons.Rounded.MoreHoriz,
                undo = Icons.AutoMirrored.Rounded.Undo,
                redo = Icons.AutoMirrored.Rounded.Redo,
                save = Icons.Rounded.Save,
                fullscreenEnter = Icons.Rounded.Fullscreen,
                fullscreenExit = Icons.Rounded.FullscreenExit,
                snapshot = Icons.Rounded.IosShare,
                alerts = Icons.Rounded.NotificationsActive,
                ruler = Icons.Rounded.Straighten,
                replay = Icons.Rounded.HistoryToggleOff,
                goToDate = Icons.Rounded.CalendarMonth,
                terminalLog = Icons.Rounded.Terminal,
                pineCode = Icons.Rounded.Code,
                brokersHub = Icons.Rounded.Hub,
                multiChart = Icons.Rounded.ViewColumn,
                lineChart = Icons.AutoMirrored.Rounded.ShowChart,
                candleChart = Icons.Rounded.CandlestickChart,
                search = Icons.Rounded.Search,
                back = Icons.AutoMirrored.Rounded.ArrowBack,
                close = Icons.Rounded.Close,
                palette = Icons.Rounded.Palette,
                typography = Icons.Rounded.FontDownload,
                autosave = Icons.Rounded.Save,
                aiSparkle = Icons.Rounded.AutoAwesome,
                tune = Icons.Rounded.Tune,
                prevArrow = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                nextArrow = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                navExploreSelected = Icons.Rounded.Explore,
                navExploreUnselected = Icons.Outlined.Explore,
                lightMode = Icons.Rounded.LightMode,
                darkMode = Icons.Rounded.DarkMode
            )

            IconPackStyle.IOS_STYLE -> AppIconPack(
                style = style,
                navWatchlistSelected = Icons.AutoMirrored.Outlined.FormatListBulleted,
                navWatchlistUnselected = Icons.AutoMirrored.Outlined.FormatListBulleted,
                navChartSelected = SfIcons.Chart,
                navChartUnselected = SfIcons.Chart,
                navMenuSelected = SfIcons.Menu,
                navMenuUnselected = SfIcons.Menu,
                drawTool = Icons.Outlined.Draw,
                indicators = Icons.Outlined.AutoGraph,
                moreTools = Icons.Outlined.MoreHoriz,
                undo = Icons.AutoMirrored.Outlined.Undo,
                redo = Icons.AutoMirrored.Outlined.Redo,
                save = Icons.Outlined.Save,
                fullscreenEnter = Icons.Outlined.Fullscreen,
                fullscreenExit = Icons.Outlined.FullscreenExit,
                snapshot = Icons.Outlined.IosShare,
                alerts = Icons.Outlined.NotificationsNone,
                ruler = Icons.Outlined.Straighten,
                replay = Icons.Outlined.FastRewind,
                goToDate = Icons.Outlined.CalendarMonth,
                terminalLog = Icons.Outlined.Terminal,
                pineCode = Icons.Outlined.Code,
                brokersHub = Icons.Outlined.Hub,
                multiChart = Icons.Outlined.ViewColumn,
                lineChart = Icons.AutoMirrored.Outlined.ShowChart,
                candleChart = Icons.Outlined.CandlestickChart,
                search = Icons.Outlined.Search,
                back = Icons.AutoMirrored.Outlined.ArrowBack,
                close = Icons.Outlined.Close,
                palette = Icons.Outlined.ColorLens,
                typography = Icons.Outlined.FontDownload,
                autosave = Icons.Outlined.History,
                aiSparkle = Icons.Outlined.AutoAwesome,
                tune = Icons.Outlined.Tune,
                prevArrow = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                nextArrow = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                navExploreSelected = Icons.Rounded.Explore,
                navExploreUnselected = Icons.Outlined.Explore,
                lightMode = Icons.Outlined.LightMode,
                darkMode = Icons.Outlined.DarkMode
            )

            IconPackStyle.HYPER_OS -> AppIconPack(
                style = style,
                navWatchlistSelected = Icons.AutoMirrored.Rounded.FormatListBulleted,
                navWatchlistUnselected = Icons.AutoMirrored.Outlined.FormatListBulleted,
                navChartSelected = Icons.Sharp.CandlestickChart,
                navChartUnselected = Icons.Outlined.CandlestickChart,
                navMenuSelected = Icons.Sharp.GridView,
                navMenuUnselected = Icons.Rounded.GridView,
                drawTool = Icons.Sharp.Draw,
                indicators = Icons.Sharp.AutoGraph,
                moreTools = Icons.Sharp.MoreHoriz,
                undo = Icons.AutoMirrored.Sharp.Undo,
                redo = Icons.AutoMirrored.Sharp.Redo,
                save = Icons.Sharp.Save,
                fullscreenEnter = Icons.Sharp.Fullscreen,
                fullscreenExit = Icons.Sharp.FullscreenExit,
                snapshot = Icons.Sharp.Share,
                alerts = Icons.Sharp.Notifications,
                ruler = Icons.Sharp.Straighten,
                replay = Icons.Sharp.FastRewind,
                goToDate = Icons.Sharp.CalendarMonth,
                terminalLog = Icons.Sharp.Terminal,
                pineCode = Icons.Sharp.Code,
                brokersHub = Icons.Sharp.Hub,
                multiChart = Icons.Sharp.ViewColumn,
                lineChart = Icons.AutoMirrored.Sharp.ShowChart,
                candleChart = Icons.Sharp.CandlestickChart,
                search = Icons.Sharp.Search,
                back = Icons.AutoMirrored.Sharp.ArrowBack,
                close = Icons.Sharp.Close,
                palette = Icons.Sharp.Palette,
                typography = Icons.Rounded.FontDownload,
                autosave = Icons.Sharp.History,
                aiSparkle = Icons.Rounded.AutoAwesome,
                tune = Icons.Sharp.Tune,
                prevArrow = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                nextArrow = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                navExploreSelected = Icons.Sharp.Explore,
                navExploreUnselected = Icons.Outlined.Explore,
                lightMode = Icons.Sharp.LightMode,
                darkMode = Icons.Sharp.DarkMode
            )

            IconPackStyle.SOFT_CHIC -> AppIconPack(
                style = style,
                navWatchlistSelected = Icons.Rounded.Favorite,
                navWatchlistUnselected = Icons.Outlined.FavoriteBorder,
                navChartSelected = Icons.Rounded.Spa,
                navChartUnselected = Icons.Outlined.CandlestickChart,
                navMenuSelected = Icons.Rounded.AutoAwesome,
                navMenuUnselected = Icons.Outlined.AutoAwesome,
                drawTool = Icons.Outlined.Draw,
                indicators = Icons.Rounded.AutoAwesome,
                moreTools = Icons.Outlined.MoreHoriz,
                undo = Icons.AutoMirrored.Outlined.Undo,
                redo = Icons.AutoMirrored.Outlined.Redo,
                save = Icons.Outlined.Save,
                fullscreenEnter = Icons.Outlined.Fullscreen,
                fullscreenExit = Icons.Outlined.FullscreenExit,
                snapshot = Icons.Outlined.CameraAlt,
                alerts = Icons.Outlined.NotificationsNone,
                ruler = Icons.Outlined.Straighten,
                replay = Icons.Outlined.History,
                goToDate = Icons.Outlined.CalendarMonth,
                terminalLog = Icons.Outlined.Terminal,
                pineCode = Icons.Outlined.Code,
                brokersHub = Icons.Outlined.Hub,
                multiChart = Icons.Outlined.ViewColumn,
                lineChart = Icons.AutoMirrored.Outlined.ShowChart,
                candleChart = Icons.Outlined.CandlestickChart,
                search = Icons.Outlined.Search,
                back = Icons.AutoMirrored.Outlined.ArrowBack,
                close = Icons.Outlined.Close,
                palette = Icons.Rounded.ColorLens,
                typography = Icons.Outlined.FontDownload,
                autosave = Icons.Outlined.History,
                aiSparkle = Icons.Rounded.AutoAwesome,
                tune = Icons.Outlined.Tune,
                prevArrow = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                nextArrow = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                navExploreSelected = Icons.Rounded.Explore,
                navExploreUnselected = Icons.Outlined.Explore,
                lightMode = Icons.Outlined.LightMode,
                darkMode = Icons.Outlined.DarkMode
            )
        }
    }
}

private object SfIcons {
    val Watchlist: ImageVector by lazy {
        ImageVector.Builder(
            name = "SfWatchlist",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.45f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.5f, 4.5f)
                lineTo(17.5f, 4.5f)
                lineTo(17.5f, 19.5f)
                lineTo(12f, 15.5f)
                lineTo(6.5f, 19.5f)
                close()
            }
        }.build()
    }

    val Chart: ImageVector by lazy {
        ImageVector.Builder(
            name = "SfChart",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.45f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.5f, 5f)
                lineTo(7.5f, 8f)
                moveTo(5.8f, 8f)
                lineTo(9.2f, 8f)
                lineTo(9.2f, 15f)
                lineTo(5.8f, 15f)
                close()
                moveTo(7.5f, 15f)
                lineTo(7.5f, 19f)

                moveTo(16.5f, 4f)
                lineTo(16.5f, 9f)
                moveTo(14.8f, 9f)
                lineTo(18.2f, 9f)
                lineTo(18.2f, 16.5f)
                lineTo(14.8f, 16.5f)
                close()
                moveTo(16.5f, 16.5f)
                lineTo(16.5f, 20f)
            }
        }.build()
    }

    val Menu: ImageVector by lazy {
        ImageVector.Builder(
            name = "SfMenu",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.45f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.5f, 4.5f); lineTo(10.5f, 4.5f); lineTo(10.5f, 10.5f); lineTo(4.5f, 10.5f); close()
                moveTo(13.5f, 4.5f); lineTo(19.5f, 4.5f); lineTo(19.5f, 10.5f); lineTo(13.5f, 10.5f); close()
                moveTo(4.5f, 13.5f); lineTo(10.5f, 13.5f); lineTo(10.5f, 19.5f); lineTo(4.5f, 19.5f); close()
                moveTo(13.5f, 13.5f); lineTo(19.5f, 13.5f); lineTo(19.5f, 19.5f); lineTo(13.5f, 19.5f); close()
            }
        }.build()
    }
}

val LocalIconPack = staticCompositionLocalOf {
    AppIconPack.fromStyle(IconPackStyle.MATERIAL_EXPRESSIVE)
}
