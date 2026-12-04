package org.kenjinx.android

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

class Icons {
    companion object {
        /// Icons exported from https://www.composables.com/icons
        @Composable
        fun vSync(): ImageVector {
            val primaryColor = MaterialTheme.colorScheme.primary
            return remember {
                ImageVector.Builder(
                    name = "60fps",
                    defaultWidth = 40.0.dp,
                    defaultHeight = 40.0.dp,
                    viewportWidth = 40.0f,
                    viewportHeight = 40.0f
                ).apply {
                    path(
                        fill = SolidColor(Color.Black.copy(alpha = 0.5f)),
                        stroke = SolidColor(primaryColor),
                        fillAlpha = 1f,
                        strokeAlpha = 1f,
                        strokeLineWidth = 1.0f,
                        strokeLineCap = StrokeCap.Butt,
                        strokeLineJoin = StrokeJoin.Miter,
                        strokeLineMiter = 1f,
                        pathFillType = PathFillType.NonZero
                    ) {
                        moveTo(7.292f, 31.458f)
                        quadToRelative(-1.542f, 0f, -2.625f, -1.041f)
                        quadToRelative(-1.084f, -1.042f, -1.084f, -2.625f)
                        verticalLineTo(12.208f)
                        quadToRelative(0f, -1.583f, 1.084f, -2.625f)
                        quadTo(5.75f, 8.542f, 7.292f, 8.542f)
                        horizontalLineTo(14f)
                        quadToRelative(0.75f, 0f, 1.292f, 0.541f)
                        quadToRelative(0.541f, 0.542f, 0.541f, 1.292f)
                        reflectiveQuadToRelative(-0.541f, 1.292f)
                        quadToRelative(-0.542f, 0.541f, -1.292f, 0.541f)
                        horizontalLineTo(7.208f)
                        verticalLineToRelative(5.084f)
                        horizontalLineToRelative(6.709f)
                        quadToRelative(1.541f, 0f, 2.583f, 1.041f)
                        quadToRelative(1.042f, 1.042f, 1.042f, 2.625f)
                        verticalLineToRelative(6.834f)
                        quadToRelative(0f, 1.583f, -1.042f, 2.625f)
                        quadToRelative(-1.042f, 1.041f, -2.583f, 1.041f)
                        close()
                        moveToRelative(-0.084f, -10.5f)
                        verticalLineToRelative(6.834f)
                        horizontalLineToRelative(6.709f)
                        verticalLineToRelative(-6.834f)
                        close()
                        moveToRelative(17.125f, 6.834f)
                        horizontalLineToRelative(8.459f)
                        verticalLineTo(12.208f)
                        horizontalLineToRelative(-8.459f)
                        verticalLineToRelative(15.584f)
                        close()
                        moveToRelative(0f, 3.666f)
                        quadToRelative(-1.541f, 0f, -2.583f, -1.041f)
                        quadToRelative(-1.042f, -1.042f, -1.042f, -2.625f)
                        verticalLineTo(12.208f)
                        quadToRelative(0f, -1.583f, 1.042f, -2.625f)
                        quadToRelative(1.042f, -1.041f, 2.583f, -1.041f)
                        horizontalLineToRelative(8.459f)
                        quadToRelative(1.541f, 0f, 2.583f, 1.041f)
                        quadToRelative(1.042f, 1.042f, 1.042f, 2.625f)
                        verticalLineToRelative(15.584f)
                        quadToRelative(0f, 1.583f, -1.042f, 2.625f)
                        quadToRelative(-1.042f, 1.041f, -2.583f, 1.041f)
                        close()
                    }
                }.build()
            }
        }

        @Composable
        fun videoGame(): ImageVector {
            val primaryColor = MaterialTheme.colorScheme.primary
            return remember {
                ImageVector.Builder(
                    name = "videogame_asset",
                    defaultWidth = 40.0.dp,
                    defaultHeight = 40.0.dp,
                    viewportWidth = 40.0f,
                    viewportHeight = 40.0f
                ).apply {
                    path(
                        fill = SolidColor(Color.Black.copy(alpha = 0.5f)),
                        stroke = SolidColor(primaryColor),
                        fillAlpha = 1f,
                        strokeAlpha = 1f,
                        strokeLineWidth = 1.0f,
                        strokeLineCap = StrokeCap.Butt,
                        strokeLineJoin = StrokeJoin.Miter,
                        strokeLineMiter = 1f,
                        pathFillType = PathFillType.NonZero
                    ) {
                        moveTo(6.25f, 29.792f)
                        quadToRelative(-1.083f, 0f, -1.854f, -0.792f)
                        quadToRelative(-0.771f, -0.792f, -0.771f, -1.833f)
                        verticalLineTo(12.833f)
                        quadToRelative(0f, -1.083f, 0.771f, -1.854f)
                        quadToRelative(0.771f, -0.771f, 1.854f, -0.771f)
                        horizontalLineToRelative(27.5f)
                        quadToRelative(1.083f, 0f, 1.854f, 0.771f)
                        quadToRelative(0.771f, 0.771f, 0.771f, 1.854f)
                        verticalLineToRelative(14.334f)
                        quadToRelative(0f, 1.041f, -0.771f, 1.833f)
                        reflectiveQuadToRelative(-1.854f, 0.792f)
                        close()
                        moveToRelative(0f, -2.625f)
                        horizontalLineToRelative(27.5f)
                        verticalLineTo(12.833f)
                        horizontalLineTo(6.25f)
                        verticalLineToRelative(14.334f)
                        close()
                        moveToRelative(7.167f, -1.792f)
                        quadToRelative(0.541f, 0f, 0.916f, -0.375f)
                        reflectiveQuadToRelative(0.375f, -0.917f)
                        verticalLineToRelative(-2.791f)
                        horizontalLineToRelative(2.75f)
                        quadToRelative(0.584f, 0f, 0.959f, -0.375f)
                        reflectiveQuadToRelative(0.375f, -0.917f)
                        quadToRelative(0f, -0.542f, -0.375f, -0.938f)
                        quadToRelative(-0.375f, -0.395f, -0.959f, -0.395f)
                        horizontalLineToRelative(-2.75f)
                        verticalLineToRelative(-2.75f)
                        quadToRelative(0f, -0.542f, -0.375f, -0.938f)
                        quadToRelative(-0.375f, -0.396f, -0.916f, -0.396f)
                        quadToRelative(-0.584f, 0f, -0.959f, 0.396f)
                        reflectiveQuadToRelative(-0.375f, 0.938f)
                        verticalLineToRelative(2.75f)
                        horizontalLineToRelative(-2.75f)
                        quadToRelative(-0.541f, 0f, -0.937f, 0.395f)
                        quadTo(8f, 19.458f, 8f, 20f)
                        quadToRelative(0f, 0.542f, 0.396f, 0.917f)
                        reflectiveQuadToRelative(0.937f, 0.375f)
                        horizontalLineToRelative(2.75f)
                        verticalLineToRelative(2.791f)
                        quadToRelative(0f, 0.542f, 0.396f, 0.917f)
                        reflectiveQuadToRelative(0.938f, 0.375f)
                        close()
                        moveToRelative(11.125f, -0.5f)
                        quadToRelative(0.791f, 0f, 1.396f, -0.583f)
                        quadToRelative(0.604f, -0.584f, 0.604f, -1.375f)
                        quadToRelative(0f, -0.834f, -0.604f, -1.417f)
                        quadToRelative(-0.605f, -0.583f, -1.396f, -0.583f)
                        quadToRelative(-0.834f, 0f, -1.417f, 0.583f)
                        quadToRelative(-0.583f, 0.583f, -0.583f, 1.375f)
                        quadToRelative(0f, 0.833f, 0.583f, 1.417f)
                        quadToRelative(0.583f, 0.583f, 1.417f, 0.583f)
                        close()
                        moveToRelative(3.916f, -5.833f)
                        quadToRelative(0.834f, 0f, 1.417f, -0.584f)
                        quadToRelative(0.583f, -0.583f, 0.583f, -1.416f)
                        quadToRelative(0f, -0.792f, -0.583f, -1.375f)
                        quadToRelative(-0.583f, -0.584f, -1.417f, -0.584f)
                        quadToRelative(-0.791f, 0f, -1.375f, 0.584f)
                        quadToRelative(-0.583f, 0.583f, -0.583f, 1.375f)
                        quadToRelative(0f, 0.833f, 0.583f, 1.416f)
                        quadToRelative(0.584f, 0.584f, 1.375f, 0.584f)
                        close()
                        moveTo(6.25f, 27.167f)
                        verticalLineTo(12.833f)
                        verticalLineToRelative(14.334f)
                        close()
                    }
                }.build()
            }
        }
        @Composable
        fun motionSensor(): ImageVector {
            val primaryColor = MaterialTheme.colorScheme.primary
            return remember {
                ImageVector.Builder(
                    name = "PlanetAxisIcon",
                    defaultWidth = 40.0.dp,
                    defaultHeight = 40.0.dp,
                    viewportWidth = 40.0f,
                    viewportHeight = 40.0f
                ).apply {
                    path(
                        fill = SolidColor(Color.Black.copy(alpha = 0.5f)),
                        stroke = SolidColor(primaryColor),
                        fillAlpha = 1f,
                        strokeAlpha = 1f,
                        strokeLineWidth = 1.0f,
                        strokeLineCap = StrokeCap.Butt,
                        strokeLineJoin = StrokeJoin.Miter,
                        strokeLineMiter = 1f,
                        pathFillType = PathFillType.NonZero
                    ) {
                        moveTo(23f, 14f)
                        lineTo(26f, 16f)
                        lineTo(27.5f, 19f)
                        lineTo(27.5f, 22f)
                        lineTo(26f, 25f)
                        lineTo(23f, 27f)
                        lineTo(19f, 27f)
                        lineTo(16f, 25f)
                        lineTo(14.5f, 22f)
                        lineTo(14.5f, 19f)
                        lineTo(16f, 16f)
                        lineTo(19f, 14f)
                        close()
                    }

                    path(
                        fill = SolidColor(Color.Transparent),
                        stroke = SolidColor(primaryColor),
                        strokeAlpha = 1f,
                        strokeLineWidth = 1.8f,
                        strokeLineCap = StrokeCap.Round,
                        strokeLineJoin = StrokeJoin.Round,
                        strokeLineMiter = 1f,
                        pathFillType = PathFillType.NonZero
                    ) {
                        moveTo(8f, 26f)
                        lineTo(34f, 15f)
                    }

                    path(
                        fill = SolidColor(Color.Transparent),
                        stroke = SolidColor(primaryColor),
                        strokeAlpha = 0.7f,
                        strokeLineWidth = 1.8f,
                        strokeLineCap = StrokeCap.Round,
                        strokeLineJoin = StrokeJoin.Round,
                        strokeLineMiter = 1f,
                        pathFillType = PathFillType.NonZero
                    ) {
                        moveTo(8f, 25f)
                        lineTo(34f, 14f)
                    }

                    path(
                        fill = SolidColor(Color.Transparent),
                        stroke = SolidColor(primaryColor),
                        strokeAlpha = 1f,
                        strokeLineWidth = 1.2f,
                        strokeLineCap = StrokeCap.Round,
                        strokeLineJoin = StrokeJoin.Round,
                        strokeLineMiter = 1f,
                        pathFillType = PathFillType.NonZero
                    ) {
                        moveTo(17.3f, 7f)
                        lineTo(24.7f, 33f)
                    }

                    path(
                        fill = SolidColor(primaryColor),
                        stroke = null,
                        strokeLineWidth = 0f,
                        strokeLineCap = StrokeCap.Butt,
                        strokeLineJoin = StrokeJoin.Miter,
                        strokeLineMiter = 4.0f,
                        pathFillType = PathFillType.NonZero
                    ) {
                        moveTo(16.3f, 7f)
                        lineTo(18.3f, 7f)
                        lineTo(18.3f, 8f)
                        lineTo(16.3f, 8f)
                        close()

                        moveTo(23.7f, 32f)
                        lineTo(25.7f, 32f)
                        lineTo(25.7f, 33f)
                        lineTo(23.7f, 33f)
                        close()

                        moveTo(7f, 25f)
                        lineTo(9f, 25f)
                        lineTo(9f, 26f)
                        lineTo(7f, 26f)
                        close()

                        moveTo(33f, 14f)
                        lineTo(35f, 14f)
                        lineTo(35f, 15f)
                        lineTo(33f, 15f)
                        close()
                    }
                }.build()
            }
        }

        @Composable
        fun barChart(): ImageVector {
            val primaryColor = MaterialTheme.colorScheme.primary
            return remember {
                ImageVector.Builder(
                    name = "BarChart",
                    defaultWidth = 40.0.dp,
                    defaultHeight = 40.0.dp,
                    viewportWidth = 40.0f,
                    viewportHeight = 40.0f
                ).apply {
                    path(
                        fill = SolidColor(Color.Black.copy(alpha = 0.5f)),
                        stroke = SolidColor(primaryColor),
                        fillAlpha = 1f,
                        strokeAlpha = 1f,
                        strokeLineWidth = 1.0f,
                        strokeLineCap = StrokeCap.Butt,
                        strokeLineJoin = StrokeJoin.Miter,
                        strokeLineMiter = 1f,
                        pathFillType = PathFillType.NonZero
                    ) {
                        moveTo(8.75f, 30.833f)
                        quadToRelative(-0.75f, 0f, -1.271f, -0.521f)
                        quadToRelative(-0.521f, -0.52f, -0.521f, -1.27f)
                        verticalLineToRelative(-8.959f)
                        quadToRelative(0f, -0.75f, 0.521f, -1.271f)
                        quadToRelative(0.521f, -0.52f, 1.271f, -0.52f)
                        horizontalLineToRelative(4.167f)
                        quadToRelative(0.75f, 0f, 1.271f, 0.52f)
                        quadToRelative(0.52f, 0.52f, 0.52f, 1.271f)
                        verticalLineToRelative(8.959f)
                        quadToRelative(0f, 0.75f, -0.52f, 1.27f)
                        quadToRelative(-0.521f, 0.521f, -1.271f, 0.521f)
                        close()
                        moveToRelative(0f, -1.791f)
                        horizontalLineToRelative(4.167f)
                        verticalLineToRelative(-8.959f)
                        horizontalLineTo(8.75f)
                        verticalLineToRelative(8.959f)
                        close()
                        moveTo(17.917f, 30.833f)
                        quadToRelative(-0.75f, 0f, -1.271f, -0.521f)
                        quadToRelative(-0.521f, -0.52f, -0.521f, -1.27f)
                        verticalLineToRelative(-17.5f)
                        quadToRelative(0f, -0.75f, 0.521f, -1.271f)
                        quadToRelative(0.521f, -0.521f, 1.271f, -0.521f)
                        horizontalLineToRelative(4.166f)
                        quadToRelative(0.75f, 0f, 1.271f, 0.521f)
                        quadToRelative(0.521f, 0.521f, 0.521f, 1.271f)
                        verticalLineToRelative(17.5f)
                        quadToRelative(0f, 0.75f, -0.521f, 1.27f)
                        quadToRelative(-0.521f, 0.521f, -1.271f, 0.521f)
                        close()
                        moveToRelative(0f, -1.791f)
                        horizontalLineToRelative(4.166f)
                        verticalLineToRelative(-17.5f)
                        horizontalLineToRelative(-4.166f)
                        verticalLineToRelative(17.5f)
                        close()
                        moveTo(27.083f, 30.833f)
                        quadToRelative(-0.75f, 0f, -1.271f, -0.521f)
                        quadToRelative(-0.52f, -0.52f, -0.52f, -1.27f)
                        verticalLineToRelative(-13.334f)
                        quadToRelative(0f, -0.75f, 0.52f, -1.27f)
                        quadToRelative(0.521f, -0.521f, 1.271f, -0.521f)
                        horizontalLineToRelative(4.167f)
                        quadToRelative(0.75f, 0f, 1.271f, 0.52f)
                        quadToRelative(0.52f, 0.521f, 0.52f, 1.271f)
                        verticalLineToRelative(13.334f)
                        quadToRelative(0f, 0.75f, -0.52f, 1.27f)
                        quadToRelative(-0.521f, 0.521f, -1.271f, 0.521f)
                        close()
                        moveToRelative(0f, -1.791f)
                        horizontalLineToRelative(4.167f)
                        verticalLineToRelative(-13.334f)
                        horizontalLineToRelative(-4.167f)
                        verticalLineToRelative(13.334f)
                        close()
                    }
                }.build()
            }
        }
    }
}
