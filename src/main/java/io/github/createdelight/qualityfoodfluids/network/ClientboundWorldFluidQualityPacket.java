package io.github.createdelight.qualityfoodfluids.network;

import de.cadentem.quality_food.core.Quality;
import io.github.createdelight.qualityfoodfluids.world.WorldFluidQualityData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record ClientboundWorldFluidQualityPacket(ResourceLocation dimension, Action action, BlockPos pos, ResourceLocation fluidId, int quality) {
    public enum Action { SET, CLEAR, RESET_DIMENSION }

    public static ClientboundWorldFluidQualityPacket set(ResourceLocation dimension, BlockPos pos, ResourceLocation fluidId, Quality quality) {
        return new ClientboundWorldFluidQualityPacket(dimension, Action.SET, pos, fluidId, quality.level());
    }

    public static ClientboundWorldFluidQualityPacket clear(ResourceLocation dimension, BlockPos pos) {
        return new ClientboundWorldFluidQualityPacket(dimension, Action.CLEAR, pos, null, 0);
    }

    public static ClientboundWorldFluidQualityPacket reset(ResourceLocation dimension) {
        return new ClientboundWorldFluidQualityPacket(dimension, Action.RESET_DIMENSION, null, null, 0);
    }

    public static void encode(ClientboundWorldFluidQualityPacket packet, FriendlyByteBuf buffer) {
        buffer.writeResourceLocation(packet.dimension);
        buffer.writeEnum(packet.action);
        if (packet.action != Action.RESET_DIMENSION) {
            buffer.writeBlockPos(packet.pos);
        }
        if (packet.action == Action.SET) {
            buffer.writeResourceLocation(packet.fluidId);
            buffer.writeVarInt(packet.quality);
        }
    }

    public static ClientboundWorldFluidQualityPacket decode(FriendlyByteBuf buffer) {
        ResourceLocation dimension = buffer.readResourceLocation();
        return switch (buffer.readEnum(Action.class)) {
            case RESET_DIMENSION -> reset(dimension);
            case CLEAR -> clear(dimension, buffer.readBlockPos());
            case SET -> set(dimension, buffer.readBlockPos(), buffer.readResourceLocation(), Quality.get(buffer.readVarInt()));
        };
    }

    public void apply() {
        if (action == Action.RESET_DIMENSION) {
            WorldFluidQualityData.resetClientDimension(dimension);
        } else {
            WorldFluidQualityData.applyClientSync(dimension, pos, fluidId, Quality.get(quality), action == Action.CLEAR);
        }
    }

    public static void handle(ClientboundWorldFluidQualityPacket packet, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ctx.enqueueWork(packet::apply);
        ctx.setPacketHandled(true);
    }
}
