package dev.twme.debugstickpro.blockdatautil;

import dev.twme.debugstickpro.blockdatautil.subdata.*;
import dev.twme.debugstickpro.blockdatautil.subdata.brewingstandbottle.BrewingStandBottle_0;
import dev.twme.debugstickpro.blockdatautil.subdata.brewingstandbottle.BrewingStandBottle_1;
import dev.twme.debugstickpro.blockdatautil.subdata.brewingstandbottle.BrewingStandBottle_2;
import dev.twme.debugstickpro.blockdatautil.subdata.chiseledbookshelfslot.*;
import dev.twme.debugstickpro.blockdatautil.subdata.multiplefacing.*;
import dev.twme.debugstickpro.blockdatautil.subdata.redstonewire.RedstoneWireEastData;
import dev.twme.debugstickpro.blockdatautil.subdata.redstonewire.RedstoneWireNorthData;
import dev.twme.debugstickpro.blockdatautil.subdata.redstonewire.RedstoneWireSouthData;
import dev.twme.debugstickpro.blockdatautil.subdata.redstonewire.RedstoneWireWestData;
import dev.twme.debugstickpro.blockdatautil.subdata.wallheight.*;
import dev.twme.debugstickpro.config.ConfigFile;
import dev.twme.debugstickpro.localization.Lang;
import dev.twme.debugstickpro.mode.freeze.FreezeBlockManager;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.*;
import org.bukkit.block.data.type.*;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Separate BlockData into SubBlockData.
 */
public class BlockDataSeparater {

    /**
     * This is a cache for results of BlockDataSeparater.separate(BlockData).
     */

    private static final Map<Material, ArrayList<SubBlockData>> cache = new ConcurrentHashMap<>();

    /**
     * Separate BlockData into SubBlockData.
     * @param block Block to separate.
     * @return ArrayList of SubBlockData.
     */

    public static ArrayList<SubBlockData> separate(Block block) {
        return separate(block.getBlockData(), null);
    }

    /**
     * Separate BlockData into SubBlockData for a specific player.
     * @param block Block to separate.
     * @param playerUUID Player UUID used for permission-aware filtering.
     * @return ArrayList of SubBlockData.
     */
    public static ArrayList<SubBlockData> separate(Block block, UUID playerUUID) {
        // A frozen block is a barrier anchor on the server and must not be edited in place.
        if (FreezeBlockManager.isFreezeBlock(block)) {
            return new ArrayList<>();
        }
        return separate(block.getBlockData(), playerUUID);
    }

    // 清除快取

    /**
     * Clear the cache.
     */

    public static void clearCache() {
        cache.clear();
    }

    // filter SubBlockData

    /**
     * Filter SubBlockData.
     * @param blockDataList ArrayList of SubBlockData.
     * @return ArrayList of SubBlockData.
     */

    private static ArrayList<SubBlockData> cloneForBlockData(List<SubBlockData> subBlockDataTemplates, BlockData blockData) {
        ArrayList<SubBlockData> clonedBlockDataList = new ArrayList<>();
        for (SubBlockData subBlockData : subBlockDataTemplates) {
            clonedBlockDataList.add(subBlockData.fromBlockData(blockData));
        }
        return clonedBlockDataList;
    }

    private static ArrayList<SubBlockData> filterSubBlockDataForPlayer(ArrayList<SubBlockData> blockDataList, Player player) {

        if (ConfigFile.BlockDataFilter.Whitelist.Enabled && !ConfigFile.BlockDataFilter.Whitelist.Whitelist.contains("*")) {
            blockDataList.removeIf(subBlockData -> !ConfigFile.BlockDataFilter.Whitelist.Whitelist.contains(subBlockData.name()));
        }

        if (ConfigFile.BlockDataFilter.Blacklist.Enabled) {
            boolean hasGlobalBypass = player != null && player.hasPermission("debugstickpro.bypassblacklist");
            if (!hasGlobalBypass) {
                blockDataList.removeIf(subBlockData -> {
                    if (!ConfigFile.BlockDataFilter.Blacklist.Blacklist.contains("*")
                            && !ConfigFile.BlockDataFilter.Blacklist.Blacklist.contains(subBlockData.name())) {
                        return false;
                    }

                    if (player == null) {
                        return true;
                    }

                    String perTypeBypassPermission = "debugstickpro.bypassblacklist." + subBlockData.name().toLowerCase(Locale.ROOT);
                    return !player.hasPermission(perTypeBypassPermission);
                });
            }
        }

        return blockDataList;
    }

    // 分解 BlockData 成 SubBlockData
    // separate BlockData into SubBlockData

    /**
     * Separate BlockData into SubBlockData.
     * @param blockData BlockData to separate.
     * @return ArrayList of SubBlockData.
     */

    public static ArrayList<SubBlockData> separate(BlockData blockData) {
        return separate(blockData, null);
    }

    /**
     * Separate BlockData into SubBlockData with permission-aware filters.
     * @param blockData BlockData to separate.
     * @param playerUUID Player UUID used for permission-aware filtering.
     * @return ArrayList of SubBlockData.
     */
    public static ArrayList<SubBlockData> separate(BlockData blockData, UUID playerUUID) {
        Player player = playerUUID == null ? null : Bukkit.getPlayer(playerUUID);
        ArrayList<SubBlockData> blockDataList = separateRaw(blockData);
        return filterSubBlockDataForPlayer(blockDataList, player);
    }

    private static ArrayList<SubBlockData> separateRaw(BlockData blockData) {


        ArrayList<SubBlockData> blockDataList = new ArrayList<>();

        if (blockData == null) {
            return blockDataList;
        }

        // when cached, use it
        List<SubBlockData> cached = cache.get(blockData.getMaterial());
        if (cached != null) {
            return cloneForBlockData(cached, blockData);
        }

        // start separate !!

        if (blockData instanceof Ageable) {
            SubBlockData ageableUtil = new AgeableData(blockData);
            blockDataList.add(ageableUtil);
        }

        /* NOTE: Not Used
        if (blockData instanceof AmethystCluster) {
            Log.info("AmethystCluster");
        }
        */

        if (blockData instanceof AnaloguePowerable) {
            SubBlockData analoguePowerableData = new AnaloguePowerableData(blockData);
            blockDataList.add(analoguePowerableData);
        }

        if (blockData instanceof Attachable) {
            SubBlockData attachableData = new AttachableData(blockData);
            blockDataList.add(attachableData);
        }

        if (blockData instanceof Bamboo) {
            SubBlockData bambooData = new BambooData(blockData);
            blockDataList.add(bambooData);
        }

        /* NOTE: Not Used
        if (blockData instanceof Barrel) {
            Log.info("Barrel");
        }
        */

        if (blockData instanceof Bed) {
            SubBlockData bedData = new BedData(blockData);
            blockDataList.add(bedData);
            if (hasMethod(blockData, "setOccupied")) {
                blockDataList.add(property(blockData, "BedOccupiedData", Lang.DataKeyName.BedOccupiedDataName,
                        "isOccupied", "setOccupied"));
            }
        }

        if (blockData instanceof Beehive) {
            SubBlockData beehiveData = new BeehiveData(blockData);
            blockDataList.add(beehiveData);
        }
        if (blockData instanceof Bell) {
            SubBlockData bellData = new BellData(blockData);
            blockDataList.add(bellData);
        }
        if (blockData instanceof BigDripleaf) {
            SubBlockData bigDripleafData = new BigDripleafData(blockData);
            blockDataList.add(bigDripleafData);
        }

        if (isBisectedHalfSafeToModify(blockData)) {
            SubBlockData bisectedData = new BisectedData(blockData);
            blockDataList.add(bisectedData);
        }

        if (blockData instanceof BrewingStand) {
            SubBlockData brewingStandBottle_0 = new BrewingStandBottle_0(blockData);
            SubBlockData brewingStandBottle_1 = new BrewingStandBottle_1(blockData);
            SubBlockData brewingStandBottle_2 = new BrewingStandBottle_2(blockData);
            blockDataList.add(brewingStandBottle_0);
            blockDataList.add(brewingStandBottle_1);
            blockDataList.add(brewingStandBottle_2);
        }

        if (isBlockDataType(blockData, "org.bukkit.block.data.Brushable")) {
            blockDataList.add(rangedProperty(blockData, "BrushableData", Lang.DataKeyName.BrushableDataName,
                    "getDusted", "setDusted", null, "getMaximumDusted"));
        }
        if (blockData instanceof BubbleColumn) {
            SubBlockData BubbleColumnData = new BubbleColumnData(blockData);
            blockDataList.add(BubbleColumnData);
        }

        if (blockData instanceof Cake) {
            SubBlockData cake = new CakeData(blockData);
            blockDataList.add(cake);
        }

        /* NOTE: Not Used
        if (blockData instanceof CalibratedSculkSensor) {
            Log.info("CalibratedSculkSensor");
        }
        */

        if (blockData instanceof Campfire) {
            SubBlockData campfire = new CampfireData(blockData);
            blockDataList.add(campfire);
        }

        if (blockData instanceof Candle) {
            SubBlockData candle = new CandleData(blockData);
            blockDataList.add(candle);
        }
        /* NOTE: Not Used
        if (blockData instanceof CaveVines) {
            Log.info("CaveVines");
        }
        */
        if (blockData instanceof CaveVinesPlant) {
            SubBlockData caveVinesPlant = new CaveVinesPlantData(blockData);
            blockDataList.add(caveVinesPlant);
        }
        /* NOTE: Not Used
        if (blockData instanceof Chain) {

        }
        */
        if (blockData instanceof Chest) {
            SubBlockData chest = new ChestData(blockData);
            blockDataList.add(chest);
        }

        if (blockData instanceof ChiseledBookshelf) {
            SubBlockData chiseledBookshelfSlot_0 = new ChiseledBookshelfSlot_0(blockData);
            SubBlockData chiseledBookshelfSlot_1 = new ChiseledBookshelfSlot_1(blockData);
            SubBlockData chiseledBookshelfSlot_2 = new ChiseledBookshelfSlot_2(blockData);
            SubBlockData chiseledBookshelfSlot_3 = new ChiseledBookshelfSlot_3(blockData);
            SubBlockData chiseledBookshelfSlot_4 = new ChiseledBookshelfSlot_4(blockData);
            SubBlockData chiseledBookshelfSlot_5 = new ChiseledBookshelfSlot_5(blockData);
            blockDataList.add(chiseledBookshelfSlot_0);
            blockDataList.add(chiseledBookshelfSlot_1);
            blockDataList.add(chiseledBookshelfSlot_2);
            blockDataList.add(chiseledBookshelfSlot_3);
            blockDataList.add(chiseledBookshelfSlot_4);
            blockDataList.add(chiseledBookshelfSlot_5);
        }
        /* NOTE: Not Used
        if (blockData instanceof Cocoa) {

        }
        */
        if (blockData instanceof CommandBlock) {
            SubBlockData commandBlockConditional = new CommandBlockData(blockData);
            blockDataList.add(commandBlockConditional);
        }

        if (blockData instanceof Comparator) {
            SubBlockData comparatorMode = new ComparatorData(blockData);
            blockDataList.add(comparatorMode);
        }
        /* NOTE: Not Used
        if (blockData instanceof CopperBulb) {

        }
        */
        /* NOTE: Not Used
        if (blockData instanceof CoralWallFan) {

        }
        */
        if (isBlockDataType(blockData, "org.bukkit.block.data.type.Crafter")) {
            blockDataList.add(property(blockData, "CrafterOrientationData", Lang.DataKeyName.CrafterOrientationDataName,
                    "getOrientation", "setOrientation"));
            blockDataList.add(property(blockData, "CrafterCraftingData", Lang.DataKeyName.CrafterCraftingDataName,
                    "isCrafting", "setCrafting"));
            blockDataList.add(property(blockData, "CrafterTriggerData", Lang.DataKeyName.CrafterTriggerDataName,
                    "isTriggered", "setTriggered"));
        }

        if (isBlockDataType(blockData, "org.bukkit.block.data.type.CreakingHeart")) {
            blockDataList.add(property(blockData, "CreakingHeartNaturalData", Lang.DataKeyName.CreakingHeartNaturalDataName,
                    "isNatural", "setNatural"));
            blockDataList.add(property(blockData, "CreakingHeartStateData", Lang.DataKeyName.CreakingHeartStateDataName,
                    "getCreakingHeartState", "setCreakingHeartState"));
        }

        if (blockData instanceof DaylightDetector) {
            SubBlockData daylightDetectorData = new DaylightDetectorData(blockData);
            blockDataList.add(daylightDetectorData);
        }
        if (blockData instanceof DecoratedPot && hasMethod(blockData, "isCracked")) {
            blockDataList.add(property(blockData, "DecoratedPotCrackedData",
                    Lang.DataKeyName.DecoratedPotCrackedDataName, "isCracked", "setCracked"));
        }
        if (blockData instanceof Directional) {
            SubBlockData directionalData = new DirectionalData(blockData);
            blockDataList.add(directionalData);
        }

        if (blockData instanceof Dispenser) {
            SubBlockData dispenserTriggered = new DispenserData(blockData);
            blockDataList.add(dispenserTriggered);
        }

        if (blockData instanceof Door) {
            SubBlockData doorHinge = new DoorData(blockData);
            blockDataList.add(doorHinge);
        }
        /* NOTE: Not Used
        if (blockData instanceof Dripleaf) {

        }
        */
        /* NOTE: Not Used
        if (blockData instanceof EnderChest) {

        }
        */

        if (blockData instanceof EndPortalFrame) {
            SubBlockData endPortalFrameEye = new EndPortalFrameData(blockData);
            blockDataList.add(endPortalFrameEye);
        }

        if (blockData instanceof FaceAttachable) {
            SubBlockData faceAttachable = new FaceAttachableData(blockData);
            blockDataList.add(faceAttachable);
        }

        if (blockData instanceof Farmland) {
            SubBlockData farmlandMoisture = new FarmlandData(blockData);
            blockDataList.add(farmlandMoisture);
        }
        /* NOTE: Not Used
        if (blockData instanceof Fence) {

        }
        */
        /* NOTE: Not Used
        if (blockData instanceof Fire) {

        }
        */
        /* NOTE: Not Used
        if (blockData instanceof Furnace) {

        }
        */
        if (blockData instanceof Gate) {
            SubBlockData gateInWall = new GateData(blockData);
            blockDataList.add(gateInWall);
        }
        /* NOTE: Not Used
        if (blockData instanceof GlassPane) {

        }
        */
        /* NOTE: Not Used
        if (blockData instanceof GlowLichen) {

        }
        */
        /* NOTE: Not Used
        if (blockData instanceof Grindstone) {

        }
        */
        if (blockData instanceof Hangable) {
            SubBlockData hangable = new HangableData(blockData);
            blockDataList.add(hangable);
        }
        if (isBlockDataType(blockData, "org.bukkit.block.data.type.HangingMoss")) {
            blockDataList.add(property(blockData, "HangingMossTipData", Lang.DataKeyName.HangingMossTipDataName,
                    "isTip", "setTip"));
        }
        /* NOTE: Not Used
        if (blockData instanceof HangingSign) {

        }
        */
        if (isBlockDataType(blockData, "org.bukkit.block.data.Hatchable")) {
            blockDataList.add(rangedProperty(blockData, "HatchableData", Lang.DataKeyName.HatchableDataName,
                    "getHatch", "setHatch", null, "getMaximumHatch"));
        }

        if (blockData instanceof Hopper) {
            SubBlockData hopperEnabled = new HopperData(blockData);
            blockDataList.add(hopperEnabled);
        }

        if (blockData instanceof Jigsaw) {
            blockDataList.add(property(blockData, "JigsawData", Lang.DataKeyName.JigsawDataName,
                    "getOrientation", "setOrientation"));
        }

        if (blockData instanceof Jukebox) {
            SubBlockData jukebox = new JukeboxData(blockData);
            blockDataList.add(jukebox);
            // 26.4
            if (hasMethod(blockData, "setPlaylistMode")) {
                blockDataList.add(property(blockData, "JukeboxPlaylistModeData", Lang.DataKeyName.JukeboxPlaylistModeDataName,
                        "isPlaylistMode", "setPlaylistMode"));
            }
        }

        /* NOTE: Not Used
        if (blockData instanceof Ladder) {

        }
        */
        /* NOTE: Not Used
        if (blockData instanceof Lantern) {

        }
        */
        if (blockData instanceof Leaves) {
            SubBlockData leavesDistance = new LeavesDistanceData(blockData);
            blockDataList.add(leavesDistance);
            SubBlockData leavesPersistent = new LeavesPersistentData(blockData);
            blockDataList.add(leavesPersistent);
        }
        if (blockData instanceof Lectern) {
            SubBlockData lecternHasBook = new LecternData(blockData);
            blockDataList.add(lecternHasBook);
        }

        if (blockData instanceof Levelled) {
            SubBlockData levelled = new LevelledData(blockData);
            blockDataList.add(levelled);
        }
        /* NOTE: Not Used
        if (blockData instanceof Light) {

        }
        */
        if (blockData instanceof Lightable) {
            SubBlockData lightable = new LightableData(blockData);
            blockDataList.add(lightable);
        }
        /* NOTE: Not Used
        if (blockData instanceof LightningRod) {

        }
        */
        /* NOTE: Not Used
        if (blockData instanceof MangrovePropagule) {

        }
        */

        if (blockData instanceof MultipleFacing) {
            Set<BlockFace> blockFaces = ((MultipleFacing) blockData).getAllowedFaces();
            if (blockFaces.contains(BlockFace.DOWN)) {
                SubBlockData multipleFacingDown = new MultipleFacingDownData(blockData);
                blockDataList.add(multipleFacingDown);
            }
            if (blockFaces.contains(BlockFace.EAST)) {
                SubBlockData multipleFacingEast = new MultipleFacingEastData(blockData);
                blockDataList.add(multipleFacingEast);
            }
            if (blockFaces.contains(BlockFace.EAST_NORTH_EAST)) {
                SubBlockData multipleFacingEastNorthEast = new MultipleFacingEastNorthEastData(blockData);
                blockDataList.add(multipleFacingEastNorthEast);
            }
            if (blockFaces.contains(BlockFace.EAST_SOUTH_EAST)) {
                SubBlockData multipleFacingEastSouthEast = new MultipleFacingEastSouthEastData(blockData);
                blockDataList.add(multipleFacingEastSouthEast);
            }
            if (blockFaces.contains(BlockFace.NORTH)) {
                SubBlockData multipleFacingNorth = new MultipleFacingNorthData(blockData);
                blockDataList.add(multipleFacingNorth);
            }
            if (blockFaces.contains(BlockFace.NORTH_EAST)) {
                SubBlockData multipleFacingNorthEast = new MultipleFacingNorthEastData(blockData);
                blockDataList.add(multipleFacingNorthEast);
            }
            if (blockFaces.contains(BlockFace.NORTH_NORTH_EAST)) {
                SubBlockData multipleFacingNorthNorthEast = new MultipleFacingNorthNorthEastData(blockData);
                blockDataList.add(multipleFacingNorthNorthEast);
            }
            if (blockFaces.contains(BlockFace.NORTH_NORTH_WEST)) {
                SubBlockData multipleFacingNorthNorthWest = new MultipleFacingNorthNorthWestData(blockData);
                blockDataList.add(multipleFacingNorthNorthWest);
            }
            if (blockFaces.contains(BlockFace.NORTH_WEST)) {
                SubBlockData multipleFacingNorthWest = new MultipleFacingNorthWestData(blockData);
                blockDataList.add(multipleFacingNorthWest);
            }
            if (blockFaces.contains(BlockFace.SELF)) {
                SubBlockData multipleFacingSelf = new MultipleFacingSelfData(blockData);
                blockDataList.add(multipleFacingSelf);
            }
            if (blockFaces.contains(BlockFace.SOUTH)) {
                SubBlockData multipleFacingSouth = new MultipleFacingSouthData(blockData);
                blockDataList.add(multipleFacingSouth);
            }
            if (blockFaces.contains(BlockFace.SOUTH_EAST)) {
                SubBlockData multipleFacingSouthEast = new MultipleFacingSouthEastData(blockData);
                blockDataList.add(multipleFacingSouthEast);
            }
            if (blockFaces.contains(BlockFace.SOUTH_SOUTH_EAST)) {
                SubBlockData multipleFacingSouthSouthEast = new MultipleFacingSouthSouthEastData(blockData);
                blockDataList.add(multipleFacingSouthSouthEast);
            }
            if (blockFaces.contains(BlockFace.SOUTH_SOUTH_WEST)) {
                SubBlockData multipleFacingSouthSouthWest = new MultipleFacingSouthSouthWestData(blockData);
                blockDataList.add(multipleFacingSouthSouthWest);
            }
            if (blockFaces.contains(BlockFace.SOUTH_WEST)) {
                SubBlockData multipleFacingSouthWest = new MultipleFacingSouthWestData(blockData);
                blockDataList.add(multipleFacingSouthWest);
            }
            if (blockFaces.contains(BlockFace.UP)) {
                SubBlockData multipleFacingUp = new MultipleFacingUpData(blockData);
                blockDataList.add(multipleFacingUp);
            }
            if (blockFaces.contains(BlockFace.WEST)) {
                SubBlockData multipleFacingWest = new MultipleFacingWestData(blockData);
                blockDataList.add(multipleFacingWest);
            }
            if (blockFaces.contains(BlockFace.WEST_NORTH_WEST)) {
                SubBlockData multipleFacingWestNorthWest = new MultipleFacingWestNorthWestData(blockData);
                blockDataList.add(multipleFacingWestNorthWest);
            }
            if (blockFaces.contains(BlockFace.WEST_SOUTH_WEST)) {
                SubBlockData multipleFacingWestSouthWest = new MultipleFacingWestSouthWestData(blockData);
                blockDataList.add(multipleFacingWestSouthWest);
            }
        }

        if (isBlockDataType(blockData, "org.bukkit.block.data.type.MossyCarpet")) {
            blockDataList.add(property(blockData, "MossyCarpetBottomData", Lang.DataKeyName.MossyCarpetBottomDataName,
                    "isBottom", "setBottom"));
            blockDataList.add(keyedProperty(blockData, "MossyCarpetHeightEastData", Lang.DataKeyName.MossyCarpetHeightEastDataName,
                    BlockFace.EAST));
            blockDataList.add(keyedProperty(blockData, "MossyCarpetHeightNorthData", Lang.DataKeyName.MossyCarpetHeightNorthDataName,
                    BlockFace.NORTH));
            blockDataList.add(keyedProperty(blockData, "MossyCarpetHeightSouthData", Lang.DataKeyName.MossyCarpetHeightSouthDataName,
                    BlockFace.SOUTH));
            blockDataList.add(keyedProperty(blockData, "MossyCarpetHeightWestData", Lang.DataKeyName.MossyCarpetHeightWestDataName,
                    BlockFace.WEST));
        }

        if (blockData instanceof NoteBlock) {
            SubBlockData noteBlockInstrument = new NoteBlockInstrumentData(blockData);
            blockDataList.add(noteBlockInstrument);
            SubBlockData noteBlockNote = new NoteBlockNoteData(blockData);
            blockDataList.add(noteBlockNote);
        }
        /* NOTE: Not Used
        if (blockData instanceof Observer) {

        }
        */

        if  (blockData instanceof Openable) {
            SubBlockData openable = new OpenableData(blockData);
            blockDataList.add(openable);
        }
        if (blockData instanceof Orientable) {
            SubBlockData orientable = new OrientableData(blockData);
            blockDataList.add(orientable);
        }

        if (isBlockDataType(blockData, "org.bukkit.block.data.type.FlowerBed")) {
            blockDataList.add(rangedProperty(blockData, "FlowerBedData", Lang.DataKeyName.PinkPetalsDataname,
                    "getFlowerAmount", "setFlowerAmount", "getMinimumFlowerAmount", "getMaximumFlowerAmount"));
        }

        if (blockData instanceof Piston) {
            SubBlockData pistonExtended = new PistonData(blockData);
            blockDataList.add(pistonExtended);
        }

        if (blockData instanceof PistonHead) {
            SubBlockData pistonHeadShort = new PistonHeadData(blockData);
            blockDataList.add(pistonHeadShort);
        }
        if (isBlockDataType(blockData, "org.bukkit.block.data.type.PotentSulfur")) {
            blockDataList.add(property(blockData, "PotentSulfurStateData", Lang.DataKeyName.PotentSulfurStateDataName,
                    "getPotentSulfurState", "setPotentSulfurState"));
        }
        /* NOTE: Not Used
        if (blockData instanceof PitcherCrop) {

        }
        */
        if (blockData instanceof PointedDripstone) {
            SubBlockData pointedDripstoneThickness = new PointedDripstoneThicknessData(blockData);
            blockDataList.add(pointedDripstoneThickness);
            SubBlockData pointedDripstoneVerticalDirection = new PointedDripstoneVerticalDirectionData(blockData);
            blockDataList.add(pointedDripstoneVerticalDirection);
        } else if (isBlockDataType(blockData, "org.bukkit.block.data.type.Speleothem")) {
            blockDataList.add(property(blockData, "SpeleothemThicknessData", Lang.DataKeyName.SpeleothemThicknessDataName,
                    "getThickness", "setThickness"));
            blockDataList.add(constrainedProperty(blockData, "SpeleothemVerticalDirectionData",
                    Lang.DataKeyName.SpeleothemVerticalDirectionDataName, "getVerticalDirection", "setVerticalDirection",
                    "getVerticalDirections"));
        }

        if (blockData instanceof Powerable) {
            SubBlockData powerable = new PowerableData(blockData);
            blockDataList.add(powerable);
        }

        if (blockData instanceof Rail) {
            SubBlockData railShape = new RailData(blockData);
            blockDataList.add(railShape);
        }
        /* NOTE: Not Used
        if (blockData instanceof RedstoneRail) {

        }
        */
        /* NOTE: Not Used
        if (blockData instanceof RedstoneWallTorch) {

        }
        */

        if (blockData instanceof RedstoneWire) {
            SubBlockData redstoneWireNorth = new RedstoneWireNorthData(blockData);
            blockDataList.add(redstoneWireNorth);
            SubBlockData redstoneWireEast = new RedstoneWireEastData(blockData);
            blockDataList.add(redstoneWireEast);
            SubBlockData redstoneWireSouth = new RedstoneWireSouthData(blockData);
            blockDataList.add(redstoneWireSouth);
            SubBlockData redstoneWireWest = new RedstoneWireWestData(blockData);
            blockDataList.add(redstoneWireWest);
        }

        if (blockData instanceof Repeater) {
            SubBlockData repeaterDelayData = new RepeaterDelayData(blockData);
            blockDataList.add(repeaterDelayData);
            SubBlockData repeaterLocked = new RepeaterLockedData(blockData);
            blockDataList.add(repeaterLocked);
        }

        if (blockData instanceof RespawnAnchor) {
            SubBlockData respawnAnchorCharges = new RespawnAnchorData(blockData);
            blockDataList.add(respawnAnchorCharges);
        }

        if (blockData instanceof Rotatable) {
            SubBlockData rotatable = new RotatableData(blockData);
            blockDataList.add(rotatable);
        }

        if (blockData instanceof Sapling) {
            SubBlockData saplingStage = new SaplingData(blockData);
            blockDataList.add(saplingStage);
        }

        if (blockData instanceof Scaffolding) {
            SubBlockData scaffoldingBottom = new ScaffoldingBottomData(blockData);
            blockDataList.add(scaffoldingBottom);
            SubBlockData scaffoldingDistance = new ScaffoldingDistanceData(blockData);
            blockDataList.add(scaffoldingDistance);
        }

        if (blockData instanceof SculkCatalyst) {
            SubBlockData sculkCatalyst = new SculkCatalystData(blockData);
            blockDataList.add(sculkCatalyst);
        }

        if (blockData instanceof SculkSensor) {
            SubBlockData sculkSensor = new SculkSensorData(blockData);
            blockDataList.add(sculkSensor);
        }

        if (blockData instanceof SculkShrieker) {
            SubBlockData shriekerCanSummonData = new SculkShriekerCanSummonData(blockData);
            blockDataList.add(shriekerCanSummonData);
            SubBlockData sculkShriekerShriekingData = new SculkShriekerShriekingData(blockData);
            blockDataList.add(sculkShriekerShriekingData);
        }
        /* NOTE: Not Used
        if (blockData instanceof SculkVein) {

        }
        */
        if (blockData instanceof SeaPickle) {
            SubBlockData seaPickleData = new SeaPickleData(blockData);
            blockDataList.add(seaPickleData);
        }
        /* NOTE: Not Used
        if (blockData instanceof Sign) {

        }
        */
        if (blockData instanceof Slab) {
            SubBlockData slabData = new SlabData(blockData);
            blockDataList.add(slabData);
        }
        /* NOTE: Not Used
        if (blockData instanceof SmallDripleaf) {

        }
        */
        if (blockData instanceof Snow) {
            SubBlockData snowData = new SnowData(blockData);
            blockDataList.add(snowData);
        }

        if (blockData instanceof Snowable) {
            SubBlockData snowableData = new SnowableData(blockData);
            blockDataList.add(snowableData);
        }

        if (blockData instanceof Stairs) {
            SubBlockData stairsData = new StairsData(blockData);
            blockDataList.add(stairsData);
        }

        if (blockData instanceof StructureBlock) {
            SubBlockData structureBlockMode = new StructureBlockData(blockData);
            blockDataList.add(structureBlockMode);
        }

        /* NOTE: Not Used
        if (blockData instanceof Switch) {

        }
        */
        if (blockData instanceof TechnicalPiston) {
            SubBlockData technicalPistonData = new TechnicalPistonData(blockData);
            blockDataList.add(technicalPistonData);
        }

        if (blockData instanceof TNT) {
            SubBlockData tntUnstable = new TNTData(blockData);
            blockDataList.add(tntUnstable);
        }
        /* NOTE: Not Used
        if (blockData instanceof TrapDoor) {

        }
        */
        if (isBlockDataType(blockData, "org.bukkit.block.data.type.TrialSpawner")) {
            blockDataList.add(property(blockData, "TrialSpawnerData", Lang.DataKeyName.TrialSpawnerDataName,
                    "getTrialSpawnerState", "setTrialSpawnerState"));
            if (hasMethod(blockData, "setOminous")) {
                blockDataList.add(property(blockData, "TrialSpawnerOminousData", Lang.DataKeyName.TrialSpawnerOminousDataName,
                        "isOminous", "setOminous"));
            }
        }
        if (blockData instanceof Tripwire) {
            SubBlockData tripwire = new TripwireData(blockData);
            blockDataList.add(tripwire);
        }
        /* NOTE: Not Used
        if (blockData instanceof TripwireHook) {

        }
        */
        if (blockData instanceof TurtleEgg) {
            SubBlockData turtleEggCount = new TurtleEggData(blockData);
            blockDataList.add(turtleEggCount);
        }

        if (isBlockDataType(blockData, "org.bukkit.block.data.type.Vault")) {
            blockDataList.add(property(blockData, "VaultOminousData", Lang.DataKeyName.VaultOminousDataName,
                    "isOminous", "setOminous"));
            blockDataList.add(property(blockData, "VaultStateData", Lang.DataKeyName.VaultStateDataName,
                    "getVaultState", "setVaultState"));
        }

        if (blockData instanceof Wall) {
            SubBlockData wallHeightEast = new WallHeightEastData(blockData);
            blockDataList.add(wallHeightEast);
            SubBlockData wallHeightNorth = new WallHeightNorthData(blockData);
            blockDataList.add(wallHeightNorth);
            SubBlockData wallHeightSouth = new WallHeightSouthData(blockData);
            blockDataList.add(wallHeightSouth);
            SubBlockData wallHeightWest = new WallHeightWestData(blockData);
            blockDataList.add(wallHeightWest);
            SubBlockData wallUp = new WallUpData(blockData);
            blockDataList.add(wallUp);
        }

        /* NOTE: Not Used
        if (blockData instanceof WallHangingSign) {

        }

        if (blockData instanceof WallSign) {

        }
        */
        if (blockData instanceof Waterlogged) {
            SubBlockData waterlogged = new WaterloggedData(blockData);
            blockDataList.add(waterlogged);
        }

        // 1.21.9
        if (isBlockDataType(blockData, "org.bukkit.block.data.type.CopperGolemStatue")) {
            blockDataList.add(property(blockData, "CopperGolemStatuePoseData",
                    Lang.DataKeyName.CopperGolemStatuePoseDataName, "getCopperGolemPose", "setCopperGolemPose"));
        }
        if (isBlockDataType(blockData, "org.bukkit.block.data.SideChaining")) {
            blockDataList.add(property(blockData, "SideChainingData", Lang.DataKeyName.SideChainingDataName,
                    "getSideChain", "setSideChain"));
        }

        if (isBlockDataType(blockData, "org.bukkit.block.data.Segmentable")) {
            blockDataList.add(rangedProperty(blockData, "SegmentableData", Lang.DataKeyName.SegmentableDataName,
                    "getSegmentAmount", "setSegmentAmount", "getMinimumSegmentAmount", "getMaximumSegmentAmount"));
        }
        if (isBlockDataType(blockData, "org.bukkit.block.data.type.TestBlock")) {
            blockDataList.add(property(blockData, "TestBlockData", Lang.DataKeyName.TestBlockDataName,
                    "getMode", "setMode"));
        }
        if (isBlockDataType(blockData, "org.bukkit.block.data.type.DriedGhast")) {
            blockDataList.add(rangedProperty(blockData, "DriedGhastHydrationData",
                    Lang.DataKeyName.DriedGhastHydrationDataName, "getHydration", "setHydration", null,
                    "getMaximumHydration"));
        }

        cache.put(blockData.getMaterial(), blockDataList);

        return cloneForBlockData(blockDataList, blockData);
    }

    static boolean isBisectedHalfSafeToModify(BlockData blockData) {
        if (ConfigFile.BlockDataFilter.AllowUnsafeBisectedData) {
            return blockData instanceof Bisected;
        }

        // Stairs and trapdoors use half as a single-block placement property. Other
        // Bisected blocks depend on a matching block above or below; exposing half
        // lets one side become a second bottom half and duplicate its drops.
        return blockData instanceof Bisected
                && (blockData instanceof Stairs || blockData instanceof TrapDoor);
    }

    private static boolean isBlockDataType(BlockData blockData, String className) {
        return ReflectiveBlockDataProperty.isType(blockData, className);
    }

    private static SubBlockData property(BlockData blockData, String name, String displayName,
                                         String getter, String setter) {
        return ReflectiveBlockDataProperty.property(blockData, name, displayName, getter, setter);
    }

    private static SubBlockData rangedProperty(BlockData blockData, String name, String displayName,
                                               String getter, String setter, String minimumGetter,
                                               String maximumGetter) {
        return ReflectiveBlockDataProperty.rangedProperty(
                blockData, name, displayName, getter, setter, minimumGetter, maximumGetter);
    }

    private static SubBlockData constrainedProperty(BlockData blockData, String name, String displayName,
                                                    String getter, String setter, String valuesGetter) {
        return ReflectiveBlockDataProperty.constrainedProperty(
                blockData, name, displayName, getter, setter, valuesGetter);
    }

    private static SubBlockData keyedProperty(BlockData blockData, String name, String displayName, BlockFace face) {
        return ReflectiveBlockDataProperty.keyedProperty(
                blockData, name, displayName, "getHeight", "setHeight", face);
    }

    private static boolean hasMethod(BlockData blockData, String methodName) {
        for (java.lang.reflect.Method method : blockData.getClass().getMethods()) {
            if (method.getName().equals(methodName)) {
                return true;
            }
        }
        return false;
    }
}
