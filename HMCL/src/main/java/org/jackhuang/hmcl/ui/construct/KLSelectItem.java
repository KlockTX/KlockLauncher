// SPDX-FileCopyrightText: Copyright (C) 2026 The HMCL Authors
// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-HMCL
package org.jackhuang.hmcl.ui.construct;

import javafx.beans.property.StringProperty;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.jetbrains.annotations.NotNullByDefault;

/// Shared selected-state row used by every rich select popup.
///
/// Selected and hovered rows both use the same full-width rounded tint as the
/// side navigation, so selection is one simple, familiar block.
@NotNullByDefault
public final class KLSelectItem extends HBox {
    /// Selected pseudo class shared with the popup CSS.
    private static final PseudoClass SELECTED = PseudoClass.getPseudoClass("selected");

    /// Primary title label.
    private final Label titleLabel = new Label();

    /// Optional description label.
    private final Label subtitleLabel = new Label();

    /// Builds an empty reusable row.
    public KLSelectItem() {
        getStyleClass().add("kl-select-item");
        setAlignment(Pos.CENTER_LEFT);
        setSpacing(8);

        titleLabel.getStyleClass().add("title-label");
        subtitleLabel.getStyleClass().add("subtitle-label");
        subtitleLabel.setWrapText(true);

        VBox body = new VBox(titleLabel, subtitleLabel);
        body.getStyleClass().add("kl-select-item-body");
        HBox.setHgrow(body, Priority.ALWAYS);
        getChildren().setAll(body);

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

    /// Applies the selected state using the same tint as navigation.
    public void setSelected(boolean selected) {
        pseudoClassStateChanged(SELECTED, selected);
    }
}
