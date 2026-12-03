// SPDX-FileCopyrightText: Copyright (C) 2026 The KlockLauncher Contributors
// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-HMCL
package org.jackhuang.hmcl.ui.main;

import com.jfoenix.controls.JFXButton;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.jackhuang.hmcl.ui.Controllers;
import org.jackhuang.hmcl.ui.FXUtils;
import org.jackhuang.hmcl.ui.ScrollUtils;
import org.jackhuang.hmcl.ui.construct.ComponentList;
import org.jackhuang.hmcl.ui.decorator.DecoratorAnimatedPage;
import org.jackhuang.hmcl.ui.decorator.DecoratorPage;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import java.io.IOException;
import java.nio.file.Path;

import static org.jackhuang.hmcl.util.i18n.I18n.i18n;

/// Plays local WAV/AIFF files without a bundled audio dependency.
@NotNullByDefault
public final class MusicPlayerPage extends DecoratorAnimatedPage implements DecoratorPage {
    /// Page state shown by the decorator.
    private final ReadOnlyObjectWrapper<State> state =
            new ReadOnlyObjectWrapper<>(State.fromTitle(i18n("music.player")));

    /// Current clip, or null when nothing is loaded.
    private @Nullable Clip clip;

    /// Currently opened file label.
    private final Label fileLabel = new Label(i18n("music.player.no_file"));

    /// Playback status label.
    private final Label status = new Label();

    /// Play action.
    private final JFXButton play = FXUtils.newRaisedButton(i18n("music.player.play"));

    /// Stop action.
    private final JFXButton stop = FXUtils.newBorderButton(i18n("music.player.stop"));

    /// Creates the page.
    public MusicPlayerPage() {
        play.setDisable(true);
        stop.setDisable(true);

        JFXButton open = FXUtils.newBorderButton(i18n("music.player.open"));
        open.setOnAction(event -> openFile());

        play.setOnAction(event -> {
            if (clip != null) {
                clip.setFramePosition(0);
                clip.start();
                status.setText(i18n("music.player.playing"));
            }
        });

        stop.setOnAction(event -> {
            if (clip != null) {
                clip.stop();
                status.setText(i18n("music.player.stopped"));
            }
        });

        fileLabel.getStyleClass().add("subtitle-label");
        status.getStyleClass().add("subtitle-label");

        VBox card = new VBox(10, fileLabel, status, new HBox(8, open, play, stop));
        card.setPadding(new Insets(20));
        card.getStyleClass().addAll("card", "card-non-transparent");
        ((HBox) card.getChildren().get(2)).setAlignment(Pos.CENTER_LEFT);

        VBox content = new VBox(12, ComponentList.createComponentListTitle(i18n("music.player")), card);
        content.setPadding(new Insets(20));
        content.setFillWidth(true);

        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        ScrollUtils.installSmoothScrolling(scrollPane);
        setContent(scrollPane);
    }

    /// Opens a local audio file.
    private void openFile() {
        var chooser = new javafx.stage.FileChooser();
        chooser.setTitle(i18n("music.player.open"));
        chooser.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter("WAV/AIFF", "*.wav", "*.aiff", "*.aif", "*.au"));
        @Nullable Path path = Controllers.showOpenDialog(chooser);
        if (path == null)
            return;

        closeClip();
        try (AudioInputStream stream = AudioSystem.getAudioInputStream(path.toFile())) {
            clip = AudioSystem.getClip();
            clip.open(stream);
            fileLabel.setText(path.getFileName().toString());
            status.setText(i18n("music.player.ready"));
            play.setDisable(false);
            stop.setDisable(false);
        } catch (Exception e) {
            closeClip();
            status.setText(i18n("music.player.failed"));
            Controllers.dialog(i18n("music.player.failed") + ": " + e.getMessage(), null,
                    org.jackhuang.hmcl.ui.construct.MessageDialogPane.MessageType.ERROR);
        }
    }

    /// Releases the current clip.
    private void closeClip() {
        if (clip != null) {
            clip.stop();
            clip.close();
            clip = null;
        }
        play.setDisable(true);
        stop.setDisable(true);
    }

    @Override
    public ReadOnlyObjectProperty<State> stateProperty() {
        return state.getReadOnlyProperty();
    }
}
