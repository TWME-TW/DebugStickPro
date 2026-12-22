package dev.twme.debugstickpro.blockdatautil.subdata;

import dev.twme.debugstickpro.blockdatautil.SubBlockData;
import dev.twme.debugstickpro.localization.Lang;
import org.bukkit.Note;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.NoteBlock;


public class NoteBlockNoteData extends SubBlockData {
    private static final int NOTE_COUNT = 25;

    private Note note;

    public NoteBlockNoteData(BlockData blockData) {
        this.blockData = blockData;
        this.note = ((NoteBlock) blockData).getNote();
    }

    @Override
    public String dataName() {
        return Lang.DataKeyName.NoteBlockNoteDataName;
    }

    @Override
    public String getDataAsString() {
        return String.valueOf(note);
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
        note = new Note(Math.floorMod(note.getId() + offset, NOTE_COUNT));
        ((NoteBlock) blockData).setNote(note);
        return this;
    }

    @Override
    public BlockData copyTo(BlockData blockData) {
        ((NoteBlock) blockData).setNote(note);
        return blockData;
    }

    @Override
    public SubBlockData fromBlockData(BlockData blockData) {
        return new NoteBlockNoteData(blockData);
    }
}
