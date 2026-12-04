// SPDX-FileCopyrightText: Copyright (C) 2026 The HMCL Authors
// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-HMCL
package org.jackhuang.hmcl.plus.skin;

import com.jfoenix.controls.JFXDialogLayout;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.VBox;
import org.jackhuang.hmcl.task.Schedulers;
import org.jackhuang.hmcl.task.Task;
import org.jackhuang.hmcl.ui.Controllers;
import org.jackhuang.hmcl.ui.construct.DialogCloseEvent;
import org.jackhuang.hmcl.ui.construct.KLButton;
import org.jetbrains.annotations.NotNullByDefault;

import java.util.List;

import static org.jackhuang.hmcl.util.i18n.I18n.i18n;

/// Read-only LittleSkin closet browser for the signed-in session.
@NotNullByDefault
public final class LittleSkinClosetDialog extends JFXDialogLayout {
    /// Status line.
    private final Label status = new Label();

    /// Closet rows rendered as text.
    private final ListView<String> list = new ListView<>();

    /// Builds the closet dialog.
    public LittleSkinClosetDialog() {
        setHeading(new Label(i18n("skin.library.closet")));
        VBox body = new VBox(10, status, list);
        body.setPadding(new Insets(8));
        setBody(body);
        setPrefWidth(520);

        KLButton close = KLButton.text(i18n("button.ok"));
        close.setOnAction(event -> fireEvent(new DialogCloseEvent()));

        if (!LittleSkinOAuth.isSignedIn()) {
            status.setText(i18n("skin.library.closet.sign_in"));
            KLButton login = KLButton.primary(i18n("skin.library.littleskin_login"));
            login.setOnAction(event -> Controllers.dialog(new LittleSkinLoginDialog()));
            setActions(login, close);
            return;
        }

        KLButton refresh = KLButton.tonal(i18n("button.refresh"));
        refresh.setOnAction(event -> load());
        setActions(refresh, close);
        load();
    }

    /// Loads the skin category into the list.
    private void load() {
        status.setText(i18n("skin.library.closet.loading"));
        Task.supplyAsync(() -> LittleSkinClosetClient.list("skin", 1))
                .whenComplete(Schedulers.javafx(), (entries, exception) -> {
                    if (exception != null) {
                        status.setText(i18n("skin.library.closet.failed") + "\n" + exception.getMessage());
                        return;
                    }
                    List<String> rows = entries.stream()
                            .map(entry -> entry.tid() + "  " + entry.name())
                            .toList();
                    list.getItems().setAll(rows);
                    status.setText(i18n("skin.library.closet.count", rows.size()));
                }).start();
    }
}
