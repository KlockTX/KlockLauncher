// SPDX-FileCopyrightText: Copyright (C) 2026 The HMCL Authors
// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-HMCL
package org.jackhuang.hmcl.ui.main;

import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;
import org.jackhuang.hmcl.Metadata;
import org.jackhuang.hmcl.ui.FXUtils;
import org.jackhuang.hmcl.ui.SVG;
import org.jackhuang.hmcl.ui.ScrollUtils;
import org.jackhuang.hmcl.ui.construct.ComponentList;
import org.jackhuang.hmcl.ui.construct.LineButton;
import org.jackhuang.hmcl.ui.construct.LinePane;
import org.jackhuang.hmcl.ui.construct.SpinnerPane;
import org.jetbrains.annotations.NotNullByDefault;

import static org.jackhuang.hmcl.util.i18n.I18n.i18n;

/// Project overview, download links, build information, and legal attribution.
@NotNullByDefault
public final class AboutPage extends SpinnerPane {

    /// Builds the page from the launcher metadata only.
    public AboutPage() {
        VBox content = new VBox();
        content.getStyleClass().add("spinner-pane-content");

        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        ScrollUtils.installSmoothScrolling(scrollPane);
        setContent(scrollPane);

        ComponentList hero = new ComponentList();
        {
            var launcher = new LinePane();
            launcher.setLargeTitle(true);
            launcher.setLeading(FXUtils.newBuiltinImage("/assets/img/icon.png"));
            launcher.setTitle(Metadata.FULL_NAME);
            launcher.setSubtitle(i18n("about.description", Metadata.VERSION));

            hero.getContent().setAll(launcher);
        }

        ComponentList links = new ComponentList();
        {
            links.getContent().setAll(
                    link(Metadata.REPOSITORY_URL, i18n("about.repository"), i18n("about.repository.statement"), SVG.DEPLOYED_CODE),
                    link(Metadata.MANUAL_UPDATE_URL, i18n("about.releases"), i18n("about.releases.statement"), SVG.DOWNLOAD),
                    link(Metadata.CONTACT_URL, i18n("about.issues"), i18n("about.issues.statement"), SVG.HELP),
                    link("https://github.com/HMCL-dev/HMCL", i18n("about.hmcl"), i18n("about.hmcl.statement"), SVG.OPEN_IN_NEW)
            );
        }

        ComponentList build = new ComponentList();
        {
            build.getContent().setAll(
                    info(i18n("about.version"), Metadata.VERSION, SVG.INFO),
                    info(i18n("about.build_channel"), Metadata.BUILD_CHANNEL, SVG.DEPLOYED_CODE),
                    info(i18n("about.java"), Runtime.version().toString(), SVG.LOCAL_CAFE)
            );
        }

        ComponentList legal = new ComponentList();
        {
            legal.getContent().setAll(
                    link(Metadata.EULA_URL, i18n("about.license"), i18n("about.license.statement"), SVG.FILE_OPEN),
                    link(Metadata.REPOSITORY_URL + "/blob/main/NOTICE", i18n("about.notice"), i18n("about.notice.statement"), SVG.FILE_OPEN),
                    link("https://github.com/HMCL-dev/HMCL", i18n("about.open_source"), i18n("about.open_source.statement"), SVG.OPEN_IN_NEW)
            );
        }

        ComponentList credits = new ComponentList();
        {
            var hmcl = new LinePane();
            hmcl.setLargeTitle(true);
            hmcl.setTitle("HMCL");
            hmcl.setSubtitle(i18n("about.credit.hmcl"));
            hmcl.setLeading(SVG.OPEN_IN_NEW.createIcon(24));

            var littleSkin = new LinePane();
            littleSkin.setLargeTitle(true);
            littleSkin.setTitle("LittleSkin");
            littleSkin.setSubtitle(i18n("about.credit.littleskin"));
            littleSkin.setLeading(SVG.PUBLIC.createIcon(24));

            var pcl = new LinePane();
            pcl.setLargeTitle(true);
            pcl.setTitle("PCL");
            pcl.setSubtitle(i18n("about.credit.pcl"));
            pcl.setLeading(SVG.OPEN_IN_NEW.createIcon(24));

            credits.getContent().setAll(hmcl, littleSkin, pcl);
        }

        content.getChildren().setAll(
                ComponentList.createComponentListTitle(i18n("about")),
                hero,
                ComponentList.createComponentListTitle(i18n("about.links")),
                links,
                ComponentList.createComponentListTitle(i18n("about.build")),
                build,
                ComponentList.createComponentListTitle(i18n("about.legal")),
                legal,
                ComponentList.createComponentListTitle(i18n("about.credits")),
                credits
        );
    }

    /// Creates one external link row.
    private static LineButton link(String url, String title, String subtitle, SVG icon) {
        LineButton button = LineButton.createExternalLinkButton(url);
        button.setLargeTitle(true);
        button.setLeading(icon.createIcon(24));
        button.setTitle(title);
        button.setSubtitle(subtitle);
        return button;
    }

    /// Creates one read-only information row.
    private static LinePane info(String title, String value, SVG icon) {
        LinePane pane = new LinePane();
        pane.setLargeTitle(true);
        pane.setLeading(icon.createIcon(24));
        pane.setTitle(title);
        pane.setSubtitle(value);
        return pane;
    }
}
