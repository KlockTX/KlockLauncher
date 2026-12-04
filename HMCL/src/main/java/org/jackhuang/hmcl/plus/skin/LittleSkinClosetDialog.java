// SPDX-FileCopyrightText: Copyright (C) 2026 The HMCL Authors
// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-HMCL
package org.jackhuang.hmcl.plus.skin;

import com.jfoenix.controls.JFXDialogLayout;
import javafx.geometry.Insets;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.jackhuang.hmcl.task.Schedulers;
import org.jackhuang.hmcl.task.Task;
import org.jackhuang.hmcl.ui.Controllers;
import org.jackhuang.hmcl.ui.construct.DialogCloseEvent;
import org.jackhuang.hmcl.ui.construct.MessageDialogPane;
import org.jackhuang.hmcl.ui.construct.KLButton;
import org.jetbrains.annotations.NotNullByDefault;

import static org.jackhuang.hmcl.util.i18n.I18n.i18n;

/// Read-only LittleSkin closet browser for the signed-in session.
@NotNullByDefault
public final class LittleSkinClosetDialog extends JFXDialogLayout {
    /// Status line.
    private final Label status = new Label();

    /// Closet rows rendered as text.
    private final ListView<LittleSkinClosetClient.ClosetEntry> list = new ListView<>();

    /// Signed-in LittleSkin players.
    private final ComboBox<LittleSkinPlayerClient.Player> players = new ComboBox<>();

    /// Builds the closet dialog.
    public LittleSkinClosetDialog() {
        setHeading(new Label(i18n("skin.library.closet")));
        HBox applyRow = new HBox(8, players);
        applyRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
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

        list.setCellFactory(view -> new javafx.scene.control.ListCell<>() {
            @Override
            protected void updateItem(LittleSkinClosetClient.ClosetEntry item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.tid() + "  " + item.name());
            }
        });

        KLButton refresh = KLButton.tonal(i18n("button.refresh"));
        refresh.setOnAction(event -> load());
        KLButton delete = KLButton.danger(i18n("skin.library.closet.delete"));
        delete.setOnAction(event -> deleteSelected());
        KLButton apply = KLButton.primary(i18n("skin.library.closet.apply"));
        apply.setOnAction(event -> applySelected());
        body.getChildren().add(applyRow);
        applyRow.getChildren().add(apply);
        KLButton logout = KLButton.text(i18n("skin.library.littleskin.logout"));
        logout.setOnAction(event -> {
            LittleSkinOAuth.signOut();
            fireEvent(new DialogCloseEvent());
        });
        setActions(delete, refresh, logout, close);
        load();
        loadPlayers();
    }

    /// Loads the skin category into the list.
    private void load() {
        status.setText(i18n("skin.library.closet.loading"));
        Task.supplyAsync(Schedulers.io(), () -> LittleSkinClosetClient.list("skin", 1))
                .whenComplete(Schedulers.javafx(), (entries, exception) -> {
                    if (exception != null) {
                        status.setText(i18n("skin.library.closet.failed") + "\n" + exception.getMessage());
                        return;
                    }
                    list.getItems().setAll(entries);
                    status.setText(i18n("skin.library.closet.count", entries.size()));
                }).start();
    }

    /// Loads the signed-in user's LittleSkin players into the selector.
    private void loadPlayers() {
        Task.supplyAsync(Schedulers.io(), LittleSkinPlayerClient::list)
                .whenComplete(Schedulers.javafx(), (players, exception) -> {
                    if (exception != null)
                        status.setText(i18n("skin.library.closet.players_failed"));
                    else
                        this.players.getItems().setAll(players);
                }).start();
        players.setConverter(new javafx.util.StringConverter<>() {
            @Override
            public String toString(LittleSkinPlayerClient.Player player) {
                return player == null ? "" : player.name();
            }

            @Override
            public LittleSkinPlayerClient.Player fromString(String string) {
                return null;
            }
        });
    }

    /// Applies the selected closet skin to the selected player.
    private void applySelected() {
        LittleSkinClosetClient.ClosetEntry texture = list.getSelectionModel().getSelectedItem();
        LittleSkinPlayerClient.Player player = players.getValue();
        if (texture == null || player == null) {
            status.setText(i18n("skin.library.closet.select_both"));
            return;
        }
        status.setText(i18n("skin.library.closet.applying"));
        Task.supplyAsync(Schedulers.io(), () -> {
            LittleSkinPlayerClient.applySkin(player.pid(), texture.tid());
            return null;
        }).whenComplete(Schedulers.javafx(), (ignored, exception) -> {
            if (exception != null)
                status.setText(i18n("skin.library.closet.apply_failed") + "\n" + exception.getMessage());
            else
                status.setText(i18n("skin.library.closet.applied"));
        }).start();
    }

    /// Deletes the selected closet entry after confirmation.
    private void deleteSelected() {
        LittleSkinClosetClient.ClosetEntry selected = list.getSelectionModel().getSelectedItem();
        if (selected == null) {
            status.setText(i18n("skin.library.closet.select"));
            return;
        }
        Controllers.confirm(i18n("skin.library.closet.delete.confirm", selected.name()),
                i18n("skin.library.closet.delete"), MessageDialogPane.MessageType.WARNING,
                () -> Task.supplyAsync(Schedulers.io(), () -> {
                    LittleSkinClosetClient.delete(selected.tid());
                    return null;
                }).whenComplete(Schedulers.javafx(), (ignored, exception) -> {
                    if (exception != null)
                        status.setText(i18n("skin.library.closet.failed") + "\n" + exception.getMessage());
                    else
                        load();
                }).start(), null);
    }
}
