package com.abol.common;

import com.abol.model.Notification;
import com.abol.storage.NotificationStorage;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * Shared modal notifications center used by both the student and organization dashboards.
 */
public final class NotificationsDialogHelper {

    private static final DateTimeFormatter TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.ENGLISH);

    private NotificationsDialogHelper() {
    }

    /**
     * Opens the notifications dialog for the given user email and invokes onChange when read/deleted.
     */
    public static void show(String userEmail, String emptyMessage, Runnable onChange) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setResizable(true);
        dialog.setTitle("Notifications");
        dialog.setHeaderText("Notifications");
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.getDialogPane().getStyleClass().add("notification-dialog");
        AlertUtils.styleDialogPane(dialog.getDialogPane(), FontAwesomeSolid.BELL);
        dialog.getDialogPane().setPrefWidth(580);

        VBox root = new VBox(12);
        root.setPadding(new Insets(0));

        Button markAllButton = DashboardViews.textButton("Mark all as read");
        HBox header = new HBox(12, DashboardViews.createSpacer(), markAllButton);
        header.setAlignment(Pos.CENTER_RIGHT);

        VBox listBox = new VBox(10);
        listBox.setPadding(new Insets(2, 14, 6, 2));
        listBox.setMinHeight(Region.USE_PREF_SIZE);
        ScrollPane scrollPane = new ScrollPane(listBox);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setPrefViewportHeight(AlertUtils.computeMaxViewportHeight(380));
        scrollPane.getStyleClass().add("notification-scroll");

        Runnable[] renderRef = new Runnable[1];
        renderRef[0] = () -> {
            listBox.getChildren().clear();
            List<Notification> notifications;
            try {
                notifications = NotificationStorage.loadNotificationsForUser(userEmail);
            } catch (IOException exception) {
                listBox.getChildren().add(
                        DashboardViews.emptyCard("Unable To Load", "Notifications could not be loaded right now.")
                );
                markAllButton.setDisable(true);
                return;
            }

            boolean hasUnread = notifications.stream().anyMatch(n -> !n.isRead());
            markAllButton.setDisable(!hasUnread);

            if (notifications.isEmpty()) {
                listBox.getChildren().add(
                        DashboardViews.emptyCard("All Caught Up", emptyMessage)
                );
                return;
            }

            for (Notification notification : notifications) {
                listBox.getChildren().add(
                        buildNotificationCard(notification, () -> {
                            renderRef[0].run();
                            if (onChange != null) {
                                onChange.run();
                            }
                        })
                );
            }
        };

        markAllButton.setOnAction(event -> {
            try {
                NotificationStorage.markAllRead(userEmail);
                renderRef[0].run();
                if (onChange != null) {
                    onChange.run();
                }
            } catch (IOException exception) {
                AlertUtils.showError("Notifications", "Update Failed", "Unable to mark notifications as read.");
            }
        });

        renderRef[0].run();
        root.getChildren().addAll(header, scrollPane);
        dialog.getDialogPane().setContent(root);
        dialog.showAndWait();
    }

    private static HBox buildNotificationCard(Notification notification, Runnable onUpdated) {
        FontIcon icon = new FontIcon(resolveIcon(notification.getCategory()));
        icon.setIconSize(15);
        icon.getStyleClass().add("notification-category-icon");

        VBox iconWrap = new VBox(icon);
        iconWrap.setAlignment(Pos.CENTER);
        iconWrap.getStyleClass().add("notification-icon-wrap");

        Label titleLabel = new Label(TextUtils.safeOrFallback(notification.getTitle(), "Notification"));
        titleLabel.setFont(AppFonts.fieldLabel());
        titleLabel.getStyleClass().add("notification-title");
        titleLabel.setWrapText(true);
        titleLabel.setMinHeight(Region.USE_PREF_SIZE);
        HBox.setHgrow(titleLabel, Priority.ALWAYS);

        Label timeLabel = new Label(notification.getCreatedAt().format(TIMESTAMP_FORMAT));
        timeLabel.setFont(AppFonts.chipText());
        timeLabel.getStyleClass().add("notification-time");
        timeLabel.setMinWidth(Region.USE_PREF_SIZE);

        HBox titleRow = new HBox(8, titleLabel, DashboardViews.createSpacer(), timeLabel);
        titleRow.setAlignment(Pos.TOP_LEFT);

        Label bodyLabel = new Label(TextUtils.safe(notification.getMessage()));
        bodyLabel.setFont(AppFonts.metaText());
        bodyLabel.getStyleClass().add("notification-body");
        bodyLabel.setWrapText(true);
        bodyLabel.setMinHeight(Region.USE_PREF_SIZE);

        HBox actions = new HBox(10);
        actions.setAlignment(Pos.CENTER_LEFT);

        if (!notification.isRead()) {
            Label unreadDot = new Label("New");
            unreadDot.setFont(AppFonts.badgeText());
            unreadDot.getStyleClass().add("notification-new-tag");
            actions.getChildren().add(unreadDot);

            Button markReadButton = new Button("Mark read");
            markReadButton.setFont(AppFonts.badgeText());
            markReadButton.getStyleClass().add("text-button");
            markReadButton.setCursor(Cursor.HAND);
            markReadButton.setOnAction(event -> {
                try {
                    NotificationStorage.markAsRead(notification.getNotificationId());
                    onUpdated.run();
                } catch (IOException exception) {
                    AlertUtils.showError("Notifications", "Update Failed", "Unable to mark notification as read.");
                }
            });
            actions.getChildren().add(markReadButton);
        }

        Button deleteButton = new Button("Remove");
        deleteButton.setFont(AppFonts.chipText());
        deleteButton.getStyleClass().add("notification-delete-button");
        deleteButton.setCursor(Cursor.HAND);
        deleteButton.setOnAction(event -> {
            try {
                NotificationStorage.deleteNotification(notification.getNotificationId());
                onUpdated.run();
            } catch (IOException exception) {
                AlertUtils.showError("Notifications", "Delete Failed", "Unable to remove notification.");
            }
        });
        actions.getChildren().add(deleteButton);

        VBox content = new VBox(5, titleRow, bodyLabel, actions);
        HBox.setHgrow(content, Priority.ALWAYS);

        HBox card = new HBox(12, iconWrap, content);
        card.setAlignment(Pos.TOP_LEFT);
        card.getStyleClass().add("notification-item");
        if (!notification.isRead()) {
            card.getStyleClass().add("notification-item-unread");
        }
        return card;
    }

    private static FontAwesomeSolid resolveIcon(String category) {
        if (category == null) {
            return FontAwesomeSolid.BELL;
        }
        return switch (category.toUpperCase(Locale.ROOT)) {
            case "MESSAGE" -> FontAwesomeSolid.ENVELOPE;
            case "REQUEST" -> FontAwesomeSolid.USER_PLUS;
            case "REVIEW" -> FontAwesomeSolid.STAR;
            case "APPLICATION" -> FontAwesomeSolid.FILE_ALT;
            case "STATUS" -> FontAwesomeSolid.CHECK_CIRCLE;
            default -> FontAwesomeSolid.BELL;
        };
    }
}
