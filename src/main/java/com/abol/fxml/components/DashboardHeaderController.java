package com.abol.fxml.components;

import com.abol.common.AppFonts;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;

public class DashboardHeaderController {

    private static final String CLICKABLE_STYLE = "top-profile-clickable";

    @FXML
    private Label logoText;

    @FXML
    private HBox profileBox;

    @FXML
    private Label userNameLabel;

    @FXML
    private Label userRoleLabel;

    @FXML
    private Label userInitialsLabel;

    @FXML
    private Label notificationBadge;

    private Runnable onNotifications;
    private Runnable onProfile;

    @FXML
    private void initialize() {
        if (logoText != null) {
            logoText.setFont(AppFonts.headerLogo());
        }
        if (userNameLabel != null) {
            userNameLabel.setFont(AppFonts.poppinsSemiBold(14));
        }
        if (userRoleLabel != null) {
            userRoleLabel.setFont(AppFonts.metaText());
        }
        if (userInitialsLabel != null) {
            userInitialsLabel.setFont(AppFonts.buttonText());
        }
        if (notificationBadge != null) {
            notificationBadge.setFont(AppFonts.badgeText());
        }
    }

    public void configure(
            String displayName,
            String roleText,
            String initials,
            Runnable onNotifications,
            Runnable onProfile
    ) {
        if (userNameLabel != null) {
            userNameLabel.setText(displayName);
        }
        if (userRoleLabel != null) {
            userRoleLabel.setText(roleText);
        }
        if (userInitialsLabel != null) {
            userInitialsLabel.setText(initials);
        }
        this.onNotifications = onNotifications;
        this.onProfile = onProfile;

        if (profileBox != null) {
            profileBox.getStyleClass().remove(CLICKABLE_STYLE);
            if (onProfile != null) {
                profileBox.getStyleClass().add(CLICKABLE_STYLE);
            }
        }
    }

    public void setUnreadCount(int count) {
        if (notificationBadge == null) {
            return;
        }
        boolean hasUnread = count > 0;
        notificationBadge.setVisible(hasUnread);
        notificationBadge.setManaged(hasUnread);
        if (hasUnread) {
            notificationBadge.setText(count > 99 ? "99+" : String.valueOf(count));
        }
    }

    @FXML
    private void handleNotifications() {
        if (onNotifications != null) {
            onNotifications.run();
        }
    }

    @FXML
    private void handleProfile() {
        if (onProfile != null) {
            onProfile.run();
        }
    }
}
