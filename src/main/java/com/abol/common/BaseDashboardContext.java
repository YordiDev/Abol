package com.abol.common;

import com.abol.fxml.components.SimplePageController;

import java.io.IOException;

import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;

/**
 * Abstract base class holding the shared page container and scroll behavior
 * for both student and organization dashboards.
 */
public abstract class BaseDashboardContext {

    public static final String SIMPLE_PAGE_FXML = "/fxml/components/simple-page.fxml";

    public final VBox pageContent;
    private final ScrollPane dashboardScroll;

    protected BaseDashboardContext(VBox pageContent, ScrollPane dashboardScroll) {
        this.pageContent = pageContent;
        this.dashboardScroll = dashboardScroll;
    }

    /**
     * Scrolls the dashboard viewport back to the top.
     */
    public void scrollToTop() {
        if (dashboardScroll != null) {
            dashboardScroll.setVvalue(0);
        }
    }

    /**
     * Clears the current page container and resets scroll position.
     */
    public void clearPage() {
        if (pageContent != null) {
            pageContent.getChildren().clear();
        }
        scrollToTop();
    }

    /**
     * Loads a modular page FXML file into the dashboard content area and returns its controller.
     */
    public <T> T loadPage(String fxmlPath) {
        try {
            SceneNavigator.LoadedView view = SceneNavigator.load(fxmlPath);
            clearPage();
            if (pageContent != null) {
                pageContent.getChildren().add(view.getRoot());
            }
            return view.getController();
        } catch (IOException exception) {
            showErrorPage("Unable to load page.", "Please try again.");
            return null;
        }
    }

    /**
     * Displays the shared modular simple-page component with a heading and description.
     */
    public void showSimplePage(String title, String description) {
        showSimplePage(title, description, null, null);
    }

    /**
     * Displays the shared modular simple-page component with an optional empty-state card.
     */
    public void showSimplePage(
            String title,
            String description,
            String emptyTitle,
            String emptyDescription
    ) {
        SimplePageController controller = loadPage(SIMPLE_PAGE_FXML);
        if (controller != null) {
            controller.configure(title, description, emptyTitle, emptyDescription);
            return;
        }
        clearPage();
        if (pageContent != null) {
            pageContent.getChildren().addAll(
                    DashboardViews.heading(title),
                    DashboardViews.bodyText(description)
            );
            if (emptyTitle != null && !emptyTitle.isBlank()) {
                pageContent.getChildren().add(
                        DashboardViews.emptyCard(emptyTitle, TextUtils.safe(emptyDescription))
                );
            }
        }
    }

    /**
     * Displays an error message inside the dashboard content area.
     */
    public void showErrorPage(String title, String message) {
        clearPage();
        if (pageContent != null) {
            pageContent.getChildren().addAll(
                    DashboardViews.heading(title),
                    DashboardViews.bodyText(message)
            );
        }
    }
}
