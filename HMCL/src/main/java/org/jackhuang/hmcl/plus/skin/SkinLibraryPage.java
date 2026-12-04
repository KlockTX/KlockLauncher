// SPDX-FileCopyrightText: Copyright (C) 2026 The HMCL Authors
// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-HMCL
package org.jackhuang.hmcl.plus.skin;

import com.jfoenix.controls.JFXButton;
import com.jfoenix.controls.JFXDialogLayout;
import com.jfoenix.controls.JFXTextField;
import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.TranslateTransition;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.OverrunStyle;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelReader;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.util.Duration;
import org.jackhuang.hmcl.auth.Account;
import org.jackhuang.hmcl.auth.offline.OfflineAccount;
import org.jackhuang.hmcl.auth.offline.Skin;
import org.jackhuang.hmcl.auth.yggdrasil.TextureModel;
import org.jackhuang.hmcl.game.TexturesLoader;
import org.jackhuang.hmcl.setting.Accounts;
import org.jackhuang.hmcl.task.Schedulers;
import org.jackhuang.hmcl.task.Task;
import org.jackhuang.hmcl.ui.Controllers;
import org.jackhuang.hmcl.ui.FXUtils;
import org.jackhuang.hmcl.ui.animation.AnimationUtils;
import org.jackhuang.hmcl.ui.SVG;
import org.jackhuang.hmcl.util.skin.InvalidSkinException;
import org.jackhuang.hmcl.util.skin.NormalizedSkin;
import org.jackhuang.hmcl.ui.construct.AdvancedListItem;
import org.jackhuang.hmcl.ui.construct.KLButton;
import org.jackhuang.hmcl.ui.construct.KLSelectButton;
import org.jackhuang.hmcl.ui.construct.DialogCloseEvent;
import org.jackhuang.hmcl.ui.construct.MessageDialogPane;
import org.jackhuang.hmcl.ui.decorator.DecoratorAnimatedPage;
import org.jackhuang.hmcl.ui.decorator.DecoratorPage;
import org.jackhuang.hmcl.ui.skin.SkinCanvas;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import javax.imageio.ImageIO;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import static org.jackhuang.hmcl.util.i18n.I18n.i18n;
import static org.jackhuang.hmcl.util.logging.Logger.LOG;

/// A browser for the public LittleSkin skin library.
///
/// The page supports skin and cape browsing, preview, download, and applying a
/// texture to the selected account. Offline accounts can store both skin and cape;
/// online accounts use the existing account upload API for skins. Cape upload is
/// disabled for online accounts because Minecraft Services does not expose it.
@NotNullByDefault
public final class SkinLibraryPage extends DecoratorAnimatedPage implements DecoratorPage {
    /// The page title state shown by the decorator.
    private final ReadOnlyObjectWrapper<State> state =
            new ReadOnlyObjectWrapper<>(State.fromTitle(i18n("skin.library")));

    /// Host for the gallery and the in-content preview overlay.
    private final StackPane contentHost = new StackPane();

    /// Gallery content hidden while the flat detail page is open.
    private @Nullable Node baseContent;

    /// Full-size preview overlay, or null when the detail page is closed.
    private @Nullable Pane previewOverlay;

    /// Preview action row, or null when the detail page is closed.
    private @Nullable HBox previewActions;

    /// Preview source label, or null when the detail page is closed.
    private @Nullable Label previewSource;

    /// Preview close label, or null when the detail page is closed.
    private @Nullable Label previewClose;

    /// Creates the skin library page with page-local navigation.
    public SkinLibraryPage() {
        getStyleClass().add("skin-library-page");

        LibraryView view = new LibraryView(this::showPreview);
        baseContent = view;
        PlayerLookupView playerLookupView = new PlayerLookupView(view);
        contentHost.getChildren().setAll(view);
        AdvancedListItem skinFilter = filterItem(i18n("skin.library.filter.skin"));
        AdvancedListItem capeFilter = filterItem(i18n("skin.library.filter.cape"));
        AdvancedListItem myFilter = filterItem(i18n("skin.library.my"));
        AdvancedListItem playerFilter = filterItem(i18n("skin.library.find_player"));
        skinFilter.setActive(true);
        skinFilter.setOnAction(event -> {
            dismissPreview();
            setContent(contentHost);
            skinFilter.setActive(true);
            capeFilter.setActive(false);
            myFilter.setActive(false);
            playerFilter.setActive(false);
            view.setFilter("skin");
        });
        capeFilter.setOnAction(event -> {
            dismissPreview();
            setContent(contentHost);
            capeFilter.setActive(true);
            skinFilter.setActive(false);
            myFilter.setActive(false);
            playerFilter.setActive(false);
            view.setFilter("cape");
        });
        myFilter.setOnAction(event -> {
            dismissPreview();
            setContent(contentHost);
            myFilter.setActive(true);
            skinFilter.setActive(false);
            capeFilter.setActive(false);
            playerFilter.setActive(false);
            view.showMine();
        });
        playerFilter.setOnAction(event -> {
            dismissPreview();
            playerFilter.setActive(true);
            skinFilter.setActive(false);
            capeFilter.setActive(false);
            myFilter.setActive(false);
            setContent(playerLookupView);
        });

        getSidebar().startCategory(i18n("skin.library.browse"));
        getSidebar().add(skinFilter).add(capeFilter).add(playerFilter);
        AdvancedListItem littleSkin = filterItem(i18n("skin.library.littleskin_login"));
        littleSkin.setOnAction(event -> Controllers.dialog(LittleSkinOAuth.isSignedIn()
                ? new LittleSkinClosetDialog()
                : new LittleSkinLoginDialog()));
        getSidebar().startCategory(i18n("skin.library.mine"));
        getSidebar().add(myFilter).add(littleSkin);
        setContent(contentHost);
    }

    /// Removes every node owned by the preview detail page.
    private void dismissPreview() {
        if (previewOverlay == null)
            return;
        contentHost.getChildren().removeAll(previewOverlay, previewSource, previewActions, previewClose);
        if (baseContent != null)
            baseContent.setVisible(true);
        previewOverlay = null;
        previewSource = null;
        previewActions = null;
        previewClose = null;
    }

    /// Opens the preview as a page inside the skin-library content area.
    ///
    /// It deliberately avoids JFXDialog: the dialog content holder stretches
    /// custom cards and can change the main window's perceived size.
    private void showPreview(SkinPreviewCard card) {
        dismissPreview();
        if (baseContent != null)
            baseContent.setVisible(false);
        Pane overlay = new Pane();
        overlay.setManaged(false);
        overlay.getStyleClass().add("skin-preview-page");

        card.setManaged(false);
        overlay.getChildren().add(card);

        HBox actions = card.actions();
        actions.setManaged(false);
        Label source = new Label(i18n("skin.library.preview_hint"));
        source.getStyleClass().add("subtitle-label");
        source.setManaged(false);

        Label close = new Label("×");
        close.setAlignment(Pos.CENTER);
        close.setMinSize(32, 32);
        close.setPickOnBounds(true);
        close.getStyleClass().add("skin-preview-close");
        close.setOnMouseClicked(event -> dismissPreview());
        StackPane.setAlignment(close, Pos.TOP_RIGHT);
        StackPane.setMargin(close, new Insets(16));

        Runnable layout = () -> {
            double width = contentHost.getWidth();
            double height = contentHost.getHeight();
            overlay.resizeRelocate(0, 0, width, height);
            card.resize(width, height);
            card.relocate(0, 0);
            actions.autosize();
            actions.resizeRelocate((width - actions.prefWidth(-1)) / 2, height - 64, actions.prefWidth(-1), 40);
            source.autosize();
            source.resizeRelocate((width - source.prefWidth(-1)) / 2, height - 96, source.prefWidth(-1), 24);
        };
        contentHost.widthProperty().addListener((observable, oldValue, newValue) -> layout.run());
        contentHost.heightProperty().addListener((observable, oldValue, newValue) -> layout.run());
        previewOverlay = overlay;
        previewSource = source;
        previewActions = actions;
        previewClose = close;
        contentHost.getChildren().addAll(overlay, source, actions, close);
        javafx.application.Platform.runLater(layout);
        animatePage(overlay);
    }

    /// Reuses the launcher's short page-switch motion for preview changes.
    private static void animatePage(Node page) {
        page.setOpacity(0);
        page.setTranslateX(900);
        page.setCache(true);
        javafx.animation.ParallelTransition transition = new javafx.animation.ParallelTransition(
                new javafx.animation.FadeTransition(Duration.millis(240), page),
                new javafx.animation.TranslateTransition(Duration.millis(240), page)
        );
        ((javafx.animation.FadeTransition) transition.getChildren().get(0)).setFromValue(0);
        ((javafx.animation.FadeTransition) transition.getChildren().get(0)).setToValue(1);
        ((javafx.animation.TranslateTransition) transition.getChildren().get(1)).setFromX(900);
        ((javafx.animation.TranslateTransition) transition.getChildren().get(1)).setToX(0);
        transition.setOnFinished(event -> {
            page.setTranslateX(0);
            page.setCache(false);
        });
        transition.play();
    }

    /// Creates one page-local filter item.
    private static AdvancedListItem filterItem(String title) {
        AdvancedListItem item = new AdvancedListItem();
        item.setTitle(title);
        item.setLeftIcon(SVG.PERSON);
        return item;
    }

    /// Returns the page title state.
    @Override
    public ReadOnlyObjectProperty<State> stateProperty() {
        return state.getReadOnlyProperty();
    }

    /// The searchable gallery body.
    @NotNullByDefault
    private static final class LibraryView extends BorderPane {
        /// The gallery grid. Three equal columns are part of the page's visual rhythm.
        private final GridPane grid = new GridPane();

        /// The free-text search field.
        private final JFXTextField searchField = new JFXTextField();

        /// Public gallery sort selector: newest or most liked.
        private final KLSelectButton<String> sortBox = new KLSelectButton<>();

        /// Public skin-model filter: all, Steve, or Alex.
        private final KLSelectButton<String> modelBox = new KLSelectButton<>();

        /// Active sort field: time or likes.
        private String sort = "time";

        /// Active model filter: all, steve, or alex.
        private String modelFilter = "all";

        /// Active LittleSkin filter: `skin` or `cape`.
        private String filter = "skin";

        /// Whether the page is showing the saved local entries instead of LittleSkin.
        private boolean mineMode;

        /// The scroll container, kept so page changes can return to the top.
        private final ScrollPane scrollPane = new ScrollPane();

        /// Previous-page control shown at the bottom of the gallery.
        private final JFXButton previousButton = new JFXButton(i18n("skin.library.previous"));

        /// Next-page control shown at the bottom of the gallery.
        private final JFXButton nextButton = new JFXButton(i18n("skin.library.next"));

        /// Current page label shown between the paging controls.
        private final Label pageLabel = new Label();

        /// Pagination row placed after the last card.
        private final HBox pagination = new HBox(10);

        /// Import buttons shown only in the My skins view.
        private final JFXButton importSkinButton = KLButton.tonal(i18n("skin.library.import.skin"));

        /// Import button for local cape files.
        private final JFXButton importCapeButton = KLButton.tonal(i18n("skin.library.import.cape"));

        /// Type filter for My skins.
        private final KLSelectButton<String> myFilterBox = new KLSelectButton<>();

        /// Current My skins filter: all, skin, or cape.
        private String myFilter = "all";

        /// Group of import controls.
        private final HBox importActions = new HBox(6, myFilterBox, importSkinButton, importCapeButton);

        /// Status text for loading, empty, and error states.
        private final Label status = new Label();

        /// Retry action shown after a failed list request.
        private final JFXButton retryButton = new JFXButton(i18n("skin.library.retry"));

        /// One-based page currently displayed.
        private int currentPage = 1;

        /// Whether another page is likely available.
        private boolean hasNext;

        /// Whether a list request is currently in flight.
        private boolean loading;

        /// Monotonic request token; stale completions are ignored.
        private long requestGeneration;

        /// Keys of in-flight download/apply operations, used to ignore duplicate clicks.
        private final Set<String> busyOperations = new HashSet<>();

        /// Cards by entry key so in-flight operations can disable their own card.
        private final Map<String, SkinCard> cards = new HashMap<>();

        /// Entries currently displayed, in visual order.
        private List<SkinLibraryEntry> displayedEntries = List.of();

        /// Presents a preview card inside the page content.
        private final Consumer<SkinPreviewCard> previewPresenter;

        /// Creates the gallery controls and loads the first page.
        private LibraryView(Consumer<SkinPreviewCard> previewPresenter) {
            this.previewPresenter = previewPresenter;
            // Keep the vertical scrollbar at the window edge; the card grid
            // gets its own right inset below so content never sits behind it.
            setPadding(new Insets(20, 0, 20, 0));
            HBox toolbar = new HBox(8);
            toolbar.setAlignment(Pos.CENTER_LEFT);
            toolbar.setFillHeight(false);
            toolbar.setPadding(new Insets(0, 20, 0, 20));
            toolbar.getStyleClass().add("skin-library-toolbar");

            searchField.setPromptText(i18n("skin.library.search"));
            searchField.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(searchField, Priority.ALWAYS);
            searchField.setOnAction(event -> reload());

            JFXButton searchButton = new JFXButton();
            searchButton.getStyleClass().add("jfx-button-raised");
            searchButton.setGraphic(SVG.SEARCH.createIcon(18));
            searchButton.setAccessibleText(i18n("skin.library.search.action"));
            searchButton.setMinWidth(36);
            searchButton.setMaxWidth(36);
            searchButton.setPrefWidth(36);
            searchButton.setMinHeight(36);
            searchButton.setMaxHeight(36);
            searchButton.setPrefHeight(36);
            searchButton.getStyleClass().add("skin-search-button");
            searchButton.setOnAction(event -> reload());

            HBox searchBox = new HBox(4);
            searchBox.setAlignment(Pos.CENTER_LEFT);
            searchBox.getStyleClass().add("skin-search-box");
            HBox.setHgrow(searchBox, Priority.ALWAYS);
            searchBox.setMinWidth(180);
            searchBox.getChildren().setAll(searchField, searchButton);

            sortBox.setItems(
                    i18n("skin.library.sort.time"),
                    i18n("skin.library.sort.likes"));
            sortBox.setConverter(value -> value);
            sortBox.setDescriptionConverter(value -> value.equals(i18n("skin.library.sort.likes"))
                    ? i18n("skin.library.sort.likes.desc")
                    : i18n("skin.library.sort.time.desc"));
            sortBox.setValue(i18n("skin.library.sort.time"));
            sortBox.setPrefWidth(116);
            sortBox.setMinWidth(116);
            sortBox.valueProperty().addListener((observable, oldValue, newValue) -> {
                if (newValue == null || mineMode)
                    return;
                sort = newValue.equals(i18n("skin.library.sort.likes")) ? "likes" : "time";
                reload();
            });

            modelBox.setItems(
                    i18n("skin.library.model.all"),
                    "Steve",
                    "Alex");
            modelBox.setConverter(value -> value);
            modelBox.setDescriptionConverter(value -> switch (value) {
                case "Steve" -> i18n("skin.library.model.steve.desc");
                case "Alex" -> i18n("skin.library.model.alex.desc");
                default -> i18n("skin.library.model.all.desc");
            });
            modelBox.setValue(i18n("skin.library.model.all"));
            modelBox.setPrefWidth(116);
            modelBox.setMinWidth(116);
            modelBox.valueProperty().addListener((observable, oldValue, newValue) -> {
                if (newValue == null || mineMode)
                    return;
                if ("Steve".equals(newValue))
                    modelFilter = "steve";
                else if ("Alex".equals(newValue))
                    modelFilter = "alex";
                else
                    modelFilter = "all";
                reload();
            });

            myFilterBox.setItems(
                    i18n("skin.library.all"),
                    i18n("skin.library.filter.skin"),
                    i18n("skin.library.filter.cape"),
                    i18n("skin.library.default"));
            myFilterBox.setConverter(value -> value);
            myFilterBox.setDescriptionConverter(value -> i18n("skin.library.filter.desc"));
            myFilterBox.setValue(i18n("skin.library.all"));
            myFilterBox.setPrefWidth(128);
            myFilterBox.setMinWidth(128);
            myFilterBox.valueProperty().addListener((observable, oldValue, newValue) -> {
                if (newValue == null)
                    return;
                if (newValue.equals(i18n("skin.library.filter.skin")))
                    myFilter = "skin";
                else if (newValue.equals(i18n("skin.library.filter.cape")))
                    myFilter = "cape";
                else if (newValue.equals(i18n("skin.library.default")))
                    myFilter = "default";
                else
                    myFilter = "all";
                if (mineMode)
                    loadMine();
            });
            importSkinButton.setOnAction(event -> importLocal(false));
            importCapeButton.setOnAction(event -> importLocal(true));

            importActions.setAlignment(Pos.CENTER);
            importActions.setMinHeight(44);
            importActions.setMaxHeight(44);
            importActions.setVisible(false);
            importActions.setManaged(false);

            toolbar.getChildren().setAll(searchBox, sortBox, modelBox, importActions);
            setTop(toolbar);

            grid.setHgap(14);
            grid.setVgap(14);
            grid.setPadding(new Insets(16, 20, 16, 20));
            for (int i = 0; i < 3; i++) {
                ColumnConstraints column = new ColumnConstraints();
                column.setPercentWidth(100.0 / 3);
                column.setHgrow(Priority.ALWAYS);
                grid.getColumnConstraints().add(column);
            }

            grid.setMaxWidth(Double.MAX_VALUE);

            previousButton.getStyleClass().add("jfx-button-border");
            nextButton.getStyleClass().add("jfx-button-border");
            pageLabel.getStyleClass().add("subtitle-label");
            previousButton.setOnAction(event -> loadPage(currentPage - 1));
            nextButton.setOnAction(event -> loadPage(currentPage + 1));
            pagination.setAlignment(Pos.CENTER);
            pagination.setPadding(new Insets(4, 20, 16, 20));
            pagination.getChildren().setAll(previousButton, pageLabel, nextButton);
            pagination.setVisible(false);

            VBox scrollContent = new VBox(grid, pagination);
            scrollContent.setFillWidth(true);
            scrollPane.setContent(scrollContent);
            scrollPane.setFitToWidth(true);
            scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
            scrollPane.getStyleClass().add("skin-library-scroll");
            VBox.setVgrow(scrollPane, Priority.ALWAYS);

            status.getStyleClass().add("subtitle-label");
            retryButton.getStyleClass().add("skin-toolbar-button");
            retryButton.setVisible(false);
            retryButton.setManaged(false);
            retryButton.setOnAction(event -> reload());
            HBox statusRow = new HBox(8, status, retryButton);
            statusRow.setAlignment(Pos.CENTER_LEFT);

            VBox body = new VBox(8, statusRow, scrollPane);
            VBox.setVgrow(scrollPane, Priority.ALWAYS);
            setCenter(body);

            reload();
        }

        /// Switches the LittleSkin filter and reloads from the first page.
        private void setFilter(String filter) {
            mineMode = false;
            sortBox.setVisible(true);
            sortBox.setManaged(true);
            modelBox.setVisible("skin".equals(filter));
            modelBox.setManaged("skin".equals(filter));
            importActions.setVisible(false);
            importActions.setManaged(false);
            if (this.filter.equals(filter)) {
                reload();
                return;
            }
            this.filter = filter;
            reload();
        }

        /// Switches to the locally saved skins and capes.
        private void showMine() {
            mineMode = true;
            sortBox.setVisible(false);
            sortBox.setManaged(false);
            modelBox.setVisible(false);
            modelBox.setManaged(false);
            importActions.setVisible(true);
            importActions.setManaged(true);
            reload();
        }

        /// Reloads the active view from its first page.
        private void reload() {
            currentPage = 1;
            grid.getChildren().clear();
            if (mineMode)
                loadMine();
            else
                loadPage(1);
        }

        /// Loads the saved local entries into the gallery.
        private void loadMine() {
            long request = ++requestGeneration;
            loading = true;
            clearError();
            pagination.setVisible(false);
            cards.clear();
            grid.getChildren().clear();
            addSkeletons(3);

            Task.supplyAsync(() -> "default".equals(myFilter)
                            ? SkinLibraryStore.defaultSkins()
                            : SkinLibraryStore.list())
                    .whenComplete(Schedulers.javafx(), (List<SkinLibraryEntry> entries, @Nullable Exception exception) -> {
                        if (request != requestGeneration)
                            return;
                        loading = false;
                        removeSkeletons();
                        if (exception != null) {
                            showError();
                            return;
                        }
                        if (entries == null || entries.isEmpty()) {
                            status.setText(i18n("skin.library.my_empty"));
                            return;
                        }

                        List<SkinLibraryEntry> filtered = entries.stream()
                                .filter(entry -> "all".equals(myFilter)
                                        || "default".equals(myFilter)
                                        || ("cape".equals(myFilter) && entry.isCape())
                                        || ("skin".equals(myFilter) && !entry.isCape()))
                                .toList();
                        if (filtered.isEmpty()) {
                            status.setText(i18n("skin.library.my_empty"));
                            return;
                        }

                        displayedEntries = filtered;
                        clearError();
                        int index = 0;
                        for (SkinLibraryEntry entry : filtered) {
                            SkinCard card = new SkinCard(this, entry);
                            addGridNode(card);
                            animateCard(card, index++);
                        }
                        scrollPane.setVvalue(0);
                    }).start();
        }

        /// Requests one page of the current filter and keyword.
        private void loadPage(int page) {
            if (page < 1)
                return;

            long request = ++requestGeneration;
            loading = true;
            currentPage = page;
            clearError();
            pagination.setVisible(false);
            cards.clear();
            grid.getChildren().clear();
            addSkeletons(6);

            String requestedFilter = filter;
            String keyword = searchField.getText();
            Task.supplyAsync(() -> LittleSkinSkinLibrary.search(requestedFilter, keyword, sort, page))
                    .whenComplete(Schedulers.javafx(), (List<SkinLibraryEntry> entries, @Nullable Exception exception) -> {
                        if (request != requestGeneration)
                            return;
                        loading = false;
                        removeSkeletons();
                        if (exception != null) {
                            showError();
                            return;
                        }
                        if (entries == null || entries.isEmpty()) {
                            status.setText(page == 1 ? i18n("skin.library.empty") : "");
                            pagination.setVisible(page > 1);
                            return;
                        }

                        String requestedModel = "skin".equals(requestedFilter) ? modelFilter : "all";
                        List<SkinLibraryEntry> visible = entries.stream()
                                .filter(entry -> "all".equals(requestedModel)
                                        || ("steve".equals(requestedModel) && !entry.isSlim() && !entry.isCape())
                                        || ("alex".equals(requestedModel) && entry.isSlim()))
                                .toList();
                        if (visible.isEmpty()) {
                            status.setText(i18n("skin.library.empty"));
                            hasNext = entries.size() >= 20;
                            updatePagination();
                            return;
                        }

                        clearError();
                        int index = 0;
                        for (SkinLibraryEntry entry : visible) {
                            SkinCard card = new SkinCard(this, entry);
                            addGridNode(card);
                            animateCard(card, index++);
                        }
                        hasNext = entries.size() >= 20;
                        updatePagination();
                        scrollPane.setVvalue(0);
                    }).start();
        }

        /// Shows the failed state with a retry action.
        private void showError() {
            status.setText(i18n("skin.library.load_failed"));
            retryButton.setVisible(true);
            retryButton.setManaged(true);
            pagination.setVisible(false);
        }

        /// Clears the failed/empty status and hides retry.
        private void clearError() {
            status.setText("");
            retryButton.setVisible(false);
            retryButton.setManaged(false);
        }

        /// Updates the bottom paging row.
        private void updatePagination() {
            pageLabel.setText(i18n("skin.library.page", currentPage));
            previousButton.setDisable(currentPage <= 1);
            nextButton.setDisable(!hasNext);
            pagination.setVisible(currentPage > 1 || hasNext);
        }

        /// Adds placeholder cards while a LittleSkin page is loading.
        private void addSkeletons(int count) {
            for (int i = 0; i < count; i++)
                addGridNode(new SkinSkeleton());
        }

        /// Removes every skeleton placeholder from the grid.
        private void removeSkeletons() {
            grid.getChildren().removeIf(node -> node instanceof SkinSkeleton);
        }

        /// Appends a card into the next free cell of the three-column grid.
        private void addGridNode(Node node) {
            int index = grid.getChildren().size();
            grid.add(node, index % 3, index / 3);
        }

        /// Fades and lifts a newly loaded card into place with a short stagger.
        private void animateCard(javafx.scene.Node card, int index) {
            if (!AnimationUtils.isAnimationEnabled())
                return;

            card.setOpacity(0);
            card.setTranslateY(10);
            FadeTransition fade = new FadeTransition(Duration.millis(240), card);
            fade.setFromValue(0);
            fade.setToValue(1);
            TranslateTransition move = new TranslateTransition(Duration.millis(240), card);
            move.setFromY(10);
            move.setToY(0);
            ParallelTransition transition = new ParallelTransition(fade, move);
            PauseTransition delay = new PauseTransition(Duration.millis(Math.min(index, 8) * 35L));
            new SequentialTransition(delay, transition).play();
        }

        /// Imports a local PNG into the My skins index.
        private void importLocal(boolean cape) {
            FileChooser chooser = new FileChooser();
            chooser.setTitle(i18n(cape ? "skin.library.import.cape" : "skin.library.import.skin"));
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(i18n("skin.library.file"), "*.png"));
            @Nullable Path selected = Controllers.showOpenDialog(chooser);
            if (selected == null)
                return;

            try (InputStream input = Files.newInputStream(selected)) {
                Image image = new Image(input);
                int width = (int) image.getWidth();
                int height = (int) image.getHeight();
                if (image.isError() || width % 64 != 0
                        || !(height == width || height * 2 == width)) {
                    Controllers.dialog(i18n("skin.library.invalid_image"), null, MessageDialogPane.MessageType.WARNING);
                    return;
                }
            } catch (IOException exception) {
                Controllers.dialog(i18n("skin.library.import_failed"), null, MessageDialogPane.MessageType.ERROR);
                return;
            }

            String fileName = selected.getFileName().toString();
            int dot = fileName.lastIndexOf('.');
            String name = dot > 0 ? fileName.substring(0, dot) : fileName;
            Task.supplyAsync(() -> SkinLibraryStore.importLocal(selected, name, cape))
                    .whenComplete(Schedulers.javafx(), (entry, exception) -> {
                        if (exception != null) {
                            Controllers.dialog(i18n("skin.library.import_failed"), null, MessageDialogPane.MessageType.ERROR);
                        } else {
                            Controllers.showToast(i18n("skin.library.imported"));
                            loadMine();
                        }
                    }).start();
        }

        /// Removes one saved entry after confirmation.
        private void remove(SkinLibraryEntry entry) {
            Controllers.confirm(i18n("skin.library.remove_confirm"), null, () -> {
                if (SkinLibraryStore.remove(entry)) {
                    Controllers.showToast(i18n("skin.library.removed"));
                    loadMine();
                } else {
                    Controllers.dialog(i18n("skin.library.remove_failed"), null, MessageDialogPane.MessageType.ERROR);
                }
            }, null);
        }

        /// Reorders one saved entry before another entry.
        private boolean moveEntry(String sourceKey, String targetKey) {
            if (!mineMode || "default".equals(myFilter))
                return false;
            int from = -1;
            int to = -1;
            for (int i = 0; i < displayedEntries.size(); i++) {
                String key = entryKey(displayedEntries.get(i));
                if (key.equals(sourceKey))
                    from = i;
                if (key.equals(targetKey))
                    to = i;
            }
            if (from < 0 || to < 0 || from == to)
                return false;
            List<SkinLibraryEntry> reordered = new ArrayList<>(displayedEntries);
            SkinLibraryEntry moved = reordered.remove(from);
            reordered.add(to, moved);
            if (!SkinLibraryStore.reorder(reordered))
                return false;
            loadMine();
            return true;
        }

        /// Opens a preview dialog for one entry.
        private void preview(SkinLibraryEntry entry) {
            previewPresenter.accept(new SkinPreviewCard(this, entry));
        }

        /// Downloads one texture into a user-selected file.
        private void download(SkinLibraryEntry entry) {
            String operation = "download:" + entryKey(entry);
            if (!busyOperations.add(operation))
                return;

            FileChooser chooser = new FileChooser();
            chooser.setTitle(i18n("skin.library.download"));
            String suffix = entry.tid() == 0 ? "" : "-" + entry.tid();
            chooser.setInitialFileName(safeFileName(entry.displayName()) + suffix + ".png");
            @Nullable Path target = Controllers.showSaveDialog(chooser);
            if (target == null) {
                busyOperations.remove(operation);
                return;
            }

            setCardBusy(entry, "download", true);
            Task.supplyAsync(() -> {
                        Path cache = LittleSkinSkinLibrary.downloadTextureForLibrary(entry);
                        Files.copy(cache, target, StandardCopyOption.REPLACE_EXISTING);
                        return target;
                    })
                    .whenComplete(Schedulers.javafx(), (path, exception) -> {
                        busyOperations.remove(operation);
                        setCardBusy(entry, "download", false);
                        if (exception != null)
                            Controllers.dialog(i18n("skin.library.download_failed"), null, MessageDialogPane.MessageType.ERROR);
                        else
                            Controllers.showToast(i18n("skin.library.downloaded"));
                    }).start();
        }

        /// Applies one entry to the currently selected account using its own model.
        private void apply(SkinLibraryEntry entry) {
            apply(entry, entry.isSlim());
        }

        /// Applies one entry to the currently selected account with an explicit model.
        private void apply(SkinLibraryEntry entry, boolean slim) {
            @Nullable Account account = Accounts.selectedAccountProperty().get();
            if (account == null) {
                Controllers.dialog(i18n("skin.library.no_account"), null, MessageDialogPane.MessageType.WARNING);
                return;
            }
            if (entry.isCape() && !(account instanceof OfflineAccount)) {
                Controllers.dialog(i18n("skin.library.cape_unsupported"), null, MessageDialogPane.MessageType.INFO);
                return;
            }

            String operation = "apply:" + entryKey(entry);
            if (!busyOperations.add(operation))
                return;

            setCardBusy(entry, "apply", true);
            Task.supplyAsync(() -> LittleSkinSkinLibrary.downloadTextureForLibrary(entry))
                    .whenComplete(Schedulers.javafx(), (Path texture, @Nullable Exception exception) -> {
                        busyOperations.remove(operation);
                        setCardBusy(entry, "apply", false);
                        if (exception != null) {
                            LOG.warning("Failed to prepare skin texture for " + entry.tid(), exception);
                            String detail = exception.getMessage();
                            Controllers.dialog(detail == null || detail.isBlank()
                                            ? i18n("skin.library.apply_failed")
                                            : i18n("skin.library.apply_failed") + "\n" + detail,
                                    null, MessageDialogPane.MessageType.ERROR);
                            return;
                        }
                        if (account instanceof OfflineAccount offlineAccount)
                            applyOffline(offlineAccount, entry, texture, slim);
                        else
                            applyOnline(account, entry, texture, slim);
                    }).start();
        }

        /// Applies a texture to an offline account, preserving the other texture slot.
        private void applyOffline(OfflineAccount account, SkinLibraryEntry entry, Path texture, boolean slim) {
            @Nullable Skin previous = account.getSkin();
            @Nullable String skinPath = entry.isCape()
                    ? previous == null ? null : previous.localSkinPath()
                    : texture.toString();
            @Nullable String capePath = entry.isCape()
                    ? texture.toString()
                    : previous == null ? null : previous.localCapePath();
            TextureModel model = previous == null ? TextureModel.WIDE : previous.textureModel();
            if (!entry.isCape())
                model = slim ? TextureModel.SLIM : TextureModel.WIDE;
            account.setSkin(new Skin(Skin.Type.LOCAL_FILE, null, model, skinPath, capePath));
            Controllers.showToast(i18n("skin.library.applied_offline"));
        }

        /// Applies a skin texture to the selected online account.
        private void applyOnline(Account account, SkinLibraryEntry entry, Path texture, boolean slim) {
            if (!account.canUploadSkin()) {
                Controllers.dialog(i18n("skin.library.upload_unsupported"), null, MessageDialogPane.MessageType.INFO);
                return;
            }

            Task.supplyAsync(() -> {
                        Path uploadTexture = prepareOnlineTexture(texture);
                        try {
                            account.uploadSkin(slim, uploadTexture);
                        } finally {
                            if (!uploadTexture.equals(texture))
                                Files.deleteIfExists(uploadTexture);
                        }
                        return null;
                    })
                    .whenComplete(Schedulers.javafx(), (ignored, exception) -> {
                        if (exception != null) {
                            LOG.warning("Failed to upload skin " + entry.tid(), exception);
                            String detail = exception.getMessage();
                            String message = detail != null && detail.contains("401")
                                    ? i18n("skin.library.upload_unauthorized")
                                    : detail == null || detail.isBlank()
                                            ? i18n("skin.library.apply_failed")
                                            : i18n("skin.library.apply_failed") + "\n" + detail;
                            Controllers.dialog(message, null, MessageDialogPane.MessageType.ERROR);
                        } else {
                            account.clearCache();
                            Controllers.showToast(i18n("skin.library.applied_online"));
                        }
                    }).start();
        }

        /// Normalizes legacy and HD skins to the 64x64 texture accepted by online accounts.
        private static Path prepareOnlineTexture(Path texture) throws IOException {
            try (InputStream input = Files.newInputStream(texture)) {
                Image original = new Image(input);
                if (original.isError())
                    throw new IOException("Invalid skin image");
                if ((int) original.getWidth() == 64 && (int) original.getHeight() == 64)
                    return texture;

                NormalizedSkin normalized = new NormalizedSkin(original);
                Image normalizedImage = normalized.getNormalizedTexture();
                int width = (int) normalizedImage.getWidth();

                WritableImage target = new WritableImage(64, 64);
                PixelReader reader = normalizedImage.getPixelReader();
                PixelWriter writer = target.getPixelWriter();
                for (int y = 0; y < 64; y++) {
                    for (int x = 0; x < 64; x++)
                        writer.setArgb(x, y, reader.getArgb(x * width / 64, y * width / 64));
                }

                BufferedImage buffered = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
                for (int y = 0; y < 64; y++) {
                    for (int x = 0; x < 64; x++)
                        buffered.setRGB(x, y, target.getPixelReader().getArgb(x, y));
                }

                Path temporary = Files.createTempFile("klock-online-skin-", ".png");
                ImageIO.write(buffered, "png", temporary.toFile());
                return temporary;
            } catch (InvalidSkinException e) {
                throw new IOException("Invalid skin texture", e);
            }
        }

        /// Returns whether an entry is the selected offline account's current texture.
        private boolean isEquipped(SkinLibraryEntry entry) {
            @Nullable Account account = Accounts.selectedAccountProperty().get();
            if (!(account instanceof OfflineAccount offline) || entry.localPath() == null)
                return false;
            @Nullable Skin skin = offline.getSkin();
            if (skin == null)
                return false;
            return entry.isCape()
                    ? entry.localPath().equals(skin.localCapePath())
                    : entry.localPath().equals(skin.localSkinPath());
        }

        /// Stable operation key for an entry, preferring local path then hash.
        private static String entryKey(SkinLibraryEntry entry) {
            if (entry.localPath() != null)
                return entry.localPath();
            if (entry.hash() != null)
                return entry.hash();
            return Long.toString(entry.tid());
        }

        /// Marks a card's operation busy or idle so duplicate actions are visibly blocked.
        private void setCardBusy(SkinLibraryEntry entry, String operation, boolean busy) {
            @Nullable SkinCard card = cards.get(entryKey(entry));
            if (card != null)
                card.setBusy(operation, busy);
        }

        /// Replaces characters that are invalid in a Windows file name.
        private static String safeFileName(String name) {
            return name.replaceAll("[\\\\/:*?\"<>|]", "_");
        }
    }

    /// A neutral placeholder shown while the next gallery page is loading.
    @NotNullByDefault
    private static final class SkinSkeleton extends VBox {
        /// Creates one skeleton card with blocks matching the real card layout.
        private SkinSkeleton() {
            setMaxWidth(Double.MAX_VALUE);
            setMaxHeight(Double.MAX_VALUE);
            setAlignment(Pos.TOP_CENTER);
            getStyleClass().addAll("card", "skin-skeleton");

            Region image = new Region();
            image.getStyleClass().add("skeleton-block");
            image.setPrefSize(150, 150);
            image.setMinHeight(150);

            Region title = new Region();
            title.getStyleClass().add("skeleton-block");
            title.setPrefSize(120, 14);

            Region meta = new Region();
            meta.getStyleClass().add("skeleton-block");
            meta.setPrefSize(86, 10);

            HBox actions = new HBox(8);
            for (int i = 0; i < 2; i++) {
                Region action = new Region();
                action.getStyleClass().add("skeleton-block");
                action.setPrefSize(52, 24);
                actions.getChildren().add(action);
            }

            getChildren().setAll(image, title, meta, actions);
        }
    }

    /// One gallery card for a public skin or cape.
    @NotNullByDefault
    private static final class SkinCard extends VBox {
        /// Operations currently running on this card.
        private final Set<String> activeOperations = new HashSet<>();

        /// Download action, disabled while any card operation runs.
        private final JFXButton downloadButton;

        /// Apply action, disabled while any card operation runs.
        private final JFXButton applyButton;

        /// Creates a card for one entry.
        private SkinCard(LibraryView owner, SkinLibraryEntry entry) {
            setMaxWidth(Double.MAX_VALUE);
            setMaxHeight(Double.MAX_VALUE);
            setAlignment(Pos.TOP_CENTER);
            getStyleClass().addAll("card", "skin-card");
            owner.cards.put(LibraryView.entryKey(entry), this);

            Node previewNode;
            if (entry.localPath() != null && !entry.isCape()) {
                // Local skins are raw PNGs; render them on the same 3D canvas
                // used by the preview dialog instead of showing an unwrapped UV map.
                SkinCanvas canvas = new SkinCanvas(TexturesLoader.getDefaultSkinImage(), 150, 150, true);
                previewNode = canvas;
                String localPath = entry.localPath();
                Task.supplyAsync(() -> Files.readAllBytes(Path.of(localPath)))
                        .whenComplete(Schedulers.javafx(), (byte[] bytes, @Nullable Exception exception) -> {
                            if (exception == null)
                                canvas.updateSkin(new Image(new ByteArrayInputStream(bytes)), entry.isSlim(), null);
                        }).start();
            } else {
                ImageView preview = new ImageView();
                preview.setFitWidth(150);
                preview.setFitHeight(150);
                preview.setPreserveRatio(true);
                preview.setSmooth(true);
                if (entry.localPath() != null) {
                    try (InputStream input = Files.newInputStream(Path.of(entry.localPath()))) {
                        preview.setImage(new Image(input));
                    } catch (IOException ignored) {
                    }
                } else {
                    preview.imageProperty().bind(FXUtils.newRemoteImage(entry.previewUrl(), 170, 180, true, true));
                }
                previewNode = preview;
            }

            Label title = new Label(entry.displayName());
            title.getStyleClass().add("skin-card-title");
            title.setWrapText(false);
            title.setTextOverrun(OverrunStyle.ELLIPSIS);
            title.setMaxWidth(150);

            String typeLabel = entry.isCape() ? i18n("skin.library.filter.cape") : i18n("skin.library.filter.skin");
            @Nullable String author = entry.nickname();
            Label meta = new Label(typeLabel + " · " + (author == null ? "LittleSkin" : author));
            meta.getStyleClass().add("skin-card-meta");
            meta.setMaxWidth(150);

            setOnMouseClicked(event -> {
                if (!isInteractiveTarget(event.getTarget()))
                    owner.preview(entry);
            });

            if (owner.mineMode && entry.tid() > 0) {
                setOnDragDetected(event -> {
                    javafx.scene.input.Dragboard dragboard = startDragAndDrop(javafx.scene.input.TransferMode.MOVE);
                    javafx.scene.input.ClipboardContent content = new javafx.scene.input.ClipboardContent();
                    content.putString(LibraryView.entryKey(entry));
                    dragboard.setContent(content);
                    event.consume();
                });
                setOnDragOver(event -> {
                    if (event.getGestureSource() != this && event.getDragboard().hasString()) {
                        event.acceptTransferModes(javafx.scene.input.TransferMode.MOVE);
                        event.consume();
                    }
                });
                setOnDragDropped(event -> {
                    javafx.scene.input.Dragboard dragboard = event.getDragboard();
                    if (dragboard.hasString())
                        event.setDropCompleted(owner.moveEntry(dragboard.getString(), LibraryView.entryKey(entry)));
                    event.consume();
                });
            }

            downloadButton = smallButton(i18n("skin.library.download"));
            downloadButton.getStyleClass().add("skin-card-secondary");
            downloadButton.setMinWidth(64);
            downloadButton.setMaxWidth(64);
            downloadButton.setPrefWidth(64);
            downloadButton.setMinHeight(28);
            downloadButton.setMaxHeight(28);
            downloadButton.setPrefHeight(28);
            downloadButton.setOnAction(event -> owner.download(entry));
            applyButton = smallButton(i18n("skin.library.apply"));
            applyButton.setMinWidth(64);
            applyButton.setMaxWidth(64);
            applyButton.setPrefWidth(64);
            applyButton.setMinHeight(28);
            applyButton.setMaxHeight(28);
            applyButton.setPrefHeight(28);
            applyButton.getStyleClass().add("skin-card-primary");
            applyButton.setOnAction(event -> owner.apply(entry));

            HBox actions = new HBox(8, downloadButton, applyButton);
            actions.setAlignment(Pos.CENTER);

            if (owner.mineMode && entry.tid() > 0) {
                StackPane previewHolder = new StackPane(previewNode);
                JFXButton removeButton = new JFXButton();
                removeButton.setGraphic(SVG.DELETE.createIcon(14));
                removeButton.getStyleClass().add("skin-card-remove");
                removeButton.setAccessibleText(i18n("skin.library.remove"));
                FXUtils.installFastTooltip(removeButton, i18n("skin.library.remove"));
                removeButton.setOnAction(event -> owner.remove(entry));
                StackPane.setAlignment(removeButton, Pos.TOP_RIGHT);
                StackPane.setMargin(removeButton, new Insets(4));
                previewHolder.getChildren().add(removeButton);
                if (owner.isEquipped(entry)) {
                    Label badge = new Label(i18n("skin.library.equipped"));
                    badge.getStyleClass().add("skin-card-badge");
                    StackPane.setAlignment(badge, Pos.TOP_LEFT);
                    StackPane.setMargin(badge, new Insets(4));
                    previewHolder.getChildren().add(badge);
                }
                previewNode = previewHolder;
            }

            getChildren().setAll(previewNode, title, meta, actions);
        }

        /// Checks whether a mouse target belongs to a button nested inside the card.
        private boolean isInteractiveTarget(Object target) {
            if (!(target instanceof Node node))
                return false;
            while (node != null && node != this) {
                if (node instanceof javafx.scene.control.ButtonBase)
                    return true;
                node = node.getParent();
            }
            return false;
        }

        /// Adds or removes a busy operation and reflects it on the card buttons.
        private void setBusy(String operation, boolean busy) {
            if (busy)
                activeOperations.add(operation);
            else
                activeOperations.remove(operation);

            boolean active = !activeOperations.isEmpty();
            downloadButton.setDisable(active);
            applyButton.setDisable(active);
            setOpacity(active ? 0.65 : 1);
        }

        /// Creates an action button with compact padding.
        private static JFXButton smallButton(String text) {
            JFXButton button = new JFXButton(text);
            button.getStyleClass().add("skin-card-action");
            button.setMinWidth(42);
            return button;
        }
    }

    /// Dedicated player-name/UUID lookup view.
    @NotNullByDefault
    private static final class PlayerLookupView extends VBox {
        /// Gallery used to refresh saved skins after import.
        private final LibraryView owner;

        /// Search input.
        private final JFXTextField query = new JFXTextField();

        /// Status text.
        private final Label status = new Label();

        /// 3D preview canvas.
        private final SkinCanvas canvas = new SkinCanvas(TexturesLoader.getDefaultSkinImage(), 280, 280, true);

        /// Save action.
        private final JFXButton saveButton = new JFXButton(i18n("skin.library.save_to_my"));

        /// Download action.
        private final JFXButton downloadButton = new JFXButton(i18n("skin.library.download"));

        /// Resolved profile.
        private @Nullable MinecraftSkinLookup.ProfileSkin profile;

        /// Downloaded skin bytes.
        private byte @Nullable [] skinBytes;

        /// Prevents overlapping requests.
        private boolean busy;

        /// Creates the standalone lookup page.
        private PlayerLookupView(LibraryView owner) {
            this.owner = owner;
            setPadding(new Insets(20, 0, 20, 0));

            query.getStyleClass().add("skin-player-query");
            query.setPromptText(i18n("skin.library.find_player.prompt"));
            query.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(query, Priority.ALWAYS);
            JFXButton search = new JFXButton();
            search.getStyleClass().addAll("jfx-button-raised", "skin-search-button");
            search.setGraphic(SVG.SEARCH.createIcon(18));
            search.setAccessibleText(i18n("skin.library.search.action"));
            search.setMinWidth(36);
            search.setMaxWidth(36);
            search.setPrefWidth(36);
            search.setMinHeight(36);
            search.setMaxHeight(36);
            search.setPrefHeight(36);
            search.setOnAction(event -> search());

            HBox searchBox = new HBox(4, query, search);
            searchBox.getStyleClass().add("skin-search-box");
            searchBox.setAlignment(Pos.CENTER_LEFT);
            HBox.setHgrow(searchBox, Priority.ALWAYS);
            HBox toolbar = new HBox(searchBox);
            toolbar.setMinHeight(44);
            toolbar.setPrefHeight(44);
            toolbar.setMaxHeight(44);

            status.getStyleClass().add("subtitle-label");
            canvas.enableRotation(0.5);
            StackPane preview = new StackPane(canvas);
            preview.setMinSize(280, 280);
            preview.setPrefSize(280, 280);
            preview.setMaxSize(280, 280);

            saveButton.getStyleClass().add("jfx-button-raised");
            saveButton.setDisable(true);
            saveButton.setOnAction(event -> save());
            downloadButton.getStyleClass().add("skin-toolbar-button");
            downloadButton.setDisable(true);
            downloadButton.setOnAction(event -> download());
            HBox actions = new HBox(10, downloadButton, saveButton);
            actions.setAlignment(Pos.CENTER);

            setSpacing(12);
            setAlignment(Pos.TOP_CENTER);
            setPadding(new Insets(20, 20, 20, 20));
            getChildren().setAll(toolbar, actions, status, preview);
        }

        /// Looks up the player and loads a 3D preview.
        private void search() {
            if (busy || query.getText().isBlank())
                return;
            busy = true;
            status.setText(i18n("skin.library.searching"));
            saveButton.setDisable(true);
            downloadButton.setDisable(true);
            String input = query.getText().trim();
            Task.supplyAsync(() -> {
                        MinecraftSkinLookup.ProfileSkin value = MinecraftSkinLookup.lookup(input);
                        return new LookupResult(value, MinecraftSkinLookup.download(value.skinUrl()));
                    })
                    .whenComplete(Schedulers.javafx(), (LookupResult result, @Nullable Exception exception) -> {
                        busy = false;
                        if (exception != null) {
                            status.setText(i18n("skin.library.find_player_failed"));
                            return;
                        }
                        profile = result.profile();
                        skinBytes = result.skinBytes();
                        try {
                            canvas.updateSkin(new Image(new ByteArrayInputStream(result.skinBytes())),
                                    result.profile().isSlim(), null);
                            status.setText(result.profile().name());
                            saveButton.setDisable(false);
                            downloadButton.setDisable(false);
                        } catch (RuntimeException ignored) {
                            status.setText(i18n("skin.library.find_player_failed"));
                        }
                    }).start();
        }

        /// Saves the resolved skin to My skins.
        private void save() {
            @Nullable MinecraftSkinLookup.ProfileSkin value = profile;
            byte @Nullable [] bytes = skinBytes;
            if (value == null || bytes == null)
                return;
            saveButton.setDisable(true);
            Task.supplyAsync(() -> {
                        Path temporary = Files.createTempFile("klock-player-skin-", ".png");
                        try {
                            Files.write(temporary, bytes);
                            return SkinLibraryStore.importLocal(temporary, value.name(), false);
                        } finally {
                            Files.deleteIfExists(temporary);
                        }
                    })
                    .whenComplete(Schedulers.javafx(), (SkinLibraryEntry entry, @Nullable Exception exception) -> {
                        saveButton.setDisable(false);
                        if (exception != null)
                            status.setText(i18n("skin.library.save_failed"));
                        else {
                            Controllers.showToast(i18n("skin.library.saved_to_my"));
                            owner.loadMine();
                        }
                    }).start();
        }

        /// Downloads the resolved PNG.
        private void download() {
            byte @Nullable [] bytes = skinBytes;
            if (bytes == null)
                return;
            FileChooser chooser = new FileChooser();
            chooser.setTitle(i18n("skin.library.download"));
            chooser.setInitialFileName("player-skin.png");
            @Nullable Path target = Controllers.showSaveDialog(chooser);
            if (target == null)
                return;
            downloadButton.setDisable(true);
            Task.supplyAsync(() -> {
                        Files.write(target, bytes);
                        return target;
                    })
                    .whenComplete(Schedulers.javafx(), (Path ignored, @Nullable Exception exception) -> {
                        downloadButton.setDisable(false);
                        if (exception != null)
                            status.setText(i18n("skin.library.download_failed"));
                        else
                            Controllers.showToast(i18n("skin.library.downloaded"));
                    }).start();
        }

        /// Lookup result plus downloaded PNG.
        private record LookupResult(
                MinecraftSkinLookup.ProfileSkin profile,
                byte @Unmodifiable [] skinBytes) {
        }
    }

    /// A dialog for looking up a public Minecraft player by name or UUID.
    @NotNullByDefault
    private static final class PlayerSkinDialog extends JFXDialogLayout {
        /// Owner used to refresh the saved-skin list.
        private final LibraryView owner;

        /// Player name or UUID input.
        private final JFXTextField query = new JFXTextField();

        /// Lookup state text.
        private final Label status = new Label();

        /// 3D skin preview.
        private final SkinCanvas canvas = new SkinCanvas(TexturesLoader.getDefaultSkinImage(), 320, 320, true);

        /// Save-to-My-skins action.
        private final JFXButton saveButton = new JFXButton(i18n("skin.library.save_to_my"));

        /// Download PNG action.
        private final JFXButton downloadButton = new JFXButton(i18n("skin.library.download"));

        /// Current resolved profile.
        private @Nullable MinecraftSkinLookup.ProfileSkin profile;

        /// Downloaded skin bytes for the resolved profile.
        private byte @Nullable [] skinBytes;

        /// Prevents overlapping lookups.
        private boolean busy;

        /// Creates the lookup dialog.
        private PlayerSkinDialog(LibraryView owner) {
            this.owner = owner;
            getStyleClass().add("skin-player-dialog");
            setStyle("-fx-background-insets: 32 0 32 0; -fx-padding: 52 24 44 24;");
            setHeading(new Label(i18n("skin.library.find_player")));

            query.setPromptText(i18n("skin.library.find_player.prompt"));
            query.getStyleClass().add("skin-player-query");
            query.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(query, Priority.ALWAYS);
            JFXButton search = new JFXButton(i18n("skin.library.search.action"));
            search.getStyleClass().add("jfx-button-raised");
            search.setOnAction(event -> search());
            HBox searchRow = new HBox(8, query, search);
            searchRow.setAlignment(Pos.CENTER_LEFT);

            status.getStyleClass().add("subtitle-label");
            canvas.enableRotation(0.5);
            StackPane preview = new StackPane(canvas);
            preview.setPrefSize(260, 260);
            setBody(new VBox(8, searchRow, status, preview));

            JFXButton close = new JFXButton(i18n("button.ok"));
            close.getStyleClass().add("dialog-cancel");
            close.setOnAction(event -> fireEvent(new DialogCloseEvent()));

            saveButton.getStyleClass().add("jfx-button-raised");
            saveButton.setDisable(true);
            saveButton.setOnAction(event -> save());

            downloadButton.getStyleClass().add("skin-toolbar-button");
            downloadButton.setDisable(true);
            downloadButton.setOnAction(event -> download());

            setActions(close, downloadButton, saveButton);
        }

        /// Runs the lookup and loads the 3D preview.
        private void search() {
            if (busy || query.getText().isBlank())
                return;
            busy = true;
            status.setText(i18n("skin.library.searching"));
            saveButton.setDisable(true);
            downloadButton.setDisable(true);

            String input = query.getText().trim();
            Task.supplyAsync(() -> {
                        MinecraftSkinLookup.ProfileSkin value = MinecraftSkinLookup.lookup(input);
                        return new LookupResult(value, MinecraftSkinLookup.download(value.skinUrl()));
                    })
                    .whenComplete(Schedulers.javafx(), (LookupResult result, @Nullable Exception exception) -> {
                        busy = false;
                        if (exception != null) {
                            status.setText(i18n("skin.library.find_player_failed"));
                            return;
                        }
                        profile = result.profile();
                        skinBytes = result.skinBytes();
                        try {
                            Image image = new Image(new ByteArrayInputStream(result.skinBytes()));
                            canvas.updateSkin(image, result.profile().isSlim(), null);
                            status.setText(result.profile().name());
                            saveButton.setDisable(false);
                            downloadButton.setDisable(false);
                        } catch (RuntimeException ignored) {
                            status.setText(i18n("skin.library.find_player_failed"));
                        }
                    }).start();
        }

        /// Saves the resolved skin into the local My skins index.
        private void save() {
            @Nullable MinecraftSkinLookup.ProfileSkin value = profile;
            byte @Nullable [] bytes = skinBytes;
            if (value == null || bytes == null)
                return;
            saveButton.setDisable(true);
            Task.supplyAsync(() -> {
                        Path temporary = Files.createTempFile("klock-player-skin-", ".png");
                        try {
                            Files.write(temporary, bytes);
                            return SkinLibraryStore.importLocal(temporary, value.name(), false);
                        } finally {
                            Files.deleteIfExists(temporary);
                        }
                    })
                    .whenComplete(Schedulers.javafx(), (SkinLibraryEntry entry, @Nullable Exception exception) -> {
                        saveButton.setDisable(false);
                        if (exception != null) {
                            status.setText(i18n("skin.library.save_failed"));
                        } else {
                            Controllers.showToast(i18n("skin.library.saved_to_my"));
                            owner.loadMine();
                        }
                    }).start();
        }

        /// Downloads the resolved skin PNG.
        private void download() {
            byte @Nullable [] bytes = skinBytes;
            if (bytes == null)
                return;
            FileChooser chooser = new FileChooser();
            chooser.setTitle(i18n("skin.library.download"));
            chooser.setInitialFileName("player-skin.png");
            @Nullable Path target = Controllers.showSaveDialog(chooser);
            if (target == null)
                return;
            downloadButton.setDisable(true);
            Task.supplyAsync(() -> {
                        Files.write(target, bytes);
                        return target;
                    })
                    .whenComplete(Schedulers.javafx(), (Path ignored, @Nullable Exception exception) -> {
                        downloadButton.setDisable(false);
                        if (exception != null)
                            status.setText(i18n("skin.library.download_failed"));
                        else
                            Controllers.showToast(i18n("skin.library.downloaded"));
                    }).start();
        }

        /// Result of a lookup plus its downloaded texture bytes.
        private record LookupResult(
                MinecraftSkinLookup.ProfileSkin profile,
                byte @Unmodifiable [] skinBytes) {
        }
    }

    /// Fixed-size in-content preview card for one skin or cape.
    @NotNullByDefault
    private static final class SkinPreviewCard extends HBox {
        /// Gallery that owns the preview.
        private final LibraryView owner;

        /// Entry being previewed.
        private final SkinLibraryEntry entry;

        /// 3D canvas for player skins; null for capes.
        private final @Nullable SkinCanvas canvas;

        /// Texture load status.
        private final Label state = new Label();

        /// Retry action shown after a load failure.
        private final JFXButton retry = new JFXButton(i18n("skin.library.retry"));

        /// Monotonic preview request token.
        private long generation;

        /// Replaces the local texture file and refreshes the preview.
        private void replaceTexture() {
            @Nullable String localPath = entry.localPath();
            if (localPath == null)
                return;
            var chooser = new FileChooser();
            chooser.setTitle(i18n("skin.library.replace_texture"));
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PNG", "*.png"));
            @Nullable Path selected = Controllers.showOpenDialog(chooser);
            if (selected == null)
                return;
            try (InputStream input = Files.newInputStream(selected)) {
                Image image = new Image(input);
                if (image.isError())
                    throw new IOException("Invalid image");
                Files.copy(selected, Path.of(localPath), StandardCopyOption.REPLACE_EXISTING);
                loadTexture();
                Controllers.showToast(i18n("skin.library.texture_replaced"));
            } catch (IOException e) {
                Controllers.dialog(i18n("skin.library.replace_failed"), null, MessageDialogPane.MessageType.ERROR);
            }
        }

        /// Action row shown in the detail page, outside the card content.
        private final HBox actions = new HBox(10);

        /// Returns the action row for page-level placement.
        public HBox actions() {
            return actions;
        }

        /// Creates the card.
        private SkinPreviewCard(LibraryView owner, SkinLibraryEntry entry) {
            this.owner = owner;
            this.entry = entry;
            getStyleClass().add("skin-preview-card");
            setAlignment(Pos.CENTER);
            setPadding(new Insets(24));
            setSpacing(10);
            setPrefWidth(680);
            setMaxWidth(680);
            setPrefHeight(560);
            setMinHeight(560);
            setMaxHeight(Double.MAX_VALUE);

            Label title = new Label(entry.displayName());
            title.getStyleClass().add("skin-preview-title");
            title.setAlignment(Pos.CENTER);
            title.setMaxWidth(Double.MAX_VALUE);
            StackPane header = new StackPane(title);
            header.setMaxWidth(Double.MAX_VALUE);

            Label meta = new Label(i18n("skin.library.preview_hint"));
            meta.getStyleClass().add("subtitle-label");

            state.getStyleClass().add("subtitle-label");
            retry.getStyleClass().addAll("jfx-button-border", "skin-toolbar-button");
            retry.setVisible(false);
            retry.setManaged(false);
            HBox statusRow = new HBox(8, state, retry);
            statusRow.setAlignment(Pos.CENTER);

            StackPane preview = new StackPane();
            preview.setMinSize(200, 200);
            preview.setPrefSize(200, 200);
            preview.setMaxSize(200, 200);

            if (entry.isCape()) {
                canvas = null;
                ImageView imageView = new ImageView();
                imageView.setFitWidth(200);
                imageView.setFitHeight(200);
                imageView.setPreserveRatio(true);
                imageView.setSmooth(true);
                imageView.imageProperty().bind(FXUtils.newRemoteImage(entry.previewUrl(), 300, 300, true, true));
                preview.getChildren().setAll(imageView);
            } else {
                SkinCanvas skinCanvas = new SkinCanvas(TexturesLoader.getDefaultSkinImage(), 200, 200, true);
                skinCanvas.enableRotation(0.5);
                canvas = skinCanvas;
                preview.getChildren().setAll(skinCanvas);
                retry.setOnAction(event -> loadTexture());
                loadTexture();
            }

            JFXButton download = KLButton.tonal(i18n("skin.library.download"));
            download.setPrefWidth(140);
            download.setMinWidth(140);
            download.setMaxWidth(140);
            download.setOnAction(event -> owner.download(entry));

            JFXButton apply = KLButton.primary(i18n("skin.library.apply"));
            apply.setPrefWidth(140);
            apply.setMinWidth(140);
            apply.setMaxWidth(140);
            apply.setOnAction(event -> owner.apply(entry, entry.isSlim()));

            JFXButton replace = KLButton.text(i18n("skin.library.replace_texture"));
            replace.setVisible(entry.localPath() != null);
            replace.setManaged(entry.localPath() != null);
            replace.setOnAction(event -> replaceTexture());

            JFXButton edit = KLButton.text(i18n("skin.library.edit_texture"));
            edit.setVisible(entry.localPath() != null);
            edit.setManaged(entry.localPath() != null);
            edit.setOnAction(event -> {
                if (entry.localPath() != null) {
                    Controllers.dialog(new SkinTextureEditor(Path.of(entry.localPath()), () -> {
                        loadTexture();
                        Controllers.showToast(i18n("skin.library.editor.saved"));
                    }));
                }
            });

            JFXButton closet = KLButton.text(i18n("skin.library.closet.add"));
            closet.setVisible(entry.tid() > 0 && LittleSkinOAuth.isSignedIn());
            closet.setManaged(entry.tid() > 0 && LittleSkinOAuth.isSignedIn());
            closet.setOnAction(event -> Task.supplyAsync(() -> {
                LittleSkinClosetClient.add(entry.tid());
                return null;
            }).whenComplete(Schedulers.javafx(), (ignored, exception) -> {
                if (exception == null)
                    Controllers.showToast(i18n("skin.library.closet.added"));
                else
                    Controllers.dialog(i18n("skin.library.closet.add_failed") + "\n" + exception.getMessage(),
                            null, MessageDialogPane.MessageType.ERROR);
            }).start());

            actions.getChildren().setAll(replace, edit, closet, download, apply);
            actions.setAlignment(Pos.CENTER);
            actions.getStyleClass().add("skin-preview-actions");

            meta.setVisible(false);
            meta.setManaged(false);
            VBox content = new VBox(10, header, preview, statusRow);
            content.setAlignment(Pos.CENTER);
            content.setTranslateY(-40);

            BorderPane body = new BorderPane();
            body.setCenter(content);
            body.setMinWidth(632);
            body.setPrefWidth(632);
            getChildren().setAll(body);
        }

        /// Loads the 3D texture, replacing the default canvas only on success.
        private void loadTexture() {
            @Nullable SkinCanvas target = canvas;
            if (target == null)
                return;

            long request = ++generation;
            retry.setVisible(false);
            retry.setManaged(false);

            Task.supplyAsync(() -> LittleSkinSkinLibrary.downloadTexture(entry))
                    .whenComplete(Schedulers.javafx(), (Path path, @Nullable Exception exception) -> {
                        if (request != generation)
                            return;
                        if (exception != null) {
                            state.setText(i18n("skin.library.preview_failed"));
                            retry.setVisible(true);
                            retry.setManaged(true);
                            return;
                        }
                        try (InputStream input = Files.newInputStream(path)) {
                            target.updateSkin(new Image(input), entry.isSlim(), null);
                            state.setText("");
                        } catch (IOException ignored) {
                            state.setText(i18n("skin.library.preview_failed"));
                            retry.setVisible(true);
                            retry.setManaged(true);
                        }
                    }).start();
        }
    }

    /// A dialog with a rotating 3D preview of one skin or cape.
    @NotNullByDefault
    private static final class SkinPreviewPane extends JFXDialogLayout {
        /// Gallery that owns the preview dialog.
        private final LibraryView owner;

        /// Entry being previewed.
        private final SkinLibraryEntry entry;

        /// 3D canvas for player skins; null for capes.
        private final @Nullable SkinCanvas canvas;

        /// Texture load status.
        private final Label state = new Label();

        /// Retry action shown after a load failure.
        private final JFXButton retry = new JFXButton(i18n("skin.library.retry"));

        /// Monotonic preview request token.
        private long generation;

        /// Creates the preview dialog.
        private SkinPreviewPane(LibraryView owner, SkinLibraryEntry entry) {
            this.owner = owner;
            this.entry = entry;
            setHeading(new Label(entry.displayName()));

            Label meta = new Label(i18n("skin.library.preview_hint"));
            meta.getStyleClass().add("subtitle-label");

            state.getStyleClass().add("subtitle-label");
            retry.getStyleClass().addAll("jfx-button-border", "skin-toolbar-button");
            retry.setVisible(false);
            retry.setManaged(false);
            HBox statusRow = new HBox(8, state, retry);
            statusRow.setAlignment(Pos.CENTER);

            StackPane preview = new StackPane();
            preview.setPrefSize(280, 280);

            if (entry.isCape()) {
                canvas = null;
                ImageView imageView = new ImageView();
                imageView.setFitWidth(320);
                imageView.setFitHeight(320);
                imageView.setPreserveRatio(true);
                imageView.setSmooth(true);
                imageView.imageProperty().bind(FXUtils.newRemoteImage(entry.previewUrl(), 320, 320, true, true));
                preview.getChildren().setAll(imageView);
            } else {
                SkinCanvas skinCanvas = new SkinCanvas(TexturesLoader.getDefaultSkinImage(), 320, 320, true);
                skinCanvas.enableRotation(0.5);
                canvas = skinCanvas;
                preview.getChildren().setAll(skinCanvas);
                retry.setOnAction(event -> loadTexture());
                loadTexture();
            }

            setBody(new VBox(8, preview, statusRow, meta));

            JFXButton close = new JFXButton(i18n("skin.library.close"));
            close.getStyleClass().add("dialog-cancel");
            close.setOnAction(event -> fireEvent(new DialogCloseEvent()));

            JFXButton download = new JFXButton(i18n("skin.library.download"));
            download.getStyleClass().add("skin-toolbar-button");
            download.setOnAction(event -> owner.download(entry));

            JFXButton apply = new JFXButton(i18n("skin.library.apply"));
            apply.getStyleClass().add("jfx-button-raised");
            apply.setOnAction(event -> owner.apply(entry));

            setActions(close, download, apply);
        }

        /// Loads the 3D texture, replacing the default canvas only on success.
        private void loadTexture() {
            @Nullable SkinCanvas target = canvas;
            if (target == null)
                return;

            long request = ++generation;
            retry.setVisible(false);
            retry.setManaged(false);

            Task.supplyAsync(() -> LittleSkinSkinLibrary.downloadTexture(entry))
                    .whenComplete(Schedulers.javafx(), (Path path, @Nullable Exception exception) -> {
                        if (request != generation)
                            return;
                        if (exception != null) {
                            state.setText(i18n("skin.library.preview_failed"));
                            retry.setVisible(true);
                            retry.setManaged(true);
                            return;
                        }
                        try (InputStream input = Files.newInputStream(path)) {
                            target.updateSkin(new Image(input), entry.isSlim(), null);
                            state.setText("");
                        } catch (IOException ignored) {
                            state.setText(i18n("skin.library.preview_failed"));
                            retry.setVisible(true);
                            retry.setManaged(true);
                        }
                    }).start();
        }
    }
}
