// SPDX-FileCopyrightText: Copyright (C) 2026 The HMCL Authors
// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-HMCL
package org.jackhuang.hmcl.ui.construct;

import com.jfoenix.controls.JFXButton;
import javafx.scene.control.ContentDisplay;
import org.jackhuang.hmcl.ui.SVG;
import org.jetbrains.annotations.NotNullByDefault;

/// KlockLauncher button factory for consistent primary, tonal, text, and danger actions.
@NotNullByDefault
public final class KLButton extends JFXButton {
    /// Visual role of the button.
    public enum Variant {
        PRIMARY,
        TONAL,
        TEXT,
        DANGER
    }

    /// Creates a button with the requested KL variant.
    private KLButton(String text, Variant variant) {
        super(text);
        getStyleClass().addAll("kl-button", switch (variant) {
            case PRIMARY -> "kl-button-primary";
            case TONAL -> "kl-button-tonal";
            case TEXT -> "kl-button-text";
            case DANGER -> "kl-button-danger";
        });
        setMinHeight(40);
        setPrefHeight(40);
        setMaxHeight(40);
    }

    /// Creates a filled primary action.
    public static KLButton primary(String text) {
        return new KLButton(text, Variant.PRIMARY);
    }

    /// Creates a low-emphasis tonal action.
    public static KLButton tonal(String text) {
        return new KLButton(text, Variant.TONAL);
    }

    /// Creates a text-only action.
    public static KLButton text(String text) {
        return new KLButton(text, Variant.TEXT);
    }

    /// Creates a destructive action.
    public static KLButton danger(String text) {
        return new KLButton(text, Variant.DANGER);
    }

    /// Creates a compact icon-only action with an accessible label.
    public static KLButton icon(SVG icon, String accessibleText, Variant variant) {
        KLButton button = new KLButton("", variant);
        button.setGraphic(icon.createIcon(18));
        button.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        button.setAccessibleText(accessibleText);
        button.setMinSize(36, 36);
        button.setPrefSize(36, 36);
        button.setMaxSize(36, 36);
        return button;
    }
}
