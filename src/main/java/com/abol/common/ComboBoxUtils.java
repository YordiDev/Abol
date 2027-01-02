package com.abol.common;

import java.util.List;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListCell;
import javafx.scene.control.TextField;
import javafx.scene.paint.Color;
import javafx.util.StringConverter;

public final class ComboBoxUtils {

    private static final Color PLACEHOLDER_COLOR = Color.web("#94A3B8");
    private static final Color VALUE_COLOR = Color.web("#26374A");

    private ComboBoxUtils() {
    }

    public static String getText(ComboBox<String> comboBox) {
        if (comboBox == null) {
            return "";
        }
        if (comboBox.isEditable() && comboBox.getEditor() != null) {
            String typed = comboBox.getEditor().getText();
            if (typed != null && !typed.isBlank()) {
                return typed.trim();
            }
        }
        return TextUtils.safe(comboBox.getValue());
    }

    public static void setValue(ComboBox<String> comboBox, String value) {
        if (comboBox == null) {
            return;
        }
        String clean = TextUtils.safe(value);
        if (clean.isEmpty()) {
            comboBox.setValue(null);
            if (comboBox.isEditable() && comboBox.getEditor() != null) {
                comboBox.getEditor().clear();
            }
            return;
        }
        comboBox.setValue(clean);
        if (comboBox.isEditable() && comboBox.getEditor() != null) {
            comboBox.getEditor().setText(clean);
        }
    }

    public static void enableFiltering(ComboBox<String> comboBox) {
        if (comboBox == null) {
            return;
        }
        ObservableList<String> masterItems = FXCollections.observableArrayList(comboBox.getItems());
        FilteredList<String> filteredItems = new FilteredList<>(masterItems, item -> true);
        comboBox.setItems(filteredItems);
        comboBox.setEditable(true);

        comboBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(String item) {
                return item == null ? "" : item;
            }

            @Override
            public String fromString(String string) {
                return string == null ? "" : string.trim();
            }
        });

        final boolean[] ignoreTextChange = { false };
        TextField editor = comboBox.getEditor();

        editor.textProperty().addListener((obs, oldValue, newValue) -> {
            if (ignoreTextChange[0]) {
                return;
            }
            String query = newValue == null ? "" : newValue.trim().toLowerCase();
            String currentValue = comboBox.getValue();
            if (currentValue != null && currentValue.equals(newValue)) {
                return;
            }
            filteredItems.setPredicate(item ->
                    query.isEmpty() || item.toLowerCase().contains(query)
            );
            if (editor.isFocused() && !query.isEmpty() && !filteredItems.isEmpty() && !comboBox.isShowing()) {
                comboBox.show();
            }
        });

        comboBox.valueProperty().addListener((obs, oldValue, newValue) -> {
            if (newValue == null) {
                return;
            }
            ignoreTextChange[0] = true;
            try {
                editor.setText(newValue);
                Platform.runLater(() -> editor.positionCaret(newValue.length()));
            } finally {
                ignoreTextChange[0] = false;
            }
        });

        comboBox.setOnAction(event -> {
            String selected = comboBox.getValue();
            if (selected != null) {
                ignoreTextChange[0] = true;
                try {
                    editor.setText(selected);
                    Platform.runLater(() -> editor.positionCaret(selected.length()));
                } finally {
                    ignoreTextChange[0] = false;
                }
                comboBox.hide();
            }
        });

        comboBox.setOnHidden(event -> filteredItems.setPredicate(item -> true));
    }

    public static void applyStandardStyle(ComboBox<String> comboBox, double fontSize) {
        if (comboBox == null) {
            return;
        }
        if (comboBox.isEditable() && comboBox.getEditor() != null) {
            comboBox.getEditor().setFont(AppFonts.poppinsRegular(fontSize));
            if (!comboBox.getEditor().getStyleClass().contains("combo-editor-prompt")) {
                comboBox.getEditor().getStyleClass().add("combo-editor-prompt");
            }
        }
        comboBox.setButtonCell(createButtonCell(comboBox.getPromptText(), fontSize));
        comboBox.setCellFactory(listView -> createDropdownCell(fontSize));
    }

    public static <T> void applyComboFont(ComboBox<T> comboBox, double fontSize) {
        if (comboBox == null) {
            return;
        }
        comboBox.setButtonCell(new ListCell<>() {
            {
                setFont(AppFonts.poppinsRegular(fontSize));
            }

            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(comboBox.getPromptText());
                    setTextFill(PLACEHOLDER_COLOR);
                } else {
                    setText(item.toString());
                    setTextFill(VALUE_COLOR);
                }
            }
        });
        comboBox.setCellFactory(listView -> new ListCell<>() {
            {
                setFont(AppFonts.poppinsRegular(fontSize));
            }

            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.toString());
            }
        });
    }

    public static String formatCommaSeparated(String raw) {
        List<String> items = TextUtils.splitCommaValues(raw);
        return String.join(", ", items);
    }

    private static ListCell<String> createButtonCell(String promptFallback, double fontSize) {
        return new ListCell<>() {
            {
                setFont(AppFonts.poppinsRegular(fontSize));
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || item.isBlank()) {
                    setText(promptFallback);
                    setTextFill(PLACEHOLDER_COLOR);
                } else {
                    setText(item);
                    setTextFill(VALUE_COLOR);
                }
            }
        };
    }

    private static ListCell<String> createDropdownCell(double fontSize) {
        return new ListCell<>() {
            {
                setFont(AppFonts.poppinsRegular(fontSize));
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item);
            }
        };
    }
}
