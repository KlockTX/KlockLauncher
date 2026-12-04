// SPDX-FileCopyrightText: Copyright (C) 2026 The HMCL Authors
// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-HMCL
package org.jackhuang.hmcl.ui.construct;

import com.jfoenix.controls.JFXTextField;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.StringProperty;
import javafx.geometry.Pos;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import org.jackhuang.hmcl.ui.SVG;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;

/// Shared compact search box with a transparent input and a circular action.
///
/// The component owns only input, focus and the search callback. Filtering,
/// paging, remote requests and persistence belong to the calling page.
@NotNullByDefault
public final class KLSearchBox extends HBox {
    /// Text input displayed inside the search container.
    private final JFXTextField input = new JFXTextField();

    /// Circular search action embedded at the trailing edge.
    private final KLButton action = KLButton.icon(
            SVG.SEARCH, "Search", KLButton.Variant.PRIMARY);

    /// Whether a search is currently running.
    private final BooleanProperty busy = new SimpleBooleanProperty(this, "busy", false);

    /// Callback invoked by Enter or the search button.
    private @Nullable Runnable onSearch;

    /// Creates a search box with the supplied prompt and accessible action label.
    public KLSearchBox(String prompt, String accessibleAction) {
        getStyleClass().addAll("kl-search-box", "skin-search-box");
        setAlignment(Pos.CENTER_LEFT);
        setSpacing(4);
        setMinHeight(40);
        setPrefHeight(40);
        setMaxHeight(40);

        input.setPromptText(prompt);
        input.setMaxWidth(Double.MAX_VALUE);
        input.setOnAction(event -> search());
        HBox.setHgrow(input, Priority.ALWAYS);

        action.setAccessibleText(accessibleAction);
        action.setOnAction(event -> search());
        getChildren().setAll(input, action);

        busy.addListener((observable, oldValue, newValue) -> {
            input.setDisable(newValue);
            action.setDisable(newValue);
        });
    }

    /// Returns the editable text property.
    public StringProperty textProperty() {
        return input.textProperty();
    }

    /// Returns the current text.
    public String getText() {
        return input.getText();
    }

    /// Returns the prompt text property.
    public StringProperty promptTextProperty() {
        return input.promptTextProperty();
    }

    /// Returns the busy property.
    public BooleanProperty busyProperty() {
        return busy;
    }

    /// Sets whether search input and action are temporarily disabled.
    public void setBusy(boolean value) {
        busy.set(value);
    }

    /// Installs the callback shared by Enter and the search button.
    public void setOnSearch(@Nullable Runnable callback) {
        onSearch = callback;
    }

    /// Moves keyboard focus to the input.
    public void requestInputFocus() {
        input.requestFocus();
    }

    /// Invokes the current callback unless the component is busy.
    private void search() {
        if (!busy.get() && onSearch != null)
            onSearch.run();
    }
}
