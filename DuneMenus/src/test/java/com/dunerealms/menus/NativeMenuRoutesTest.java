package com.dunerealms.menus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class NativeMenuRoutesTest {
    @Test void coreAndEssentialsOpenTheExistingMenus() {
        assertEquals("hub", NativeMenuRoutes.menuFor("dunecore:dune", new String[]{"menu"}));
        assertEquals("travel", NativeMenuRoutes.menuFor("dunecore:dune", new String[]{"travel"}));
        assertEquals("travel", NativeMenuRoutes.menuFor("duneess:duneess", new String[]{"travel"}));
        assertEquals("exchange", NativeMenuRoutes.menuFor("duneess:exchange", new String[0]));
    }

    @Test void argumentsAndNonMenuCommandsStayWithTheOriginalExecutor() {
        assertNull(NativeMenuRoutes.menuFor("dunecore:dune", new String[]{"travel", "arrakis"}));
        assertNull(NativeMenuRoutes.menuFor("duneess:duneess", new String[]{"balance"}));
        assertNull(NativeMenuRoutes.menuFor("duneess:exchange", new String[]{"collect"}));
    }

    @Test void routesServicesWithoutReplacingEssentialsOrClanMembership() {
        assertEquals("dm", NativeMenuRoutes.duneService(new String[]{"menu", "travel"}));
        assertEquals("house", NativeMenuRoutes.duneService(new String[]{"FACTION"}));
        assertEquals("clan", NativeMenuRoutes.duneService(new String[]{"clan"}));
        assertNull(NativeMenuRoutes.duneService(new String[]{"clan", "invite", "player"}));
        assertNull(NativeMenuRoutes.duneService(new String[]{"home", "sietch"}));
    }
}
