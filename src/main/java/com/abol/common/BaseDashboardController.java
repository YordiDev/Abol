package com.abol.common;

import com.abol.fxml.components.DashboardHeaderController;
import com.abol.storage.NotificationStorage;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.stage.Stage;

public abstract class BaseDashboardController {

    private static final String ACTIVE_STYLE = "sidebar-button-active";

    @FXML
    protected DashboardHeaderController headerController;

    @FXML
    protected javafx.scene.control.Label sidebarSectionTitle;

    @FXML
    protected javafx.scene.control.Label sidebarFooterTitle;

    @FXML
    protected javafx.scene.control.Label sidebarFooterText;

    protected Stage primaryStage;

    protected abstract Button[] getNavigationButtons();

    protected abstract String getCurrentUserEmail();

    protected String getEmptyNotificationMessage() {
        return "You do not have any new notifications.";
    }

    protected Runnable getProfileAction() {
        return null;
    }

    protected void updateSharedHeader(
            String displayName,
            String roleLabel,
            String defaultInitials
    ) {
        if (headerController != null) {
            headerController.configure(
                    displayName,
                    roleLabel,
                    TextUtils.extractInitials(displayName, defaultInitials),
                    this::showNotifications,
                    getProfileAction()
            );
            refreshNotificationBadge();
        }
    }

    public void refreshNotificationBadge() {
        if (headerController == null) {
            return;
        }
        String email = getCurrentUserEmail();
        int unreadCount = email == null || email.isBlank() ? 0 : NotificationStorage.countUnread(email);
        headerController.setUnreadCount(unreadCount);
    }

    protected void applySidebarFonts(Button... buttons) {
        if (sidebarSectionTitle != null) {
            sidebarSectionTitle.setFont(AppFonts.badgeText());
        }
        if (sidebarFooterTitle != null) {
            sidebarFooterTitle.setFont(AppFonts.poppinsBold(11));
        }
        if (sidebarFooterText != null) {
            sidebarFooterText.setFont(AppFonts.chipText());
        }
        if (buttons == null) {
            return;
        }
        for (Button button : buttons) {
            if (button != null) {
                button.setFont(AppFonts.buttonText());
            }
        }
    }

    protected void setActiveButton(Button activeButton) {
        Button[] buttons = getNavigationButtons();
        if (buttons != null) {
            for (Button button : buttons) {
                if (button != null) {
                    button.getStyleClass().remove(ACTIVE_STYLE);
                }
            }
        }
        if (activeButton != null && !activeButton.getStyleClass().contains(ACTIVE_STYLE)) {
            activeButton.getStyleClass().add(ACTIVE_STYLE);
        }
    }

    @FXML
    protected void showNotifications() {
        NotificationsDialogHelper.show(
                getCurrentUserEmail(),
                getEmptyNotificationMessage(),
                this::refreshNotificationBadge
        );
    }

    @FXML
    protected void logout() {
        boolean confirmed = AlertUtils.confirm(
                "Logout",
                "Are You Sure You Want To Log Out?",
                "You will be returned to the ABOL login page."
        );
        if (confirmed && primaryStage != null) {
            SceneNavigator.navigateToLogin(primaryStage);
        }
    }
}
