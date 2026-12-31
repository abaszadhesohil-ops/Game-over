package com.example.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Custom offline SVG-path vector icons styled for "شیفت هفتم" (aged brass, dark wood, phosphor green).
 * Zero emojis, zero external icon downloads.
 */
object ShopIcons {

    private fun outlineIcon(
        name: String,
        block: ImageVector.Builder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply(block).build()

    private fun ImageVector.Builder.stroke(
        pathData: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit,
        strokeWidth: Float = 1.85f,
        color: Color = Color.White
    ) {
        path(
            fill = null,
            stroke = SolidColor(color),
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = pathData
        )
    }

    private fun ImageVector.Builder.filled(
        pathData: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit,
        color: Color = Color.White,
        fillType: PathFillType = PathFillType.NonZero
    ) {
        path(
            fill = SolidColor(color),
            pathFillType = fillType,
            pathBuilder = pathData
        )
    }

    val Clock: ImageVector by lazy {
        outlineIcon("ShopClock") {
            stroke({
                moveTo(12f, 3.5f)
                arcTo(8.5f, 8.5f, 0f, true, true, 11.99f, 3.5f)
                close()
            })
            stroke({
                moveTo(12f, 7.2f); lineTo(12f, 12.2f); lineTo(15.6f, 14.3f)
            })
            stroke({ moveTo(12f, 1.5f); lineTo(12f, 3.5f) }, strokeWidth = 1.6f)
            stroke({ moveTo(9.5f, 1.5f); lineTo(14.5f, 1.5f) }, strokeWidth = 1.6f)
        }
    }

    val Coin: ImageVector by lazy {
        outlineIcon("ShopCoin") {
            stroke({
                moveTo(12f, 3f)
                arcTo(9f, 9f, 0f, true, true, 11.99f, 3f)
                close()
            })
            stroke({
                moveTo(12f, 6f)
                arcTo(6f, 6f, 0f, true, true, 11.99f, 6f)
                close()
            }, strokeWidth = 1.15f)
            stroke({
                moveTo(12f, 8.2f); lineTo(14.5f, 12f); lineTo(12f, 15.8f); lineTo(9.5f, 12f); close()
            }, strokeWidth = 1.4f)
        }
    }

    val SanityEye: ImageVector by lazy {
        outlineIcon("ShopSanityEye") {
            stroke({
                moveTo(2.5f, 12f)
                quadTo(12f, 4.2f, 21.5f, 12f)
                quadTo(12f, 19.8f, 2.5f, 12f)
                close()
            })
            stroke({
                moveTo(12f, 8.4f)
                arcTo(3.6f, 3.6f, 0f, true, true, 11.99f, 8.4f)
                close()
            }, strokeWidth = 1.5f)
            filled({
                moveTo(12f, 10.2f)
                arcTo(1.8f, 1.8f, 0f, true, true, 11.99f, 10.2f)
                close()
            })
        }
    }

    val DamageCrack: ImageVector by lazy {
        outlineIcon("ShopDamageCrack") {
            stroke({
                moveTo(12f, 2.5f)
                lineTo(20.5f, 6f)
                lineTo(19f, 14.5f)
                lineTo(12f, 21.2f)
                lineTo(5f, 14.5f)
                lineTo(3.5f, 6f)
                close()
            })
            stroke({
                moveTo(12.2f, 6f); lineTo(10.2f, 10.8f); lineTo(13.8f, 12f); lineTo(11.3f, 17.6f)
            }, strokeWidth = 1.7f)
        }
    }

    val PauseBars: ImageVector by lazy {
        outlineIcon("ShopPauseBars") {
            stroke({ moveTo(7.5f, 5f); lineTo(10f, 5f); lineTo(10f, 19f); lineTo(7.5f, 19f); close() })
            stroke({ moveTo(14f, 5f); lineTo(16.5f, 5f); lineTo(16.5f, 19f); lineTo(14f, 19f); close() })
        }
    }

    val DiaryBook: ImageVector by lazy {
        outlineIcon("ShopDiaryBook") {
            stroke({
                moveTo(5f, 3.5f); lineTo(18f, 3.5f); lineTo(19.5f, 5f); lineTo(19.5f, 20.5f)
                lineTo(6.5f, 20.5f); lineTo(5f, 19f); close()
            })
            stroke({ moveTo(8.2f, 3.5f); lineTo(8.2f, 20.5f) }, strokeWidth = 1.35f)
            stroke({ moveTo(11f, 8f); lineTo(16.5f, 8f) }, strokeWidth = 1.4f)
            stroke({ moveTo(11f, 11.5f); lineTo(16.5f, 11.5f) }, strokeWidth = 1.4f)
            stroke({ moveTo(11f, 15f); lineTo(14.5f, 15f) }, strokeWidth = 1.4f)
        }
    }

    val Flashlight: ImageVector by lazy {
        outlineIcon("ShopFlashlight") {
            stroke({
                moveTo(4f, 16f); lineTo(11.5f, 8.5f); lineTo(14f, 11f); lineTo(6.5f, 18.5f); close()
            })
            stroke({
                moveTo(11.5f, 8.5f); lineTo(14.5f, 5.5f); lineTo(18f, 9f); lineTo(14f, 11f)
            })
            stroke({ moveTo(17.5f, 4f); lineTo(20f, 3f) }, strokeWidth = 1.5f)
            stroke({ moveTo(19.5f, 7f); lineTo(22f, 6.5f) }, strokeWidth = 1.5f)
            stroke({ moveTo(19.5f, 10.5f); lineTo(21.5f, 11.5f) }, strokeWidth = 1.5f)
        }
    }

    val HideMask: ImageVector by lazy {
        outlineIcon("ShopHideMask") {
            stroke({
                moveTo(3f, 12f)
                quadTo(12f, 5f, 21f, 12f)
                quadTo(12f, 19f, 3f, 12f)
                close()
            })
            stroke({ moveTo(4f, 4f); lineTo(20f, 20f) }, strokeWidth = 2f)
        }
    }

    val CounterStore: ImageVector by lazy {
        outlineIcon("ShopCounterStore") {
            stroke({ moveTo(3f, 9.5f); lineTo(21f, 9.5f); lineTo(19.5f, 4f); lineTo(4.5f, 4f); close() })
            stroke({ moveTo(5f, 9.5f); lineTo(5f, 20f); lineTo(19f, 20f); lineTo(19f, 9.5f) })
            stroke({ moveTo(9.5f, 20f); lineTo(9.5f, 13.5f); lineTo(14.5f, 13.5f); lineTo(14.5f, 20f) })
        }
    }

    val DoorArch: ImageVector by lazy {
        outlineIcon("ShopDoorArch") {
            stroke({
                moveTo(6f, 21f); lineTo(6f, 9f)
                arcTo(6f, 6f, 0f, false, true, 18f, 9f)
                lineTo(18f, 21f); close()
            })
            stroke({ moveTo(3.5f, 21f); lineTo(20.5f, 21f) })
            filled({
                moveTo(15f, 12.2f)
                arcTo(1.1f, 1.1f, 0f, true, true, 14.99f, 12.2f)
                close()
            })
        }
    }

    val HallwayKey: ImageVector by lazy {
        outlineIcon("ShopHallwayKey") {
            stroke({
                moveTo(7.5f, 12f)
                arcTo(4f, 4f, 0f, true, true, 7.49f, 12f)
                close()
            })
            stroke({ moveTo(11.5f, 12f); lineTo(21f, 12f) })
            stroke({ moveTo(17f, 12f); lineTo(17f, 16f) })
            stroke({ moveTo(20f, 12f); lineTo(20f, 15.2f) })
        }
    }

    val CrtMonitor: ImageVector by lazy {
        outlineIcon("ShopCrtMonitor") {
            stroke({
                moveTo(3.5f, 4.5f); lineTo(20.5f, 4.5f); lineTo(20.5f, 16.5f); lineTo(3.5f, 16.5f); close()
            })
            stroke({
                moveTo(6f, 7f); lineTo(18f, 7f); lineTo(18f, 14f); lineTo(6f, 14f); close()
            }, strokeWidth = 1.2f)
            stroke({ moveTo(9f, 16.5f); lineTo(8f, 20f); lineTo(16f, 20f); lineTo(15f, 16.5f) })
            stroke({ moveTo(8.5f, 10.5f); lineTo(11.5f, 10.5f) }, strokeWidth = 1.35f)
        }
    }

    val FridgeSnow: ImageVector by lazy {
        outlineIcon("ShopFridgeSnow") {
            stroke({ moveTo(6f, 3f); lineTo(18f, 3f); lineTo(18f, 21f); lineTo(6f, 21f); close() })
            stroke({ moveTo(6f, 10f); lineTo(18f, 10f) })
            stroke({ moveTo(15f, 5.5f); lineTo(15f, 8f) }, strokeWidth = 1.6f)
            stroke({ moveTo(15f, 12.5f); lineTo(15f, 16.5f) }, strokeWidth = 1.6f)
        }
    }

    val ShelfCrate: ImageVector by lazy {
        outlineIcon("ShopShelfCrate") {
            stroke({ moveTo(3.5f, 5f); lineTo(20.5f, 5f) })
            stroke({ moveTo(3.5f, 12.5f); lineTo(20.5f, 12.5f) })
            stroke({ moveTo(3.5f, 20f); lineTo(20.5f, 20f) })
            stroke({ moveTo(5.5f, 3f); lineTo(5.5f, 21.5f) })
            stroke({ moveTo(18.5f, 3f); lineTo(18.5f, 21.5f) })
            stroke({ moveTo(8f, 8f); lineTo(11.5f, 8f); lineTo(11.5f, 12.5f); lineTo(8f, 12.5f); close() }, strokeWidth = 1.3f)
            stroke({ moveTo(13f, 15.5f); lineTo(16.5f, 15.5f); lineTo(16.5f, 20f); lineTo(13f, 20f); close() }, strokeWidth = 1.3f)
        }
    }

    val BasementStairs: ImageVector by lazy {
        outlineIcon("ShopBasementStairs") {
            stroke({
                moveTo(3f, 6f); lineTo(8f, 6f); lineTo(8f, 10.5f); lineTo(13f, 10.5f)
                lineTo(13f, 15f); lineTo(18f, 15f); lineTo(18f, 19.5f); lineTo(21f, 19.5f)
            })
            stroke({ moveTo(4f, 19.5f); lineTo(12f, 19.5f) }, strokeWidth = 1.4f)
            stroke({ moveTo(4f, 15f); lineTo(8.5f, 15f) }, strokeWidth = 1.4f)
        }
    }

    val ValveWheel: ImageVector by lazy {
        outlineIcon("ShopValveWheel") {
            stroke({
                moveTo(12f, 4f)
                arcTo(8f, 8f, 0f, true, true, 11.99f, 4f)
                close()
            })
            stroke({
                moveTo(12f, 9.5f)
                arcTo(2.5f, 2.5f, 0f, true, true, 11.99f, 9.5f)
                close()
            }, strokeWidth = 1.4f)
            stroke({ moveTo(12f, 4f); lineTo(12f, 9.5f) })
            stroke({ moveTo(12f, 14.5f); lineTo(12f, 20f) })
            stroke({ moveTo(4f, 12f); lineTo(9.5f, 12f) })
            stroke({ moveTo(14.5f, 12f); lineTo(20f, 12f) })
        }
    }

    val PlayArrow: ImageVector by lazy {
        outlineIcon("ShopPlayArrow") {
            filled({
                moveTo(7f, 4.5f); lineTo(19.5f, 12f); lineTo(7f, 19.5f); close()
            })
        }
    }

    val Refresh: ImageVector by lazy {
        outlineIcon("ShopRefresh") {
            stroke({
                moveTo(19.2f, 9.5f)
                arcTo(7.5f, 7.5f, 0f, true, false, 18.8f, 15.5f)
            })
            stroke({ moveTo(19.5f, 5f); lineTo(19.5f, 9.8f); lineTo(14.8f, 9.8f) })
        }
    }

    val SparkStar: ImageVector by lazy {
        outlineIcon("ShopSparkStar") {
            stroke({
                moveTo(12f, 2.8f)
                lineTo(14.2f, 9.8f)
                lineTo(21.2f, 12f)
                lineTo(14.2f, 14.2f)
                lineTo(12f, 21.2f)
                lineTo(9.8f, 14.2f)
                lineTo(2.8f, 12f)
                lineTo(9.8f, 9.8f)
                close()
            })
        }
    }

    val SettingsGear: ImageVector by lazy {
        outlineIcon("ShopSettingsGear") {
            stroke({
                moveTo(12f, 8.5f)
                arcTo(3.5f, 3.5f, 0f, true, true, 11.99f, 8.5f)
                close()
            })
            stroke({
                moveTo(12f, 2.8f); lineTo(13.6f, 5.2f); lineTo(16.5f, 4.6f); lineTo(16.9f, 7.4f)
                lineTo(19.7f, 8.5f); lineTo(18.5f, 11.2f); lineTo(20f, 13.7f); lineTo(17.7f, 15.5f)
                lineTo(17.4f, 18.4f); lineTo(14.6f, 18.3f); lineTo(13f, 20.8f); lineTo(10.5f, 19.6f)
                lineTo(8f, 20.8f); lineTo(6.9f, 18.1f); lineTo(4.1f, 17.5f); lineTo(4.6f, 14.6f)
                lineTo(2.8f, 12.4f); lineTo(4.5f, 10f); lineTo(4.1f, 7.1f); lineTo(6.9f, 6.7f)
                lineTo(8.3f, 4.1f); lineTo(10.8f, 5.2f); close()
            }, strokeWidth = 1.6f)
        }
    }

    val ModelCube: ImageVector by lazy {
        outlineIcon("ShopModelCube") {
            stroke({
                moveTo(12f, 2.8f); lineTo(20f, 7.4f); lineTo(20f, 16.6f); lineTo(12f, 21.2f)
                lineTo(4f, 16.6f); lineTo(4f, 7.4f); close()
            })
            stroke({ moveTo(4f, 7.4f); lineTo(12f, 12f); lineTo(20f, 7.4f) })
            stroke({ moveTo(12f, 12f); lineTo(12f, 21.2f) })
        }
    }

    val WarningSkull: ImageVector by lazy {
        outlineIcon("ShopWarningSkull") {
            stroke({
                moveTo(6.5f, 14.5f)
                curveTo(5f, 13f, 4.8f, 10.5f, 5.2f, 8.2f)
                curveTo(5.8f, 4.5f, 8.7f, 2.8f, 12f, 2.8f)
                curveTo(15.3f, 2.8f, 18.2f, 4.5f, 18.8f, 8.2f)
                curveTo(19.2f, 10.5f, 19f, 13f, 17.5f, 14.5f)
                lineTo(16.5f, 19.2f); lineTo(7.5f, 19.2f); close()
            })
            filled({
                moveTo(9.1f, 9.6f)
                arcTo(1.5f, 1.5f, 0f, true, true, 9.09f, 9.6f)
                close()
            })
            filled({
                moveTo(14.9f, 9.6f)
                arcTo(1.5f, 1.5f, 0f, true, true, 14.89f, 9.6f)
                close()
            })
            stroke({ moveTo(10f, 16.2f); lineTo(10f, 19f) }, strokeWidth = 1.4f)
            stroke({ moveTo(12f, 16.2f); lineTo(12f, 19f) }, strokeWidth = 1.4f)
            stroke({ moveTo(14f, 16.2f); lineTo(14f, 19f) }, strokeWidth = 1.4f)
        }
    }

    val CheckSeal: ImageVector by lazy {
        outlineIcon("ShopCheckSeal") {
            stroke({
                moveTo(12f, 3f)
                arcTo(9f, 9f, 0f, true, true, 11.99f, 3f)
                close()
            })
            stroke({ moveTo(8f, 12.2f); lineTo(10.8f, 15f); lineTo(16.2f, 9.2f) }, strokeWidth = 2.1f)
        }
    }

    val CrossX: ImageVector by lazy {
        outlineIcon("ShopCrossX") {
            stroke({ moveTo(6.2f, 6.2f); lineTo(17.8f, 17.8f) }, strokeWidth = 2.1f)
            stroke({ moveTo(17.8f, 6.2f); lineTo(6.2f, 17.8f) }, strokeWidth = 2.1f)
        }
    }

    val Phone: ImageVector by lazy {
        outlineIcon("ShopPhone") {
            stroke({
                moveTo(6.5f, 4f); lineTo(9.5f, 4f); lineTo(11f, 8.2f); lineTo(8.8f, 10f)
                quadTo(10.8f, 13.8f, 14f, 15.2f)
                lineTo(15.8f, 13f); lineTo(20f, 14.5f); lineTo(20f, 17.5f)
                quadTo(19.5f, 20.5f, 15.5f, 19.5f)
                quadTo(7.5f, 17f, 4.5f, 8.5f)
                quadTo(3.5f, 4.5f, 6.5f, 4f)
                close()
            })
        }
    }

    val HandDeliver: ImageVector by lazy {
        outlineIcon("ShopHandDeliver") {
            stroke({
                moveTo(4f, 13f); lineTo(8.5f, 13f); lineTo(11.5f, 10.5f)
                lineTo(16.5f, 10.5f); lineTo(19.5f, 12.5f)
                lineTo(15.5f, 16.5f); lineTo(8.5f, 17.5f); lineTo(4f, 16.5f); close()
            })
            stroke({ moveTo(12f, 4f); lineTo(12f, 8.5f) }, strokeWidth = 1.6f)
            stroke({ moveTo(9.5f, 6.5f); lineTo(12f, 8.5f); lineTo(14.5f, 6.5f) }, strokeWidth = 1.6f)
        }
    }

    val BanishSalt: ImageVector by lazy {
        outlineIcon("ShopBanishSalt") {
            stroke({
                moveTo(12f, 3f); lineTo(20f, 19f); lineTo(4f, 19f); close()
            })
            stroke({ moveTo(12f, 8f); lineTo(12f, 13f) }, strokeWidth = 1.8f)
            filled({
                moveTo(12f, 15.5f)
                arcTo(1.1f, 1.1f, 0f, true, true, 11.99f, 15.5f)
                close()
            })
        }
    }

    val MirrorFlip: ImageVector by lazy {
        outlineIcon("ShopMirrorFlip") {
            stroke({ moveTo(4f, 7f); lineTo(9.5f, 12f); lineTo(4f, 17f); close() })
            stroke({ moveTo(20f, 7f); lineTo(14.5f, 12f); lineTo(20f, 17f); close() })
            stroke({ moveTo(12f, 3.5f); lineTo(12f, 20.5f) }, strokeWidth = 1.4f)
        }
    }

    val PowerBolt: ImageVector by lazy {
        outlineIcon("ShopPowerBolt") {
            stroke({
                moveTo(13.5f, 2.5f); lineTo(5.5f, 13f); lineTo(11.5f, 13f)
                lineTo(10.5f, 21.5f); lineTo(18.5f, 11f); lineTo(12.5f, 11f); close()
            })
        }
    }

    val Bell: ImageVector by lazy {
        outlineIcon("ShopBell") {
            stroke({
                moveTo(6f, 16.5f); lineTo(18f, 16.5f); lineTo(16.8f, 14f)
                lineTo(16.8f, 10f)
                arcTo(4.8f, 4.8f, 0f, false, false, 7.2f, 10f)
                lineTo(7.2f, 14f); close()
            })
            stroke({ moveTo(10f, 18.8f); quadTo(12f, 21f, 14f, 18.8f) })
            stroke({ moveTo(12f, 3f); lineTo(12f, 5.2f) })
        }
    }

    val RadioWave: ImageVector by lazy {
        outlineIcon("ShopRadioWave") {
            stroke({ moveTo(4f, 10f); lineTo(20f, 10f); lineTo(20f, 20f); lineTo(4f, 20f); close() })
            stroke({ moveTo(7f, 10f); lineTo(15f, 4f) })
            stroke({
                moveTo(8.5f, 13f)
                arcTo(2f, 2f, 0f, true, true, 8.49f, 13f)
                close()
            }, strokeWidth = 1.4f)
            stroke({ moveTo(13f, 13.5f); lineTo(17.5f, 13.5f) }, strokeWidth = 1.4f)
            stroke({ moveTo(13f, 16.5f); lineTo(17.5f, 16.5f) }, strokeWidth = 1.4f)
        }
    }

    val TeaCup: ImageVector by lazy {
        outlineIcon("ShopTeaCup") {
            stroke({
                moveTo(5f, 9f); lineTo(16f, 9f); lineTo(15f, 17f)
                quadTo(10.5f, 19.5f, 6f, 17f); close()
            })
            stroke({ moveTo(16f, 11f); quadTo(19.5f, 11f, 19f, 13.8f); quadTo(18.5f, 15.8f, 15.4f, 15.6f) })
            stroke({ moveTo(8.5f, 4.5f); quadTo(7.5f, 6f, 8.5f, 7.2f) }, strokeWidth = 1.4f)
            stroke({ moveTo(12f, 4f); quadTo(11f, 5.8f, 12f, 7.2f) }, strokeWidth = 1.4f)
        }
    }

    val BottleDark: ImageVector by lazy {
        outlineIcon("ShopBottleDark") {
            stroke({ moveTo(9.5f, 3f); lineTo(14.5f, 3f); lineTo(14.5f, 6.5f); lineTo(17.5f, 10.5f); lineTo(17.5f, 20f); lineTo(6.5f, 20f); lineTo(6.5f, 10.5f); lineTo(9.5f, 6.5f); close() })
            stroke({ moveTo(9.5f, 6.5f); lineTo(14.5f, 6.5f) }, strokeWidth = 1.3f)
            stroke({ moveTo(7.5f, 14f); lineTo(16.5f, 14f) }, strokeWidth = 1.3f)
        }
    }

    val BackArrow: ImageVector by lazy {
        outlineIcon("ShopBackArrow") {
            stroke({ moveTo(9f, 6f); lineTo(15f, 12f); lineTo(9f, 18f) })
            stroke({ moveTo(15f, 12f); lineTo(4.5f, 12f) })
        }
    }

    val RotateScreen: ImageVector by lazy {
        outlineIcon("ShopRotateScreen") {
            stroke({
                moveTo(4f, 11f); lineTo(4f, 18f); lineTo(15f, 18f); lineTo(15f, 11f); close()
            }, strokeWidth = 1.7f)
            stroke({
                moveTo(10f, 5.5f)
                arcTo(6.5f, 6.5f, 0f, false, true, 19.5f, 11.5f)
            }, strokeWidth = 1.7f)
            stroke({
                moveTo(17.5f, 8.8f); lineTo(19.6f, 11.8f); lineTo(21.4f, 8.6f)
            }, strokeWidth = 1.7f)
        }
    }

    val CompassMove: ImageVector by lazy {
        outlineIcon("ShopCompassMove") {
            stroke({
                moveTo(12f, 3f)
                arcTo(9f, 9f, 0f, true, true, 11.99f, 3f)
                close()
            })
            stroke({
                moveTo(9f, 15f); lineTo(10.8f, 9.8f); lineTo(15.5f, 8.5f); lineTo(13.2f, 13.5f); close()
            }, strokeWidth = 1.55f)
            filled({
                moveTo(12f, 11.2f)
                arcTo(0.8f, 0.8f, 0f, true, true, 11.99f, 11.2f)
                close()
            })
        }
    }

    val ShieldLock: ImageVector by lazy {
        outlineIcon("ShopShieldLock") {
            stroke({
                moveTo(12f, 2.8f)
                lineTo(19.5f, 6f)
                lineTo(18.6f, 13.8f)
                quadTo(16.8f, 18.6f, 12f, 21.2f)
                quadTo(7.2f, 18.6f, 5.4f, 13.8f)
                lineTo(4.5f, 6f)
                close()
            })
            stroke({
                moveTo(9.5f, 11.5f); lineTo(14.5f, 11.5f); lineTo(14.5f, 15.8f); lineTo(9.5f, 15.8f); close()
            }, strokeWidth = 1.5f)
            stroke({
                moveTo(10.3f, 11.5f); lineTo(10.3f, 9.8f)
                arcTo(1.7f, 1.7f, 0f, false, true, 13.7f, 9.8f)
                lineTo(13.7f, 11.5f)
            }, strokeWidth = 1.5f)
        }
    }

    val ExportBackup: ImageVector by lazy {
        outlineIcon("ShopExportBackup") {
            stroke({ moveTo(12f, 4f); lineTo(12f, 14.8f) })
            stroke({ moveTo(8.2f, 11f); lineTo(12f, 14.8f); lineTo(15.8f, 11f) })
            stroke({ moveTo(4.5f, 16.5f); lineTo(4.5f, 19.5f); lineTo(19.5f, 19.5f); lineTo(19.5f, 16.5f) })
        }
    }

    val ImportRestore: ImageVector by lazy {
        outlineIcon("ShopImportRestore") {
            stroke({ moveTo(12f, 14.8f); lineTo(12f, 4f) })
            stroke({ moveTo(8.2f, 7.8f); lineTo(12f, 4f); lineTo(15.8f, 7.8f) })
            stroke({ moveTo(4.5f, 16.5f); lineTo(4.5f, 19.5f); lineTo(19.5f, 19.5f); lineTo(19.5f, 16.5f) })
        }
    }
}
