package me.cezar

import me.cezar.dds.DirectDrawSurface
import org.lwjgl.BufferUtils
import org.lwjgl.nanovg.NVGColor
import org.lwjgl.nanovg.NanoVG.*
import java.nio.ByteBuffer
import kotlin.math.max
import kotlin.math.roundToInt

class Sidebar {

    var selectedMip = 0
    var selectedChannel = 0
    var showCheckerboard = false
    var grayscaleChannels = false
    var linearFiltering = false
    var mipScroll = 0f
    var errorMessage: String = "-"
        set(value) { field = value; invalidateInfoCache() }
    var hasError: Boolean = false
        set(value) { field = value; invalidateInfoCache() }

    private var cachedInfoRows: List<Pair<String, String>>? = null
    private var cachedSurface: DirectDrawSurface? = null

    private val nvgColor: NVGColor = NVGColor.create()

    fun uiWidth(windowWidth: Int): Int =
        (windowWidth * UI_WIDTH_RATIO).roundToInt()
            .coerceIn(UI_MIN_WIDTH, UI_MAX_WIDTH)
            .coerceAtMost(max(80, windowWidth - 1))

    fun uiScale(windowWidth: Int): Float = uiWidth(windowWidth) / UI_DESIGN_WIDTH

    fun invalidateInfoCache() { cachedInfoRows = null }

    fun resetForNewSurface() {
        selectedMip = 0
        selectedChannel = 0
        mipScroll = 0f
        invalidateInfoCache()
    }

    private fun infoRows(surface: DirectDrawSurface?): List<Pair<String, String>> {
        if (surface !== cachedSurface) { cachedInfoRows = null; cachedSurface = surface }
        return cachedInfoRows ?: buildList {
            if (surface == null) {
                add("Compression" to "-")
                add("Dimensions" to "-")
                add("Bytes" to "-")
                add("Block" to "-")
            } else {
                add("Compression" to "\"${surface.header.pixelFormat.fourCC}\" (${surface.format})")
                add("Dimensions" to "${surface.surfaceWidths[0]} x ${surface.surfaceHeights[0]}")
                add("Bytes" to "${surface.surfaceSizes.sum()}")
                add("Block" to "${surface.blockSize}")
            }
        }.also { cachedInfoRows = it }
    }

    private fun channelRowTopY(s: Float): Float =
        D_Y_INFO_TOP * s + INFO_ROW_COUNT * D_H_INFO_ROW * s + D_GAP_AFTER_INFO * s

    private fun toggleRowTopY(s: Float): Float =
        channelRowTopY(s) + D_H_CHANNEL_ROW * s + D_GAP_AFTER_CHANNEL * s

    private fun mipListTopY(s: Float): Float =
        toggleRowTopY(s) + TOGGLE_COUNT * D_H_TOGGLE_ROW * s + D_GAP_AFTER_TOGGLES * s

    fun loadFont(vg: Long): Int {
        try {
            Sidebar::class.java.getResourceAsStream("/font/Inter_24pt-Medium.ttf")?.use { stream ->
                val data = stream.readAllBytes()
                val bb = BufferUtils.createByteBuffer(data.size).apply { put(data).flip() }
                val id = nvgCreateFontMem(vg, "default", bb, false)
                if (id != -1) { FONT_BACKING = bb; return id }
            }
        } catch (_: Exception) { }
        return -1
    }

    fun render(vg: Long, fontId: Int, windowWidth: Int, windowHeight: Int, surface: DirectDrawSurface?, mouseX: Int, mouseY: Int) {
        nvgBeginFrame(vg, windowWidth.toFloat(), windowHeight.toFloat(), 1f)
        val uiW = uiWidth(windowWidth)
        val s = uiScale(windowWidth)
        val uiX = (windowWidth - uiW).toFloat()
        val pad = D_PAD * s

        nvgBeginPath(vg); nvgRect(vg, uiX, 0f, uiW.toFloat(), windowHeight.toFloat())
        nvgFillColor(vg, nvgRGBAf(0.13f, 0.13f, 0.13f, 1f, nvgColor)); nvgFill(vg)
        nvgBeginPath(vg); nvgRect(vg, uiX, 0f, max(1f, s), windowHeight.toFloat())
        nvgFillColor(vg, nvgRGBAf(0.07f, 0.07f, 0.07f, 1f, nvgColor)); nvgFill(vg)

        if (fontId == -1) { nvgEndFrame(vg); return }
        nvgFontFaceId(vg, fontId)


        nvgFontSize(vg, D_FONT_TITLE * s)
        nvgFillColor(vg, nvgRGBAf(1f, 1f, 1f, 1f, nvgColor))
        nvgTextAlign(vg, NVG_ALIGN_LEFT or NVG_ALIGN_TOP)
        nvgText(vg, uiX + pad, D_Y_TITLE * s, "DDSpie")

        if (surface == null) {
            val imageAreaW = windowWidth - uiW
            val msg = if (hasError) "Error: $errorMessage" else "Drop DDS here"
            nvgSave(vg)
            nvgScissor(vg, 0f, 0f, imageAreaW.toFloat(), windowHeight.toFloat())
            nvgFontSize(vg, D_FONT_TITLE * s * 0.7f)
            nvgFillColor(vg, if (hasError) nvgRGBAf(0.95f, 0.45f, 0.45f, 1f, nvgColor)
            else nvgRGBAf(0.55f, 0.55f, 0.55f, 1f, nvgColor))
            nvgTextAlign(vg, NVG_ALIGN_CENTER or NVG_ALIGN_MIDDLE)
            nvgScale(vg, 2f, 2f)
            nvgText(vg, imageAreaW / 4f, windowHeight / 4f, msg)
            nvgRestore(vg)
        }

        var y = D_Y_INFO_TOP * s
        for ((label, value) in infoRows(surface)) {
            val cy = y + D_H_INFO_ROW * s / 2f
            nvgFontSize(vg, D_FONT_LABEL * s)
            nvgFillColor(vg, nvgRGBAf(0.55f, 0.55f, 0.55f, 1f, nvgColor))
            nvgTextAlign(vg, NVG_ALIGN_LEFT or NVG_ALIGN_MIDDLE)
            nvgText(vg, uiX + pad, cy, label)

            nvgFontSize(vg, D_FONT_VALUE * s)
            nvgFillColor(vg, if (label == "Status" && hasError)
                nvgRGBAf(0.95f, 0.45f, 0.45f, 1f, nvgColor)
            else nvgRGBAf(0.92f, 0.92f, 0.92f, 1f, nvgColor))
            nvgTextAlign(vg, NVG_ALIGN_RIGHT or NVG_ALIGN_MIDDLE)
            nvgText(vg, uiX + uiW - pad, cy, value)
            y += D_H_INFO_ROW * s
        }

        val chTop = channelRowTopY(s)
        val chH = D_H_CHANNEL_ROW * s
        val chX0 = uiX + pad; val chX1 = uiX + uiW - pad
        val chGap = D_CHANNEL_GAP * s
        val chBtnW = (chX1 - chX0 - (CHANNEL_COUNT - 1) * chGap) / CHANNEL_COUNT

        for (i in 0 until CHANNEL_COUNT) {
            val bx = chX0 + i * (chBtnW + chGap)
            val selected = (i == selectedChannel)
            val hover = mouseX >= bx && mouseX < bx + chBtnW && mouseY >= chTop && mouseY < chTop + chH
            drawButton(vg, bx, chTop, chBtnW, chH, 5 * s, selected, hover)
            nvgFontSize(vg, D_FONT_CHANNEL * s)
            nvgFillColor(vg, if (selected) nvgRGBAf(1f, 1f, 1f, 1f, nvgColor)
            else nvgRGBAf(0.72f, 0.73f, 0.78f, 1f, nvgColor))
            nvgTextAlign(vg, NVG_ALIGN_CENTER or NVG_ALIGN_MIDDLE)
            nvgText(vg, bx + chBtnW / 2f, chTop + chH / 2f, CHANNEL_LABELS[i])
        }

        val togTop = toggleRowTopY(s)
        val togH = D_H_TOGGLE_ROW * s
        val togX = uiX + pad
        val togW = uiW - pad * 2
        drawCheckboxRow(vg, togX, togTop, togW, togH, s, "Checkerboard", showCheckerboard)
        drawCheckboxRow(vg, togX, togTop + togH, togW, togH, s, "Grayscale", grayscaleChannels)
        drawCheckboxRow(vg, togX, togTop + 2f * togH, togW, togH, s, "Linear", linearFiltering)

        if (surface != null) {
            val mipTop = mipListTopY(s)
            val mipRowH = D_H_MIP_ROW * s
            val rowLeft = uiX + pad - D_ROW_INSET * s
            val rowW = uiW - pad * 2 + D_ROW_INSET * s * 2
            val listH = max(0f, windowHeight - mipTop)
            val totalH = surface.surfaces.size * mipRowH
            val maxScroll = max(0f, totalH - listH)
            mipScroll = mipScroll.coerceIn(0f, maxScroll)

            if (listH > 0f) {
                nvgSave(vg)
                nvgScissor(vg, rowLeft, mipTop, rowW, listH)
                for (i in surface.surfaces.indices) {
                    val ry = mipTop + i * mipRowH - mipScroll
                    if (ry + mipRowH < mipTop) continue
                    if (ry >= windowHeight) break
                    val visH = mipRowH - 2 * s
                    val selected = (i == selectedMip)
                    val hover = mouseX >= rowLeft && mouseX < rowLeft + rowW &&
                            mouseY >= ry && mouseY < ry + visH
                    drawButton(vg, rowLeft, ry, rowW, visH, 4 * s, selected, hover)

                    val cy = ry + visH / 2f
                    nvgFontSize(vg, D_FONT_MIP_NAME * s)
                    nvgFillColor(vg, nvgRGBAf(1f, 1f, 1f, 1f, nvgColor))
                    nvgTextAlign(vg, NVG_ALIGN_LEFT or NVG_ALIGN_MIDDLE)
                    nvgText(vg, rowLeft + 16 * s, cy, "Mip $i")

                    nvgFontSize(vg, D_FONT_MIP_DETAIL * s)
                    nvgFillColor(vg, nvgRGBAf(0.68f, 0.68f, 0.68f, 1f, nvgColor))
                    nvgText(vg, rowLeft + 68 * s, cy, "${surface.surfaceWidths[i]} x ${surface.surfaceHeights[i]}")

                    nvgTextAlign(vg, NVG_ALIGN_RIGHT or NVG_ALIGN_MIDDLE)
                    nvgText(vg, rowLeft + rowW - 16 * s, cy, "${surface.surfaceSizes[i]} bytes")
                }
                nvgRestore(vg)

                if (maxScroll > 0f) {
                    val barW = 4 * s
                    val barX = uiX + uiW - 6 * s
                    val barH = listH * (listH / totalH)
                    val barY = mipTop + (mipScroll / maxScroll) * (listH - barH)
                    nvgBeginPath(vg)
                    nvgRoundedRect(vg, barX, barY, barW, barH, barW / 2f)
                    nvgFillColor(vg, nvgRGBAf(0.45f, 0.45f, 0.5f, 0.7f, nvgColor))
                    nvgFill(vg)
                }
            }
        }

        nvgEndFrame(vg)
    }

    fun handleClick(x: Int, y: Int, windowWidth: Int, windowHeight: Int, surface: DirectDrawSurface?) {
        val uiW = uiWidth(windowWidth)
        val s = uiScale(windowWidth)
        val uiX = windowWidth - uiW
        if (x < uiX) return

        val chTop = channelRowTopY(s)
        val chH = D_H_CHANNEL_ROW * s
        if (y >= chTop && y < chTop + chH) {
            val idx = channelButtonAt(x, windowWidth, s)
            if (idx >= 0) { selectedChannel = idx; return }
        }

        val togTop = toggleRowTopY(s)
        val togH = D_H_TOGGLE_ROW * s
        for (i in 0 until TOGGLE_COUNT) {
            val ty = togTop + i * togH
            if (ty >= windowHeight) break
            if (y >= ty && y < ty + togH) {
                when (i) {
                    0 -> showCheckerboard = !showCheckerboard
                    1 -> grayscaleChannels = !grayscaleChannels
                    2 -> linearFiltering = !linearFiltering
                }
                return
            }
        }

        if (surface == null) return

        val mipTop = mipListTopY(s)
        if (y < mipTop) return
        val mipRowH = D_H_MIP_ROW * s
        val rowLeft = uiX + D_PAD * s - D_ROW_INSET * s
        val rowW = uiW - D_PAD * s * 2 + D_ROW_INSET * s * 2

        for (i in surface.surfaces.indices) {
            val ry = mipTop + i * mipRowH - mipScroll
            val visH = mipRowH - 2 * s
            if (ry + visH <= mipTop) continue
            if (ry >= windowHeight) break
            if (x >= rowLeft && x < rowLeft + rowW && y >= ry && y < ry + visH) {
                selectedMip = i
                return
            }
        }
    }

    fun handleScroll(x: Int, y: Int, windowWidth: Int, windowHeight: Int, dy: Float, surface: DirectDrawSurface?): Boolean {
        val uiW = uiWidth(windowWidth)
        if (x < windowWidth - uiW) return false
        if (surface == null) return true
        val s = uiScale(windowWidth)
        if (y.toFloat() >= mipListTopY(s)) {
            scrollMipList(-dy * 40f * s, windowWidth, windowHeight, surface)
        }
        return true
    }

    private fun scrollMipList(delta: Float, windowWidth: Int, windowHeight: Int, surface: DirectDrawSurface) {
        val s = uiScale(windowWidth)
        val mipRowH = D_H_MIP_ROW * s
        val mipTop = mipListTopY(s)
        val availH = max(0f, windowHeight - mipTop)
        val maxScroll = max(0f, surface.surfaces.size * mipRowH - availH)
        mipScroll = (mipScroll + delta).coerceIn(0f, maxScroll)
    }

    private fun channelButtonAt(x: Int, windowWidth: Int, s: Float): Int {
        val uiW = uiWidth(windowWidth)
        val uiX = windowWidth - uiW
        val xStart = uiX + D_PAD * s
        val xEnd = uiX + uiW - D_PAD * s
        val gap = D_CHANNEL_GAP * s
        val btnW = (xEnd - xStart - (CHANNEL_COUNT - 1) * gap) / CHANNEL_COUNT
        for (i in 0 until CHANNEL_COUNT) {
            val bx = xStart + i * (btnW + gap)
            if (x >= bx && x < bx + btnW) return i
        }
        return -1
    }

    private fun drawButton(vg: Long, x: Float, y: Float, w: Float, h: Float, radius: Float, selected: Boolean, hover: Boolean) {
        nvgBeginPath(vg)
        nvgRoundedRect(vg, x, y, w, h, radius)
        when {
            selected -> nvgFillColor(vg, nvgRGBAf(0.22f, 0.40f, 0.72f, 1f, nvgColor))
            hover    -> nvgFillColor(vg, nvgRGBAf(0.24f, 0.24f, 0.28f, 1f, nvgColor))
            else     -> nvgFillColor(vg, nvgRGBAf(0.17f, 0.17f, 0.19f, 1f, nvgColor))
        }
        nvgFill(vg)
    }

    private fun drawCheckboxRow(vg: Long, x: Float, y: Float, w: Float, h: Float, s: Float, label: String, checked: Boolean) {
        nvgFontSize(vg, D_FONT_TOGGLE * s)
        nvgFillColor(vg, nvgRGBAf(0.92f, 0.93f, 0.96f, 1f, nvgColor))
        nvgTextAlign(vg, NVG_ALIGN_LEFT or NVG_ALIGN_MIDDLE)
        nvgText(vg, x, y + h / 2f, label)

        val boxSize = D_CHECKBOX_SIZE * s
        val bx = x + w - boxSize
        val by = y + (h - boxSize) / 2f

        nvgBeginPath(vg)
        nvgRoundedRect(vg, bx, by, boxSize, boxSize, 4 * s)
        nvgFillColor(vg, if (checked) nvgRGBAf(0.22f, 0.40f, 0.72f, 1f, nvgColor)
        else nvgRGBAf(0.17f, 0.17f, 0.19f, 1f, nvgColor))
        nvgFill(vg)

        nvgBeginPath(vg)
        nvgRoundedRect(vg, bx + 0.5f, by + 0.5f, boxSize - 1, boxSize - 1, 4 * s)
        nvgStrokeColor(vg, if (checked) nvgRGBAf(0.32f, 0.55f, 0.88f, 1f, nvgColor)
        else nvgRGBAf(0.32f, 0.32f, 0.36f, 1f, nvgColor))
        nvgStrokeWidth(vg, s)
        nvgStroke(vg)

        if (checked) {
            val cx = bx + boxSize / 2f
            val cy = by + boxSize / 2f
            nvgBeginPath(vg)
            nvgMoveTo(vg, cx - boxSize * 0.22f, cy)
            nvgLineTo(vg, cx - boxSize * 0.05f, cy + boxSize * 0.18f)
            nvgLineTo(vg, cx + boxSize * 0.22f, cy - boxSize * 0.18f)
            nvgStrokeColor(vg, nvgRGBAf(1f, 1f, 1f, 1f, nvgColor))
            nvgStrokeWidth(vg, 2f * s)
            nvgLineCap(vg, NVG_ROUND); nvgLineJoin(vg, NVG_ROUND)
            nvgStroke(vg)
        }
    }

    companion object {
        const val UI_DESIGN_WIDTH = 500f
        const val UI_WIDTH_RATIO  = 0.30f
        const val UI_MIN_WIDTH    = 280
        const val UI_MAX_WIDTH    = 720

        const val D_PAD                = 26f
        const val D_Y_TITLE            = 24f
        const val D_FONT_TITLE         = 30f
        const val D_Y_INFO_TOP         = 82f
        const val D_H_INFO_ROW         = 30f
        const val D_FONT_LABEL         = 14f
        const val D_FONT_VALUE         = 14f
        const val D_GAP_AFTER_INFO     = 26f
        const val INFO_ROW_COUNT       = 4

        const val D_H_CHANNEL_ROW      = 38f
        const val D_CHANNEL_GAP        = 6f
        const val D_FONT_CHANNEL       = 13f
        const val D_GAP_AFTER_CHANNEL  = 22f

        const val D_H_TOGGLE_ROW       = 32f
        const val D_FONT_TOGGLE        = 14f
        const val D_CHECKBOX_SIZE      = 20f
        const val D_GAP_AFTER_TOGGLES  = 24f
        const val TOGGLE_COUNT         = 3

        const val D_H_MIP_ROW          = 34f
        const val D_FONT_MIP_NAME      = 14f
        const val D_FONT_MIP_DETAIL    = 13f
        const val D_ROW_INSET          = 8f

        const val CHANNEL_COUNT        = 6
        val CHANNEL_LABELS             = arrayOf("RGBA", "RGB", "R", "G", "B", "A")

        private var FONT_BACKING: ByteBuffer? = null
    }

}