package com.abol.common;

import com.abol.model.Message;
import com.abol.model.MessageRequest;
import com.abol.storage.MessageRequestStorage;
import com.abol.storage.MessageStorage;
import com.abol.storage.NotificationStorage;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * Shared split-pane messaging workspace reused by both student and organization dashboards.
 * Shows active conversations and incoming pending requests; chat unlocks once a request is accepted.
 */
public final class MessagingPanelHelper {

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM, HH:mm", Locale.ENGLISH);

    private MessagingPanelHelper() {
    }

    /**
     * Represents a selectable contact for message requests and accepted new-message composition.
     */
    public static final class Contact {
        private final String email;
        private final String displayName;
        private final String subtitle;
        private final String role;

        public Contact(String email, String displayName, String subtitle) {
            this(email, displayName, subtitle, "");
        }

        public Contact(String email, String displayName, String subtitle, String role) {
            this.email = TextUtils.safe(email);
            this.displayName = TextUtils.safeOrFallback(displayName, this.email);
            this.subtitle = TextUtils.safe(subtitle);
            this.role = TextUtils.safe(role);
        }

        public String getEmail() {
            return email;
        }

        public String getDisplayName() {
            return displayName;
        }

        public String getSubtitle() {
            return subtitle;
        }

        public String getRole() {
            return role;
        }

        @Override
        public String toString() {
            return subtitle.isEmpty()
                    ? displayName + " (" + email + ")"
                    : displayName + " — " + subtitle;
        }
    }

    public static void render(
            BaseDashboardContext context,
            String pageTitle,
            String pageSubtitle,
            String currentUserEmail,
            String currentUserName,
            List<Contact> directoryContacts,
            String initialPartnerEmail,
            Runnable onUnreadChanged
    ) {
        render(
                context,
                pageTitle,
                pageSubtitle,
                currentUserEmail,
                currentUserName,
                "",
                directoryContacts,
                initialPartnerEmail,
                onUnreadChanged
        );
    }

    /**
     * Renders the complete messaging page inside the provided dashboard context.
     */
    public static void render(
            BaseDashboardContext context,
            String pageTitle,
            String pageSubtitle,
            String currentUserEmail,
            String currentUserName,
            String currentUserRole,
            List<Contact> directoryContacts,
            String initialPartnerEmail,
            Runnable onUnreadChanged
    ) {
        context.clearPage();

        Label heading = DashboardViews.heading(pageTitle);
        Label subtitle = DashboardViews.bodyText(pageSubtitle);
        VBox titleGroup = new VBox(4, heading, subtitle);

        Button newMessageButton = DashboardViews.primaryButton("New Message");
        FontIcon composeIcon = new FontIcon(FontAwesomeSolid.PEN);
        composeIcon.setIconSize(13);
        newMessageButton.setGraphic(composeIcon);

        HBox headerRow = new HBox(16, titleGroup, DashboardViews.createSpacer(), newMessageButton);
        headerRow.setAlignment(Pos.CENTER_LEFT);

        // Left pane: search + conversation history list (no unmessaged contacts)
        TextField searchField = new TextField();
        searchField.setPromptText("Search conversations...");
        searchField.setFont(AppFonts.inputText());
        searchField.getStyleClass().addAll("flat-input", "conversation-search");

        VBox conversationList = new VBox(6);
        ScrollPane conversationScroll = new ScrollPane(conversationList);
        conversationScroll.setFitToWidth(true);
        conversationScroll.getStyleClass().add("conversation-scroll");
        VBox.setVgrow(conversationScroll, Priority.ALWAYS);

        VBox sidebar = new VBox(10, searchField, conversationScroll);
        sidebar.getStyleClass().addAll("content-card", "conversation-sidebar");

        // Right pane: active conversation header, messages, composer
        Label activeNameLabel = new Label("No Conversation Selected");
        activeNameLabel.setFont(AppFonts.cardTitle());
        activeNameLabel.getStyleClass().add("section-heading");

        Label activeEmailLabel = new Label("You have no conversation history yet.");
        activeEmailLabel.setFont(AppFonts.metaText());
        activeEmailLabel.getStyleClass().add("body-text");

        VBox chatHeaderInfo = new VBox(2, activeNameLabel, activeEmailLabel);
        HBox chatHeader = new HBox(12, chatHeaderInfo);
        chatHeader.setAlignment(Pos.CENTER_LEFT);
        chatHeader.getStyleClass().add("chat-header");

        VBox messagesBox = new VBox(10);
        messagesBox.getStyleClass().add("chat-thread");

        ScrollPane chatScroll = new ScrollPane(messagesBox);
        chatScroll.setFitToWidth(true);
        chatScroll.getStyleClass().add("chat-scroll");
        VBox.setVgrow(chatScroll, Priority.ALWAYS);

        TextArea composerArea = new TextArea();
        composerArea.setPromptText("Write a message...");
        composerArea.setWrapText(true);
        composerArea.setPrefRowCount(2);
        composerArea.setFont(AppFonts.inputText());
        composerArea.getStyleClass().addAll("flat-input", "chat-composer-input");
        HBox.setHgrow(composerArea, Priority.ALWAYS);

        Button sendButton = DashboardViews.primaryButton("Send");
        FontIcon sendIcon = new FontIcon(FontAwesomeSolid.PAPER_PLANE);
        sendIcon.setIconSize(13);
        sendButton.setGraphic(sendIcon);
        sendButton.getStyleClass().add("chat-send-button");

        HBox composerRow = new HBox(10, composerArea, sendButton);
        composerRow.setAlignment(Pos.BOTTOM_RIGHT);
        composerRow.getStyleClass().add("chat-composer");

        VBox chatPane = new VBox(0, chatHeader, chatScroll, composerRow);
        chatPane.getStyleClass().addAll("content-card", "chat-pane");
        HBox.setHgrow(chatPane, Priority.ALWAYS);

        HBox layout = new HBox(16, sidebar, chatPane);
        layout.getStyleClass().add("messaging-layout");

        String[] activeEmail = {TextUtils.safe(initialPartnerEmail)};
        String[] activeName = {""};
        Map<String, Contact> directoryByEmail = new LinkedHashMap<>();
        if (directoryContacts != null) {
            for (Contact contact : directoryContacts) {
                directoryByEmail.put(contact.getEmail().toLowerCase(Locale.ROOT), contact);
            }
        }

        Runnable[] refreshThreadRef = new Runnable[1];
        Runnable[] refreshSidebarRef = new Runnable[1];

        refreshThreadRef[0] = () -> {
            messagesBox.getChildren().clear();
            String partnerEmail = activeEmail[0];
            boolean hasPartner = !partnerEmail.isBlank();

            if (!hasPartner) {
                composerArea.setDisable(true);
                sendButton.setDisable(true);
                chatHeaderInfo.setCursor(Cursor.DEFAULT);
                activeNameLabel.getStyleClass().remove("clickable-profile-link");
                activeNameLabel.setText("No Conversation Selected");
                activeEmailLabel.setText(
                        "Messaging unlocks only after a request is accepted."
                );
                messagesBox.getChildren().add(
                        DashboardViews.emptyCard(
                                "No Conversation History",
                                "Once a message request is accepted and you start chatting, your conversation will appear here."
                        )
                );
                return;
            }

            Contact known = directoryByEmail.get(partnerEmail.toLowerCase(Locale.ROOT));
            String resolvedName = activeName[0].isBlank()
                    ? (known != null ? known.getDisplayName() : partnerEmail)
                    : activeName[0];
            activeName[0] = resolvedName;
            activeNameLabel.setText(resolvedName);
            activeEmailLabel.setText(partnerEmail);
            chatHeaderInfo.setCursor(Cursor.HAND);
            if (!activeNameLabel.getStyleClass().contains("clickable-profile-link")) {
                activeNameLabel.getStyleClass().add("clickable-profile-link");
            }

            boolean accepted = MessageRequestStorage.isAccepted(currentUserEmail, partnerEmail);
            composerArea.setDisable(!accepted);
            sendButton.setDisable(!accepted);

            try {
                MessageStorage.markConversationRead(currentUserEmail, partnerEmail);
                if (onUnreadChanged != null) {
                    onUnreadChanged.run();
                }
                List<Message> conversation = MessageStorage.loadConversation(currentUserEmail, partnerEmail);

                for (Message message : conversation) {
                    boolean isMine = message.getSenderEmail().equalsIgnoreCase(currentUserEmail);
                    messagesBox.getChildren().add(buildBubble(message, isMine));
                }

                if (!accepted) {
                    MessageRequest req = MessageRequestStorage.findBetween(currentUserEmail, partnerEmail);
                    messagesBox.getChildren().add(
                            buildLockedCard(
                                    req,
                                    currentUserEmail,
                                    currentUserName,
                                    resolvedName,
                                    () -> {
                                        refreshThreadRef[0].run();
                                        refreshSidebarRef[0].run();
                                        if (onUnreadChanged != null) {
                                            onUnreadChanged.run();
                                        }
                                    }
                            )
                    );
                } else if (conversation.isEmpty()) {
                    messagesBox.getChildren().add(
                            DashboardViews.emptyCard(
                                    "Request Accepted",
                                    "No messages with " + resolvedName + " yet. Write your first message below."
                            )
                    );
                } else {
                    Platform.runLater(() -> chatScroll.setVvalue(1.0));
                }
            } catch (IOException exception) {
                messagesBox.getChildren().add(
                        DashboardViews.emptyCard("Error", "Unable to load messages for this conversation.")
                );
            }
        };

        refreshSidebarRef[0] = () -> {
            conversationList.getChildren().clear();
            String query = TextUtils.safe(searchField.getText()).toLowerCase(Locale.ROOT);
            Map<String, String> historyPartners = new LinkedHashMap<>();
            List<MessageRequest> pendingIncoming = new ArrayList<>();
            try {
                historyPartners.putAll(MessageStorage.getConversationPartners(currentUserEmail));
            } catch (IOException ignored) {
                // Leave history empty if storage cannot be read.
            }
            try {
                pendingIncoming.addAll(MessageRequestStorage.getPendingIncoming(currentUserEmail));
            } catch (IOException ignored) {
                // Leave incoming requests empty if storage cannot be read.
            }

            if (historyPartners.isEmpty() && pendingIncoming.isEmpty()) {
                Label empty = new Label("No message history yet.");
                empty.setFont(AppFonts.fieldLabel());
                empty.getStyleClass().add("body-text");
                empty.setWrapText(true);

                Label hint = new Label("Conversations appear here after a request is accepted or when you receive an incoming request.");
                hint.setFont(AppFonts.metaText());
                hint.getStyleClass().add("body-text");
                hint.setWrapText(true);

                VBox emptyBox = new VBox(6, empty, hint);
                emptyBox.setPadding(new Insets(12, 4, 4, 4));
                conversationList.getChildren().add(emptyBox);
                return;
            }

            int rendered = 0;
            Map<String, Boolean> renderedEmails = new LinkedHashMap<>();
            for (MessageRequest req : pendingIncoming) {
                String senderEmail = TextUtils.safe(req.getSenderEmail());
                String lowerEmail = senderEmail.toLowerCase(Locale.ROOT);
                if (lowerEmail.isEmpty() || renderedEmails.containsKey(lowerEmail)) {
                    continue;
                }
                Contact known = directoryByEmail.get(lowerEmail);
                String partnerName = known != null
                        ? known.getDisplayName()
                        : TextUtils.safeOrFallback(req.getSenderName(), senderEmail);

                if (!query.isEmpty()
                        && !partnerName.toLowerCase(Locale.ROOT).contains(query)
                        && !senderEmail.toLowerCase(Locale.ROOT).contains(query)) {
                    continue;
                }

                String intro = TextUtils.safe(req.getIntroMessage()).replaceAll("\\s+", " ");
                String preview = intro.isEmpty()
                        ? "Incoming request — click to respond"
                        : "Request: " + (intro.length() > 30 ? intro.substring(0, 30) + "..." : intro);
                boolean selected = senderEmail.equalsIgnoreCase(activeEmail[0]);

                HBox item = buildConversationItem(partnerName, preview, 1, selected);
                item.setOnMouseClicked(event -> {
                    activeEmail[0] = senderEmail;
                    activeName[0] = partnerName;
                    refreshThreadRef[0].run();
                    refreshSidebarRef[0].run();
                });
                conversationList.getChildren().add(item);
                renderedEmails.put(lowerEmail, Boolean.TRUE);
                rendered++;
            }

            for (Map.Entry<String, String> entry : historyPartners.entrySet()) {
                String partnerEmail = entry.getKey();
                String lowerEmail = partnerEmail.toLowerCase(Locale.ROOT);
                if (renderedEmails.containsKey(lowerEmail)) {
                    continue;
                }
                Contact known = directoryByEmail.get(lowerEmail);
                String partnerName = known != null
                        ? known.getDisplayName()
                        : TextUtils.safeOrFallback(entry.getValue(), partnerEmail);

                if (!query.isEmpty()
                        && !partnerName.toLowerCase(Locale.ROOT).contains(query)
                        && !partnerEmail.toLowerCase(Locale.ROOT).contains(query)) {
                    continue;
                }

                int unread = MessageStorage.countUnreadFrom(currentUserEmail, partnerEmail);
                String preview = loadLastPreview(currentUserEmail, partnerEmail);
                boolean selected = partnerEmail.equalsIgnoreCase(activeEmail[0]);

                HBox item = buildConversationItem(partnerName, preview, unread, selected);
                item.setOnMouseClicked(event -> {
                    activeEmail[0] = partnerEmail;
                    activeName[0] = partnerName;
                    refreshThreadRef[0].run();
                    refreshSidebarRef[0].run();
                });
                conversationList.getChildren().add(item);
                renderedEmails.put(lowerEmail, Boolean.TRUE);
                rendered++;
            }

            if (rendered == 0) {
                Label empty = new Label("No conversations match your search.");
                empty.setFont(AppFonts.metaText());
                empty.getStyleClass().add("body-text");
                empty.setWrapText(true);
                conversationList.getChildren().add(empty);
            }
        };

        Runnable sendMessage = () -> {
            String partnerEmail = activeEmail[0];
            String text = TextUtils.safe(composerArea.getText());
            if (partnerEmail.isBlank() || text.isEmpty()) {
                return;
            }
            if (!MessageRequestStorage.isAccepted(currentUserEmail, partnerEmail)) {
                AlertUtils.showWarning(
                        "Request Required",
                        "Cannot Send Message",
                        "You can only message this contact once your message request has been accepted."
                );
                refreshThreadRef[0].run();
                return;
            }
            sendAndNotify(currentUserEmail, currentUserName, partnerEmail, activeName[0], "", text);
            composerArea.clear();
            refreshThreadRef[0].run();
            refreshSidebarRef[0].run();
        };

        chatHeaderInfo.setOnMouseClicked(event -> {
            String partnerEmail = activeEmail[0];
            if (partnerEmail.isBlank()) {
                return;
            }
            ProfileDialogHelper.showProfileByEmail(
                    partnerEmail,
                    currentUserEmail,
                    currentUserName,
                    currentUserRole,
                    null,
                    () -> {
                        refreshThreadRef[0].run();
                        refreshSidebarRef[0].run();
                        if (onUnreadChanged != null) {
                            onUnreadChanged.run();
                        }
                    }
            );
        });

        sendButton.setOnAction(event -> sendMessage.run());
        searchField.textProperty().addListener((obs, oldVal, newVal) -> refreshSidebarRef[0].run());

        newMessageButton.setOnAction(event -> {
            List<Contact> acceptedRecipients = collectAcceptedContacts(
                    currentUserEmail,
                    directoryContacts,
                    directoryByEmail
            );
            if (acceptedRecipients.isEmpty()) {
                String hint = "STUDENT".equalsIgnoreCase(currentUserRole)
                        ? "You can only start a message with accepted contacts. Send a request to a fellow student in Student Community first."
                        : "You can only message students whose request has been accepted. Send a request from a student card first.";
                AlertUtils.showInfo(
                        "No Accepted Contacts",
                        "Cannot Start a New Message Yet",
                        hint
                );
                return;
            }
            Contact selected = showComposeDialog(currentUserEmail, currentUserName, acceptedRecipients);
            if (selected != null) {
                activeEmail[0] = selected.getEmail();
                activeName[0] = selected.getDisplayName();
                refreshThreadRef[0].run();
                refreshSidebarRef[0].run();
            }
        });

        // Pick first existing history partner or pending incoming request if none explicitly requested
        if (activeEmail[0].isBlank()) {
            try {
                Map<String, String> existing = MessageStorage.getConversationPartners(currentUserEmail);
                if (!existing.isEmpty()) {
                    Map.Entry<String, String> first = existing.entrySet().iterator().next();
                    activeEmail[0] = first.getKey();
                    Contact known = directoryByEmail.get(first.getKey().toLowerCase(Locale.ROOT));
                    activeName[0] = known != null ? known.getDisplayName() : first.getValue();
                } else {
                    List<MessageRequest> incoming = MessageRequestStorage.getPendingIncoming(currentUserEmail);
                    if (!incoming.isEmpty()) {
                        MessageRequest firstReq = incoming.get(0);
                        activeEmail[0] = firstReq.getSenderEmail();
                        Contact known = directoryByEmail.get(activeEmail[0].toLowerCase(Locale.ROOT));
                        activeName[0] = known != null
                                ? known.getDisplayName()
                                : TextUtils.safeOrFallback(firstReq.getSenderName(), activeEmail[0]);
                    }
                }
            } catch (IOException ignored) {
                // Leave unselected when history cannot be read.
            }
        }

        refreshThreadRef[0].run();
        refreshSidebarRef[0].run();

        context.pageContent.getChildren().addAll(headerRow, layout);
        context.scrollToTop();
    }

    private static VBox buildLockedCard(
            MessageRequest req,
            String currentUserEmail,
            String currentUserName,
            String partnerName,
            Runnable onUpdated
    ) {
        Label title = DashboardViews.sectionHeading("Messaging Locked");
        Label message;
        HBox actions = new HBox(10);
        actions.setAlignment(Pos.CENTER_LEFT);
        String introText = req == null ? "" : TextUtils.safe(req.getIntroMessage());

        if (req != null && req.isPending()) {
            if (req.isIncomingFor(currentUserEmail)) {
                message = DashboardViews.bodyText(
                        partnerName + " sent you a message request. Accept it to unlock this conversation."
                );
                Button acceptBtn = DashboardViews.primaryButton("Accept Request");
                acceptBtn.setOnAction(event -> {
                    if (MessageRequestHelper.acceptRequest(req, currentUserName)) {
                        onUpdated.run();
                    }
                });
                Button declineBtn = DashboardViews.createButton("Decline", "danger-outline-button", 12);
                declineBtn.setOnAction(event -> {
                    if (MessageRequestHelper.declineRequest(req)) {
                        onUpdated.run();
                    }
                });
                actions.getChildren().addAll(acceptBtn, declineBtn);
            } else {
                message = DashboardViews.bodyText(
                        "Your message request to " + partnerName + " is pending approval. You can message once they accept."
                );
            }
        } else {
            message = DashboardViews.bodyText(
                    "You can only message " + partnerName + " after a message request is accepted."
            );
        }

        message.setWrapText(true);
        VBox box = new VBox(10, title, message);
        if (req != null && req.isPending() && req.isIncomingFor(currentUserEmail) && !introText.isEmpty()) {
            Label intro = new Label("\"" + introText + "\"");
            intro.setFont(AppFonts.description());
            intro.getStyleClass().add("request-intro-text");
            intro.setWrapText(true);
            box.getChildren().add(intro);
        }
        if (!actions.getChildren().isEmpty()) {
            box.getChildren().add(actions);
        }
        box.getStyleClass().add("messaging-locked-card");
        return box;
    }

    private static List<Contact> collectAcceptedContacts(
            String currentUserEmail,
            List<Contact> directoryContacts,
            Map<String, Contact> directoryByEmail
    ) {
        Map<String, Contact> accepted = new LinkedHashMap<>();
        if (directoryContacts != null) {
            for (Contact contact : directoryContacts) {
                if (MessageRequestStorage.isAccepted(currentUserEmail, contact.getEmail())) {
                    accepted.put(contact.getEmail().toLowerCase(Locale.ROOT), contact);
                }
            }
        }
        try {
            for (MessageRequest req : MessageRequestStorage.loadRequests()) {
                if (req.isAccepted()
                        && (req.isIncomingFor(currentUserEmail) || req.isOutgoingFrom(currentUserEmail))) {
                    String otherEmail = req.getOtherEmail(currentUserEmail);
                    String key = otherEmail.toLowerCase(Locale.ROOT);
                    if (!accepted.containsKey(key) && !otherEmail.isBlank()) {
                        Contact known = directoryByEmail.get(key);
                        accepted.put(
                                key,
                                known != null
                                        ? known
                                        : new Contact(
                                                otherEmail,
                                                req.getOtherName(currentUserEmail),
                                                formatRole(req.getOtherRole(currentUserEmail)),
                                                req.getOtherRole(currentUserEmail)
                                        )
                        );
                    }
                }
            }
        } catch (IOException ignored) {
            // Return accepted matches already collected.
        }
        return new ArrayList<>(accepted.values());
    }

    private static Contact showComposeDialog(
            String currentUserEmail,
            String currentUserName,
            List<Contact> acceptedRecipients
    ) {
        Dialog<Contact> dialog = new Dialog<>();
        dialog.setResizable(true);
        dialog.setTitle("New Message");
        dialog.setHeaderText("Send a Direct Message");
        AlertUtils.styleDialogPane(dialog.getDialogPane(), FontAwesomeSolid.PAPER_PLANE);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        ComboBox<Contact> recipientCombo = createContactCombo(acceptedRecipients, "Choose an accepted contact");

        TextField subjectField = new TextField();
        subjectField.setPromptText("Subject (optional)");
        subjectField.setFont(AppFonts.inputText());
        subjectField.getStyleClass().add("flat-input");

        TextArea bodyArea = new TextArea();
        bodyArea.setPromptText("Type your message...");
        bodyArea.setWrapText(true);
        bodyArea.setPrefRowCount(4);
        bodyArea.setFont(AppFonts.inputText());
        bodyArea.getStyleClass().add("flat-input");

        VBox content = new VBox(
                10,
                DashboardViews.createLabel("To *", "common-label", 13, true),
                recipientCombo,
                DashboardViews.createLabel("Subject", "common-label", 13, true),
                subjectField,
                DashboardViews.createLabel("Message *", "common-label", 13, true),
                bodyArea
        );
        content.setPrefWidth(440);
        content.setMinHeight(Region.USE_PREF_SIZE);
        dialog.getDialogPane().setContent(content);

        Button okButton = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        okButton.setText("Send Message");
        okButton.addEventFilter(ActionEvent.ACTION, event -> {
            if (recipientCombo.getValue() == null) {
                AlertUtils.showWarning("Missing Recipient", "Select a Recipient", "Please choose who should receive this message.");
                event.consume();
                return;
            }
            if (TextUtils.safe(bodyArea.getText()).isEmpty()) {
                AlertUtils.showWarning("Empty Message", "Write a Message", "Please enter a message before sending.");
                event.consume();
            }
        });

        dialog.setResultConverter(button -> {
            if (button != ButtonType.OK) {
                return null;
            }
            Contact recipient = recipientCombo.getValue();
            sendAndNotify(
                    currentUserEmail,
                    currentUserName,
                    recipient.getEmail(),
                    recipient.getDisplayName(),
                    TextUtils.safe(subjectField.getText()),
                    TextUtils.safe(bodyArea.getText())
            );
            return recipient;
        });

        return dialog.showAndWait().orElse(null);
    }

    private static ComboBox<Contact> createContactCombo(List<Contact> contacts, String promptText) {
        ComboBox<Contact> combo = new ComboBox<>();
        combo.getItems().addAll(contacts);
        combo.setPromptText(promptText);
        combo.setMaxWidth(Double.MAX_VALUE);
        combo.getStyleClass().add("flat-input");

        combo.setButtonCell(new ListCell<>() {
            {
                setFont(AppFonts.inputText());
            }

            @Override
            protected void updateItem(Contact item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? promptText : item.toString());
            }
        });
        combo.setCellFactory(listView -> new ListCell<>() {
            {
                setFont(AppFonts.inputText());
            }

            @Override
            protected void updateItem(Contact item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.toString());
            }
        });
        return combo;
    }

    private static void sendAndNotify(
            String senderEmail,
            String senderName,
            String receiverEmail,
            String receiverName,
            String subject,
            String body
    ) {
        try {
            Message message = new Message(
                    MessageStorage.generateMessageId(),
                    senderEmail,
                    senderName,
                    receiverEmail,
                    receiverName,
                    subject,
                    body,
                    LocalDateTime.now(),
                    false
            );
            MessageStorage.saveMessage(message);

            String preview = body.length() > 75 ? body.substring(0, 75) + "..." : body;
            NotificationStorage.create(
                    receiverEmail,
                    "MESSAGE",
                    "New message from " + TextUtils.safeOrFallback(senderName, senderEmail),
                    subject.isEmpty() ? preview : subject + " — " + preview
            );
        } catch (IOException exception) {
            AlertUtils.showError("Message Error", "Send Failed", "Unable to send your message right now.");
        }
    }

    private static HBox buildConversationItem(String name, String preview, int unread, boolean selected) {
        Label avatar = new Label(TextUtils.extractInitials(name, "AB"));
        avatar.setFont(AppFonts.badgeText());
        avatar.getStyleClass().add("conversation-avatar");

        Label nameLabel = new Label(name);
        nameLabel.setFont(AppFonts.fieldLabel());
        nameLabel.getStyleClass().add("conversation-name");

        Label previewLabel = new Label(preview);
        previewLabel.setFont(AppFonts.chipText());
        previewLabel.getStyleClass().add("conversation-preview");
        previewLabel.setMaxWidth(170);

        VBox textCol = new VBox(2, nameLabel, previewLabel);
        HBox.setHgrow(textCol, Priority.ALWAYS);

        HBox row = new HBox(10, avatar, textCol);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setCursor(Cursor.HAND);
        row.getStyleClass().add("conversation-item");
        if (selected) {
            row.getStyleClass().add("conversation-item-active");
        }

        if (unread > 0) {
            Label badge = new Label(unread > 99 ? "99+" : String.valueOf(unread));
            badge.setFont(AppFonts.badgeText());
            badge.getStyleClass().add("unread-badge");
            row.getChildren().add(badge);
        }

        return row;
    }

    private static HBox buildBubble(Message message, boolean isMine) {
        VBox bubble = new VBox(4);
        bubble.getStyleClass().add(isMine ? "message-bubble-sent" : "message-bubble-received");
        bubble.setMaxWidth(420);

        if (!TextUtils.safe(message.getSubject()).isEmpty()) {
            Label subjectLabel = new Label(message.getSubject());
            subjectLabel.setFont(AppFonts.metaStrong());
            subjectLabel.getStyleClass().add(isMine ? "message-subject-sent" : "message-subject-received");
            subjectLabel.setWrapText(true);
            bubble.getChildren().add(subjectLabel);
        }

        Label bodyLabel = new Label(TextUtils.safe(message.getBody()));
        bodyLabel.setFont(AppFonts.description());
        bodyLabel.getStyleClass().add(isMine ? "message-text-sent" : "message-text-received");
        bodyLabel.setWrapText(true);

        Label timeLabel = new Label(message.getSentAt().format(TIME_FORMAT));
        timeLabel.setFont(AppFonts.chipText());
        timeLabel.getStyleClass().add(isMine ? "message-time-sent" : "message-time-received");

        bubble.getChildren().addAll(bodyLabel, timeLabel);

        HBox wrapper = new HBox(bubble);
        wrapper.setAlignment(isMine ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
        return wrapper;
    }

    private static String loadLastPreview(String userEmail, String partnerEmail) {
        try {
            List<Message> convo = MessageStorage.loadConversation(userEmail, partnerEmail);
            if (convo.isEmpty()) {
                return "No messages yet";
            }
            Message last = convo.get(convo.size() - 1);
            String prefix = last.getSenderEmail().equalsIgnoreCase(userEmail) ? "You: " : "";
            String text = TextUtils.safe(last.getBody()).replaceAll("\\s+", " ");
            if (text.length() > 38) {
                text = text.substring(0, 38) + "...";
            }
            return prefix + text;
        } catch (IOException ignored) {
            return "No messages yet";
        }
    }

    private static String formatRole(String role) {
        if ("ORGANIZATION".equalsIgnoreCase(role)) {
            return "Organization";
        }
        if ("STUDENT".equalsIgnoreCase(role)) {
            return "Student";
        }
        return TextUtils.safe(role);
    }
}
