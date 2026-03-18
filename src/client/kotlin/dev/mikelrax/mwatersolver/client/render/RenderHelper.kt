package dev.mikelrax.mwatersolver.client.render

import net.minecraft.client.MinecraftClient
import net.minecraft.client.render.RenderLayer
import net.minecraft.client.render.VertexConsumerProvider
import net.minecraft.client.util.math.MatrixStack
import net.minecraft.util.math.Vec3d
import org.joml.Quaternionf
import java.awt.Color

object RenderHelper {

    fun drawLabel(
        matrices: MatrixStack,
        consumers: VertexConsumerProvider,
        pos: Vec3d,
        text: String,
        camera: Vec3d,
        cameraOrientation: Quaternionf
    ) {
        val client = MinecraftClient.getInstance()
        val x = pos.x - camera.x
        val y = pos.y - camera.y
        val z = pos.z - camera.z

        matrices.push()
        matrices.translate(x, y, z)
        matrices.multiply(cameraOrientation)

        val scale = -0.025f
        matrices.scale(scale, scale, scale)

        val textRenderer = client.textRenderer
        val width = textRenderer.getWidth(text) / 2f
        val matrix = matrices.peek().positionMatrix

        textRenderer.draw(
            text,
            -width,
            0f,
            Color.WHITE.rgb,
            false,
            matrix,
            consumers,
            net.minecraft.client.font.TextRenderer.TextLayerType.SEE_THROUGH,
            0,
            0xF000F0
        )

        matrices.pop()
    }

    fun drawLine(
        matrices: MatrixStack,
        consumers: VertexConsumerProvider,
        pos1: Vec3d,
        pos2: Vec3d,
        color: Color,
        camera: Vec3d
    ) {
        val buffer = consumers.getBuffer(RenderLayer.getLines())
        val entry = matrices.peek()

        val dx = (pos2.x - pos1.x).toFloat()
        val dy = (pos2.y - pos1.y).toFloat()
        val dz = (pos2.z - pos1.z).toFloat()
        val length = Math.sqrt((dx * dx + dy * dy + dz * dz).toDouble()).toFloat()
        val nx = dx / length
        val ny = dy / length
        val nz = dz / length

        val r = color.red / 255f
        val g = color.green / 255f
        val b = color.blue / 255f
        val a = color.alpha / 255f

        val x1 = (pos1.x - camera.x).toFloat()
        val y1 = (pos1.y - camera.y).toFloat()
        val z1 = (pos1.z - camera.z).toFloat()
        val x2 = (pos2.x - camera.x).toFloat()
        val y2 = (pos2.y - camera.y).toFloat()
        val z2 = (pos2.z - camera.z).toFloat()

        buffer.vertex(entry, x1, y1, z1).color(r, g, b, a).normal(entry, nx, ny, nz)
        buffer.vertex(entry, x2, y2, z2).color(r, g, b, a).normal(entry, nx, ny, nz)
    }
}
