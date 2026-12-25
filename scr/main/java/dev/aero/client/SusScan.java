package dev.aero.client;

import java.util.function.Predicate;
import net.minecraft.block.AbstractPlantStemBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

/** Signs that a chunk has been loaded for a long time or lit by something hidden. */
public final class SusScan {
    private static final int LIGHT_TOP_Y = 40;

    private SusScan() {}

    /** Human-readable reasons, or an empty string when nothing stands out. */
    public static String check(World world, WorldChunk chunk) {
        Config config = AeroClient.config;
        int amethyst = 0;
        int oldKelp = 0;
        int longVines = 0;
        int longDripstone = 0;
        int hiddenLight = 0;
        BlockPos.Mutable pos = new BlockPos.Mutable();
        BlockPos.Mutable other = new BlockPos.Mutable();
        ChunkSection[] sections = chunk.getSectionArray();
        int bottom = world.getBottomY();
        Predicate<BlockState> interesting = state -> state.isOf(Blocks.AMETHYST_CLUSTER)
                || state.isOf(Blocks.KELP) || state.isOf(Blocks.VINE) || state.isOf(Blocks.POINTED_DRIPSTONE);

        for (int s = 0; s < sections.length; s++) {
            int baseY = bottom + s * 16;
            boolean plants = sections[s].hasAny(interesting);
            boolean light = baseY < LIGHT_TOP_Y;
            if (!plants && !light) continue;
            for (int i = 0; i < 4096; i++) {
                int x = chunk.getPos().getStartX() + (i & 15);
                int z = chunk.getPos().getStartZ() + ((i >> 4) & 15);
                int y = baseY + (i >> 8);
                BlockState state = sections[s].getBlockState(i & 15, i >> 8, (i >> 4) & 15);
                pos.set(x, y, z);
                if (light && isUnexplainedLight(world, state, pos, other)) hiddenLight++;
                if (!plants) continue;
                if (state.isOf(Blocks.AMETHYST_CLUSTER)) {
                    amethyst++;
                } else if (state.isOf(Blocks.KELP)) {
                    // World generation leaves tips younger than 25, so 25 means it grew here.
                    if (state.get(AbstractPlantStemBlock.AGE) == 25) oldKelp++;
                } else if (state.isOf(Blocks.VINE)) {
                    if (columnLength(world, pos, other, Blocks.VINE) >= config.susVineLength) longVines++;
                } else if (state.isOf(Blocks.POINTED_DRIPSTONE)) {
                    if (columnLength(world, pos, other, Blocks.POINTED_DRIPSTONE) >= config.susDripstoneLength) {
                        longDripstone++;
                    }
                }
            }
        }

        StringBuilder reasons = new StringBuilder();
        if (amethyst >= 5) reasons.append(" amethyst=").append(amethyst);
        if (oldKelp >= 3) reasons.append(" kelp=").append(oldKelp);
        if (longVines >= 3) reasons.append(" vines=").append(longVines);
        if (longDripstone >= 3) reasons.append(" dripstone=").append(longDripstone);
        if (hiddenLight >= 3) reasons.append(" light=").append(hiddenLight);
        return reasons.toString().trim();
    }

    /** Length of a vertical run, counted once from its topmost block. */
    private static int columnLength(World world, BlockPos top, BlockPos.Mutable other, Block block) {
        other.set(top.getX(), top.getY() + 1, top.getZ());
        if (world.getBlockState(other).isOf(block)) return 0;
        int length = 0;
        while (length < 64) {
            other.set(top.getX(), top.getY() - length, top.getZ());
            if (!world.getBlockState(other).isOf(block)) break;
            length++;
        }
        return length;
    }

    /**
     * Light spreading from a source always drops by at least one per block, so a non-emitting
     * block at least as bright as all six neighbours was lit by something the client was not shown.
     */
    private static boolean isUnexplainedLight(World world, BlockState state, BlockPos pos,
            BlockPos.Mutable other) {
        int level = world.getLightLevel(LightType.BLOCK, pos);
        if (level < 2 || state.getLuminance() > 0) return false;
        for (Direction direction : Direction.values()) {
            other.set(pos, direction);
            if (world.getLightLevel(LightType.BLOCK, other) > level) return false;
        }
        return true;
    }
}
