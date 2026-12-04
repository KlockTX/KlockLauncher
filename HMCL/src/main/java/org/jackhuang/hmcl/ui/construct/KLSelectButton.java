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
import org.jackhuang.hmcl.ui.animation.AnimationUtils;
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

    /// Converts the value to menu row text.
    private final ObjectProperty<Function<T, String>> converter = new SimpleObjectProperty<>(this, "converter");

    /// Optional converter used only for the closed trigger; rows keep converter.
    private final ObjectProperty<Function<T, String>> triggerConverter =
            new SimpleObjectProperty<>(this, "triggerConverter");

    /// Converts an item to its subtitle.
    private final ObjectProperty<Function<T, String>> descriptionConverter =
            new SimpleObjectProperty<>(this, "descriptionConverter");

    /// Reused popup shell.
    private @Nullable VBox popupMenu;

    /// Whether items or converters changed and rows must be rebuilt.
    private boolean menuDirty = true;

    /// Keyboard-highlighted row index.
    private int highlightedIndex = -1;

    /// Current entrance animation, stopped when the popup closes.
    private @Nullable ParallelTransition openTransition;

    /// Creates an empty compact select.
    public KLSelectButton() {
        getStyleClass().add("kl-select");
        setGraphic(SVG.UNFOLD_MORE.createIcon(16));
        setContentDisplay(ContentDisplay.RIGHT);
        popup.setAutoHide(true);
        popup.setAutoFix(true);
        popup.setHideOnEscape(true);
        value.addListener((observable, oldValue, newValue) -> updateText());
        converter.addListener((observable, oldValue, newValue) -> {
            menuDirty = true;
            updateText();
        });
        triggerConverter.addListener((observable, oldValue, newValue) -> updateText());
        descriptionConverter.addListener((observable, oldValue, newValue) -> menuDirty = true);
        items.addListener((javafx.beans.Observable observable) -> menuDirty = true);
        popup.setOnHidden(event -> stopOpenAnimation());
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

    /// Sets a converter used only for the closed trigger, leaving menu rows intact.
    public void setTriggerConverter(Function<T, String> converter) {
        triggerConverter.set(converter);
        updateText();
    }

    /// Updates the trigger text independently from the menu row text.
    private void updateText() {
        Function<T, String> current = triggerConverter.get();
        if (current == null)
            current = converter.get();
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
        if (menuDirty) {
            menu.getChildren().clear();
            for (T item : items) {
                menu.getChildren().add(createRow(item));
            }
            menuDirty = false;
        }
        installMenuKeyboard(menu);
        highlightedIndex = items.indexOf(value.get());
        updateHighlightedRow(menu);
        popup.getContent().setAll(menu);

        Bounds screen = localToScreen(getBoundsInLocal());
        if (screen == null) {
            return;
        }
        popup.show(getScene().getWindow(), screen.getMinX(), screen.getMaxY() + 4);
        menu.requestFocus();
        animateOpen(menu);
    }

    /// Runs a short entrance animation and releases its temporary cache.
    private void animateOpen(VBox menu) {
        stopOpenAnimation();
        if (!AnimationUtils.isAnimationEnabled()) {
            menu.setOpacity(1);
            menu.setTranslateY(0);
            return;
        }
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
        openTransition = transition;
        transition.setOnFinished(event -> stopOpenAnimation());
        transition.play();
    }

    /// Stops the entrance animation and restores normal rendering state.
    private void stopOpenAnimation() {
        if (openTransition != null) {
            openTransition.stop();
            openTransition = null;
        }
        if (popupMenu != null) {
            popupMenu.setOpacity(1);
            popupMenu.setTranslateY(0);
            popupMenu.setCache(false);
            popupMenu.setCacheHint(javafx.scene.CacheHint.DEFAULT);
        }
    }

    /// Installs keyboard navigation and selection on the reused menu.
    private void installMenuKeyboard(VBox menu) {
        menu.setFocusTraversable(true);
        menu.setOnKeyPressed(event -> {
            if (items.isEmpty())
                return;
            switch (event.getCode()) {
                case ESCAPE -> {
                    popup.hide();
                    event.consume();
                }
                case DOWN, UP -> {
                    int delta = event.getCode() == javafx.scene.input.KeyCode.DOWN ? 1 : -1;
                    highlightedIndex = Math.floorMod(highlightedIndex + delta, items.size());
                    updateHighlightedRow(menu);
                    event.consume();
                }
                case ENTER, SPACE -> {
                    T selected = highlightedIndex >= 0 ? items.get(highlightedIndex) : value.get();
                    if (selected != null) {
                        setValue(selected);
                        popup.hide();
                    }
                    event.consume();
                }
                default -> {
                }
            }
        });
    }

    /// Applies keyboard highlighting to the existing row nodes.
    private void updateHighlightedRow(VBox menu) {
        for (int i = 0; i < menu.getChildren().size(); i++) {
            if (menu.getChildren().get(i) instanceof KLSelectItem row)
                row.setSelected(i == highlightedIndex);
        }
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
