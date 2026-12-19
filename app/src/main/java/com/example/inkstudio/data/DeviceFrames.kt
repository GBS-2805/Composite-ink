package com.example.inkstudio.data

/**
 * Real device mockup geometry for artboard presets. Units match the artboard
 * (dp): the artboard itself is the screen, and the frame is drawn around it.
 */
enum class DeviceKind { PHONE, TABLET, LAPTOP }

enum class DeviceCutoutType { ISLAND, NOTCH, PUNCH, NONE, FLIP_COVER }

data class DeviceCutout(
    val type: DeviceCutoutType,
    val width: Float = 0f,
    val height: Float = 0f,
    /** Distance from the top edge of the screen. */
    val top: Float = 0f,
    val radius: Float = 0f
)

data class DeviceButton(
    /** "left", "right" or "top". */
    val side: String,
    /** From the screen top for left/right buttons, from the screen left for top buttons. */
    val offset: Float,
    val length: Float
)

data class DeviceHomeIndicator(
    val width: Float,
    val height: Float,
    val bottom: Float,
    /** Horizontal shift from the screen centre (Flip7 cover keeps it left of the cameras). */
    val offsetX: Float = 0f
)

data class DeviceBase(
    /** Hinge gap between the lid bottom and the deck. */
    val thickness: Float,
    val height: Float,
    /** Extra deck width on each side of the lid. */
    val spread: Float,
    val trackpadWidth: Float,
    val trackpadHeight: Float
)

data class DeviceFrame(
    val id: String,
    val name: String,
    val kind: DeviceKind,
    val bezel: Float,
    val bezelBottom: Float,
    val screenRadius: Float,
    /** Top screen corner radius when it differs from the bottom (Flip7 cover). */
    val screenRadiusTop: Float? = null,
    /** Width of the fold hinge spine outside the left edge (0 when unfolded). */
    val hinge: Float = 0f,
    /** Metal rim thickness outside the black glass bezel. */
    val rim: Float,
    val body: String,
    val rimEdge: String,
    val glass: String,
    val cutout: DeviceCutout,
    /** Small front camera dot in the bezel. */
    val cameraDot: Boolean,
    /** Bezel side that holds the camera dot: "top" (default), "left" or "right". */
    val cameraDotSide: String = "top",
    val homeIndicator: DeviceHomeIndicator?,
    val buttons: List<DeviceButton>,
    val base: DeviceBase?
)

data class DeviceMargins(val left: Float, val top: Float, val right: Float, val bottom: Float)

/** Frame colours a user can put on any device frame. */
data class DeviceFinish(val id: String, val name: String, val body: String, val rimEdge: String)

object DeviceFrames {
    /** How far a side/top button sticks out past the metal frame. */
    const val BUTTON_OUT = 4.5f

    val FINISHES: List<DeviceFinish> = listOf(
        DeviceFinish("silver", "Silver", "#C9CDD3", "#F2F3F5"),
        DeviceFinish("graphite", "Graphite", "#3A3C40", "#8A8E95"),
        DeviceFinish("gold", "Gold", "#C7A56A", "#EAD3A2"),
        DeviceFinish("blue", "Blue", "#3D5A80", "#9AB7D8")
    )

    private fun iphoneButton(offset: Float, length: Float) = DeviceButton("left", offset, length)
    private fun rightButton(offset: Float, length: Float) = DeviceButton("right", offset, length)
    private fun topButton(offset: Float, length: Float) = DeviceButton("top", offset, length)

    private fun iphone(
        id: String,
        name: String,
        buttons: List<DeviceButton>,
        body: String = "#9A958E",
        rimEdge: String = "#D6D0C7"
    ) = DeviceFrame(
        id = id,
        name = name,
        kind = DeviceKind.PHONE,
        bezel = 11f,
        bezelBottom = 11f,
        screenRadius = 55f,
        rim = 4f,
        body = body,
        rimEdge = rimEdge,
        glass = "#08080A",
        cutout = DeviceCutout(DeviceCutoutType.ISLAND, width = 126f, height = 37f, top = 11f, radius = 18.5f),
        cameraDot = false,
        homeIndicator = DeviceHomeIndicator(134f, 5f, 8f),
        buttons = buttons,
        base = null
    )

    val ALL: Map<String, DeviceFrame> = listOf(
        iphone(
            "iphone-15-pro",
            "iPhone 15 Pro",
            listOf(
                iphoneButton(110f, 26f),
                iphoneButton(162f, 52f),
                iphoneButton(226f, 52f),
                rightButton(200f, 86f)
            )
        ),
        iphone(
            "iphone-15-pro-max",
            "iPhone 15 Pro Max",
            listOf(
                iphoneButton(118f, 28f),
                iphoneButton(174f, 56f),
                iphoneButton(242f, 56f),
                rightButton(216f, 94f)
            )
        ),
        iphone(
            "iphone-16",
            "iPhone 16",
            listOf(
                iphoneButton(110f, 26f),
                iphoneButton(162f, 52f),
                iphoneButton(226f, 52f),
                rightButton(258f, 36f)
            ),
            body = "#4C8E8A",
            rimEdge = "#9CC9C5"
        ),
        iphone(
            "iphone-16-pro",
            "iPhone 16 Pro",
            listOf(
                iphoneButton(112f, 28f),
                iphoneButton(166f, 56f),
                iphoneButton(232f, 56f),
                rightButton(268f, 38f)
            ),
            body = "#B49B7F",
            rimEdge = "#E0CDB4"
        ),
        iphone(
            "iphone-16-pro-max",
            "iPhone 16 Pro Max",
            listOf(
                iphoneButton(120f, 30f),
                iphoneButton(178f, 60f),
                iphoneButton(248f, 60f),
                rightButton(286f, 42f)
            ),
            body = "#B49B7F",
            rimEdge = "#E0CDB4"
        ),
        DeviceFrame(
            id = "pixel-9",
            name = "Google Pixel 9",
            kind = DeviceKind.PHONE,
            bezel = 10f,
            bezelBottom = 10f,
            screenRadius = 28f,
            rim = 3.5f,
            body = "#43474C",
            rimEdge = "#9BA1A8",
            glass = "#08090A",
            cutout = DeviceCutout(DeviceCutoutType.PUNCH, width = 12f, height = 12f, top = 10f, radius = 6f),
            cameraDot = false,
            homeIndicator = DeviceHomeIndicator(108f, 4f, 8f),
            buttons = listOf(rightButton(150f, 74f), rightButton(238f, 44f)),
            base = null
        ),
        DeviceFrame(
            id = "galaxy-s25",
            name = "Samsung Galaxy S25",
            kind = DeviceKind.PHONE,
            bezel = 9f,
            bezelBottom = 9f,
            screenRadius = 26f,
            rim = 3f,
            body = "#2C3A4D",
            rimEdge = "#7C8DA4",
            glass = "#070708",
            cutout = DeviceCutout(DeviceCutoutType.PUNCH, width = 11f, height = 11f, top = 9f, radius = 5.5f),
            cameraDot = false,
            homeIndicator = DeviceHomeIndicator(108f, 4f, 8f),
            buttons = listOf(rightButton(120f, 66f), rightButton(200f, 44f)),
            base = null
        ),
        DeviceFrame(
            id = "pixel-8",
            name = "Google Pixel 8",
            kind = DeviceKind.PHONE,
            bezel = 10f,
            bezelBottom = 10f,
            screenRadius = 28f,
            rim = 3.5f,
            body = "#3C4043",
            rimEdge = "#8A9097",
            glass = "#08090A",
            cutout = DeviceCutout(DeviceCutoutType.PUNCH, width = 12f, height = 12f, top = 10f, radius = 6f),
            cameraDot = false,
            homeIndicator = DeviceHomeIndicator(108f, 4f, 8f),
            buttons = listOf(rightButton(150f, 74f), rightButton(238f, 44f)),
            base = null
        ),
        DeviceFrame(
            id = "galaxy-s24",
            name = "Samsung Galaxy S24",
            kind = DeviceKind.PHONE,
            bezel = 9f,
            bezelBottom = 9f,
            screenRadius = 26f,
            rim = 3f,
            body = "#44464B",
            rimEdge = "#959AA1",
            glass = "#070708",
            cutout = DeviceCutout(DeviceCutoutType.PUNCH, width = 11f, height = 11f, top = 9f, radius = 5.5f),
            cameraDot = false,
            homeIndicator = DeviceHomeIndicator(108f, 4f, 8f),
            buttons = listOf(rightButton(120f, 66f), rightButton(200f, 44f)),
            base = null
        ),
        // Unfolded main screen: 1080 x 2520 px at 480 dpi (3x) = 360 x 840 dp.
        DeviceFrame(
            id = "galaxy-z-flip7",
            name = "Samsung Galaxy Z Flip7",
            kind = DeviceKind.PHONE,
            bezel = 8f,
            bezelBottom = 8f,
            screenRadius = 22f,
            rim = 3.5f,
            body = "#3E4045",
            rimEdge = "#8E9298",
            glass = "#08080A",
            cutout = DeviceCutout(DeviceCutoutType.PUNCH, width = 24f, height = 24f, top = 10f, radius = 12f),
            cameraDot = false,
            homeIndicator = DeviceHomeIndicator(108f, 4f, 8f),
            buttons = listOf(rightButton(150f, 64f), rightButton(240f, 48f)),
            base = null
        ),
        // Folded cover screen: 948 x 1048 px at 420 dpi (2.625x) = 361.14 x 399.24 dp.
        // Sharp top corners (6.1 dp), large bottom corners (41.14 dp), and the
        // dual camera + flash island cut out of the bottom-right corner.
        DeviceFrame(
            id = "galaxy-z-flip7-cover",
            name = "Samsung Galaxy Z Flip7 Cover",
            kind = DeviceKind.PHONE,
            bezel = 5f,
            bezelBottom = 6f,
            screenRadius = 41.14f,
            screenRadiusTop = 6.14f,
            hinge = 7f,
            rim = 3f,
            body = "#3E4045",
            rimEdge = "#8E9298",
            glass = "#08080A",
            cutout = DeviceCutout(DeviceCutoutType.FLIP_COVER, width = 198.1f, height = 83.81f, top = 315.43f, radius = 28f),
            cameraDot = false,
            homeIndicator = DeviceHomeIndicator(96f, 4f, 8f, offsetX = -98f),
            buttons = listOf(rightButton(74f, 46f), rightButton(136f, 36f)),
            base = null
        ),
        DeviceFrame(
            id = "ipad-pro-11-m4",
            name = "iPad Pro 11-inch (M4)",
            kind = DeviceKind.TABLET,
            bezel = 18f,
            bezelBottom = 18f,
            screenRadius = 24f,
            rim = 4f,
            body = "#57585C",
            rimEdge = "#A2A4AA",
            glass = "#08080A",
            cutout = DeviceCutout(DeviceCutoutType.NONE),
            cameraDot = true,
            homeIndicator = DeviceHomeIndicator(134f, 5f, 8f),
            buttons = listOf(topButton(600f, 56f), topButton(672f, 36f), topButton(720f, 36f)),
            base = null
        ),
        DeviceFrame(
            id = "galaxy-tab-s9",
            name = "Samsung Galaxy Tab S9",
            kind = DeviceKind.TABLET,
            bezel = 16f,
            bezelBottom = 16f,
            screenRadius = 18f,
            rim = 4f,
            body = "#3E3F42",
            rimEdge = "#8E9298",
            glass = "#08080A",
            cutout = DeviceCutout(DeviceCutoutType.NONE),
            cameraDot = true,
            homeIndicator = DeviceHomeIndicator(108f, 4f, 8f),
            buttons = listOf(rightButton(92f, 52f), rightButton(156f, 76f)),
            base = null
        ),
        DeviceFrame(
            id = "ipad-pro-11-m4-landscape",
            name = "iPad Pro 11-inch (M4) Landscape",
            kind = DeviceKind.TABLET,
            bezel = 18f,
            bezelBottom = 18f,
            screenRadius = 24f,
            rim = 4f,
            body = "#57585C",
            rimEdge = "#A2A4AA",
            glass = "#08080A",
            cutout = DeviceCutout(DeviceCutoutType.NONE),
            cameraDot = true,
            cameraDotSide = "right",
            homeIndicator = DeviceHomeIndicator(134f, 5f, 8f),
            buttons = listOf(rightButton(600f, 56f), rightButton(672f, 36f), rightButton(720f, 36f)),
            base = null
        ),
        DeviceFrame(
            id = "galaxy-tab-s9-landscape",
            name = "Samsung Galaxy Tab S9 Landscape",
            kind = DeviceKind.TABLET,
            bezel = 16f,
            bezelBottom = 16f,
            screenRadius = 18f,
            rim = 4f,
            body = "#3E3F42",
            rimEdge = "#8E9298",
            glass = "#08080A",
            cutout = DeviceCutout(DeviceCutoutType.NONE),
            cameraDot = true,
            cameraDotSide = "right",
            homeIndicator = DeviceHomeIndicator(108f, 4f, 8f),
            buttons = listOf(topButton(92f, 52f), topButton(156f, 76f)),
            base = null
        ),
        DeviceFrame(
            id = "macbook-air-13-m3",
            name = "MacBook Air 13-inch (M3)",
            kind = DeviceKind.LAPTOP,
            bezel = 16f,
            bezelBottom = 18f,
            screenRadius = 14f,
            rim = 4f,
            body = "#C7C1B7",
            rimEdge = "#EEE9DF",
            glass = "#08080A",
            cutout = DeviceCutout(DeviceCutoutType.NOTCH, width = 88f, height = 22f, top = 0f, radius = 10f),
            cameraDot = false,
            homeIndicator = null,
            buttons = emptyList(),
            base = DeviceBase(thickness = 10f, height = 44f, spread = 110f, trackpadWidth = 360f, trackpadHeight = 22f)
        ),
        DeviceFrame(
            id = "macbook-pro-14-m3",
            name = "MacBook Pro 14-inch (M3)",
            kind = DeviceKind.LAPTOP,
            bezel = 15f,
            bezelBottom = 17f,
            screenRadius = 14f,
            rim = 4f,
            body = "#44464A",
            rimEdge = "#8D9096",
            glass = "#08080A",
            cutout = DeviceCutout(DeviceCutoutType.NOTCH, width = 88f, height = 22f, top = 0f, radius = 10f),
            cameraDot = false,
            homeIndicator = null,
            buttons = emptyList(),
            base = DeviceBase(thickness = 12f, height = 48f, spread = 120f, trackpadWidth = 380f, trackpadHeight = 24f)
        )
    ).associateBy { it.id }

    fun find(deviceId: String?): DeviceFrame? =
        if (deviceId.isNullOrBlank()) null else ALL[deviceId]

    /** Applies a frame colour; an unknown or blank finish keeps the model's own colour. */
    fun withFinish(frame: DeviceFrame, finishId: String?): DeviceFrame {
        val finish = FINISHES.firstOrNull { it.id == finishId } ?: return frame
        return frame.copy(body = finish.body, rimEdge = finish.rimEdge)
    }

    /** The frame for an artboard: its device model plus the chosen frame colour. */
    fun forArtboard(deviceId: String?, finishId: String? = null): DeviceFrame? =
        find(deviceId)?.let { withFinish(it, finishId) }

    fun margins(frame: DeviceFrame): DeviceMargins {
        val leftButton = frame.buttons.any { it.side == "left" }
        val rightButton = frame.buttons.any { it.side == "right" }
        val topButton = frame.buttons.any { it.side == "top" }
        val base = frame.base
        return DeviceMargins(
            left = frame.bezel + (if (leftButton) BUTTON_OUT else 0f) + frame.hinge,
            right = frame.bezel + if (rightButton) BUTTON_OUT else 0f,
            top = frame.bezel + if (topButton) BUTTON_OUT else 0f,
            bottom = frame.bezelBottom + if (base != null) base.thickness + base.height else 0f
        )
    }

    /** Screen fill for a device artboard: its own background, else the canvas base. */
    fun screenFillHex(backgroundHex: String, themeDark: Boolean): String =
        if (backgroundHex.isNotBlank() && !backgroundHex.equals("transparent", true)) {
            backgroundHex
        } else if (themeDark) "#161616" else "#F7F7F8"

    /** True when the hex color is dark; false when it cannot be parsed. */
    fun isDarkHex(hex: String): Boolean {
        val h = hex.removePrefix("#")
        val full = when (h.length) {
            3 -> h.map { "$it$it" }.joinToString("")
            6 -> h
            else -> return false
        }
        val r = full.substring(0, 2).toIntOrNull(16) ?: return false
        val g = full.substring(2, 4).toIntOrNull(16) ?: return false
        val b = full.substring(4, 6).toIntOrNull(16) ?: return false
        return 0.299 * r + 0.587 * g + 0.114 * b < 130
    }
}
