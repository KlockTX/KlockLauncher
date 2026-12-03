// SPDX-FileCopyrightText: Copyright (C) 2026 The KlockLauncher Contributors
// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-HMCL
package org.jackhuang.hmcl.ui.main;

import com.jfoenix.controls.JFXButton;
import com.jfoenix.controls.JFXDialogLayout;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import org.jackhuang.hmcl.java.JavaInfo;
import org.jackhuang.hmcl.setting.GameDirectoryManager;
import org.jackhuang.hmcl.setting.SettingsManager;
import org.jackhuang.hmcl.ui.construct.DialogCloseEvent;
import org.jackhuang.hmcl.ui.construct.LineSelectButton;
import org.jackhuang.hmcl.ui.construct.LineTextPane;
import org.jackhuang.hmcl.util.i18n.I18n;
import org.jackhuang.hmcl.util.i18n.SupportedLocale;
import org.jetbrains.annotations.NotNullByDefault;

import static org.jackhuang.hmcl.util.i18n.I18n.i18n;

/// A lightweight first-run guide shown once per user profile.
///
/// The guide confirms the three settings that new users most often need before they can
/// launch a game: language, game directory, and the Java runtime in use. It is intentionally
/// a single dialog rather than a multi-step wizard so the first launch stays fast.
@NotNullByDefault
public final class FirstRunGuidePane extends JFXDialogLayout {
    /// Creates the first-run guide.
    public FirstRunGuidePane() {
        setHeading(new Label(i18n("first_run.title")));

        VBox body = new VBox(12);
        body.setPadding(new Insets(4, 0, 0, 0));

        Label intro = new Label(i18n("first_run.intro"));
        intro.setWrapText(true);

        SupportedLocale currentLocale = I18n.getLocale();
        LineSelectButton<SupportedLocale> language = new LineSelectButton<>();
        language.setTitle(i18n("first_run.language"));
        language.setNullSafeConverter(locale -> {
            if (locale.isDefault())
                return locale.getDisplayName(currentLocale);
            else if (locale.isSameLanguage(currentLocale))
                return locale.getDisplayName(locale);
            else
                return locale.getDisplayName(currentLocale) + " - " + locale.getDisplayName(locale);
        });
        language.setItems(SupportedLocale.getSupportedLocales());
        language.valueProperty().bindBidirectional(SettingsManager.settings().languageProperty());

        LineTextPane gameDirectory = new LineTextPane();
        gameDirectory.setTitle(i18n("first_run.game_directory"));
        gameDirectory.setText(GameDirectoryManager.getSelectedRepository().getGameDirectory().getPath().toString());

        LineTextPane javaRuntime = new LineTextPane();
        javaRuntime.setTitle(i18n("first_run.java"));
        javaRuntime.setText(JavaInfo.CURRENT_ENVIRONMENT.getVersion());

        Label note = new Label(i18n("first_run.note"));
        note.setWrapText(true);
        note.getStyleClass().add("subtitle-label");

        body.getChildren().setAll(intro, language, gameDirectory, javaRuntime, note);
        setBody(body);

        JFXButton start = new JFXButton(i18n("first_run.start"));
        start.getStyleClass().addAll("dialog-accept", "jfx-button-raised");
        start.setDefaultButton(true);
        start.setOnAction(event -> {
            SettingsManager.userState().firstRunVersionProperty().set(1);
            fireEvent(new DialogCloseEvent());
        });
        setActions(start);
    }
}
