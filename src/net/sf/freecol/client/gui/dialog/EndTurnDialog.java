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

package net.sf.freecol.client.gui.dialog;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.logging.Logger;

import javax.swing.AbstractAction;
import javax.swing.DefaultListModel;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.ListCellRenderer;
import javax.swing.ListModel;
import javax.swing.SwingConstants;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.plaf.PanelUI;

import net.miginfocom.swing.MigLayout;
import net.sf.freecol.client.FreeColClient;
import net.sf.freecol.client.gui.panel.FreeColButton.ButtonStyle;
import net.sf.freecol.client.gui.panel.FreeColPanel;
import net.sf.freecol.client.gui.panel.MigPanel;
import net.sf.freecol.client.gui.panel.Utility;
import net.sf.freecol.client.gui.plaf.FreeColSelectedPanelUI;
import net.sf.freecol.common.i18n.Messages;
import net.sf.freecol.common.model.EndTurnAlert;
import net.sf.freecol.common.model.StringTemplate;
import net.sf.freecol.common.model.Unit;


/**
 * Displays colonies that are about to lose a colonist and units that
 * have no orders, and allows the player to either end turn immediately
 * or stop to deal with them.
 */
public final class EndTurnDialog extends FreeColPanel {

    @SuppressWarnings("unused")
    private static final Logger logger = Logger.getLogger(EndTurnDialog.class.getName());

    /** The list of units to display. */
    private final JList<UnitWrapper> unitList;

    /** The list of colonies that need attention. */
    private final JList<AlertWrapper> alertList;


    /**
     * Creates a new dialog.
     * 
     * @param freeColClient The {@code FreeColClient}
     * @param units The list of units that still have moves left.
     * @param alerts The list of colonies that need attention.
     */
    public EndTurnDialog(FreeColClient freeColClient, List<Unit> units,
                         List<EndTurnAlert> alerts) {
        super(freeColClient, null, new MigLayout("wrap 1, fill", "[align center]", "[][][][][growprio 200][]"));

        final JLabel header = Utility.localizedHeader(Messages.nameKey("endTurnDialog"), Utility.FONTSPEC_TITLE);       
        
        JTextArea text = Utility.localizedTextArea(StringTemplate
            .template("endTurnDialog.areYouSure")
            .addAmount("%number%", units.size()));

        DefaultListModel<UnitWrapper> model = new DefaultListModel<>();
        for (Unit unit : units) {
            model.addElement(new UnitWrapper(unit));
        }

        final int numUnitRows = Math.min(4, units.size());
        
        this.unitList = new JList<>(model);
        this.unitList.setVisibleRowCount(numUnitRows);
        this.unitList.setCellRenderer(new UnitCellRenderer());
        this.unitList.getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "select");
        this.unitList.getActionMap().put("select", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent ae) {
                    selectUnit();
                }
            });
        
        this.unitList.addListSelectionListener(new ListSelectionListener() {
                @Override
                public void valueChanged(ListSelectionEvent e) {
                    if (e.getValueIsAdjusting()) return;
                    selectUnit();
                }
            });

        JScrollPane listScroller = new JScrollPane(this.unitList);
        
        this.alertList = createAlertList(alerts);

        add(header, "growx, shrinkx");
        if (!alerts.isEmpty()) {
            JTextArea alertText = Utility.localizedTextArea(StringTemplate
                .template("endTurnDialog.colonies")
                .addAmount("%number%", alerts.size()));
            add(alertText, "newline 20, growx, shrinkx, wmin 100");
            add(new JScrollPane(this.alertList), "newline 10, growx, shrink");
        }
        if (!units.isEmpty()) {
            add(text, "newline 20, growx, shrinkx, wmin 100");
            add(listScroller, "newline 10, grow, shrink");
        }
        
        okButton = Utility.localizedButton("ok").withButtonStyle(ButtonStyle.IMPORTANT);
        okButton.addActionListener(ae -> {
            getGUI().removeComponent(this);
            getFreeColClient().getInGameController().endTurn(false);
        });
        add(okButton, "newline, split 2, tag ok");
        
        final JButton cancelButton = Utility.localizedButton("cancel");
        cancelButton.addActionListener(ae -> {
            getGUI().removeComponent(this);
        });
        add(cancelButton, "tag cancel");
        
        setEscapeAction(new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent ae) {
                cancelButton.doClick();
            }
        });
    }

    /**
     * Create the list of colonies that need attention.
     *
     * @param alerts The {@code EndTurnAlert}s to list.
     * @return The list component.
     */
    private JList<AlertWrapper> createAlertList(List<EndTurnAlert> alerts) {
        DefaultListModel<AlertWrapper> model = new DefaultListModel<>();
        for (EndTurnAlert alert : alerts) {
            model.addElement(new AlertWrapper(alert));
        }

        final JList<AlertWrapper> list = new JList<>(model);
        list.setVisibleRowCount(Math.min(4, alerts.size()));
        list.setCellRenderer(new AlertCellRenderer());
        list.getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "select");
        list.getActionMap().put("select", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent ae) {
                    selectAlert();
                }
            });
        list.addListSelectionListener((ListSelectionEvent e) -> {
                if (!e.getValueIsAdjusting()) selectAlert();
            });
        return list;
    }

    /**
     * Open the colony of the current alert in the list.
     *
     * This dialog closes first, so that the colonies are checked again
     * the next time the player ends the turn.
     */
    private void selectAlert() {
        final AlertWrapper wrapper = this.alertList.getSelectedValue();
        if (wrapper == null) return;
        getGUI().removeComponent(this);
        getGUI().showColonyPanel(wrapper.alert.getColony(), null);
    }

    /**
     * Select the current unit in the list.
     */
    private void selectUnit() {
        final UnitWrapper wrapper = this.unitList.getSelectedValue();
        if (wrapper != null && wrapper.unit != null) {
            if (wrapper.unit.isInEurope()) {
                getGUI().showEuropePanel();
            } else {
                getGUI().changeView(wrapper.unit, false);
                if (wrapper.unit.getColony() != null) {
                    getGUI().showColonyPanel(wrapper.unit.getColony(), wrapper.unit);
                }
            }
        }
    }
    
    
    /**
     * We need to wrap the Unit class in order to make the JList
     * support keystroke navigation.  JList.getNextMatch uses the
     * toString() method, but the toString() method of FreeCol objects
     * provides debugging information rather than a searchable name.
     */
    private static class UnitWrapper {

        public final Unit unit;
        public final String name;
        public final String location;


        public UnitWrapper(Unit unit) {
            this.unit = unit;
            this.name = unit.getDescription(Unit.UnitLabelType.NATIONAL);
            this.location = Messages.message(unit.getLocation()
                .getLocationLabelFor(unit.getOwner()));
        }

        @Override
        public String toString() {
            return name;
        }
    }

    /**
     * Wraps an alert for the same reason as {@link UnitWrapper}.
     */
    private static class AlertWrapper {

        public final EndTurnAlert alert;
        public final String message;


        public AlertWrapper(EndTurnAlert alert) {
            this.alert = alert;
            this.message = Messages.message(alert.getMessage());
        }

        @Override
        public String toString() {
            return message;
        }
    }

    private class AlertCellRenderer implements ListCellRenderer<AlertWrapper> {

        @Override
        public Component getListCellRendererComponent(JList<? extends AlertWrapper> list,
                AlertWrapper value, int index, boolean isSelected, boolean cellHasFocus) {
            final JPanel panel = new MigPanel(new MigLayout("", "[][grow, fill]"));
            panel.setOpaque(false);
            if (isSelected) {
                panel.setUI((PanelUI)FreeColSelectedPanelUI.createUI(panel));
            }
            panel.add(new JLabel(new ImageIcon(getImageLibrary()
                .getSmallerSettlementImage(value.alert.getColony()))));
            panel.add(new JLabel(value.message));
            return panel;
        }
    }

    private class UnitCellRenderer implements ListCellRenderer<UnitWrapper> {

        public UnitCellRenderer() {
            
        }

        public Component getListCellRendererComponent(JList<? extends UnitWrapper> list,
                UnitWrapper value, int index, boolean isSelected, boolean cellHasFocus) {
            final JLabel imageLabel = new JLabel();
            imageLabel.setIcon(new ImageIcon(getImageLibrary().getSmallerUnitImage(value.unit)));
            imageLabel.setHorizontalAlignment(SwingConstants.CENTER);
            
            final JLabel nameLabel = new JLabel();
            nameLabel.setText(value.name);
            
            final JLabel locationLabel = new JLabel();
            locationLabel.setFont(locationLabel.getFont().deriveFont(Font.ITALIC));
            locationLabel.setText(value.location);
            
            final JPanel panel;
            if (isSelected) {
                panel = new MigPanel(new MigLayout("", "[fill]"));
                panel.setOpaque(false);
                panel.setUI((PanelUI)FreeColSelectedPanelUI.createUI(panel));
            } else {
                panel = new MigPanel(new MigLayout("", "[fill]"));
                panel.setOpaque(false);
            }
            
            final Dimension largestIconSize = largestIconSize(list);
            panel.add(imageLabel, "center, width " + largestIconSize.width + "px!, height " + largestIconSize.height + "px!");
            panel.add(nameLabel, "split 2, flowy, grow");
            panel.add(locationLabel, "grow");
            
            return panel;
        }
        
        private Dimension largestIconSize(JList<? extends UnitWrapper> list) {
            final ListModel<? extends UnitWrapper> model = list.getModel();
            int largestWidth = 0;
            int largestHeight = 0;
            for (int i=0; i<model.getSize(); i++) {
                final UnitWrapper value = model.getElementAt(i);
                final BufferedImage image = getImageLibrary().getSmallerUnitImage(value.unit);
                if (image.getWidth() > largestWidth) {
                    largestWidth = image.getWidth();
                }
                if (image.getHeight() > largestHeight) {
                    largestHeight = image.getHeight(); 
                }
            }
            return new Dimension(largestWidth, largestHeight);
        }
    }
}
