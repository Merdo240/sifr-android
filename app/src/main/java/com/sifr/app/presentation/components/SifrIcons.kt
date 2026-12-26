package com.sifr.app.presentation.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.unit.dp

/**
 * Unified Lucide-inspired outline vector icons for Sifr.
 * Every icon shares identical stroke weight (1.65f), round caps, and round joins.
 */
object SifrIcons {
    private const val STROKE = 1.65f
    private val ink = SolidColor(Color.Black)

    private fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()
    }

    private fun ImageVector.Builder.strokePath(path: PathBuilder.() -> Unit) {
        addPath(
            pathData = PathBuilder().apply(path).nodes,
            stroke = ink,
            strokeLineWidth = STROKE,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        )
    }

    val Plus: ImageVector by lazy {
        icon("Plus") {
            strokePath {
                moveTo(12f, 5f); lineTo(12f, 19f)
                moveTo(5f, 12f); lineTo(19f, 12f)
            }
        }
    }

    val Search: ImageVector by lazy {
        icon("Search") {
            strokePath {
                moveTo(11f, 4f)
                arcTo(7f, 7f, 0f, true, true, 10.99f, 4f)
                close()
                moveTo(20f, 20f); lineTo(16.05f, 16.05f)
            }
        }
    }

    val Close: ImageVector by lazy {
        icon("Close") {
            strokePath {
                moveTo(18f, 6f); lineTo(6f, 18f)
                moveTo(6f, 6f); lineTo(18f, 18f)
            }
        }
    }

    val ArrowBackRtl: ImageVector by lazy {
        // In RTL, "back" visually points right.
        icon("ArrowBackRtl") {
            strokePath {
                moveTo(5f, 12f); lineTo(19f, 12f)
                moveTo(13f, 6f); lineTo(19f, 12f); lineTo(13f, 18f)
            }
        }
    }

    val Sync: ImageVector by lazy {
        icon("Sync") {
            strokePath {
                moveTo(20f, 11f)
                arcTo(8f, 8f, 0f, false, false, 6.3f, 6.3f)
                lineTo(4f, 8.5f)
                moveTo(4f, 4f); lineTo(4f, 8.5f); lineTo(8.5f, 8.5f)
            }
            strokePath {
                moveTo(4f, 13f)
                arcTo(8f, 8f, 0f, false, false, 17.7f, 17.7f)
                lineTo(20f, 15.5f)
                moveTo(20f, 20f); lineTo(20f, 15.5f); lineTo(15.5f, 15.5f)
            }
        }
    }

    val Bluetooth: ImageVector by lazy {
        icon("Bluetooth") {
            strokePath {
                moveTo(6.5f, 7.5f)
                lineTo(17.5f, 16.5f)
                lineTo(12f, 21f)
                lineTo(12f, 3f)
                lineTo(17.5f, 7.5f)
                lineTo(6.5f, 16.5f)
            }
        }
    }

    val Settings: ImageVector by lazy {
        icon("Settings") {
            strokePath {
                moveTo(12f, 9f)
                arcTo(3f, 3f, 0f, true, true, 11.99f, 9f)
                close()
            }
            strokePath {
                moveTo(19.4f, 15f)
                lineTo(20.9f, 16.2f)
                lineTo(19.1f, 19.3f)
                lineTo(17.2f, 18.6f)
                curveTo(16.6f, 19f, 15.9f, 19.4f, 15.2f, 19.7f)
                lineTo(14.8f, 21.6f)
                lineTo(11.2f, 21.6f)
                lineTo(10.8f, 19.7f)
                curveTo(10.1f, 19.4f, 9.4f, 19f, 8.8f, 18.6f)
                lineTo(6.9f, 19.3f)
                lineTo(5.1f, 16.2f)
                lineTo(6.6f, 15f)
                curveTo(6.5f, 14.3f, 6.5f, 13.7f, 6.6f, 13f)
                lineTo(5.1f, 11.8f)
                lineTo(6.9f, 8.7f)
                lineTo(8.8f, 9.4f)
                curveTo(9.4f, 9f, 10.1f, 8.6f, 10.8f, 8.3f)
                lineTo(11.2f, 6.4f)
                lineTo(14.8f, 6.4f)
                lineTo(15.2f, 8.3f)
                curveTo(15.9f, 8.6f, 16.6f, 9f, 17.2f, 9.4f)
                lineTo(19.1f, 8.7f)
                lineTo(20.9f, 11.8f)
                lineTo(19.4f, 13f)
                curveTo(19.5f, 13.7f, 19.5f, 14.3f, 19.4f, 15f)
                close()
            }
        }
    }

    val Archive: ImageVector by lazy {
        icon("Archive") {
            strokePath {
                moveTo(3f, 5f); lineTo(21f, 5f); lineTo(21f, 9f); lineTo(3f, 9f); close()
                moveTo(5f, 9f); lineTo(5f, 19f)
                arcTo(1f, 1f, 0f, false, false, 6f, 20f)
                lineTo(18f, 20f)
                arcTo(1f, 1f, 0f, false, false, 19f, 19f)
                lineTo(19f, 9f)
                moveTo(10f, 13f); lineTo(14f, 13f)
            }
        }
    }

    val Edit: ImageVector by lazy {
        icon("Edit") {
            strokePath {
                moveTo(12f, 20f); lineTo(20f, 20f)
                moveTo(16.5f, 4.5f)
                arcTo(2.12f, 2.12f, 0f, false, true, 19.5f, 7.5f)
                lineTo(8.5f, 18.5f)
                lineTo(4.5f, 19.5f)
                lineTo(5.5f, 15.5f)
                close()
            }
        }
    }

    val Trash: ImageVector by lazy {
        icon("Trash") {
            strokePath {
                moveTo(4f, 7f); lineTo(20f, 7f)
                moveTo(9f, 7f); lineTo(9f, 4.5f); lineTo(15f, 4.5f); lineTo(15f, 7f)
                moveTo(6.5f, 7f); lineTo(7.5f, 19.5f)
                arcTo(1f, 1f, 0f, false, false, 8.5f, 20.5f)
                lineTo(15.5f, 20.5f)
                arcTo(1f, 1f, 0f, false, false, 16.5f, 19.5f)
                lineTo(17.5f, 7f)
                moveTo(10f, 11f); lineTo(10f, 16.5f)
                moveTo(14f, 11f); lineTo(14f, 16.5f)
            }
        }
    }

    val Filter: ImageVector by lazy {
        icon("Filter") {
            strokePath {
                moveTo(4f, 6f); lineTo(20f, 6f)
                moveTo(7f, 12f); lineTo(17f, 12f)
                moveTo(10f, 18f); lineTo(14f, 18f)
            }
        }
    }

    val ShieldCheck: ImageVector by lazy {
        icon("ShieldCheck") {
            strokePath {
                moveTo(12f, 3f)
                lineTo(19f, 6f)
                lineTo(19f, 12f)
                curveTo(19f, 16.5f, 15.8f, 19.6f, 12f, 21f)
                curveTo(8.2f, 19.6f, 5f, 16.5f, 5f, 12f)
                lineTo(5f, 6f)
                close()
                moveTo(9f, 12.2f); lineTo(11.1f, 14.3f); lineTo(15.3f, 9.8f)
            }
        }
    }

    val Check: ImageVector by lazy {
        icon("Check") {
            strokePath {
                moveTo(5f, 12.5f); lineTo(9.5f, 17f); lineTo(19f, 7f)
            }
        }
    }

    val AlertCircle: ImageVector by lazy {
        icon("AlertCircle") {
            strokePath {
                moveTo(12f, 3.5f)
                arcTo(8.5f, 8.5f, 0f, true, true, 11.99f, 3.5f)
                close()
                moveTo(12f, 8.5f); lineTo(12f, 12.5f)
                moveTo(12f, 16f); lineTo(12f, 16.2f)
            }
        }
    }

    val Download: ImageVector by lazy {
        icon("Download") {
            strokePath {
                moveTo(12f, 4f); lineTo(12f, 15f)
                moveTo(7.5f, 10.5f); lineTo(12f, 15f); lineTo(16.5f, 10.5f)
                moveTo(5f, 19.5f); lineTo(19f, 19.5f)
            }
        }
    }

    val Upload: ImageVector by lazy {
        icon("Upload") {
            strokePath {
                moveTo(12f, 15f); lineTo(12f, 4f)
                moveTo(7.5f, 8.5f); lineTo(12f, 4f); lineTo(16.5f, 8.5f)
                moveTo(5f, 19.5f); lineTo(19f, 19.5f)
            }
        }
    }

    val Clock: ImageVector by lazy {
        icon("Clock") {
            strokePath {
                moveTo(12f, 3.5f)
                arcTo(8.5f, 8.5f, 0f, true, true, 11.99f, 3.5f)
                close()
                moveTo(12f, 7.5f); lineTo(12f, 12.2f); lineTo(15.2f, 14f)
            }
        }
    }

    val MoreVertical: ImageVector by lazy {
        icon("MoreVertical") {
            strokePath {
                moveTo(12f, 6f); lineTo(12f, 6.2f)
                moveTo(12f, 12f); lineTo(12f, 12.2f)
                moveTo(12f, 18f); lineTo(12f, 18.2f)
            }
        }
    }

    val Eye: ImageVector by lazy {
        icon("Eye") {
            strokePath {
                moveTo(2.5f, 12f)
                curveTo(5.2f, 7.5f, 8.4f, 5.5f, 12f, 5.5f)
                curveTo(15.6f, 5.5f, 18.8f, 7.5f, 21.5f, 12f)
                curveTo(18.8f, 16.5f, 15.6f, 18.5f, 12f, 18.5f)
                curveTo(8.4f, 18.5f, 5.2f, 16.5f, 2.5f, 12f)
                close()
            }
            strokePath {
                moveTo(12f, 9.2f)
                arcTo(2.8f, 2.8f, 0f, true, true, 11.99f, 9.2f)
                close()
            }
        }
    }

    val EyeOff: ImageVector by lazy {
        icon("EyeOff") {
            strokePath {
                moveTo(3f, 3f); lineTo(21f, 21f)
                moveTo(10.2f, 6f)
                curveTo(10.8f, 5.7f, 11.4f, 5.5f, 12f, 5.5f)
                curveTo(15.6f, 5.5f, 18.8f, 7.5f, 21.5f, 12f)
                curveTo(20.5f, 13.7f, 19.3f, 15.1f, 18f, 16.1f)
                moveTo(14.5f, 17.8f)
                curveTo(13.7f, 18.3f, 12.9f, 18.5f, 12f, 18.5f)
                curveTo(8.4f, 18.5f, 5.2f, 16.5f, 2.5f, 12f)
                curveTo(3.7f, 10f, 5.1f, 8.4f, 6.7f, 7.3f)
            }
        }
    }

    val Sun: ImageVector by lazy {
        icon("Sun") {
            strokePath {
                moveTo(12f, 8f)
                arcTo(4f, 4f, 0f, true, true, 11.99f, 8f)
                close()
                moveTo(12f, 2.5f); lineTo(12f, 4.5f)
                moveTo(12f, 19.5f); lineTo(12f, 21.5f)
                moveTo(2.5f, 12f); lineTo(4.5f, 12f)
                moveTo(19.5f, 12f); lineTo(21.5f, 12f)
                moveTo(5.3f, 5.3f); lineTo(6.7f, 6.7f)
                moveTo(17.3f, 17.3f); lineTo(18.7f, 18.7f)
                moveTo(18.7f, 5.3f); lineTo(17.3f, 6.7f)
                moveTo(6.7f, 17.3f); lineTo(5.3f, 18.7f)
            }
        }
    }

    val Moon: ImageVector by lazy {
        icon("Moon") {
            strokePath {
                moveTo(19.5f, 14.2f)
                arcTo(8f, 8f, 0f, true, true, 9.8f, 4.5f)
                arcTo(6.2f, 6.2f, 0f, false, false, 19.5f, 14.2f)
                close()
            }
        }
    }

    val Smartphone: ImageVector by lazy {
        icon("Smartphone") {
            strokePath {
                moveTo(7.5f, 3f); lineTo(16.5f, 3f)
                arcTo(1.5f, 1.5f, 0f, false, true, 18f, 4.5f)
                lineTo(18f, 19.5f)
                arcTo(1.5f, 1.5f, 0f, false, true, 16.5f, 21f)
                lineTo(7.5f, 21f)
                arcTo(1.5f, 1.5f, 0f, false, true, 6f, 19.5f)
                lineTo(6f, 4.5f)
                arcTo(1.5f, 1.5f, 0f, false, true, 7.5f, 3f)
                close()
                moveTo(12f, 17.5f); lineTo(12f, 17.7f)
            }
        }
    }

    val Info: ImageVector by lazy {
        icon("Info") {
            strokePath {
                moveTo(12f, 3.5f)
                arcTo(8.5f, 8.5f, 0f, true, true, 11.99f, 3.5f)
                close()
                moveTo(12f, 11f); lineTo(12f, 16f)
                moveTo(12f, 7.8f); lineTo(12f, 8f)
            }
        }
    }

    val ChevronLeft: ImageVector by lazy {
        icon("ChevronLeft") {
            strokePath {
                moveTo(15f, 6f); lineTo(9f, 12f); lineTo(15f, 18f)
            }
        }
    }

    val FileText: ImageVector by lazy {
        icon("FileText") {
            strokePath {
                moveTo(6.5f, 3.5f); lineTo(14f, 3.5f); lineTo(18.5f, 8f)
                lineTo(18.5f, 19.5f)
                arcTo(1f, 1f, 0f, false, true, 17.5f, 20.5f)
                lineTo(6.5f, 20.5f)
                arcTo(1f, 1f, 0f, false, true, 5.5f, 19.5f)
                lineTo(5.5f, 4.5f)
                arcTo(1f, 1f, 0f, false, true, 6.5f, 3.5f)
                close()
                moveTo(14f, 3.5f); lineTo(14f, 8f); lineTo(18.5f, 8f)
                moveTo(9f, 12.5f); lineTo(15f, 12.5f)
                moveTo(9f, 16f); lineTo(13f, 16f)
            }
        }
    }

    val Lock: ImageVector by lazy {
        icon("Lock") {
            strokePath {
                moveTo(6f, 11f); lineTo(18f, 11f)
                arcTo(1.5f, 1.5f, 0f, false, true, 19.5f, 12.5f)
                lineTo(19.5f, 19f)
                arcTo(1.5f, 1.5f, 0f, false, true, 18f, 20.5f)
                lineTo(6f, 20.5f)
                arcTo(1.5f, 1.5f, 0f, false, true, 4.5f, 19f)
                lineTo(4.5f, 12.5f)
                arcTo(1.5f, 1.5f, 0f, false, true, 6f, 11f)
                close()
                moveTo(8f, 11f); lineTo(8f, 8f)
                arcTo(4f, 4f, 0f, false, true, 16f, 8f)
                lineTo(16f, 11f)
            }
        }
    }

    val Radio: ImageVector by lazy {
        icon("Radio") {
            strokePath {
                moveTo(12f, 10.5f)
                arcTo(1.5f, 1.5f, 0f, true, true, 11.99f, 10.5f)
                close()
                moveTo(8.5f, 8.5f)
                arcTo(5f, 5f, 0f, false, false, 8.5f, 15.5f)
                moveTo(15.5f, 8.5f)
                arcTo(5f, 5f, 0f, false, true, 15.5f, 15.5f)
                moveTo(5.7f, 5.7f)
                arcTo(9f, 9f, 0f, false, false, 5.7f, 18.3f)
                moveTo(18.3f, 5.7f)
                arcTo(9f, 9f, 0f, false, true, 18.3f, 18.3f)
            }
        }
    }
}
