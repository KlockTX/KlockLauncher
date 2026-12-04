// SPDX-FileCopyrightText: Copyright (C) 2026 The HMCL Authors
// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-HMCL
package org.jackhuang.hmcl.plus.skin;

import com.jfoenix.controls.JFXDialogLayout;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import org.jackhuang.hmcl.task.Schedulers;
import org.jackhuang.hmcl.task.Task;
import org.jackhuang.hmcl.ui.Controllers;
import org.jackhuang.hmcl.ui.FXUtils;
import org.jackhuang.hmcl.ui.construct.DialogCloseEvent;
import org.jackhuang.hmcl.ui.construct.KLButton;
import org.jetbrains.annotations.NotNullByDefault;

import static org.jackhuang.hmcl.util.i18n.I18n.i18n;

/// Device-code login dialog for the LittleSkin skin site.
@NotNullByDefault
public final class LittleSkinLoginDialog extends JFXDialogLayout {
    /// Status text updated by the login flow.
    private final Label status = new Label();

    /// Set when the dialog closes, stopping the device-code poll.
    private volatile boolean closed;

    /// Builds the login dialog.
    public LittleSkinLoginDialog() {
        setHeading(new Label(i18n("skin.library.littleskin.title")));
        status.setWrapText(true);
        VBox body = new VBox(10, status);
        body.setPadding(new Insets(8));
        setBody(body);
        setPrefWidth(520);

        KLButton close = KLButton.text(i18n("button.ok"));
        close.setOnAction(event -> fireEvent(new DialogCloseEvent()));
        addEventHandler(DialogCloseEvent.CLOSE, event -> closed = true);
        setActions(close);

        if (!LittleSkinOAuth.isConfigured()) {
            status.setText(i18n("skin.library.littleskin.not_configured"));
            return;
        }

        status.setText(i18n("skin.library.littleskin.requesting"));
        Task.supplyAsync(Schedulers.io(), LittleSkinOAuth::requestDeviceCode)
                .whenComplete(Schedulers.javafx(), (code, exception) -> {
                    if (exception != null) {
                        status.setText(i18n("skin.library.littleskin.failed") + "\n" + exception.getMessage());
                        return;
                    }
                    status.setText(i18n("skin.library.littleskin.code", code.userCode(), code.verificationUri()));
                    FXUtils.openLink(code.verificationUri());
                    Task.supplyAsync(Schedulers.io(), () -> LittleSkinOAuth.poll(code, () -> closed))
                            .whenComplete(Schedulers.javafx(), (token, pollException) -> {
                                if (closed)
                                    return;
                                if (pollException == null) {
                                    status.setText(i18n("skin.library.littleskin.success"));
                                    Controllers.showToast(i18n("skin.library.littleskin.success"));
                                } else {
                                    status.setText(i18n("skin.library.littleskin.failed") + "\n" + pollException.getMessage());
                                }
                            }).start();
                }).start();
    }
}
