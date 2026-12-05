package com.skcraft.launcher.fancy.steam;

import com.skcraft.launcher.fancy.steam.BinaryVdf.VdfEntry;
import com.skcraft.launcher.fancy.steam.BinaryVdf.VdfMap;
import com.skcraft.launcher.fancy.steam.SteamShortcuts.RemoveResult;
import com.skcraft.launcher.fancy.steam.SteamShortcuts.ShortcutSpec;
import com.skcraft.launcher.fancy.steam.SteamShortcuts.UpsertResult;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class SteamShortcutsTest {

    @Test
    public void computesAppIdWithHighBitSetAndUnsignedDecimal() {
        String exe = "\"/opt/launcher/start.sh\"";
        String name = "TacoGerbil Launcher";
        CRC32 crc = new CRC32();
        crc.update((exe + name).getBytes(StandardCharsets.UTF_8));
        int expected = (int) (crc.getValue() | 0x80000000L);

        int actual = SteamShortcuts.computeAppId(exe, name);
        assertEquals(expected, actual);
        assertTrue((actual & 0x80000000) != 0);
        assertEquals(Long.toString(actual & 0xFFFFFFFFL), SteamShortcuts.unsignedAppId(actual));
    }

    @Test
    public void upsertIntoEmptyRootCreatesRequiredFields() {
        ShortcutSpec spec = new ShortcutSpec(
                "My Launcher",
                "/home/deck/MyLauncher/start.sh",
                "/home/deck/MyLauncher",
                "/home/deck/MyLauncher/steam/icon.png");

        UpsertResult res = SteamShortcuts.upsert(null, spec, false);
        assertTrue(res.created);
        assertTrue(SteamShortcuts.hasShortcut(res.root, "/home/deck/MyLauncher/start.sh", false));

        VdfMap entry = res.root.getMapIgnoreCase("shortcuts").getMapIgnoreCase("0");
        assertNotNull(entry);
        assertEquals(Integer.valueOf(res.appId), entry.getIntIgnoreCase("appid"));
        assertEquals("My Launcher", entry.getStringIgnoreCase("AppName"));
        assertEquals("\"/home/deck/MyLauncher/start.sh\"", entry.getStringIgnoreCase("Exe"));
        assertEquals("\"/home/deck/MyLauncher\"", entry.getStringIgnoreCase("StartDir"));
        assertEquals("/home/deck/MyLauncher/steam/icon.png", entry.getStringIgnoreCase("icon"));
        assertEquals("", entry.getStringIgnoreCase("LaunchOptions"));
        assertEquals(Integer.valueOf(1), entry.getIntIgnoreCase("AllowOverlay"));
        assertEquals(Integer.valueOf(1), entry.getIntIgnoreCase("AllowDesktopConfig"));
    }

    @Test
    public void upsertAndRemovePreserveOtherShortcutsAndUnknownFields() {
        VdfMap other = new VdfMap();
        other.add(VdfEntry.int32("appid", 0x99887766));
        other.add(VdfEntry.string("appname", "Keep Me"));
        other.add(VdfEntry.string("exe", "\"/usr/bin/keep\""));
        other.add(VdfEntry.string("CustomUnknown", "preserve-this"));

        VdfMap shortcuts = new VdfMap();
        shortcuts.add(VdfEntry.map("0", other));
        VdfMap root = new VdfMap();
        root.add(VdfEntry.map("shortcuts", shortcuts));

        ShortcutSpec spec = new ShortcutSpec("Launcher", "/opt/pack/start.sh", "/opt/pack", "/opt/pack/steam/icon.png");
        UpsertResult added = SteamShortcuts.upsert(root, spec, false);
        assertEquals(2, added.root.getMapIgnoreCase("shortcuts").entries().size());

        RemoveResult removed = SteamShortcuts.remove(added.root, "/opt/pack/start.sh", false);
        assertTrue(removed.removed);
        assertEquals(Integer.valueOf(added.appId), removed.removedAppId);
        assertFalse(SteamShortcuts.hasShortcut(removed.root, "/opt/pack/start.sh", false));

        VdfMap remaining = removed.root.getMapIgnoreCase("shortcuts");
        assertEquals(1, remaining.entries().size());
        VdfMap kept = remaining.getMapIgnoreCase("0");
        assertEquals("Keep Me", kept.getStringIgnoreCase("AppName"));
        assertEquals("preserve-this", kept.getStringIgnoreCase("CustomUnknown"));
        assertEquals("appname", kept.findIgnoreCase("AppName").getKey());
    }

    @Test
    public void matchesWindowsExeCaseInsensitivelyAndUpdatesInPlace() {
        ShortcutSpec first = new ShortcutSpec("Launcher", "C:\\Games\\Pack\\Pack.exe", "C:\\Games\\Pack", "C:\\icon.png");
        UpsertResult added = SteamShortcuts.upsert(null, first, true);
        added.root.getMapIgnoreCase("shortcuts").getMapIgnoreCase("0")
                .add(VdfEntry.string("ExtraField", "stays"));

        ShortcutSpec updated = new ShortcutSpec("Launcher 2", "c:/games/pack/pack.exe", "C:\\Games\\Pack", "C:\\icon.png");
        UpsertResult second = SteamShortcuts.upsert(added.root, updated, true);
        assertFalse(second.created);
        assertEquals(1, second.root.getMapIgnoreCase("shortcuts").entries().size());
        VdfMap entry = second.root.getMapIgnoreCase("shortcuts").getMapIgnoreCase("0");
        assertEquals("Launcher 2", entry.getStringIgnoreCase("AppName"));
        assertEquals("stays", entry.getStringIgnoreCase("ExtraField"));
    }
}
