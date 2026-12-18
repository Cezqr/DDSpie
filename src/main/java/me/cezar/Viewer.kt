package me.cezar

import me.cezar.dds.DirectDrawSurface
import me.cezar.shader.Shader
import org.lwjgl.glfw.Callbacks.glfwFreeCallbacks
import org.lwjgl.glfw.GLFW.*
import org.lwjgl.glfw.GLFWDropCallback
import org.lwjgl.nanovg.NanoVGGL3.*
import org.lwjgl.opengl.GL
import org.lwjgl.opengl.GL11.*
import org.lwjgl.opengl.GL12.*
import org.lwjgl.opengl.GL13.*
import org.lwjgl.opengl.GL30.*
import org.lwjgl.system.MemoryUtil
import java.awt.Color
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.*

class Viewer {

    var surface: DirectDrawSurface? = null

    private var window: Long = 0
    private var vg: Long = 0
    private var texture: Int = 0
    private var vao: Int = 0
    private lateinit var shader: Shader
    private lateinit var checkShader: Shader
    private var fontId: Int = -1

    private var width: Int = 1280
    private var height: Int = 720

    private var zoom: Float = 1f
    private var panX: Float = 0f
    private var panY: Float = 0f

    private var dragging: Boolean = false
    private var dragStartX: Double = 0.0
    private var dragStartY: Double = 0.0
    private var dragStartPanX: Float = 0f
    private var dragStartPanY: Float = 0f

    private val clear: Color = Color(63, 63, 63)
    private val sidebar = Sidebar()

    fun run() {
        init()
        while (!glfwWindowShouldClose(window)) { render(); glfwPollEvents() }
        finish()
    }

    fun init() {
        glfwInit()
        glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE)
        glfwWindowHint(GLFW_RESIZABLE, GLFW_TRUE)
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 4)
        glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 1)
        glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE)
        glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GLFW_TRUE)
        glfwWindowHint(GLFW_STENCIL_BITS, 8)

        window = glfwCreateWindow(width, height, "DDSpie", MemoryUtil.NULL, MemoryUtil.NULL)
        glfwMakeContextCurrent(window)
        glfwSwapInterval(1)

        glfwSetFramebufferSizeCallback(window) { _, nw, nh -> width = nw; height = nh; render() }
        glfwSetWindowRefreshCallback(window) { render() }

        glfwSetMouseButtonCallback(window) { w, button, action, _ ->
            val mx = DoubleArray(1); val my = DoubleArray(1)
            glfwGetCursorPos(w, mx, my)
            val x = mx[0].roundToInt(); val y = my[0].roundToInt()
            val overImage = x < width - sidebar.uiWidth(width)
            when (button) {
                GLFW_MOUSE_BUTTON_LEFT if action == GLFW_PRESS -> {
                    if (overImage) {
                        if (surface != null) {
                            dragging = true
                            dragStartX = mx[0]; dragStartY = my[0]
                            dragStartPanX = panX; dragStartPanY = panY
                        }
                    } else sidebar.handleClick(x, y, width, height, surface)
                }
                GLFW_MOUSE_BUTTON_LEFT if action == GLFW_RELEASE -> dragging = false
                GLFW_MOUSE_BUTTON_RIGHT if action == GLFW_PRESS && overImage -> {
                    if (surface != null) { zoom = 1f; panX = 0f; panY = 0f }
                }
            }
        }

        glfwSetCursorPosCallback(window) { _, cx, cy ->
            if (dragging) {
                panX = dragStartPanX + (cx - dragStartX).toFloat()
                panY = dragStartPanY - (cy - dragStartY).toFloat()
            }
        }

        glfwSetScrollCallback(window) { w, _, dy ->
            if (dy == 0.0) return@glfwSetScrollCallback
            val mx = DoubleArray(1); val my = DoubleArray(1)
            glfwGetCursorPos(w, mx, my)
            val consumed = sidebar.handleScroll(mx[0].toInt(), my[0].toInt(), width, height, dy.toFloat(), surface)
            if (!consumed && surface != null) {
                handleZoom(mx[0].toFloat(), my[0].toFloat(), dy.toFloat())
            }
        }

        glfwSetDropCallback(window) { _, count, names ->
            if (count <= 0) return@glfwSetDropCallback
            val path = GLFWDropCallback.getName(names, 0)
            try {
                val buf = ByteBuffer.wrap(File(path).readBytes()).order(ByteOrder.LITTLE_ENDIAN)
                val newSurface = DirectDrawSurface(buf)
                if (newSurface.surfaces.isEmpty()) throw IllegalStateException("No surface data")
                loadSurface(newSurface)
                sidebar.hasError = false
                sidebar.errorMessage = "-"
            } catch (e: Exception) {
                sidebar.errorMessage = e.message?.takeIf { it.isNotEmpty() } ?: e.javaClass.name
                sidebar.hasError = true
            }
        }

        GL.createCapabilities()
        vg = nvgCreate(NVG_ANTIALIAS or NVG_STENCIL_STROKES)
        fontId = sidebar.loadFont(vg)

        val fw = IntArray(1); val fh = IntArray(1)
        glfwGetFramebufferSize(window, fw, fh)
        width = fw[0]; height = fh[0]
        glViewport(0, 0, width, height)
        glClearColor(clear.red / 255f, clear.green / 255f, clear.blue / 255f, clear.alpha / 255f)

        texture = glGenTextures()
        glBindTexture(GL_TEXTURE_2D, texture)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST)

        vao = glGenVertexArrays()
        shader = Shader("main").also { it.load() }
        checkShader = Shader("check").also { it.load() }
        glfwShowWindow(window)
    }

    private fun uploadTextures(newSurface: DirectDrawSurface) {
        glBindTexture(GL_TEXTURE_2D, texture)
        for (i in newSurface.surfaces.indices) {
            glCompressedTexImage2D(
                GL_TEXTURE_2D, i, newSurface.glFormat,
                newSurface.surfaceWidths[i], newSurface.surfaceHeights[i], 0, newSurface.surfaces[i]
            )
        }
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_BASE_LEVEL, 0)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAX_LEVEL, max(0, newSurface.surfaces.size - 1))
    }

    private fun loadSurface(newSurface: DirectDrawSurface) {
        surface = newSurface
        uploadTextures(newSurface)
        sidebar.resetForNewSurface()
        zoom = 1f; panX = 0f; panY = 0f
    }

    fun finish() {
        shader.delete()
        checkShader.delete()
        nvgDelete(vg)
        glDeleteTextures(texture)
        glDeleteVertexArrays(vao)
        glfwFreeCallbacks(window)
        glfwDestroyWindow(window)
        glfwTerminate()
    }

    private fun baseFitSize(availW: Int, availH: Int, curW: Int, curH: Int): Pair<Float, Float> {
        val texAspect = curW.toFloat() / curH
        val availAspect = availW.toFloat() / availH
        return if (availAspect > texAspect) availH.toFloat().let { it * texAspect to it }
        else availW.toFloat().let { it to it / texAspect }
    }

    private fun handleZoom(mx: Float, my: Float, dy: Float) {
        val surf = surface ?: return
        val availW = max(1, width - sidebar.uiWidth(width))
        val availH = max(1, height)
        val mip = sidebar.selectedMip.coerceIn(0, surf.surfaces.size - 1)
        val (baseFitW, baseFitH) = baseFitSize(availW, availH, surf.surfaceWidths[mip], surf.surfaceHeights[mip])

        val oldZW = baseFitW * zoom
        val oldZH = baseFitH * zoom
        val oldFX = availW / 2f + panX - oldZW / 2f
        val oldFY = availH / 2f + panY - oldZH / 2f
        val myGL = height - my
        val fx = (mx - oldFX) / oldZW
        val fy = (myGL - oldFY) / oldZH

        val newZoom = (zoom * ZOOM_STEP.toDouble().pow(dy.toDouble()))
            .toFloat().coerceIn(ZOOM_MIN, ZOOM_MAX)
        if (abs(newZoom - zoom) < 1e-6f) return

        val newZW = baseFitW * newZoom
        val newZH = baseFitH * newZoom
        panX = (mx - fx * newZW) - availW / 2f + newZW / 2f
        panY = (myGL - fy * newZH) - availH / 2f + newZH / 2f
        zoom = newZoom
    }

    fun render() {
        glClear(GL_COLOR_BUFFER_BIT or GL_STENCIL_BUFFER_BIT)
        val uiW = sidebar.uiWidth(width)
        val surf = surface

        if (surf != null) {
            val mip = sidebar.selectedMip.coerceIn(0, surf.surfaces.size - 1)
            val availW = max(1, width - uiW)
            val availH = max(1, height)
            val (baseFitW, baseFitH) = baseFitSize(availW, availH, surf.surfaceWidths[mip], surf.surfaceHeights[mip])

            val zoomedW = max(1f, baseFitW * zoom)
            val zoomedH = max(1f, baseFitH * zoom)
            val imgXf = availW / 2f + panX - zoomedW / 2f
            val imgYf = availH / 2f + panY - zoomedH / 2f

            val scX = floor(imgXf.toDouble()).toInt().coerceIn(0, availW)
            val scY = floor(imgYf.toDouble()).toInt().coerceIn(0, availH)
            val scR = ceil((imgXf + zoomedW).toDouble()).toInt().coerceIn(0, availW)
            val scT = ceil((imgYf + zoomedH).toDouble()).toInt().coerceIn(0, availH)
            val scW = scR - scX
            val scH = scT - scY

            if (scW > 0 && scH > 0) {
                glEnable(GL_SCISSOR_TEST)
                glScissor(scX, scY, scW, scH)
                glViewport(0, 0, availW, availH)
                glBindVertexArray(vao)

                val uvScaleX = availW.toFloat() / zoomedW
                val uvScaleY = availH.toFloat() / zoomedH
                val uvOffX = -imgXf / zoomedW
                val uvOffY = (imgYf + zoomedH - availH) / zoomedH

                if (sidebar.showCheckerboard) {
                    checkShader.bind()
                    checkShader.setUniform2f("origin", imgXf, imgYf)
                    checkShader.setUniform1f("checkSize", 16f)
                    checkShader.setUniform2f("uvScale", uvScaleX, uvScaleY)
                    checkShader.setUniform2f("uvOffset", uvOffX, uvOffY)
                    glDrawArrays(GL_TRIANGLES, 0, 3)
                }

                glEnable(GL_BLEND)
                glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)
                glBindTexture(GL_TEXTURE_2D, texture)
                glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_BASE_LEVEL, mip)
                val filter = if (sidebar.linearFiltering) GL_LINEAR else GL_NEAREST
                glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, filter)
                glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, filter)

                shader.bind()
                shader.setUniform1i("inTexture", 0)
                shader.setUniform1i("channelMode", sidebar.selectedChannel)
                shader.setUniform1i("channelColorMode", if (sidebar.grayscaleChannels) 0 else 1)
                shader.setUniform2f("uvScale", uvScaleX, uvScaleY)
                shader.setUniform2f("uvOffset", uvOffX, uvOffY)
                glDrawArrays(GL_TRIANGLES, 0, 3)

                glDisable(GL_SCISSOR_TEST)
            }
        }

        glViewport(0, 0, width, height)
        val mx = DoubleArray(1); val my = DoubleArray(1)
        glfwGetCursorPos(window, mx, my)
        sidebar.render(vg, fontId, width, height, surf, mx[0].toInt(), my[0].toInt())
        glfwSwapBuffers(window)
    }

    companion object {
        const val ZOOM_MIN   = 0.1f
        const val ZOOM_MAX   = 32f
        const val ZOOM_STEP  = 1.15f
    }

}