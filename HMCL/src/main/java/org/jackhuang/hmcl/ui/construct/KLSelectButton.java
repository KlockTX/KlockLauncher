// SPDX-FileCopyrightText: Copyright (C) 2026 The HMCL Authors
// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-HMCL
package org.jackhuang.hmcl.ui.construct;

import com.jfoenix.controls.JFXPopup;
import javafx.beans.binding.Bindings;
import javafx.beans.property.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.jackhuang.hmcl.ui.FXUtils;
import org.jackhuang.hmcl.ui.SVG;
import org.jackhuang.hmcl.util.javafx.MappedObservableList;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Objects;
import java.util.function.Function;

import static org.jackhuang.hmcl.ui.FXUtils.determineOptimalPopupPosition;

/// Compact Klock select control with a rich title/subtitle popup menu.
@NotNullByDefault
public final class KLSelectButton<T> extends Button {
    /// Selected-item pseudo class used by the popup rows.
    private static final PseudoClass SELECTED = PseudoClass.getPseudoClass("selected");

    /// Popup holding the rich menu.
    private @Nullable JFXPopup popup;

    /// Keeps a reference to the mapped popup rows.
    private @Nullable ObservableList<Node> popupItems;

    /// Menu items.
    private final ListProperty<T> items = new SimpleListProperty<>(this, "items", FXCollections.emptyObservableList());

    /// Current value.
    private final ObjectProperty<T> value = new SimpleObjectProperty<>(this, "value");

    /// Converts the value to the trigger text.
    private final ObjectProperty<Function<T, String>> converter = new SimpleObjectProperty<>(this, "converter");

    /// Converts a menu item to its subtitle.
    private final ObjectProperty<Function<T, String>> descriptionConverter =
            new SimpleObjectProperty<>(this, "descriptionConverter");

    /// Creates an empty compact select.
    public KLSelectButton() {
        getStyleClass().add("kl-select");
        setGraphic(SVG.UNFOLD_MORE.createIcon(16));
        setContentDisplay(ContentDisplay.RIGHT);
        value.addListener((observable, oldValue, newValue) -> updateText());
        converter.addListener((observable, oldValue, newValue) -> updateText());
        setOnAction(event -> toggle());
    }

    /// Returns the popup trigger text property.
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

    /// Returns the menu items.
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

    /// Sets the value-to-text converter.
    public void setConverter(Function<T, String> converter) {
        this.converter.set(converter);
        updateText();
    }

    /// Sets the value-to-subtitle converter.
    public void setDescriptionConverter(Function<T, String> converter) {
        descriptionConverter.set(converter);
    }

    /// Updates the trigger text from the current value.
    private void updateText() {
        Function<T, String> current = converter.get();
        setText(current != null ? current.apply(value.get()) : Objects.toString(value.get(), ""));
    }

    /// Toggles the rich popup.
    private void toggle() {
        if (popup == null) {
            PopupMenu menu = new PopupMenu();
            menu.getStyleClass().add("kl-select-popup");
            popup = new JFXPopup(menu);
            Bindings.bindContent(menu.getContent(), popupItems = MappedObservableList.create(items, item -> {
                Label title = new Label();
                title.getStyleClass().add("title-label");
                Function<T, String> current = converter.get();
                title.setText(current != null ? current.apply(item) : Objects.toString(item, ""));

                Label subtitle = new Label();
                subtitle.getStyleClass().add("subtitle-label");
                Function<T, String> description = descriptionConverter.get();
                subtitle.setText(description != null ? description.apply(item) : "");

                VBox box = new VBox(title, subtitle);
                box.getStyleClass().add("kl-select-item-body");
                if (subtitle.getText().isEmpty()) {
                    box.getChildren().setAll(title);
                }

                StackPane wrapper = new StackPane(box);
                wrapper.setAlignment(Pos.CENTER_LEFT);
                wrapper.getStyleClass().add("kl-select-item");
                wrapper.setMouseTransparent(true);
                RipplerContainer rippler = new RipplerContainer(wrapper);
                rippler.setOnAction(event -> {
                    setValue(item);
                    popup.hide();
                });
                FXUtils.onChangeAndOperate(value, selected ->
                        wrapper.pseudoClassStateChanged(SELECTED, Objects.equals(selected, item)));
                return rippler;
            }));
            popup.showingProperty().addListener((observable, oldValue, showing) ->
                    setPressFeedbackEnabled(!showing));
            menu.addEventHandler(javafx.scene.input.KeyEvent.KEY_PRESSED, event -> {
                if (event.getCode() == javafx.scene.input.KeyCode.ESCAPE)
                    popup.hide();
            });
        }

        if (popup.isShowing()) {
            popup.hide();
        } else {
            JFXPopup.PopupVPosition position = determineOptimalPopupPosition(this, popup);
            popup.show(this, position, JFXPopup.PopupHPosition.LEFT, 0,
                    position == JFXPopup.PopupVPosition.TOP ? getHeight() : -getHeight(), true);
        }
    }

    /// Enables or disables the trigger press feedback.
    private void setPressFeedbackEnabled(boolean enabled) {
        pseudoClassStateChanged(PseudoClass.getPseudoClass("pressed"), !enabled);
    }
}
