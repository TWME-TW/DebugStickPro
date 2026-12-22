package dev.twme.debugstickpro.mode.copy;

import dev.twme.debugstickpro.blockdatautil.SubBlockData;
import dev.twme.debugstickpro.blockdatautil.subdata.NoteBlockNoteData;
import dev.twme.debugstickpro.blockdatautil.subdata.PowerableData;
import org.bukkit.Note;
import org.bukkit.block.data.type.NoteBlock;
import org.junit.Test;

import java.lang.reflect.Proxy;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class CopyRightClickTest {
    @Test
    public void keepsEveryCopiedPropertyAndLeavesTheTargetUntouched() {
        NoteBlock source = noteBlock(7, true, false);
        NoteBlock target = noteBlock(0, false, false);

        NoteBlock result = (NoteBlock) CopyRightClick.applyCopiedData(target, properties(target), properties(source));

        assertEquals(new Note(7), result.getNote());
        assertTrue(result.isPowered());
        assertEquals(new Note(0), target.getNote());
    }

    @Test
    public void skipsValuesTheTargetRejects() {
        NoteBlock source = noteBlock(7, true, false);
        NoteBlock target = noteBlock(0, false, true);

        NoteBlock result = (NoteBlock) CopyRightClick.applyCopiedData(target, properties(target), properties(source));

        assertEquals(new Note(0), result.getNote());
        assertTrue(result.isPowered());
    }

    private static List<SubBlockData> properties(NoteBlock block) {
        return List.of(new NoteBlockNoteData(block), new PowerableData(block));
    }

    private static NoteBlock noteBlock(int initialNote, boolean initialPowered, boolean rejectNotes) {
        Object[] state = {new Note(initialNote), initialPowered};
        return (NoteBlock) Proxy.newProxyInstance(NoteBlock.class.getClassLoader(), new Class<?>[]{NoteBlock.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getNote" -> state[0];
                    case "setNote" -> {
                        if (rejectNotes) {
                            throw new IllegalArgumentException("Note not allowed");
                        }
                        state[0] = args[0];
                        yield null;
                    }
                    case "isPowered" -> state[1];
                    case "setPowered" -> {
                        state[1] = args[0];
                        yield null;
                    }
                    case "clone" -> noteBlock(((Note) state[0]).getId(), (boolean) state[1], rejectNotes);
                    default -> throw new AssertionError("Unexpected call: " + method.getName());
                });
    }
}
