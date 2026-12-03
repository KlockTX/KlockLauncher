// SPDX-FileCopyrightText: Copyright (C) 2026 The HMCL Authors
// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-HMCL
package org.jackhuang.hmcl.ui.main;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.jackhuang.hmcl.Metadata;
import org.jackhuang.hmcl.ui.FXUtils;
import org.jackhuang.hmcl.ui.SVG;
import org.jackhuang.hmcl.ui.ScrollUtils;
import org.jackhuang.hmcl.ui.construct.ComponentList;
import org.jackhuang.hmcl.ui.construct.KLButton;
import org.jackhuang.hmcl.ui.construct.LineButton;
import org.jackhuang.hmcl.ui.construct.LinePane;
import org.jackhuang.hmcl.ui.construct.SpinnerPane;
import org.jetbrains.annotations.NotNullByDefault;

import static org.jackhuang.hmcl.util.i18n.I18n.i18n;

/// Compact project landing page: identity, entry points, principles, and attribution.
@NotNullByDefault
public final class AboutPage extends SpinnerPane {
    /// Builds the page from launcher metadata only.
    public AboutPage() {
        VBox content = new VBox(24);
        content.setPadding(new Insets(24, 32, 32, 32));
        content.getStyleClass().add("spinner-pane-content");

        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        ScrollUtils.installSmoothScrolling(scrollPane);
        setContent(scrollPane);

        ImageView logo = new ImageView(FXUtils.newBuiltinImage("/assets/img/icon@4x.png"));
        logo.setFitWidth(72);
        logo.setFitHeight(72);
        logo.setSmooth(true);

        Label title = new Label("KlockLauncher");
        title.getStyleClass().add("about-hero-title");
        Label version = new Label(Metadata.VERSION);
        version.getStyleClass().add("subtitle-label");
        Label tagline = new Label(i18n("about.tagline"));
        tagline.getStyleClass().add("about-tagline");
        tagline.setWrapText(true);

        KLButton download = KLButton.primary(i18n("download"));
        download.setOnAction(event -> FXUtils.openLink(Metadata.MANUAL_UPDATE_URL));
        KLButton source = KLButton.tonal("GitHub");
        source.setOnAction(event -> FXUtils.openLink(Metadata.REPOSITORY_URL));
        KLButton issues = KLButton.text(i18n("about.issues"));
        issues.setOnAction(event -> FXUtils.openLink(Metadata.CONTACT_URL));
        HBox actions = new HBox(10, download, source, issues);
        actions.setAlignment(Pos.CENTER);

        VBox hero = new VBox(8, logo, title, version, tagline, actions);
        hero.setAlignment(Pos.CENTER);
        hero.setPadding(new Insets(28, 24, 24, 24));
        hero.getStyleClass().addAll("card", "card-non-transparent");

        ComponentList values = new ComponentList();
        {
            values.getContent().setAll(
                    fact(SVG.PUBLIC, i18n("about.fact.platform"), i18n("about.fact.platform.desc")),
                    fact(SVG.PERSON, i18n("about.fact.skin"), i18n("about.fact.skin.desc")),
                    fact(SVG.DOWNLOAD, i18n("about.fact.dependency"), i18n("about.fact.dependency.desc"))
            );
        }

        ComponentList legal = new ComponentList();
        {
            LineButton license = LineButton.createExternalLinkButton(Metadata.EULA_URL);
            license.setLargeTitle(true);
            license.setLeading(SVG.FILE_OPEN.createIcon(24));
            license.setTitle(i18n("about.license"));
            license.setSubtitle(i18n("about.license.statement"));

            LineButton upstream = LineButton.createExternalLinkButton("https://github.com/HMCL-dev/HMCL");
            upstream.setLargeTitle(true);
            upstream.setLeading(SVG.OPEN_IN_NEW.createIcon(24));
            upstream.setTitle(i18n("about.hmcl"));
            upstream.setSubtitle(i18n("about.hmcl.statement"));

            legal.getContent().setAll(license, upstream);
        }

        Label credit = new Label(i18n("about.credit.line"));
        credit.getStyleClass().add("subtitle-label");
        credit.setWrapText(true);

        content.getChildren().setAll(
                ComponentList.createComponentListTitle(i18n("about")),
                hero,
                ComponentList.createComponentListTitle(i18n("about.values")),
                values,
                ComponentList.createComponentListTitle(i18n("about.legal")),
                legal,
                credit
        );
    }

    /// Creates one concise value row.
    private static LinePane fact(SVG icon, String title, String subtitle) {
        LinePane pane = new LinePane();
        pane.setLargeTitle(true);
        pane.setLeading(icon.createIcon(24));
        pane.setTitle(title);
        pane.setSubtitle(subtitle);
        return pane;
    }
}
