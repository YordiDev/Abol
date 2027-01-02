package com.abol.fxml.admin;

import com.abol.common.AlertUtils;
import com.abol.common.AppFonts;
import com.abol.common.DashboardViews;
import com.abol.common.ProfileDialogHelper;
import com.abol.common.TextUtils;
import com.abol.model.Account;
import com.abol.model.Admin;
import com.abol.model.ApplicationStatus;
import com.abol.model.Internship;
import com.abol.model.Organization;
import com.abol.model.Student;
import com.abol.storage.AccountStorage;
import com.abol.storage.InternshipStorage;
import com.abol.storage.NotificationStorage;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.javafx.FontIcon;

final class AdminDashboardCards {

    private static final Logger LOGGER = Logger.getLogger(AdminDashboardCards.class.getName());

    private AdminDashboardCards() {
    }

    static HBox buildAccountCard(
            Admin currentAdmin,
            Account account,
            String name,
            Runnable onDeleted
    ) {
        Label avatar = new Label(TextUtils.extractInitials(name, "US"));
        avatar.setFont(AppFonts.poppinsSemiBold(12));
        avatar.getStyleClass().add("review-avatar");

        Label nameLabel = new Label(name);
        nameLabel.setFont(AppFonts.cardTitle());
        nameLabel.getStyleClass().add("directory-name");

        Label emailLabel = new Label(account.getEmail());
        emailLabel.setFont(AppFonts.metaText());
        emailLabel.getStyleClass().add("body-text");

        VBox info = new VBox(2, nameLabel, emailLabel);
        HBox.setHgrow(info, Priority.ALWAYS);

        Label roleTag = new Label(account.getRole());
        roleTag.setFont(AppFonts.badgeText());
        roleTag.getStyleClass().addAll("admin-role-tag", roleStyleClass(account.getRole()));

        HBox card = new HBox(12, avatar, info, roleTag);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("content-card");

        boolean canViewProfile = account instanceof Student || account instanceof Organization;
        if (canViewProfile) {
            Runnable openProfile = () -> ProfileDialogHelper.showProfileByEmail(
                    account.getEmail(),
                    currentAdmin == null ? "" : TextUtils.safe(currentAdmin.getEmail()),
                    currentAdmin == null ? "Admin" : resolveAccountName(currentAdmin),
                    "ADMIN",
                    null,
                    null
            );
            avatar.setCursor(Cursor.HAND);
            avatar.setOnMouseClicked(event -> openProfile.run());
            nameLabel.setCursor(Cursor.HAND);
            nameLabel.getStyleClass().add("clickable-profile-link");
            nameLabel.setOnMouseClicked(event -> openProfile.run());

            Button viewProfileBtn = DashboardViews.createButton("View Profile", "secondary-action-button", 12);
            viewProfileBtn.setOnAction(event -> openProfile.run());
            card.getChildren().add(viewProfileBtn);
        }

        boolean isSelf = currentAdmin != null
                && account.getEmail().equalsIgnoreCase(currentAdmin.getEmail());
        if (!isSelf) {
            Button removeBtn = DashboardViews.createButton("Remove", "danger-outline-button", 12);
            removeBtn.setOnAction(event -> {
                boolean confirmed = AlertUtils.confirm(
                        "Remove Account",
                        "Remove " + name + "?",
                        "This will permanently delete the account for " + account.getEmail() + "."
                );
                if (!confirmed) {
                    return;
                }
                try {
                    AccountStorage.deleteAccount(account.getEmail());
                    if (onDeleted != null) {
                        onDeleted.run();
                    }
                } catch (IOException exception) {
                    LOGGER.log(Level.SEVERE, "Failed to delete account " + account.getEmail(), exception);
                    AlertUtils.showError("Admin Error", "Delete Failed", "Unable to remove this account.");
                }
            });
            card.getChildren().add(removeBtn);
        }

        return card;
    }

    static HBox buildInternshipCard(Internship internship, Runnable onChanged) {
        Label titleLabel = new Label(TextUtils.safeOrFallback(internship.getTitle(), "Internship"));
        titleLabel.setFont(AppFonts.cardTitle());
        titleLabel.getStyleClass().add("directory-name");

        Label metaLabel = new Label(
                TextUtils.safeOrFallback(internship.getOrganizationName(), internship.getOrganizationEmail())
                        + "  •  " + TextUtils.safeOrFallback(internship.getLocation(), "Unspecified")
                        + "  •  Deadline: " + TextUtils.formatDate(internship.getDeadline())
        );
        metaLabel.setFont(AppFonts.metaText());
        metaLabel.getStyleClass().add("body-text");

        VBox info = new VBox(2, titleLabel, metaLabel);
        HBox.setHgrow(info, Priority.ALWAYS);

        String status = TextUtils.safeOrFallback(internship.getStatus(), "ACTIVE").toUpperCase(Locale.ROOT);
        Label statusTag = new Label(status);
        statusTag.setFont(AppFonts.badgeText());
        statusTag.getStyleClass().addAll(
                "status-tag",
                "ACTIVE".equals(status) ? "status-tag-accepted" : "status-tag-review"
        );

        String nextStatus = "ACTIVE".equals(status) ? "CLOSED" : "ACTIVE";
        Button toggleBtn = DashboardViews.createButton(
                "ACTIVE".equals(status) ? "Close" : "Activate",
                "secondary-action-button",
                12
        );
        toggleBtn.setOnAction(event -> {
            try {
                internship.setStatus(nextStatus);
                InternshipStorage.saveInternship(internship);
                NotificationStorage.create(
                        internship.getOrganizationEmail(),
                        "STATUS",
                        "Internship Listing Updated by Admin",
                        "\"" + internship.getTitle() + "\" status is now " + nextStatus + "."
                );
                if (onChanged != null) {
                    onChanged.run();
                }
            } catch (IOException exception) {
                LOGGER.log(Level.SEVERE, "Failed to update internship status for " + internship.getInternshipId(), exception);
                AlertUtils.showError("Admin Error", "Update Failed", "Unable to update internship status.");
            }
        });

        Button deleteBtn = DashboardViews.createButton("Delete", "danger-outline-button", 12);
        deleteBtn.setOnAction(event -> {
            boolean confirmed = AlertUtils.confirm(
                    "Delete Internship",
                    "Delete \"" + internship.getTitle() + "\"?",
                    "This listing will be permanently removed from the platform."
            );
            if (!confirmed) {
                return;
            }
            try {
                InternshipStorage.deleteInternship(internship.getInternshipId());
                if (onChanged != null) {
                    onChanged.run();
                }
            } catch (IOException exception) {
                LOGGER.log(Level.SEVERE, "Failed to delete internship " + internship.getInternshipId(), exception);
                AlertUtils.showError("Admin Error", "Delete Failed", "Unable to delete this internship.");
            }
        });

        HBox card = new HBox(12, info, statusTag, toggleBtn, deleteBtn);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("content-card");
        return card;
    }

    static VBox buildKpiCard(
            String title,
            int value,
            FontAwesomeSolid iconType,
            String iconContainerStyle,
            Runnable onClick
    ) {
        FontIcon icon = new FontIcon(iconType);
        icon.setIconSize(19);
        icon.getStyleClass().add("stat-icon");

        StackPane iconContainer = new StackPane(icon);
        iconContainer.getStyleClass().addAll("stat-icon-container", iconContainerStyle);
        iconContainer.setMinSize(42, 42);
        iconContainer.setPrefSize(42, 42);
        iconContainer.setMaxSize(42, 42);

        HBox topRow = new HBox(iconContainer, DashboardViews.createSpacer());
        topRow.setAlignment(Pos.CENTER_LEFT);
        if (onClick != null) {
            Label arrow = new Label("↗");
            arrow.setFont(AppFonts.poppinsSemiBold(16));
            arrow.getStyleClass().add("stat-arrow");
            topRow.getChildren().add(arrow);
        }

        Label numberLabel = new Label(String.valueOf(value));
        numberLabel.setFont(AppFonts.kpiNumber());
        numberLabel.getStyleClass().add("stat-number");

        Label titleLabel = new Label(title);
        titleLabel.setFont(AppFonts.cardTitle());
        titleLabel.getStyleClass().addAll("common-label", "stat-title");

        VBox card = new VBox(10, topRow, numberLabel, titleLabel);
        card.getStyleClass().addAll("stat-card", "admin-kpi-card");
        card.setMinHeight(150);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setMaxWidth(Double.MAX_VALUE);
        if (onClick != null) {
            card.setCursor(Cursor.HAND);
            card.setOnMouseClicked(event -> onClick.run());
        }
        return card;
    }

    static Internship findInternshipById(List<Internship> list, String id) {
        for (Internship internship : list) {
            if (internship.getInternshipId().equals(id)) {
                return internship;
            }
        }
        return null;
    }

    static String resolveAccountName(Account account) {
        if (account instanceof Organization org) {
            return TextUtils.safeOrFallback(org.getOrganizationName(), org.getEmail());
        }
        if (account instanceof Student student) {
            String full = (TextUtils.safe(student.getFirstName()) + " " + TextUtils.safe(student.getLastName())).trim();
            return TextUtils.safeOrFallback(full, student.getEmail());
        }
        if (account instanceof Admin admin) {
            String full = (TextUtils.safe(admin.getFirstName()) + " " + TextUtils.safe(admin.getLastName())).trim();
            return TextUtils.safeOrFallback(full, admin.getEmail());
        }
        return account.getEmail();
    }

    static String roleStyleClass(String role) {
        if ("ORGANIZATION".equalsIgnoreCase(role)) {
            return "admin-role-organization";
        }
        if ("ADMIN".equalsIgnoreCase(role)) {
            return "admin-role-admin";
        }
        return "admin-role-student";
    }

    static String formatCount(int count, String singular, String plural) {
        return count + " " + (count == 1 ? singular : plural) + " found";
    }

    static String applicationStatusStyle(ApplicationStatus status) {
        if (status == null) {
            return "status-tag-new";
        }
        return switch (status) {
            case ACCEPTED -> "status-tag-accepted";
            case SHORTLISTED -> "status-tag-shortlisted";
            case REJECTED -> "status-tag-rejected";
            case UNDER_REVIEW -> "status-tag-review";
            default -> "status-tag-new";
        };
    }
}
