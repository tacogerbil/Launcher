package com.skcraft.launcher.fancy.steam;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class LoginUsersParserTest {

    @Test
    public void findsMostRecentUserAccountId() {
        String vdf = "// Steam login users\n"
                + "\"users\"\n"
                + "{\n"
                + "\t\"76561198000000100\"\n"
                + "\t{\n"
                + "\t\t\"AccountName\"\t\t\"older\"\n"
                + "\t\t\"MostRecent\"\t\t\"0\"\n"
                + "\t}\n"
                + "\t\"76561198012345678\"\n"
                + "\t{\n"
                + "\t\t\"AccountName\"\t\t\"active\"\n"
                + "\t\t\"Nested\"\n"
                + "\t\t{\n"
                + "\t\t\t\"MostRecent\"\t\"0\"\n"
                + "\t\t}\n"
                + "\t\t\"MostRecent\"\t\t\"1\"\n"
                + "\t}\n"
                + "}\n";

        long expected = 76561198012345678L - LoginUsersParser.STEAM_ID_64_OFFSET;
        assertEquals(Long.toString(expected), LoginUsersParser.findMostRecentAccountId(vdf));
    }

    @Test
    public void returnsNullWhenNoMostRecentUser() {
        String vdf = "\"users\" { \"76561198000000100\" { \"MostRecent\" \"0\" } }";
        assertNull(LoginUsersParser.findMostRecentAccountId(vdf));
        assertNull(LoginUsersParser.findMostRecentAccountId(""));
        assertNull(LoginUsersParser.findMostRecentAccountId(null));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsInvalidSteamId64() {
        LoginUsersParser.steamId64ToAccountId(12345L);
    }
}
