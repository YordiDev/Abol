package com.abol.common;

import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;

public abstract class BaseDashboardContext {

    public final VBox pageContent;
    private final ScrollPane dashboardScroll;

    protected BaseDashboardContext(VBox pageContent, ScrollPane dashboardScroll) {
        this.pageContent = pageContent;
        this.dashboardScroll = dashboardScroll;
    }

    public void scrollToTop() {
        if (dashboardScroll != null) {
            dashboardScroll.setVvalue(0);
        }
    }

    public void clearPage() {
        if (pageContent != null) {
            pageContent.getChildren().clear();
        }
        scrollToTop();
    }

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
