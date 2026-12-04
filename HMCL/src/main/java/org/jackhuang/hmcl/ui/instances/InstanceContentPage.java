// SPDX-FileCopyrightText: Copyright (C) 2026 The HMCL Authors
// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-HMCL
package org.jackhuang.hmcl.ui.instances;

import javafx.geometry.Insets;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;
import org.jackhuang.hmcl.ui.SVG;
import org.jackhuang.hmcl.ui.ScrollUtils;
import org.jackhuang.hmcl.ui.construct.ComponentList;
import org.jackhuang.hmcl.ui.construct.LineButton;
import org.jackhuang.hmcl.ui.construct.SpinnerPane;
import org.jetbrains.annotations.NotNullByDefault;

import static org.jackhuang.hmcl.util.i18n.I18n.i18n;

/// Unified entry point for all instance content types.
@NotNullByDefault
public final class InstanceContentPage extends SpinnerPane {
    /// Creates the overview and wires each row to its existing tab.
    public InstanceContentPage(Runnable mods, Runnable resourcePacks, Runnable worlds, Runnable schematics) {
        VBox content = new VBox(16);
        content.setPadding(new Insets(16, 20, 20, 20));
        content.getStyleClass().add("spinner-pane-content");

        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        ScrollUtils.installSmoothScrolling(scrollPane);
        setContent(scrollPane);

        ComponentList list = new ComponentList();
        list.getContent().setAll(
                row(SVG.EXTENSION, i18n("instance.content.mods"), i18n("instance.content.mods.desc"), mods),
                row(SVG.TEXTURE, i18n("instance.content.resourcepacks"), i18n("instance.content.resourcepacks.desc"), resourcePacks),
                row(SVG.PUBLIC, i18n("instance.content.worlds"), i18n("instance.content.worlds.desc"), worlds),
                row(SVG.SCHEMA, i18n("instance.content.schematics"), i18n("instance.content.schematics.desc"), schematics)
        );

        content.getChildren().setAll(
                ComponentList.createComponentListTitle(i18n("instance.content")),
                list
        );
    }

    /// Creates one navigation row.
    private static LineButton row(SVG icon, String title, String subtitle, Runnable action) {
        LineButton button = new LineButton();
        button.setLargeTitle(true);
        button.setLeading(icon.createIcon(24));
        button.setTitle(title);
        button.setSubtitle(subtitle);
        button.setOnAction(event -> action.run());
        return button;
    }
}
