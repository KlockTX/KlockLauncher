// SPDX-FileCopyrightText: Copyright (C) 2026 The HMCL Authors
// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-HMCL
package org.jackhuang.hmcl.ui.construct;

import javafx.beans.property.StringProperty;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.jackhuang.hmcl.ui.SVG;
import org.jetbrains.annotations.NotNullByDefault;

/// Shared selected-state row used by every rich select popup.
///
/// The selection is communicated by a leading accent and a trailing check,
/// never by a full-row fill, so every dropdown looks the same.
@NotNullByDefault
public final class KLSelectItem extends HBox {
    /// Selected pseudo class shared with the popup CSS.
    private static final PseudoClass SELECTED = PseudoClass.getPseudoClass("selected");

    /// Primary title label.
    private final Label titleLabel = new Label();

    /// Optional description label.
    private final Label subtitleLabel = new Label();

    /// Leading selected accent.
    private final Region accent = new Region();

    /// Trailing selected check.
    private final Node check = SVG.CHECK.createIcon(16);

    /// Builds an empty reusable row.
    public KLSelectItem() {
        getStyleClass().add("kl-select-item");
        setAlignment(Pos.CENTER_LEFT);
        setSpacing(10);

        titleLabel.getStyleClass().add("title-label");
        subtitleLabel.getStyleClass().add("subtitle-label");
        subtitleLabel.setWrapText(true);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox titleRow = new HBox(8, titleLabel, spacer, check);
        titleRow.setAlignment(Pos.CENTER_LEFT);

        VBox body = new VBox(titleRow, subtitleLabel);
        body.getStyleClass().add("kl-select-item-body");
        HBox.setHgrow(body, Priority.ALWAYS);

        accent.getStyleClass().add("kl-select-accent");
        check.getStyleClass().add("kl-select-check");
        getChildren().setAll(accent, body);

        subtitleLabel.textProperty().addListener((observable, oldValue, newValue) -> {
            boolean empty = newValue == null || newValue.isBlank();
            subtitleLabel.setVisible(!empty);
            subtitleLabel.setManaged(!empty);
        });
        setSelected(false);
    }

    /// Returns the title text property.
    public StringProperty titleProperty() {
        return titleLabel.textProperty();
    }

    /// Sets the title text.
    public void setTitle(String title) {
        titleLabel.setText(title);
    }

    /// Returns the subtitle text property.
    public StringProperty subtitleProperty() {
        return subtitleLabel.textProperty();
    }

    /// Sets the subtitle text.
    public void setSubtitle(String subtitle) {
        subtitleLabel.setText(subtitle);
    }

    /// Applies the selected state to the row, accent, and check.
    public void setSelected(boolean selected) {
        pseudoClassStateChanged(SELECTED, selected);
        accent.setVisible(selected);
        accent.setManaged(selected);
        check.setVisible(selected);
        check.setManaged(selected);
    }
}
