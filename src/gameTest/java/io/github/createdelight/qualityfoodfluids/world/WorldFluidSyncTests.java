package io.github.createdelight.qualityfoodfluids.world;

import com.mojang.authlib.GameProfile;
import com.simibubi.create.AllFluids;
import de.cadentem.quality_food.core.Quality;
import io.github.createdelight.qualityfoodfluids.QualityFoodFluids;
import io.github.createdelight.qualityfoodfluids.network.ClientboundWorldFluidQualityPacket;
import io.github.createdelight.qualityfoodfluids.network.QualityFoodFluidsNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder(QualityFoodFluids.MODID)
@PrefixGameTestTemplate(false)
public class WorldFluidSyncTests {
    @GameTest(template = "empty")
    public static void fullSyncReplacesMissingEntriesEvenWhenEmpty(GameTestHelper helper) {
        var level = helper.getLevel();
        var dimension = level.dimension().location();
        BlockPos pos = helper.absolutePos(new BlockPos(0, 10, 0));
        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "[QffSync]"));
        player.connection = new ServerGamePacketListenerImpl(level.getServer(), new Loopback(), player);
        try {
            var honey = AllFluids.HONEY.getSource().defaultFluidState().createLegacyBlock();
            level.setBlock(pos, honey, 2);
            WorldFluidQualityData.setQuality(level, pos, Quality.GOLD);
            WorldFluidQualityData.syncAll(player);
            helper.assertTrue(WorldFluidQualityData.getClientQuality(level, pos) == Quality.GOLD, "Missing initial grade");

            // The fake player is outside level.players() and misses the removal delta.
            WorldFluidQualityData.clear(level, pos);
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            level.setBlock(pos, honey, 2);
            helper.assertTrue(WorldFluidQualityData.getClientQuality(level, pos) == Quality.GOLD, "Expected a stale entry");
            WorldFluidQualityData.syncAll(player);
            helper.assertTrue(WorldFluidQualityData.getClientQuality(level, pos) == Quality.NONE, "Full sync retained a stale grade");

            WorldFluidQualityData.setQuality(level, pos, Quality.IRON);
            WorldFluidQualityData.syncAll(player);
            QualityFoodFluidsNetwork.sendToPlayer(player, ClientboundWorldFluidQualityPacket.clear(dimension, pos));
            helper.assertTrue(WorldFluidQualityData.getClientQuality(level, pos) == Quality.NONE, "Delta removal failed");
            WorldFluidQualityData.syncAll(player);
            WorldFluidQualityData.clearClientCache();
            helper.assertTrue(WorldFluidQualityData.getClientQuality(level, pos) == Quality.NONE, "Session cache was not cleared");
        } finally {
            WorldFluidQualityData.clearClientCache();
            WorldFluidQualityData.clear(level, pos);
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        }
        helper.succeed();
    }

    private static final class Loopback extends Connection {
        Loopback() {
            super(PacketFlow.SERVERBOUND);
        }

        @Override
        public void send(Packet<?> packet) {
            if (packet instanceof ClientboundCustomPayloadPacket payload
                    && payload.getIdentifier().toString().equals(QualityFoodFluids.MODID + ":main")) {
                FriendlyByteBuf data = payload.getData();
                try {
                    data.readVarInt(); // SimpleChannel message discriminator
                    ClientboundWorldFluidQualityPacket.decode(data).apply();
                } finally {
                    data.release();
                }
            }
        }
    }
}
