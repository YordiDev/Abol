package com.abol.common;

import java.util.Collection;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * Shared builder for the unified Search + Filters + Sort toolbar, collapsible inline
 * filter panel, result count label, and pagination bar across all directory and list pages.
 */
public final class FilterBarHelper {

    private FilterBarHelper() {
    }

    /**
     * Pairs the outer styled search box HBox with its inner TextField.
     */
    public static final class SearchBox {
        public final HBox box;
        public final TextField field;

        private SearchBox(HBox box, TextField field) {
            this.box = box;
            this.field = field;
        }
    }

    /**
     * Creates the standard directory search box with leading magnifying-glass icon.
     */
    public static SearchBox createSearchBox(String promptText, String initialValue) {
        TextField searchField = new TextField(TextUtils.safe(initialValue));
        searchField.setPromptText(promptText);
        searchField.setFont(AppFonts.inputText());
        HBox.setHgrow(searchField, Priority.ALWAYS);

        FontIcon searchIcon = new FontIcon(FontAwesomeSolid.SEARCH);
        searchIcon.setIconSize(14);
        searchIcon.getStyleClass().add("directory-search-icon");

        HBox searchBox = new HBox(searchIcon, searchField);
        searchBox.getStyleClass().add("directory-search-box");
        HBox.setHgrow(searchBox, Priority.ALWAYS);

        return new SearchBox(searchBox, searchField);
    }

    /**
     * Creates the standard Filters toggle button showing an optional active filter count badge.
     */
    public static Button createFilterButton(int activeCount) {
        Button button = new Button(formatFilterButtonText(activeCount));
        button.setFont(AppFonts.buttonText());
        button.setCursor(Cursor.HAND);
        FontIcon icon = new FontIcon(FontAwesomeSolid.SLIDERS_H);
        icon.setIconSize(13);
        button.setGraphic(icon);
        button.getStyleClass().add("directory-filter-btn");
        return button;
    }

    /**
     * Updates the label of a Filters toggle button to reflect the current active filter count.
     */
    public static void updateFilterButton(Button button, int activeCount) {
        if (button != null) {
            button.setText(formatFilterButtonText(activeCount));
        }
    }

    /**
     * Wires collapsible visibility/managed toggling between a Filters button and a filter panel.
     */
    public static void bindFilterToggle(
            Button filterButton,
            VBox filterPanel,
            boolean initialExpanded,
            Consumer<Boolean> onToggle
    ) {
        boolean[] expanded = {initialExpanded};
        applyPanelVisibility(filterPanel, expanded[0]);
        filterButton.setOnAction(event -> {
            expanded[0] = !expanded[0];
            applyPanelVisibility(filterPanel, expanded[0]);
            if (onToggle != null) {
                onToggle.accept(expanded[0]);
            }
        });
    }

    /**
     * Creates the standard sort ComboBox styled with flat-input and Poppins typography.
     */
    public static ComboBox<String> createSortCombo(String selected, String... options) {
        ComboBox<String> combo = new ComboBox<>();
        if (options != null && options.length > 0) {
            combo.getItems().addAll(options);
            String target = combo.getItems().contains(selected) ? selected : options[0];
            combo.setValue(target);
        }
        combo.getStyleClass().add("flat-input");
        ComboBoxUtils.applyStandardStyle(combo, 13);
        return combo;
    }

    /**
     * Creates a full-width filter dropdown populated from a collection of options.
     */
    public static ComboBox<String> createFilterCombo(
            Collection<String> options,
            String selected,
            String fallback
    ) {
        ComboBox<String> combo = new ComboBox<>();
        if (options != null) {
            combo.getItems().addAll(options);
        }
        String value = options != null && options.contains(selected) ? selected : fallback;
        combo.setValue(value);
        combo.setMaxWidth(Double.MAX_VALUE);
        combo.getStyleClass().add("flat-input");
        ComboBoxUtils.applyStandardStyle(combo, 13);
        return combo;
    }

    /**
     * Creates a full-width filter dropdown populated from fixed options.
     */
    public static ComboBox<String> createFilterCombo(String selected, String... options) {
        ComboBox<String> combo = new ComboBox<>();
        if (options != null && options.length > 0) {
            combo.getItems().addAll(options);
            combo.setValue(combo.getItems().contains(selected) ? selected : options[0]);
        }
        combo.setMaxWidth(Double.MAX_VALUE);
        combo.getStyleClass().add("flat-input");
        ComboBoxUtils.applyStandardStyle(combo, 13);
        return combo;
    }

    /**
     * Creates the standard horizontal toolbar row containing Search, Filters button, and Sort dropdown.
     */
    public static HBox createToolbar(HBox searchBox, Button filterButton, ComboBox<String> sortCombo) {
        HBox toolbar = new HBox(10, searchBox, filterButton, sortCombo);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        return toolbar;
    }

    /**
     * Creates an equal-column GridPane configured for inline filter controls.
     */
    public static GridPane buildFilterGrid(int columns) {
        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(10);
        DashboardViews.addEqualColumns(grid, columns);
        return grid;
    }

    /**
     * Wraps an input control with a consistent field label for the filter panel grid.
     */
    public static VBox labeledFilter(String labelText, Node control) {
        Label label = new Label(labelText);
        label.setFont(AppFonts.fieldLabel());
        label.getStyleClass().add("common-label");
        return new VBox(5, label, control);
    }

    /**
     * Builds the collapsible inline filter card with Clear Filters and Apply Filters actions.
     */
    public static VBox buildFilterPanel(GridPane grid, Runnable onClear, Runnable onApply) {
        Button clearBtn = DashboardViews.textButton("Clear Filters");
        clearBtn.setOnAction(event -> {
            if (onClear != null) {
                onClear.run();
            }
        });

        Button applyBtn = DashboardViews.primaryButton("Apply Filters");
        applyBtn.setOnAction(event -> {
            if (onApply != null) {
                onApply.run();
            }
        });

        HBox actions = new HBox(10, DashboardViews.createSpacer(), clearBtn, applyBtn);
        actions.setAlignment(Pos.CENTER_RIGHT);

        VBox panel = new VBox(12, grid, actions);
        panel.getStyleClass().addAll("content-card", "directory-filter-panel");
        return panel;
    }

    /**
     * Creates the result count meta label placed directly below the toolbar / filter panel.
     */
    public static Label createCountLabel(String text) {
        Label label = new Label(text);
        label.setFont(AppFonts.metaText());
        label.getStyleClass().add("body-text");
        return label;
    }

    /**
     * Builds the shared Previous / Page X of Y / Next pagination bar.
     */
    public static HBox createPaginationBar(int pageNum, int totalPages, IntConsumer onPageSelected) {
        Button prev = new Button("Previous");
        prev.setFont(AppFonts.poppinsSemiBold(12));
        prev.getStyleClass().add("directory-pagination-btn");
        prev.setDisable(pageNum <= 1);
        FontIcon prevIcon = new FontIcon(FontAwesomeSolid.CHEVRON_LEFT);
        prevIcon.setIconSize(11);
        prev.setGraphic(prevIcon);
        prev.setOnAction(event -> {
            if (onPageSelected != null) {
                onPageSelected.accept(pageNum - 1);
            }
        });

        Label info = new Label("Page " + pageNum + " of " + totalPages);
        info.setFont(AppFonts.poppinsRegular(12));
        info.getStyleClass().add("body-text");

        Button next = new Button("Next");
        next.setFont(AppFonts.poppinsSemiBold(12));
        next.getStyleClass().add("directory-pagination-btn");
        next.setDisable(pageNum >= totalPages);
        FontIcon nextIcon = new FontIcon(FontAwesomeSolid.CHEVRON_RIGHT);
        nextIcon.setIconSize(11);
        next.setGraphic(nextIcon);
        next.setOnAction(event -> {
            if (onPageSelected != null) {
                onPageSelected.accept(pageNum + 1);
            }
        });

        HBox bar = new HBox(12, prev, info, next);
        bar.setAlignment(Pos.CENTER);
        return bar;
    }

    private static void applyPanelVisibility(VBox filterPanel, boolean expanded) {
        if (filterPanel != null) {
            filterPanel.setVisible(expanded);
            filterPanel.setManaged(expanded);
        }
    }

    private static String formatFilterButtonText(int activeCount) {
        return activeCount > 0 ? "Filters (" + activeCount + ")" : "Filters";
    }
}
