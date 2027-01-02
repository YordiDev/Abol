package com.abol.fxml.organization;

import com.abol.common.TextUtils;

import javafx.scene.layout.VBox;

final class OrganizationViews {

    private static final String DEFAULT_INITIALS = "OR";

    private OrganizationViews() {
    }

    public static String getInitials(String name) {
        return TextUtils.extractInitials(name, DEFAULT_INITIALS);
    }

    public static VBox createSectionCard() {
        VBox section = new VBox(16);
        section.getStyleClass().addAll("content-card", "organization-section-card");
        section.setMinWidth(0);
        section.setMaxWidth(Double.MAX_VALUE);
        return section;
    }
}
