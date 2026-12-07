package controller;

import domain.Utilizator;
import domain.validation.ValidationException;
import javafx.fxml.FXML;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import repository.RepositoryException;
import service.ServiceException;
import service.UtilizatorService;

/**
 * Form controller used for both adding ({@code utilizator == null}) and editing a {@link Utilizator}.
 */
public class EditUtilizatorController {
    @FXML
    private TextField gmailField;
    @FXML
    private TextField firstNameField;
    @FXML
    private TextField lastNameField;

    private UtilizatorService service;
    private Utilizator utilizator;

    /**
     * Injects the user service and optional user being edited.
     *
     * @param service    user service
     * @param utilizator selected user to edit, or {@code null} for add mode
     */
    public void setService(UtilizatorService service, Utilizator utilizator) {
        this.service = service;
        this.utilizator = utilizator;
        if (utilizator != null) {
            gmailField.setText(utilizator.getGmail());
            firstNameField.setText(utilizator.getFirstName());
            lastNameField.setText(utilizator.getLastName());
        }
    }

    /**
     * Validates and saves the new or modified user, displaying specific alerts on failure.
     */
    @FXML
    private void onSave() {
        String gmail = gmailField.getText().trim();
        String firstName = firstNameField.getText().trim();
        String lastName = lastNameField.getText().trim();

        Utilizator result;
        try {
            result = utilizator == null
                    ? service.save(gmail, firstName, lastName)
                    : service.update(utilizator.getId(), gmail, firstName, lastName);
        } catch (ValidationException e) {
            MessageAlert.showErrorMessage(gmailField, "Date invalide", e.getMessage());
            return;
        } catch (ServiceException | RepositoryException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(gmailField, "Salvare esuata", e.getMessage());
            return;
        }

        MessageAlert.showInfoMessage(
                gmailField,
                utilizator == null ? "Utilizator adaugat" : "Utilizator actualizat",
                result.getFirstName() + " " + result.getLastName() + " (ID " + result.getId() + ")."
        );
        close();
    }

    /**
     * Closes the dialog without saving changes.
     */
    @FXML
    private void onCancel() {
        close();
    }

    private void close() {
        ((Stage) gmailField.getScene().getWindow()).close();
    }
}