/**
 *  Copyright (C) 2002-2024   The FreeCol Team
 *
 *  This file is part of FreeCol.
 *
 *  FreeCol is free software: you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License as published by
 *  the Free Software Foundation, either version 2 of the License, or
 *  (at your option) any later version.
 *
 *  FreeCol is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with FreeCol.  If not, see <http://www.gnu.org/licenses/>.
 */

package net.sf.freecol.server.model;

import java.util.List;

import net.sf.freecol.common.model.Building;
import net.sf.freecol.common.model.BuildingType;
import net.sf.freecol.common.model.Colony;
import net.sf.freecol.common.model.EndTurnAlert;
import net.sf.freecol.common.model.GoodsType;
import net.sf.freecol.common.model.TileType;
import net.sf.freecol.common.model.Unit;
import net.sf.freecol.server.ServerTestHelper;
import net.sf.freecol.util.test.FreeColTestCase;


/**
 * Checks that the End Turn screen warns about exactly those colonies
 * that lose a colonist to starvation when the turn ends.
 */
public class EndTurnAlertTest extends FreeColTestCase {

    private static final BuildingType townHallType
        = spec().getBuildingType("model.building.townHall");
    private static final GoodsType foodType = spec().getPrimaryFoodType();
    private static final TileType marsh
        = spec().getTileType("model.tile.marsh");

    private static final int COLONISTS = 3;


    /**
     * Create a colony where nobody farms, so it uses more food than it
     * produces, with a given amount of food in store.
     */
    private Colony createHungryColony(int storedFood) {
        Colony colony = createStandardColony(COLONISTS);
        final Building townHall = colony.getBuilding(townHallType);
        for (Unit u : colony.getUnitList()) u.setLocation(townHall);
        colony.removeGoods(foodType);
        if (storedFood > 0) colony.addGoods(foodType, storedFood);
        colony.invalidateCache();
        return colony;
    }

    /** How much food the hungry colony loses each turn. */
    private int getShortage(Colony colony) {
        int shortage = -colony.getAdjustedNetProductionOf(foodType);
        assertTrue("Colony should be losing food", shortage > 0);
        return shortage;
    }

    public void testStarvingColonyGivesAlert() {
        ServerTestHelper.startServerGame(getTestMap(marsh));
        Colony colony = createHungryColony(0);

        List<EndTurnAlert> alerts = EndTurnAlert.getAlerts(colony.getOwner());
        assertEquals("One starving colony", 1, alerts.size());
        assertEquals(EndTurnAlert.Type.STARVATION, alerts.get(0).getType());
        assertSame(colony, alerts.get(0).getColony());
        assertEquals("model.colony.starving",
                     alerts.get(0).getMessage().getId());
    }

    public void testWellStockedColonyGivesNoAlert() {
        ServerTestHelper.startServerGame(getTestMap(marsh));
        Colony colony = createHungryColony(100);

        assertTrue("Enough food for many turns",
                   EndTurnAlert.getAlerts(colony.getOwner()).isEmpty());
    }

    public void testAlertComesTrue() {
        ServerTestHelper.startServerGame(getTestMap(marsh));
        Colony colony = createHungryColony(0);
        // One less than needed
        colony.addGoods(foodType, getShortage(colony) - 1);
        colony.invalidateCache();
        assertEquals(1, EndTurnAlert.getAlerts(colony.getOwner()).size());

        ServerTestHelper.newTurn();
        assertEquals("A colonist starves", COLONISTS - 1,
                     colony.getUnitCount());
    }

    public void testExactlyEnoughFoodGivesNoAlert() {
        ServerTestHelper.startServerGame(getTestMap(marsh));
        Colony colony = createHungryColony(0);
        colony.addGoods(foodType, getShortage(colony));
        colony.invalidateCache();
        assertTrue(EndTurnAlert.getAlerts(colony.getOwner()).isEmpty());

        ServerTestHelper.newTurn();
        assertEquals("Nobody starves", COLONISTS, colony.getUnitCount());
    }
}
