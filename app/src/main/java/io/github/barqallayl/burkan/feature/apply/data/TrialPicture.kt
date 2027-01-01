package io.github.barqallayl.burkan.feature.apply.data

import android.graphics.Color
import android.graphics.HardwareRenderer
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RenderEffect
import android.graphics.RenderNode
import android.graphics.Shader
import android.hardware.HardwareBuffer
import android.media.ImageReader

/**
 * Draws one small picture nobody sees, with the renderer this process started with: text, a gradient, rounded corners
 * and a blur, which is what the launcher and System UI are made of. Returns once it is drawn, and never does where the
 * graphics driver crashes.
 */
internal fun drawTrialPicture() {
    val usage = HardwareBuffer.USAGE_GPU_COLOR_OUTPUT or HardwareBuffer.USAGE_GPU_SAMPLED_IMAGE
    ImageReader.newInstance(SIZE, SIZE, PixelFormat.RGBA_8888, 2, usage).use { image ->
        val node = RenderNode("probe").apply {
            setPosition(0, 0, SIZE, SIZE)
            setRenderEffect(RenderEffect.createBlurEffect(BLUR, BLUR, Shader.TileMode.CLAMP))
        }
        val side = SIZE.toFloat()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, side, side, Color.BLUE, Color.CYAN, Shader.TileMode.CLAMP)
            textSize = side / 2
        }
        node.beginRecording().run {
            drawRoundRect(0f, 0f, side, side, side / 4, side / 4, paint)
            drawText("B", side / 4, side / 2, paint)
        }
        node.endRecording()
        val renderer = HardwareRenderer()
        try {
            renderer.setSurface(image.surface)
            renderer.setContentRoot(node)
            renderer.createRenderRequest().setWaitForPresent(true).syncAndDraw()
        } finally {
            renderer.destroy()
        }
    }
}

private const val SIZE = 64
private const val BLUR = 4f
