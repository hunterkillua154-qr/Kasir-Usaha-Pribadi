package id.kasirzamrud.offline.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

private fun vectorIcon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply(block).build()

object AppIcons {
    val Remove: ImageVector by lazy {
        vectorIcon("Remove") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(5f, 11f)
                horizontalLineTo(19f)
                verticalLineTo(13f)
                horizontalLineTo(5f)
                close()
            }
        }
    }

    val AccessTime: ImageVector by lazy {
        vectorIcon("AccessTime") {
            path(fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd) {
                moveTo(12f, 2f)
                curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
                curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
                curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
                curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f)
                close()
                moveTo(12f, 20f)
                curveTo(7.59f, 20f, 4f, 16.41f, 4f, 12f)
                curveTo(4f, 7.59f, 7.59f, 4f, 12f, 4f)
                curveTo(16.41f, 4f, 20f, 7.59f, 20f, 12f)
                curveTo(20f, 16.41f, 16.41f, 20f, 12f, 20f)
                close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(12.5f, 7f)
                horizontalLineTo(11f)
                verticalLineTo(13f)
                lineTo(16.2f, 16.2f)
                lineTo(17f, 14.9f)
                lineTo(12.5f, 12.2f)
                close()
            }
        }
    }

    val Assessment: ImageVector by lazy {
        vectorIcon("Assessment") {
            path(fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd) {
                moveTo(5f, 3f)
                horizontalLineTo(19f)
                curveTo(20.1f, 3f, 21f, 3.9f, 21f, 5f)
                verticalLineTo(19f)
                curveTo(21f, 20.1f, 20.1f, 21f, 19f, 21f)
                horizontalLineTo(5f)
                curveTo(3.9f, 21f, 3f, 20.1f, 3f, 19f)
                verticalLineTo(5f)
                curveTo(3f, 3.9f, 3.9f, 3f, 5f, 3f)
                close()
                moveTo(5f, 5f)
                verticalLineTo(19f)
                horizontalLineTo(19f)
                verticalLineTo(5f)
                close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(7f, 10f)
                horizontalLineTo(9f)
                verticalLineTo(17f)
                horizontalLineTo(7f)
                close()
                moveTo(11f, 7f)
                horizontalLineTo(13f)
                verticalLineTo(17f)
                horizontalLineTo(11f)
                close()
                moveTo(15f, 13f)
                horizontalLineTo(17f)
                verticalLineTo(17f)
                horizontalLineTo(15f)
                close()
            }
        }
    }

    val Calculate: ImageVector by lazy {
        vectorIcon("Calculate") {
            path(fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd) {
                moveTo(5f, 3f)
                horizontalLineTo(19f)
                curveTo(20.1f, 3f, 21f, 3.9f, 21f, 5f)
                verticalLineTo(19f)
                curveTo(21f, 20.1f, 20.1f, 21f, 19f, 21f)
                horizontalLineTo(5f)
                curveTo(3.9f, 21f, 3f, 20.1f, 3f, 19f)
                verticalLineTo(5f)
                curveTo(3f, 3.9f, 3.9f, 3f, 5f, 3f)
                close()
                moveTo(5f, 5f)
                verticalLineTo(19f)
                horizontalLineTo(19f)
                verticalLineTo(5f)
                close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(7f, 7f)
                horizontalLineTo(17f)
                verticalLineTo(10f)
                horizontalLineTo(7f)
                close()
                moveTo(7f, 12f)
                horizontalLineTo(9.5f)
                verticalLineTo(14f)
                horizontalLineTo(7f)
                close()
                moveTo(10.75f, 12f)
                horizontalLineTo(13.25f)
                verticalLineTo(14f)
                horizontalLineTo(10.75f)
                close()
                moveTo(14.5f, 12f)
                horizontalLineTo(17f)
                verticalLineTo(14f)
                horizontalLineTo(14.5f)
                close()
                moveTo(7f, 15.5f)
                horizontalLineTo(9.5f)
                verticalLineTo(17.5f)
                horizontalLineTo(7f)
                close()
                moveTo(10.75f, 15.5f)
                horizontalLineTo(13.25f)
                verticalLineTo(17.5f)
                horizontalLineTo(10.75f)
                close()
                moveTo(14.5f, 15.5f)
                horizontalLineTo(17f)
                verticalLineTo(17.5f)
                horizontalLineTo(14.5f)
                close()
            }
        }
    }

    val DarkMode: ImageVector by lazy {
        vectorIcon("DarkMode") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 3f)
                curveTo(7.03f, 3f, 3f, 7.03f, 3f, 12f)
                curveTo(3f, 16.97f, 7.03f, 21f, 12f, 21f)
                curveTo(16.6f, 21f, 20.4f, 17.5f, 20.9f, 13f)
                curveTo(19.9f, 14f, 18.5f, 14.5f, 17f, 14.5f)
                curveTo(13.4f, 14.5f, 10.5f, 11.6f, 10.5f, 8f)
                curveTo(10.5f, 6.2f, 11.2f, 4.5f, 12.4f, 3.3f)
                curveTo(12.3f, 3.1f, 12.1f, 3f, 12f, 3f)
                close()
            }
        }
    }

    val LightMode: ImageVector by lazy {
        vectorIcon("LightMode") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 7f)
                curveTo(9.24f, 7f, 7f, 9.24f, 7f, 12f)
                curveTo(7f, 14.76f, 9.24f, 17f, 12f, 17f)
                curveTo(14.76f, 17f, 17f, 14.76f, 17f, 12f)
                curveTo(17f, 9.24f, 14.76f, 7f, 12f, 7f)
                close()
                moveTo(11f, 2f)
                horizontalLineTo(13f)
                verticalLineTo(5f)
                horizontalLineTo(11f)
                close()
                moveTo(11f, 19f)
                horizontalLineTo(13f)
                verticalLineTo(22f)
                horizontalLineTo(11f)
                close()
                moveTo(2f, 11f)
                horizontalLineTo(5f)
                verticalLineTo(13f)
                horizontalLineTo(2f)
                close()
                moveTo(19f, 11f)
                horizontalLineTo(22f)
                verticalLineTo(13f)
                horizontalLineTo(19f)
                close()
                moveTo(4.22f, 5.64f)
                lineTo(5.64f, 4.22f)
                lineTo(7.76f, 6.34f)
                lineTo(6.34f, 7.76f)
                close()
                moveTo(16.24f, 17.66f)
                lineTo(17.66f, 16.24f)
                lineTo(19.78f, 18.36f)
                lineTo(18.36f, 19.78f)
                close()
                moveTo(16.24f, 6.34f)
                lineTo(18.36f, 4.22f)
                lineTo(19.78f, 5.64f)
                lineTo(17.66f, 7.76f)
                close()
                moveTo(4.22f, 18.36f)
                lineTo(6.34f, 16.24f)
                lineTo(7.76f, 17.66f)
                lineTo(5.64f, 19.78f)
                close()
            }
        }
    }

    val Image: ImageVector by lazy {
        vectorIcon("Image") {
            path(fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd) {
                moveTo(5f, 3f)
                horizontalLineTo(19f)
                curveTo(20.1f, 3f, 21f, 3.9f, 21f, 5f)
                verticalLineTo(19f)
                curveTo(21f, 20.1f, 20.1f, 21f, 19f, 21f)
                horizontalLineTo(5f)
                curveTo(3.9f, 21f, 3f, 20.1f, 3f, 19f)
                verticalLineTo(5f)
                curveTo(3f, 3.9f, 3.9f, 3f, 5f, 3f)
                close()
                moveTo(5f, 5f)
                verticalLineTo(19f)
                horizontalLineTo(19f)
                verticalLineTo(5f)
                close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(6f, 17f)
                lineTo(10f, 12f)
                lineTo(13f, 15.5f)
                lineTo(15.5f, 12.5f)
                lineTo(18f, 17f)
                close()
            }
        }
    }

    val Inventory2: ImageVector by lazy {
        vectorIcon("Inventory2") {
            path(fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd) {
                moveTo(4f, 3f)
                horizontalLineTo(20f)
                curveTo(21.1f, 3f, 22f, 3.9f, 22f, 5f)
                verticalLineTo(8f)
                horizontalLineTo(21f)
                verticalLineTo(19f)
                curveTo(21f, 20.1f, 20.1f, 21f, 19f, 21f)
                horizontalLineTo(5f)
                curveTo(3.9f, 21f, 3f, 20.1f, 3f, 19f)
                verticalLineTo(8f)
                horizontalLineTo(2f)
                verticalLineTo(5f)
                curveTo(2f, 3.9f, 2.9f, 3f, 4f, 3f)
                close()
                moveTo(4f, 5f)
                verticalLineTo(7f)
                horizontalLineTo(20f)
                verticalLineTo(5f)
                close()
                moveTo(5f, 9f)
                verticalLineTo(19f)
                horizontalLineTo(19f)
                verticalLineTo(9f)
                close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(9f, 12f)
                horizontalLineTo(15f)
                verticalLineTo(14f)
                horizontalLineTo(9f)
                close()
            }
        }
    }

    val PauseCircle: ImageVector by lazy {
        vectorIcon("PauseCircle") {
            path(fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd) {
                moveTo(12f, 2f)
                curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
                curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
                curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
                curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f)
                close()
                moveTo(12f, 20f)
                curveTo(7.59f, 20f, 4f, 16.41f, 4f, 12f)
                curveTo(4f, 7.59f, 7.59f, 4f, 12f, 4f)
                curveTo(16.41f, 4f, 20f, 7.59f, 20f, 12f)
                curveTo(20f, 16.41f, 16.41f, 20f, 12f, 20f)
                close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(9f, 8f)
                horizontalLineTo(11f)
                verticalLineTo(16f)
                horizontalLineTo(9f)
                close()
                moveTo(13f, 8f)
                horizontalLineTo(15f)
                verticalLineTo(16f)
                horizontalLineTo(13f)
                close()
            }
        }
    }

    val PointOfSale: ImageVector by lazy {
        vectorIcon("PointOfSale") {
            path(fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd) {
                moveTo(6f, 3f)
                horizontalLineTo(18f)
                verticalLineTo(9f)
                horizontalLineTo(6f)
                close()
                moveTo(8f, 5f)
                verticalLineTo(7f)
                horizontalLineTo(16f)
                verticalLineTo(5f)
                close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(4f, 11f)
                horizontalLineTo(20f)
                lineTo(22f, 16f)
                verticalLineTo(20f)
                curveTo(22f, 20.55f, 21.55f, 21f, 21f, 21f)
                horizontalLineTo(3f)
                curveTo(2.45f, 21f, 2f, 20.55f, 2f, 20f)
                verticalLineTo(16f)
                close()
                moveTo(6f, 13f)
                verticalLineTo(15f)
                horizontalLineTo(9f)
                verticalLineTo(13f)
                close()
                moveTo(10.5f, 13f)
                verticalLineTo(15f)
                horizontalLineTo(13.5f)
                verticalLineTo(13f)
                close()
                moveTo(15f, 13f)
                verticalLineTo(15f)
                horizontalLineTo(18f)
                verticalLineTo(13f)
                close()
            }
        }
    }

    val Print: ImageVector by lazy {
        vectorIcon("Print") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(6f, 3f)
                horizontalLineTo(18f)
                verticalLineTo(7f)
                horizontalLineTo(6f)
                close()
                moveTo(4f, 8f)
                horizontalLineTo(20f)
                curveTo(21.1f, 8f, 22f, 8.9f, 22f, 10f)
                verticalLineTo(16f)
                horizontalLineTo(18f)
                verticalLineTo(21f)
                horizontalLineTo(6f)
                verticalLineTo(16f)
                horizontalLineTo(2f)
                verticalLineTo(10f)
                curveTo(2f, 8.9f, 2.9f, 8f, 4f, 8f)
                close()
                moveTo(8f, 15f)
                verticalLineTo(19f)
                horizontalLineTo(16f)
                verticalLineTo(15f)
                close()
            }
        }
    }

    val QrCodeScanner: ImageVector by lazy {
        vectorIcon("QrCodeScanner") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(3f, 3f)
                horizontalLineTo(8f)
                verticalLineTo(5f)
                horizontalLineTo(5f)
                verticalLineTo(8f)
                horizontalLineTo(3f)
                close()
                moveTo(16f, 3f)
                horizontalLineTo(21f)
                verticalLineTo(8f)
                horizontalLineTo(19f)
                verticalLineTo(5f)
                horizontalLineTo(16f)
                close()
                moveTo(3f, 16f)
                horizontalLineTo(5f)
                verticalLineTo(19f)
                horizontalLineTo(8f)
                verticalLineTo(21f)
                horizontalLineTo(3f)
                close()
                moveTo(19f, 16f)
                horizontalLineTo(21f)
                verticalLineTo(21f)
                horizontalLineTo(16f)
                verticalLineTo(19f)
                horizontalLineTo(19f)
                close()
                moveTo(5f, 11f)
                horizontalLineTo(19f)
                verticalLineTo(13f)
                horizontalLineTo(5f)
                close()
            }
        }
    }

    val Receipt: ImageVector by lazy {
        vectorIcon("Receipt") {
            path(fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd) {
                moveTo(5f, 3f)
                horizontalLineTo(19f)
                verticalLineTo(21f)
                lineTo(16.5f, 19.5f)
                lineTo(14f, 21f)
                lineTo(12f, 19.5f)
                lineTo(10f, 21f)
                lineTo(7.5f, 19.5f)
                lineTo(5f, 21f)
                close()
                moveTo(7f, 5f)
                verticalLineTo(17.8f)
                lineTo(17f, 17.8f)
                verticalLineTo(5f)
                close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(9f, 8f)
                horizontalLineTo(15f)
                verticalLineTo(10f)
                horizontalLineTo(9f)
                close()
                moveTo(9f, 12f)
                horizontalLineTo(15f)
                verticalLineTo(14f)
                horizontalLineTo(9f)
                close()
            }
        }
    }

    val ShoppingBag: ImageVector by lazy {
        vectorIcon("ShoppingBag") {
            path(fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd) {
                moveTo(16f, 6f)
                curveTo(16f, 3.79f, 14.21f, 2f, 12f, 2f)
                curveTo(9.79f, 2f, 8f, 3.79f, 8f, 6f)
                horizontalLineTo(4f)
                verticalLineTo(20f)
                curveTo(4f, 21.1f, 4.9f, 22f, 6f, 22f)
                horizontalLineTo(18f)
                curveTo(19.1f, 22f, 20f, 21.1f, 20f, 20f)
                verticalLineTo(6f)
                close()
                moveTo(12f, 4f)
                curveTo(13.1f, 4f, 14f, 4.9f, 14f, 6f)
                horizontalLineTo(10f)
                curveTo(10f, 4.9f, 10.9f, 4f, 12f, 4f)
                close()
            }
        }
    }
}
