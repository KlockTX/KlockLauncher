// SPDX-FileCopyrightText: Copyright (C) 2026 The HMCL Authors
// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-HMCL
package org.jackhuang.hmcl.plus.skin;

import com.jfoenix.controls.JFXDialogLayout;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import org.jackhuang.hmcl.ui.construct.DialogCloseEvent;
import org.jackhuang.hmcl.ui.construct.KLButton;
import org.jetbrains.annotations.NotNullByDefault;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.jackhuang.hmcl.util.i18n.I18n.i18n;

/// Edits one local 64-by-64 skin or cape texture as pixels.
@NotNullByDefault
public final class SkinTextureEditor extends JFXDialogLayout {
    /// Pixel scale used by the canvas.
    private static final int SCALE = 4;

    /// The editable 64x64 texture.
    private final WritableImage texture = new WritableImage(64, 64);

    /// Canvas showing the scaled texture.
    private final Canvas canvas = new Canvas(64 * SCALE, 64 * SCALE);

    /// Transparent grid layer drawn once and kept above the texture canvas.
    private final Canvas grid = new Canvas(64 * SCALE, 64 * SCALE);

    /// Current paint color.
    private final ColorPicker colorPicker = new ColorPicker(Color.WHITE);

    /// Local file being edited.
    private final Path file;

    /// Called after a successful save.
    private final Runnable onSaved;

    /// Builds the editor for one local texture.
    public SkinTextureEditor(Path file, Runnable onSaved) {
        this.file = file;
        this.onSaved = onSaved;

        setHeading(new Label(i18n("skin.library.edit_texture")));
        loadTexture();

        canvas.setOnMouseClicked(event -> {
            int x = (int) (event.getX() / SCALE);
            int y = (int) (event.getY() / SCALE);
            if (x >= 0 && x < 64 && y >= 0 && y < 64) {
                texture.getPixelWriter().setColor(x, y, colorPicker.getValue());
                drawCell(x, y);
            }
        });
        canvas.setOnMouseDragged(event -> {
            int x = (int) (event.getX() / SCALE);
            int y = (int) (event.getY() / SCALE);
            if (x >= 0 && x < 64 && y >= 0 && y < 64) {
                texture.getPixelWriter().setColor(x, y, colorPicker.getValue());
                drawCell(x, y);
            }
        });

        Label hint = new Label(i18n("skin.library.editor.hint"));
        hint.setWrapText(true);
        hint.getStyleClass().add("subtitle-label");

        KLButton transparent = KLButton.text(i18n("skin.library.editor.transparent"));
        transparent.setOnAction(event -> colorPicker.setValue(Color.TRANSPARENT));

        HBox tools = new HBox(10, colorPicker, transparent);
        tools.setAlignment(Pos.CENTER_LEFT);
        grid.setMouseTransparent(true);
        javafx.scene.layout.StackPane canvasStack = new javafx.scene.layout.StackPane(canvas, grid);
        VBox body = new VBox(10, hint, canvasStack, tools);
        body.setPadding(new Insets(8));
        setBody(body);
        setPrefWidth(400);

        KLButton cancel = KLButton.text(i18n("button.cancel"));
        cancel.setOnAction(event -> fireEvent(new DialogCloseEvent()));
        KLButton save = KLButton.primary(i18n("button.save"));
        save.setOnAction(event -> save());
        setActions(cancel, save);

        redraw();
    }

    /// Loads the source PNG, leaving a transparent canvas when it cannot be read.
    private void loadTexture() {
        try (InputStream input = Files.newInputStream(file)) {
            Image image = new Image(input);
            if (!image.isError() && (int) image.getWidth() == 64 && (int) image.getHeight() == 64) {
                PixelReader reader = image.getPixelReader();
                PixelWriter writer = texture.getPixelWriter();
                for (int y = 0; y < 64; y++)
                    for (int x = 0; x < 64; x++)
                        writer.setColor(x, y, reader.getColor(x, y));
            }
        } catch (IOException ignored) {
        }
    }

    /// Draws the texture and an 8-pixel grid.
    private void redraw() {
        GraphicsContext graphics = canvas.getGraphicsContext2D();
        graphics.clearRect(0, 0, canvas.getWidth(), canvas.getHeight());
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                Color color = texture.getPixelReader().getColor(x, y);
                if (color.getOpacity() == 0) {
                    graphics.setFill(((x + y) % 2 == 0) ? Color.rgb(220, 220, 220) : Color.rgb(245, 245, 245));
                } else {
                    graphics.setFill(color);
                }
                graphics.fillRect(x * SCALE, y * SCALE, SCALE, SCALE);
            }
        }
        GraphicsContext gridGraphics = grid.getGraphicsContext2D();
        gridGraphics.clearRect(0, 0, grid.getWidth(), grid.getHeight());
        gridGraphics.setStroke(Color.rgb(120, 120, 120, 0.35));
        gridGraphics.setLineWidth(1);
        for (int i = 0; i <= 64; i++) {
            gridGraphics.strokeLine(i * SCALE, 0, i * SCALE, grid.getHeight());
            gridGraphics.strokeLine(0, i * SCALE, grid.getWidth(), i * SCALE);
        }
    }

    /// Repaints one edited pixel without touching the grid layer or the other cells.
    private void drawCell(int x, int y) {
        GraphicsContext graphics = canvas.getGraphicsContext2D();
        Color color = texture.getPixelReader().getColor(x, y);
        if (color.getOpacity() == 0) {
            graphics.setFill(((x + y) % 2 == 0) ? Color.rgb(220, 220, 220) : Color.rgb(245, 245, 245));
        } else {
            graphics.setFill(color);
        }
        graphics.fillRect(x * SCALE, y * SCALE, SCALE, SCALE);
    }

    /// Writes the edited pixels back to the PNG and refreshes the preview.
    private void save() {
        try {
            BufferedImage buffered = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
            PixelReader reader = texture.getPixelReader();
            for (int y = 0; y < 64; y++)
                for (int x = 0; x < 64; x++)
                    buffered.setRGB(x, y, reader.getArgb(x, y));
            ImageIO.write(buffered, "png", file.toFile());
            onSaved.run();
            fireEvent(new DialogCloseEvent());
        } catch (IOException exception) {
            org.jackhuang.hmcl.ui.Controllers.dialog(i18n("skin.library.editor.save_failed"), null,
                    org.jackhuang.hmcl.ui.construct.MessageDialogPane.MessageType.ERROR);
        }
    }
}
