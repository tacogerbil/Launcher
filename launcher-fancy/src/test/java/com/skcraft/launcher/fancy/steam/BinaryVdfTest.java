package com.skcraft.launcher.fancy.steam;

import com.skcraft.launcher.fancy.steam.BinaryVdf.VdfEntry;
import com.skcraft.launcher.fancy.steam.BinaryVdf.VdfMap;
import org.junit.Test;

import java.io.IOException;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

public class BinaryVdfTest {

    @Test
    public void roundTripsEmptyShortcutsFileByteForByte() throws IOException {
        byte[] empty = new byte[]{
                0x00, 's', 'h', 'o', 'r', 't', 'c', 'u', 't', 's', 0x00,
                0x08,
                0x08
        };
        VdfMap root = BinaryVdf.read(empty);
        assertNotNull(root.getMapIgnoreCase("shortcuts"));
        assertArrayEquals(empty, BinaryVdf.write(root));
    }

    @Test
    public void roundTripsComplexMapWithUnknownTypesAndCasingByteForByte() throws IOException {
        VdfMap tags = new VdfMap();
        tags.add(VdfEntry.string("0", "Favorite"));

        VdfMap entry0 = new VdfMap();
        entry0.add(VdfEntry.int32("appid", 0x81234567));
        entry0.add(VdfEntry.string("appname", "Existing Game"));
        entry0.add(VdfEntry.string("exe", "\"/usr/bin/game\""));
        entry0.add(VdfEntry.raw(BinaryVdf.TYPE_FLOAT, "CustomFloat", new byte[]{0x00, 0x00, (byte) 0x80, 0x3F}));
        entry0.add(VdfEntry.raw(BinaryVdf.TYPE_COLOR, "CustomColor", new byte[]{10, 20, 30, (byte) 255}));
        entry0.add(VdfEntry.raw(BinaryVdf.TYPE_UINT64, "CustomU64", new byte[]{1, 2, 3, 4, 5, 6, 7, 8}));
        entry0.add(VdfEntry.raw(BinaryVdf.TYPE_WSTRING, "CustomWide", new byte[]{'A', 0, 'B', 0, 0, 0}));
        entry0.add(VdfEntry.map("tags", tags));

        VdfMap shortcuts = new VdfMap();
        shortcuts.add(VdfEntry.map("0", entry0));

        VdfMap root = new VdfMap();
        root.add(VdfEntry.map("shortcuts", shortcuts));

        byte[] encoded = BinaryVdf.write(root);
        VdfMap decoded = BinaryVdf.read(encoded);
        byte[] reencoded = BinaryVdf.write(decoded);

        assertArrayEquals(encoded, reencoded);
        VdfMap decodedEntry = decoded.getMapIgnoreCase("shortcuts").getMapIgnoreCase("0");
        assertEquals(Integer.valueOf(0x81234567), decodedEntry.getIntIgnoreCase("appid"));
        assertEquals("Existing Game", decodedEntry.getStringIgnoreCase("AppName"));
        assertEquals("Favorite", decodedEntry.getMapIgnoreCase("tags").getStringIgnoreCase("0"));
    }

    @Test(expected = IOException.class)
    public void rejectsUnterminatedString() throws IOException {
        BinaryVdf.read(new byte[]{0x01, 'k', 0x00, 'a', 'b'});
    }

    @Test(expected = IOException.class)
    public void rejectsTruncatedInt32() throws IOException {
        BinaryVdf.read(new byte[]{0x02, 'n', 0x00, 0x01, 0x02});
    }

    @Test(expected = IOException.class)
    public void rejectsUnclosedNestedMap() throws IOException {
        BinaryVdf.read(new byte[]{0x00, 'm', 0x00, 0x01, 'a', 0x00, 'b', 0x00});
    }

    @Test(expected = IOException.class)
    public void rejectsUnknownTypeByte() throws IOException {
        BinaryVdf.read(new byte[]{0x7F, 'x', 0x00});
    }
}
