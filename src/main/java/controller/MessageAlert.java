package controller;

import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Window;

import java.net.URL;
import java.util.Optional;

/**
 * Utility class displaying styled JavaFX alert dialogs owned by the active window.
 */
public final class MessageAlert {
    private MessageAlert() {
    }

    /**
     * Displays a modal dialog of the specified alert type.
     *
     * @param owner   node belonging to the owner window (may be {@code null})
     * @param type    alert type
     * @param header  header text
     * @param message content message
     * @param buttons optional custom button types
     * @return selected button type
     */
    public static Optional<ButtonType> showMessage(Node owner, Alert.AlertType type,
                                                   String header, String message, ButtonType... buttons) {
        Alert alert = buttons.length > 0
                ? new Alert(type, message, buttons)
                : new Alert(type, message);
        alert.setHeaderText(header);
        URL css = MessageAlert.class.getResource("/views/style.css");
        if (css != null) {
            alert.getDialogPane().getStylesheets().add(css.toExternalForm());
        }
        if (owner != null && owner.getScene() != null) {
            Window window = owner.getScene().getWindow();
            if (window != null) {
                alert.initOwner(window);
            }
        }
        return alert.showAndWait();
    }

    /**
     * Displays an error dialog with a specific message.
     *
     * @param owner   node belonging to the owner window (may be {@code null})
     * @param header  short error title
     * @param message detailed error message
     */
    public static void showErrorMessage(Node owner, String header, String message) {
        showMessage(owner, Alert.AlertType.ERROR, header, message);
    }

    /**
     * Displays an informational dialog.
     *
     * @param owner   node belonging to the owner window (may be {@code null})
     * @param header  short header text
     * @param message informational text
     */
    public static void showInfoMessage(Node owner, String header, String message) {
        showMessage(owner, Alert.AlertType.INFORMATION, header, message);
    }

    /**
     * Displays a YES/NO confirmation dialog.
     *
     * @param owner   node belonging to the owner window (may be {@code null})
     * @param header  confirmation title
     * @param message confirmation prompt
     * @return {@code true} if the user clicked YES
     */
    public static boolean showConfirmation(Node owner, String header, String message) {
        return showMessage(owner, Alert.AlertType.CONFIRMATION, header, message, ButtonType.YES, ButtonType.NO)
                .orElse(ButtonType.NO) == ButtonType.YES;
    }
}