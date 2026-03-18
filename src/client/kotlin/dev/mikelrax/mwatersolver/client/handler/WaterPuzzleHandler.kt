package dev.mikelrax.mwatersolver.client.handler

import com.google.gson.JsonParser
import dev.mikelrax.mwatersolver.client.render.RenderHelper
import kotlinx.coroutines.*
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents
import net.fabricmc.fabric.api.event.player.UseBlockCallback
import net.minecraft.block.Blocks
import net.minecraft.block.entity.ChestBlockEntity
import net.minecraft.client.MinecraftClient
import net.minecraft.text.Text
import net.minecraft.util.ActionResult
import net.minecraft.util.Formatting
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.Direction
import net.minecraft.util.math.Vec3d
import java.awt.Color
import java.util.concurrent.Executors
import kotlin.coroutines.CoroutineContext

object WaterPuzzleHandler : CoroutineScope {

    override val coroutineContext: CoroutineContext =
        Executors.newFixedThreadPool(2).asCoroutineDispatcher() + SupervisorJob()

    private val waterSolutions = JsonParser.parseReader(
        WaterPuzzleHandler::class.java.getResourceAsStream("/watertimes.json")!!.reader()
    ).asJsonObject

    private var chestPos: BlockPos? = null
    private var roomFacing: Direction? = null
    private var prevInWaterRoom = false
    private var inWaterRoom = false
    private var variant = -1
    private var extendedSlots = ""
    private var ticks = 0
    private var solutions = mutableMapOf<LeverBlock, DoubleArray>()
    private var openedWater = -1L
    private var job: Job? = null

    fun register() {
        ClientTickEvents.START_CLIENT_TICK.register { onClientTick() }
        WorldRenderEvents.END_MAIN.register { onWorldRender(it) }
        UseBlockCallback.EVENT.register { player, world, hand, hitResult ->
            onBlockInteract(hitResult.blockPos)
            ActionResult.PASS
        }
    }

    fun reset() {
        chestPos = null
        roomFacing = null
        prevInWaterRoom = false
        inWaterRoom = false
        variant = -1
        extendedSlots = ""
        ticks = 0
        solutions.clear()
        openedWater = -1L
        LeverBlock.entries.forEach { it.clickCount = 0 }
    }

    private fun onClientTick() {
        if (LocationHandler.location != "dungeon") return
        val client = MinecraftClient.getInstance()
        val player = client.player ?: return
        val world = client.world ?: return

        if (ticks % 20 == 0) {
            if (variant == -1 && (job == null || job?.isCancelled == true || job?.isCompleted == true)) {
                job = launch {
                    prevInWaterRoom = inWaterRoom
                    inWaterRoom = false

                    val playerPos = player.blockPos
                    val nearPiston = BlockPos.iterate(
                        playerPos.add(-13, 54 - playerPos.y, -13),
                        playerPos.add(13, 54 - playerPos.y, 13)
                    ).any { world.getBlockState(it).block == Blocks.STICKY_PISTON }

                    if (!nearPiston) {
                        solutions.clear()
                        variant = -1
                        return@launch
                    }

                    val xRange = playerPos.x - 25..playerPos.x + 25
                    val zRange = playerPos.z - 25..playerPos.z + 25

                    world.getBlockEntities()
                        .filter { entry ->
                            val pos = entry.pos
                            entry is ChestBlockEntity &&
                                    pos.y == 56 &&
                                    pos.x in xRange && pos.z in zRange &&
                                    world.getBlockState(pos.down()).block == Blocks.STONE &&
                                    world.getBlockState(pos.up(2)).block == Blocks.BLUE_STAINED_GLASS
                        }
                        .firstOrNull()
                        ?.let { chest ->
                            for (horizontal in Direction.Type.HORIZONTAL) {
                                val opposite = world.getBlockState(
                                    chest.pos.offset(horizontal.opposite, 3).down(2)
                                ).block
                                val facing = world.getBlockState(
                                    chest.pos.offset(horizontal, 2)
                                ).block
                                if (opposite == Blocks.STICKY_PISTON && facing == Blocks.STONE) {
                                    chestPos = chest.pos
                                    roomFacing = horizontal
                                    break
                                }
                            }
                        }

                    if (chestPos == null) return@launch

                    val pistonHead = BlockPos.iterate(
                        playerPos.add(-25, 82 - playerPos.y, -25),
                        playerPos.add(25, 82 - playerPos.y, 25)
                    ).firstOrNull { world.getBlockState(it).block == Blocks.PISTON_HEAD } ?: return@launch

                    inWaterRoom = true
                    if (prevInWaterRoom) return@launch

                    var foundGold = false
                    var foundClay = false
                    var foundEmerald = false
                    var foundQuartz = false
                    var foundDiamond = false

                    for (pos in BlockPos.iterate(
                        pistonHead.add(1, 78 - pistonHead.y, 1),
                        pistonHead.add(-1, 77 - pistonHead.y, -1)
                    )) {
                        when (world.getBlockState(pos).block) {
                            Blocks.GOLD_BLOCK -> foundGold = true
                            Blocks.TERRACOTTA -> foundClay = true
                            Blocks.EMERALD_BLOCK -> foundEmerald = true
                            Blocks.QUARTZ_BLOCK -> foundQuartz = true
                            Blocks.DIAMOND_BLOCK -> foundDiamond = true
                        }
                    }

                    variant = when {
                        foundGold && foundClay -> 0
                        foundEmerald && foundQuartz -> 1
                        foundQuartz && foundDiamond -> 2
                        foundGold && foundQuartz -> 3
                        else -> -1
                    }

                    for (value in WoolColor.entries) {
                        if (value.isExtended) {
                            extendedSlots += value.ordinal.toString()
                        }
                    }

                    if (extendedSlots.length != 3) {
                        extendedSlots = ""
                        inWaterRoom = false
                        prevInWaterRoom = false
                        variant = -1
                        return@launch
                    }

                    player.sendMessage(
                        Text.literal("${Formatting.AQUA}[WS] ${Formatting.RESET}Variant: $variant:$extendedSlots:${roomFacing?.name}"),
                        false
                    )

                    solutions.clear()
                    val solutionObj = waterSolutions[variant.toString()].asJsonObject[extendedSlots].asJsonObject
                    for ((block, times) in solutionObj.entrySet()) {
                        val lever = when (block) {
                            "minecraft:quartz_block" -> LeverBlock.QUARTZ
                            "minecraft:gold_block" -> LeverBlock.GOLD
                            "minecraft:coal_block" -> LeverBlock.COAL
                            "minecraft:diamond_block" -> LeverBlock.DIAMOND
                            "minecraft:emerald_block" -> LeverBlock.EMERALD
                            "minecraft:terracotta" -> LeverBlock.CLAY
                            "minecraft:water" -> LeverBlock.WATER
                            else -> LeverBlock.NONE
                        }
                        solutions[lever] = times.asJsonArray.map { it.asDouble }.toDoubleArray()
                    }
                }
            }
            ticks = 0
        }
        ticks++
    }

    private fun onWorldRender(context: WorldRenderContext) {
        val chest = chestPos ?: return
        val client = MinecraftClient.getInstance()
        val player = client.player ?: return
        if (player.squaredDistanceTo(chest.x.toDouble(), chest.y.toDouble(), chest.z.toDouble()) > 625) return

        val solution = solutions
            .flatMap { (lever, times) -> times.drop(lever.clickCount).map { lever to it } }
            .sortedBy { (lever, time) -> time + if (lever == LeverBlock.WATER) 0.01 else 0.0 }

        if (solution.isEmpty()) return

        val cameraState = context.worldState().cameraRenderState
        val camera = cameraState.pos
        val matrices = context.matrices()
        val consumers = context.consumers()
        val cameraOrientation = cameraState.orientation
        val (firstLever, _) = solution.first()

        val firstLeverPos = firstLever.getLeverPos() ?: return
        RenderHelper.drawLine(
            matrices,
            consumers,
            camera,
            Vec3d.ofCenter(firstLeverPos),
            Color.GREEN,
            camera
        )

        if (solution.size > 1) {
            val (secondLever, _) = solution[1]
            if (firstLever != secondLever) {
                val secondLeverPos = secondLever.getLeverPos() ?: return
                RenderHelper.drawLine(
                    matrices,
                    consumers,
                    Vec3d.ofCenter(firstLeverPos),
                    Vec3d.ofCenter(secondLeverPos),
                    Color.YELLOW,
                    camera
                )
            }
        }

        for ((i, sol) in solution.withIndex()) {
            val (lever, time) = sol
            val leverPos = lever.getLeverPos() ?: continue

            val actualTime = if (openedWater == -1L) {
                time
            } else {
                time - (System.currentTimeMillis() - openedWater) / 1000.0
            }

            val displayText = if (actualTime <= 0.0) {
                if (lever == LeverBlock.WATER && i != 0) {
                    "${Formatting.RED}${Formatting.BOLD}CLICK ME!"
                } else {
                    "${Formatting.GREEN}${Formatting.BOLD}CLICK ME!"
                }
            } else {
                "${Formatting.YELLOW}${"%.2f".format(actualTime)}s"
            }

            val j = solution.count { it.first == lever && it.second < time }

            RenderHelper.drawLabel(
                matrices,
                consumers,
                Vec3d.ofCenter(leverPos).add(0.0, (j - lever.clickCount) * 0.5 + 1.0, 0.0),
                displayText,
                camera,
                cameraOrientation
            )
        }
    }

    private fun onBlockInteract(pos: BlockPos) {
        if (solutions.isEmpty()) return
        for (value in LeverBlock.entries) {
            val leverPos = value.getLeverPos() ?: continue
            if (leverPos == pos) {
                value.clickCount++
                if (value == LeverBlock.WATER && openedWater == -1L) {
                    openedWater = System.currentTimeMillis()
                }
            }
        }
    }

    enum class WoolColor {
        PURPLE,
        ORANGE,
        BLUE,
        GREEN,
        RED;

        val isExtended: Boolean
            get() {
                val chest = chestPos ?: return false
                val facing = roomFacing ?: return false
                val world = MinecraftClient.getInstance().world ?: return false
                return world.getBlockState(chest.offset(facing.opposite, 3 + ordinal)).block.let {
                    it == Blocks.WHITE_WOOL || it == Blocks.ORANGE_WOOL || it == Blocks.MAGENTA_WOOL ||
                            it == Blocks.LIGHT_BLUE_WOOL || it == Blocks.YELLOW_WOOL || it == Blocks.LIME_WOOL ||
                            it == Blocks.PINK_WOOL || it == Blocks.GRAY_WOOL || it == Blocks.LIGHT_GRAY_WOOL ||
                            it == Blocks.CYAN_WOOL || it == Blocks.PURPLE_WOOL || it == Blocks.BLUE_WOOL ||
                            it == Blocks.BROWN_WOOL || it == Blocks.GREEN_WOOL || it == Blocks.RED_WOOL ||
                            it == Blocks.BLACK_WOOL
                }
            }
    }

    enum class LeverBlock(var clickCount: Int = 0) {
        QUARTZ,
        GOLD,
        COAL,
        DIAMOND,
        EMERALD,
        CLAY,
        WATER,
        NONE;

        fun getLeverPos(): BlockPos? {
            val chest = chestPos ?: return null
            val facing = roomFacing ?: return null
            return if (this == WATER) {
                chest.offset(facing.opposite, 17).up(4)
            } else {
                val shiftBy = ordinal % 3 * 5
                val leverSide = if (ordinal < 3) facing.rotateYClockwise() else facing.rotateYCounterclockwise()
                chest.up(5)
                    .offset(leverSide.opposite, 6)
                    .offset(facing.opposite, 2 + shiftBy)
                    .offset(leverSide)
            }
        }
    }
}
