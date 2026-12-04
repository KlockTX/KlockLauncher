// SPDX-FileCopyrightText: Copyright (C) 2026 The HMCL Authors
// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-HMCL
package org.jackhuang.hmcl.ui.construct;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.beans.property.*;
import javafx.collections.FXCollections;
import javafx.geometry.Bounds;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.layout.VBox;
import javafx.stage.Popup;
import javafx.util.Duration;
import org.jackhuang.hmcl.ui.SVG;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Objects;
import java.util.function.Function;

/// Compact Klock select with a lightweight rich menu.
///
/// The menu is a plain Popup instead of JFXPopup so opening it only runs a
/// short opacity/translate animation and builds no ripple for every row.
@NotNullByDefault
public final class KLSelectButton<T> extends Button {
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

    /// Reused popup shell; rows are rebuilt only when the menu opens.
    private @Nullable VBox popupMenu;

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

        VBox menu = popupMenu;
        if (menu == null) {
            menu = new VBox();
            menu.getStyleClass().add("kl-select-popup");
            popupMenu = menu;
        }
        menu.getChildren().clear();
        for (T item : items) {
            menu.getChildren().add(createRow(item));
        }
        popup.getContent().setAll(menu);

        Bounds screen = localToScreen(getBoundsInLocal());
        if (screen == null) {
            return;
        }
        popup.show(getScene().getWindow(), screen.getMinX(), screen.getMaxY() + 4);
        animateOpen(menu);
    }

    /// Runs a short, single-node entrance animation without JFXPopup's heavy skin.
    private static void animateOpen(VBox menu) {
        menu.setOpacity(0);
        menu.setTranslateY(-8);
        menu.setCache(true);
        menu.setCacheHint(javafx.scene.CacheHint.SPEED);
        ParallelTransition transition = new ParallelTransition(
                new FadeTransition(Duration.millis(180), menu),
                new TranslateTransition(Duration.millis(180), menu)
        );
        ((FadeTransition) transition.getChildren().get(0)).setFromValue(0);
        ((FadeTransition) transition.getChildren().get(0)).setToValue(1);
        ((FadeTransition) transition.getChildren().get(0)).setInterpolator(Interpolator.EASE_BOTH);
        ((TranslateTransition) transition.getChildren().get(1)).setFromY(-8);
        ((TranslateTransition) transition.getChildren().get(1)).setToY(0);
        ((TranslateTransition) transition.getChildren().get(1)).setInterpolator(Interpolator.EASE_BOTH);
        transition.setOnFinished(event -> {
            menu.setCache(false);
            menu.setCacheHint(javafx.scene.CacheHint.DEFAULT);
        });
        transition.play();
    }

    /// Creates one rich menu row from the shared selection component.
    private KLSelectItem createRow(T item) {
        Function<T, String> current = converter.get();
        Function<T, String> description = descriptionConverter.get();
        KLSelectItem row = new KLSelectItem();
        row.setTitle(current != null ? current.apply(item) : Objects.toString(item, ""));
        row.setSubtitle(description != null ? description.apply(item) : "");
        row.setSelected(Objects.equals(item, value.get()));
        row.setOnMouseClicked(event -> {
            setValue(item);
            popup.hide();
        });
        return row;
    }
}
