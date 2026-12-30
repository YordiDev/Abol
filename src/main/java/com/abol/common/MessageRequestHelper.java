package com.abol.common;

import com.abol.model.MessageRequest;
import com.abol.model.MessageRequestStatus;
import com.abol.storage.MessageRequestStorage;
import com.abol.storage.NotificationStorage;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.function.Consumer;

import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * Shared helper for sending, accepting, declining, and displaying message connection requests.
 * Direct messaging is unlocked only once a request is accepted.
 */
public final class MessageRequestHelper {

    private MessageRequestHelper() {
    }

    public static boolean isAccepted(String userEmail, String partnerEmail) {
        return MessageRequestStorage.isAccepted(userEmail, partnerEmail);
    }

    public static MessageRequest findBetween(String userEmail, String partnerEmail) {
        return MessageRequestStorage.findBetween(userEmail, partnerEmail);
    }

    /**
     * Configures a primary/secondary action button based on current request status between two users.
     */
    public static void configureActionButton(
            Button button,
            String currentUserEmail,
            String targetEmail,
            String acceptedLabel
    ) {
        if (button == null) {
            return;
        }
        button.getStyleClass().removeAll("primary-button", "secondary-action-button");
        button.setFont(AppFonts.buttonText());

        MessageRequest request = MessageRequestStorage.findBetween(currentUserEmail, targetEmail);
        if (request != null && request.isAccepted()) {
            button.setText(TextUtils.safeOrFallback(acceptedLabel, "Message"));
            button.setGraphic(createIcon(FontAwesomeSolid.ENVELOPE));
            button.getStyleClass().add("primary-button");
            button.setDisable(false);
        } else if (request != null && request.isPending()) {
            if (request.isIncomingFor(currentUserEmail)) {
                button.setText("Accept Request");
                button.setGraphic(createIcon(FontAwesomeSolid.CHECK));
                button.getStyleClass().add("secondary-action-button");
                button.setDisable(false);
            } else {
                button.setText("Request Pending");
                button.setGraphic(createIcon(FontAwesomeSolid.CLOCK));
                button.getStyleClass().add("secondary-action-button");
                button.setDisable(true);
            }
        } else {
            button.setText("Send Request");
            button.setGraphic(createIcon(FontAwesomeSolid.USER_PLUS));
            button.getStyleClass().add("primary-button");
            button.setDisable(false);
        }
    }

    /**
     * Handles clicking a Request / Accept / Message action button from any profile or directory view.
     */
    public static void handleContactAction(
            String myEmail,
            String myName,
            String myRole,
            String targetEmail,
            String targetName,
            String targetRole,
            Consumer<String> openChatWith,
            Runnable onUpdated
    ) {
        String cleanMe = TextUtils.safe(myEmail);
        String cleanTarget = TextUtils.safe(targetEmail);
        if (cleanMe.isEmpty() || cleanTarget.isEmpty() || cleanMe.equalsIgnoreCase(cleanTarget)) {
            return;
        }

        MessageRequest existing = MessageRequestStorage.findBetween(cleanMe, cleanTarget);
        if (existing != null && existing.isAccepted()) {
            if (openChatWith != null) {
                openChatWith.accept(cleanTarget);
            }
            return;
        }

        if (existing != null && existing.isPending()) {
            if (existing.isIncomingFor(cleanMe)) {
                String resolvedName = TextUtils.safeOrFallback(targetName, cleanTarget);
                boolean acceptNow = AlertUtils.confirm(
                        "Incoming Message Request",
                        resolvedName + " sent you a message request",
                        "Accept this request to start messaging " + resolvedName + "?"
                );
                if (acceptNow && acceptRequest(existing, myName)) {
                    if (onUpdated != null) {
                        onUpdated.run();
                    }
                    if (openChatWith != null) {
                        openChatWith.accept(cleanTarget);
                    }
                }
            } else {
                AlertUtils.showInfo(
                        "Request Pending",
                        "Waiting for Approval",
                        "Your message request to " + TextUtils.safeOrFallback(targetName, cleanTarget)
                                + " is still pending. Messaging will unlock once it is accepted."
                );
            }
            return;
        }

        boolean sent = openSendRequestDialog(
                cleanMe,
                myName,
                myRole,
                cleanTarget,
                targetName,
                targetRole
        );
        if (sent && onUpdated != null) {
            onUpdated.run();
        }
    }

    /**
     * Opens a styled dialog allowing the user to send a message request with an optional intro note.
     */
    public static boolean openSendRequestDialog(
            String senderEmail,
            String senderName,
            String senderRole,
            String receiverEmail,
            String receiverName,
            String receiverRole
    ) {
        String cleanSender = TextUtils.safe(senderEmail);
        String cleanReceiver = TextUtils.safe(receiverEmail);
        if (cleanSender.isEmpty() || cleanReceiver.isEmpty() || cleanSender.equalsIgnoreCase(cleanReceiver)) {
            return false;
        }
        if ("STUDENT".equalsIgnoreCase(senderRole) && !"STUDENT".equalsIgnoreCase(receiverRole)) {
            return false;
        }

        String displayReceiver = TextUtils.safeOrFallback(receiverName, cleanReceiver);

        Dialog<Boolean> dialog = new Dialog<>();
        dialog.setResizable(true);
        dialog.setTitle("Send Message Request");
        dialog.setHeaderText("Request to Message " + displayReceiver);
        AlertUtils.styleDialogPane(dialog.getDialogPane(), FontAwesomeSolid.USER_PLUS);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        Label hint = DashboardViews.bodyText(
                displayReceiver + " must accept your request before you can exchange messages."
        );
        hint.setWrapText(true);
        hint.setMinHeight(Region.USE_PREF_SIZE);

        Label noteLabel = DashboardViews.createLabel("Intro Note (Optional)", "common-label", 13, true);

        TextArea noteArea = new TextArea();
        noteArea.setPromptText("Introduce yourself or mention why you would like to connect...");
        noteArea.setWrapText(true);
        noteArea.setPrefRowCount(3);
        noteArea.setFont(AppFonts.inputText());
        noteArea.getStyleClass().add("flat-input");

        VBox content = new VBox(10, hint, noteLabel, noteArea);
        content.setPrefWidth(440);
        content.setMinHeight(Region.USE_PREF_SIZE);
        dialog.getDialogPane().setContent(content);

        Button sendBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        sendBtn.setText("Send Request");

        dialog.setResultConverter(button -> {
            if (button != ButtonType.OK) {
                return false;
            }
            return createAndNotify(
                    cleanSender,
                    senderName,
                    senderRole,
                    cleanReceiver,
                    displayReceiver,
                    receiverRole,
                    TextUtils.safe(noteArea.getText())
            );
        });

        return dialog.showAndWait().orElse(false);
    }

    public static boolean createAndNotify(
            String senderEmail,
            String senderName,
            String senderRole,
            String receiverEmail,
            String receiverName,
            String receiverRole,
            String introNote
    ) {
        if ("STUDENT".equalsIgnoreCase(senderRole) && !"STUDENT".equalsIgnoreCase(receiverRole)) {
            return false;
        }
        try {
            MessageRequest existing = MessageRequestStorage.findBetween(senderEmail, receiverEmail);
            if (existing != null && (existing.isAccepted() || existing.isPending())) {
                return false;
            }

            String safeSenderName = TextUtils.safeOrFallback(senderName, senderEmail);
            String safeReceiverName = TextUtils.safeOrFallback(receiverName, receiverEmail);
            MessageRequest request = new MessageRequest(
                    MessageRequestStorage.generateRequestId(),
                    senderEmail,
                    safeSenderName,
                    senderRole,
                    receiverEmail,
                    safeReceiverName,
                    receiverRole,
                    introNote,
                    MessageRequestStatus.PENDING,
                    LocalDateTime.now(),
                    null
            );
            MessageRequestStorage.saveRequest(request);

            String notePreview = TextUtils.safe(introNote);
            String notificationMsg = notePreview.isEmpty()
                    ? safeSenderName + " wants to connect with you on ABOL Messages."
                    : safeSenderName + ": \"" + (notePreview.length() > 70 ? notePreview.substring(0, 70) + "..." : notePreview) + "\"";
            NotificationStorage.create(
                    receiverEmail,
                    "REQUEST",
                    "New Message Request",
                    notificationMsg
            );
            return true;
        } catch (IOException exception) {
            AlertUtils.showError("Request Error", "Send Failed", "Could not send your message request right now.");
            return false;
        }
    }

    public static boolean acceptRequest(MessageRequest request, String acceptorName) {
        if (request == null) {
            return false;
        }
        try {
            MessageRequestStorage.updateStatus(request.getRequestId(), MessageRequestStatus.ACCEPTED);
            String displayAcceptor = TextUtils.safeOrFallback(acceptorName, request.getReceiverEmail());
            NotificationStorage.create(
                    request.getSenderEmail(),
                    "REQUEST",
                    "Message Request Accepted",
                    displayAcceptor + " accepted your message request. You can now chat in Messages."
            );
            return true;
        } catch (IOException exception) {
            AlertUtils.showError("Request Error", "Accept Failed", "Unable to accept the message request right now.");
            return false;
        }
    }

    public static boolean declineRequest(MessageRequest request) {
        if (request == null) {
            return false;
        }
        try {
            MessageRequestStorage.updateStatus(request.getRequestId(), MessageRequestStatus.DECLINED);
            return true;
        } catch (IOException exception) {
            AlertUtils.showError("Request Error", "Decline Failed", "Unable to decline the message request right now.");
            return false;
        }
    }

    private static FontIcon createIcon(FontAwesomeSolid iconType) {
        FontIcon icon = new FontIcon(iconType);
        icon.setIconSize(12);
        return icon;
    }
}
