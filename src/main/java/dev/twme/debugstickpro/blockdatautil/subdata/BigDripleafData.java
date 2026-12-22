package dev.twme.debugstickpro.blockdatautil.subdata;

import dev.twme.debugstickpro.blockdatautil.SubBlockData;
import dev.twme.debugstickpro.localization.Lang;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.BigDripleaf;

public class BigDripleafData extends SubBlockData {
    private BigDripleaf.Tilt tilt;

    public BigDripleafData(BlockData blockData) {
        this.blockData = blockData;
        this.tilt = ((BigDripleaf) blockData).getTilt();
    }

    @Override
    public String dataName() {
        return Lang.DataKeyName.BigDripleafDataName;
    }


    @Override
    public String getDataAsString() {
        return tilt.name();
    }

    @Override
    public SubBlockData nextData() {
        return move(1);
    }

    @Override
    public SubBlockData previousData() {
        return move(-1);
    }

    private SubBlockData move(int offset) {
        BigDripleaf.Tilt[] tilts = BigDripleaf.Tilt.values();
        tilt = tilts[Math.floorMod(tilt.ordinal() + offset, tilts.length)];
        ((BigDripleaf) blockData).setTilt(tilt);
        return this;
    }

    @Override
    public BlockData copyTo(BlockData blockData) {
        ((BigDripleaf) blockData).setTilt(tilt);
        return blockData;
    }

    @Override
    public SubBlockData fromBlockData(BlockData blockData) {
        return new BigDripleafData(blockData);
    }
}
