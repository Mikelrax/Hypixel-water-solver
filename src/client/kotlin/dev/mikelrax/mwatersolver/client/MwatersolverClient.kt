package dev.mikelrax.mwatersolver.client

import dev.mikelrax.mwatersolver.client.handler.LocationHandler
import dev.mikelrax.mwatersolver.client.handler.WaterPuzzleHandler
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.hypixel.modapi.HypixelModAPI
import net.hypixel.modapi.packet.impl.clientbound.event.ClientboundLocationPacket

class MwatersolverClient : ClientModInitializer {

    override fun onInitializeClient() {
        HypixelModAPI.getInstance().createHandler(ClientboundLocationPacket::class.java, LocationHandler)
        HypixelModAPI.getInstance().subscribeToEventPacket(ClientboundLocationPacket::class.java)

        WaterPuzzleHandler.register()

        ClientPlayConnectionEvents.DISCONNECT.register { _, _ ->
            WaterPuzzleHandler.reset()
        }
    }
}
