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

package net.sf.freecol.common.model;

import java.util.ArrayList;
import java.util.List;


/**
 * A warning about a colony that will suffer a loss when the turn ends,
 * shown to the player while the loss can still be prevented.
 */
public final class EndTurnAlert {

    /** The kinds of loss to warn about. */
    public enum Type {
        /** A colonist will starve when the turn ends. */
        STARVATION
    }

    /** The kind of loss. */
    private final Type type;

    /** The colony that needs attention. */
    private final Colony colony;


    /**
     * Create a new alert.
     *
     * @param type The kind of loss.
     * @param colony The {@code Colony} that needs attention.
     */
    private EndTurnAlert(Type type, Colony colony) {
        this.type = type;
        this.colony = colony;
    }

    /**
     * Get the kind of loss.
     *
     * @return The alert type.
     */
    public Type getType() {
        return this.type;
    }

    /**
     * Get the colony that needs attention.
     *
     * @return The {@code Colony}.
     */
    public Colony getColony() {
        return this.colony;
    }

    /**
     * Get the text to show to the player.
     *
     * @return A {@code StringTemplate} describing the problem.
     */
    public StringTemplate getMessage() {
        return StringTemplate.template("model.colony.starving")
            .addName("%colony%", this.colony.getName());
    }

    /**
     * Get the alerts for all the colonies of a player.
     *
     * Zero starvation turns means that the stored food will not cover
     * the coming turn, which is when the server removes a colonist.
     *
     * @param player The {@code Player} to check.
     * @return A list of alerts, empty if no colony needs attention.
     */
    public static List<EndTurnAlert> getAlerts(Player player) {
        final List<EndTurnAlert> alerts = new ArrayList<>();
        for (Colony colony : player.getColonyList()) {
            if (colony.getStarvationTurns() == 0) {
                alerts.add(new EndTurnAlert(Type.STARVATION, colony));
            }
        }
        return alerts;
    }
}
