// SPDX-FileCopyrightText: Copyright (C) 2021 The HMCL Authors
// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-HMCL
package org.jackhuang.hmcl.ui.main;

import com.google.gson.annotations.SerializedName;

import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;
import org.jackhuang.hmcl.Metadata;
import org.jackhuang.hmcl.task.Schedulers;
import org.jackhuang.hmcl.task.Task;
import org.jackhuang.hmcl.ui.ScrollUtils;
import org.jackhuang.hmcl.ui.construct.ComponentList;
import org.jackhuang.hmcl.ui.construct.LineButton;
import org.jackhuang.hmcl.ui.construct.SpinnerPane;
import org.jackhuang.hmcl.util.gson.JsonSerializable;
import org.jackhuang.hmcl.util.io.HttpRequest;

import java.util.ArrayList;
import java.util.List;

import static org.jackhuang.hmcl.util.gson.JsonUtils.listTypeOf;
import static org.jackhuang.hmcl.util.i18n.I18n.i18n;
import static org.jackhuang.hmcl.util.logging.Logger.LOG;

public class HelpPage extends SpinnerPane {

    private final VBox content;

    /// Whether the built-in fallback links have already been added.
    private boolean fallbackAdded;

    public HelpPage() {
        content = new VBox();
        content.getStyleClass().add("spinner-pane-content");
        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        ScrollUtils.installSmoothScrolling(scrollPane);
        setContent(scrollPane);

        var docPane = LineButton.createExternalLinkButton(Metadata.DOCS_URL);
        docPane.setLargeTitle(true);
        docPane.setTitle(i18n("help.doc"));
        docPane.setSubtitle(i18n("help.detail"));

        ComponentList doc = new ComponentList();
        doc.getContent().setAll(docPane);
        content.getChildren().add(doc);

        loadHelp();
    }

    private void loadHelp() {
        showSpinner();
        Task.supplyAsync(() -> HttpRequest.GET(Metadata.HELP_URL + "/index.json").getJson(listTypeOf(HelpCategory.class)))
            .whenComplete(Schedulers.javafx(), (helpCategories, exception) -> {
                if (exception != null) {
                    LOG.warning("Failed to load help page: ", exception);
                    showLoadFailure();
                    return;
                }

                try {
                    List<Node> nodes = new ArrayList<>();

                    for (HelpCategory category : helpCategories) {
                        ComponentList categoryPane = new ComponentList();

                        for (Help help : category.items()) {
                            var item = LineButton.createExternalLinkButton(help.url());
                            item.setLargeTitle(true);
                            item.setTitle(help.title());
                            item.setSubtitle(help.subtitle());

                            categoryPane.getContent().add(item);
                        }

                        nodes.add(ComponentList.createComponentListTitle(category.title()));
                        nodes.add(categoryPane);
                    }

                    content.getChildren().addAll(nodes);

                    hideSpinner();
                } catch (Exception e) {
                    LOG.warning("Failed to display help page: ", e);
                    showLoadFailure();
                }
            }).start();
    }

    private void showLoadFailure() {
        addFallbackHelp();
        setLoading(false);
    }

    /// Adds local help links when the remote help index is unavailable.
    private void addFallbackHelp() {
        if (fallbackAdded)
            return;
        fallbackAdded = true;

        Label unavailable = new Label(i18n("help.offline"));
        unavailable.getStyleClass().add("subtitle-label");
        unavailable.setWrapText(true);

        var issues = LineButton.createExternalLinkButton(Metadata.CONTACT_URL);
        issues.setLargeTitle(true);
        issues.setTitle(i18n("about.issues"));
        issues.setSubtitle(i18n("about.issues.statement"));

        var repository = LineButton.createExternalLinkButton(Metadata.REPOSITORY_URL);
        repository.setLargeTitle(true);
        repository.setTitle(i18n("about.repository"));
        repository.setSubtitle(i18n("about.repository.statement"));

        ComponentList links = new ComponentList();
        links.getContent().setAll(issues, repository);
        content.getChildren().addAll(unavailable, ComponentList.createComponentListTitle(i18n("help")), links);
    }

    @JsonSerializable
    private record HelpCategory(
            @SerializedName("title") String title,
            @SerializedName("items") List<Help> items) {
    }

    @JsonSerializable
    private record Help(
            @SerializedName("title") String title,
            @SerializedName("subtitle") String subtitle,
            @SerializedName("url") String url) {
    }
}
