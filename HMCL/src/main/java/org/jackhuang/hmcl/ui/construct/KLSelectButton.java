// SPDX-FileCopyrightText: Copyright (C) 2026 The HMCL Authors
// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-HMCL
package org.jackhuang.hmcl.ui.construct;

import javafx.beans.property.*;
import javafx.collections.FXCollections;
import javafx.css.PseudoClass;
import javafx.geometry.Bounds;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Popup;
import org.jackhuang.hmcl.ui.SVG;
import org.jetbrains.annotations.NotNullByDefault;

import java.util.Collection;
import java.util.Objects;
import java.util.function.Function;

/// Compact Klock select with a lightweight, non-animated rich menu.
///
/// The menu is a plain Popup instead of JFXPopup so opening it does not run
/// a scale/fade animation or build a ripple for every row.
@NotNullByDefault
public final class KLSelectButton<T> extends Button {
    /// Selected-item pseudo class used by menu rows.
    private static final PseudoClass SELECTED = PseudoClass.getPseudoClass("selected");

    /// Reused lightweight popup.
    private final Popup popup = new Popup();

    /// Menu items.
    private final ListProperty<T> items = new SimpleListProperty<>(this, "items", FXCollections.emptyObservableList());

    /// Current value.
    private final ObjectProperty<T> value = new SimpleObjectProperty<>(this, "value");

    /// Converts the value to trigger text.
    private final ObjectProperty<Function<T, String>> converter = new SimpleObjectProperty<>(this, "converter");

    /// Converts an item to its subtitle.
    private final ObjectProperty<Function<T, String>> descriptionConverter =
            new SimpleObjectProperty<>(this, "descriptionConverter");

    /// Creates an empty compact select.
    public KLSelectButton() {
        getStyleClass().add("kl-select");
        setGraphic(SVG.UNFOLD_MORE.createIcon(16));
        setContentDisplay(ContentDisplay.RIGHT);
        popup.setAutoHide(true);
        popup.setAutoFix(true);
        popup.setHideOnEscape(true);
        value.addListener((observable, oldValue, newValue) -> updateText());
        converter.addListener((observable, oldValue, newValue) -> updateText());
        setOnAction(event -> toggle());
    }

    /// Returns the value property.
    public ObjectProperty<T> valueProperty() {
        return value;
    }

    /// Returns the current value.
    public T getValue() {
        return value.get();
    }

    /// Sets the current value.
    public void setValue(T value) {
        this.value.set(value);
    }

    /// Returns the item list.
    public ListProperty<T> itemsProperty() {
        return items;
    }

    /// Replaces the menu items.
    public void setItems(Collection<T> values) {
        items.set(FXCollections.observableArrayList(values));
    }

    /// Replaces the menu items.
    @SafeVarargs
    public final void setItems(T... values) {
        setItems(java.util.Arrays.asList(values));
    }

    /// Sets the trigger text converter.
    public void setConverter(Function<T, String> converter) {
        this.converter.set(converter);
        updateText();
    }

    /// Sets the row subtitle converter.
    public void setDescriptionConverter(Function<T, String> converter) {
        descriptionConverter.set(converter);
    }

    /// Updates the trigger text.
    private void updateText() {
        Function<T, String> current = converter.get();
        setText(current != null ? current.apply(value.get()) : Objects.toString(value.get(), ""));
    }

    /// Opens or hides the lightweight menu.
    private void toggle() {
        if (popup.isShowing()) {
            popup.hide();
            return;
        }
        if (getScene() == null || getScene().getWindow() == null) {
            return;
        }

        VBox menu = new VBox();
        menu.getStyleClass().add("kl-select-popup");
        for (T item : items) {
            menu.getChildren().add(createRow(item));
        }
        popup.getContent().setAll(menu);

        Bounds screen = localToScreen(getBoundsInLocal());
        if (screen == null) {
            return;
        }
        popup.show(getScene().getWindow(), screen.getMinX(), screen.getMaxY() + 4);
    }

    /// Creates one rich menu row.
    private StackPane createRow(T item) {
        Function<T, String> current = converter.get();
        Label title = new Label(current != null ? current.apply(item) : Objects.toString(item, ""));
        title.getStyleClass().add("title-label");

        Function<T, String> description = descriptionConverter.get();
        Label subtitle = new Label(description != null ? description.apply(item) : "");
        subtitle.getStyleClass().add("subtitle-label");
        subtitle.setWrapText(true);

        VBox body = new VBox(title, subtitle);
        body.getStyleClass().add("kl-select-item-body");
        if (subtitle.getText().isEmpty()) {
            body.getChildren().setAll(title);
        }

        StackPane row = new StackPane(body);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("kl-select-item");
        row.pseudoClassStateChanged(SELECTED, Objects.equals(item, value.get()));
        row.setOnMouseClicked(event -> {
            setValue(item);
            popup.hide();
        });
        return row;
    }
}
