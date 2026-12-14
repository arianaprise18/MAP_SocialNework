package controller;

import domain.Utilizator;
import dto.report.FriendSuggestion;
import dto.report.HistoryEntry;
import dto.report.MonthCount;
import dto.report.StatusCount;
import dto.report.UserStat;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import repository.RepositoryException;
import service.RaportService;
import service.ServiceException;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Controller for the Reports window (R1–R4), computing each report on demand
 * and notifying the user via {@link MessageAlert} on invalid input or empty results.
 */
public class RapoarteController {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    @FXML private Label currentUserLabel;

    // R1
    @FXML private DatePicker fromPicker;
    @FXML private DatePicker toPicker;
    @FXML private TableView<HistoryEntry> historyTable;
    @FXML private TableColumn<HistoryEntry, String> histDateColumn;
    @FXML private TableColumn<HistoryEntry, String> histTypeColumn;
    @FXML private TableColumn<HistoryEntry, String> histPartnerColumn;
    @FXML private TableColumn<HistoryEntry, String> histDetailsColumn;

    // R2
    @FXML private Spinner<Integer> topSpinner;
    @FXML private TableView<UserStat> topTable;
    @FXML private TableColumn<UserStat, String> topNameColumn;
    @FXML private TableColumn<UserStat, String> topGmailColumn;
    @FXML private TableColumn<UserStat, String> topFriendsColumn;

    // R3
    @FXML private TableView<FriendSuggestion> suggestionsTable;
    @FXML private TableColumn<FriendSuggestion, String> sugNameColumn;
    @FXML private TableColumn<FriendSuggestion, String> sugGmailColumn;
    @FXML private TableColumn<FriendSuggestion, String> sugMutualColumn;

    // R4
    @FXML private PieChart statusChart;
    @FXML private BarChart<String, Number> monthChart;

    private RaportService raportService;
    private Utilizator currentUser;

    /**
     * Configures table columns, default period, and spinner range.
     */
    @FXML
    private void initialize() {
        histDateColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().date().format(FORMAT)));
        histTypeColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().type()));
        histPartnerColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().partner()));
        histDetailsColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().details()));

        topNameColumn.setCellValueFactory(c -> new SimpleStringProperty(formatFullName(c.getValue().user())));
        topGmailColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().user().getGmail()));
        topFriendsColumn.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().nrPrieteni())));

        sugNameColumn.setCellValueFactory(c -> new SimpleStringProperty(formatFullName(c.getValue().user())));
        sugGmailColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().user().getGmail()));
        sugMutualColumn.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().prieteniComuni())));

        LocalDate today = LocalDate.now();
        fromPicker.setValue(today.withDayOfMonth(1));
        toPicker.setValue(today);
        topSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 50, 5));
    }

    /**
     * Injects the report service and the user selected in the main window.
     *
     * @param raportService service computing the reports
     * @param currentUser   selected user (may be {@code null}; R1 and R3 require a selected user)
     */
    public void setService(RaportService raportService, Utilizator currentUser) {
        this.raportService = raportService;
        this.currentUser = currentUser;
        if (currentUser == null) {
            currentUserLabel.setText("Utilizator curent: neselectat (R1 si R3 necesita un utilizator)");
        } else {
            currentUserLabel.setText("Utilizator curent: " + formatFullName(currentUser)
                    + " (ID " + currentUser.getId() + ")");
        }
    }

    /**
     * Computes R1 (chronological activity history) for the selected user and date range.
     */
    @FXML
    private void onGenerateHistory() {
        if (currentUser == null) {
            MessageAlert.showErrorMessage(historyTable, "Utilizator neselectat",
                    "Selectati un utilizator din fereastra principala pentru raportul R1!");
            return;
        }
        LocalDate from = fromPicker.getValue();
        LocalDate to = toPicker.getValue();
        if (from == null || to == null) {
            MessageAlert.showErrorMessage(historyTable, "Perioada incompleta",
                    "Selectati atat data 'De la', cat si data 'Pana la'!");
            return;
        }
        if (from.isAfter(to)) {
            MessageAlert.showErrorMessage(historyTable, "Perioada invalida",
                    "Data de inceput nu poate fi dupa data de sfarsit!");
            return;
        }

        try {
            List<HistoryEntry> entries = raportService.historyBetween(currentUser.getId(), from, to);
            historyTable.setItems(FXCollections.observableList(entries));
            if (entries.isEmpty()) {
                MessageAlert.showInfoMessage(historyTable, "Raport gol",
                        "Nu exista prietenii sau cereri in perioada " + from + " – " + to + ".");
            }
        } catch (RepositoryException | ServiceException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(historyTable, "Eroare raport R1", e.getMessage());
        }
    }

    /**
     * Computes R2 (top N users ordered descending by friend count).
     */
    @FXML
    private void onGenerateTop() {
        try {
            List<UserStat> top = raportService.topUsersByFriends(topSpinner.getValue());
            topTable.setItems(FXCollections.observableList(top));
            if (top.isEmpty()) {
                MessageAlert.showInfoMessage(topTable, "Raport gol",
                        "Nu exista utilizatori in baza de date.");
            }
        } catch (RepositoryException | ServiceException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(topTable, "Eroare raport R2", e.getMessage());
        }
    }

    /**
     * Computes R3 (friend suggestions ordered descending by mutual friend count).
     */
    @FXML
    private void onGenerateSuggestions() {
        if (currentUser == null) {
            MessageAlert.showErrorMessage(suggestionsTable, "Utilizator neselectat",
                    "Selectati un utilizator din fereastra principala pentru raportul R3!");
            return;
        }

        try {
            List<FriendSuggestion> suggestions = raportService.friendSuggestions(currentUser.getId());
            suggestionsTable.setItems(FXCollections.observableList(suggestions));
            if (suggestions.isEmpty()) {
                MessageAlert.showInfoMessage(suggestionsTable, "Raport gol",
                        "Nu exista sugestii de prietenie pentru " + formatFullName(currentUser) + ".");
            }
        } catch (RepositoryException | ServiceException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(suggestionsTable, "Eroare raport R3", e.getMessage());
        }
    }

    /**
     * Computes R4 (friend requests per status PieChart and new friendships per month BarChart).
     */
    @FXML
    private void onGenerateStatistics() {
        try {
            List<StatusCount> byStatus = raportService.requestsByStatus();
            List<MonthCount> byMonth = raportService.friendshipsPerMonth();

            statusChart.getData().setAll(byStatus.stream()
                    .map(s -> new PieChart.Data(s.status().name() + " (" + s.count() + ")", s.count()))
                    .collect(Collectors.toList()));

            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.getData().setAll(byMonth.stream()
                    .map(m -> new XYChart.Data<String, Number>(m.month().toString(), m.friendships()))
                    .collect(Collectors.toList()));
            monthChart.getData().setAll(List.of(series));

            if (byStatus.isEmpty() && byMonth.isEmpty()) {
                MessageAlert.showInfoMessage(statusChart, "Raport gol",
                        "Nu exista cereri sau prietenii in baza de date.");
            }
        } catch (RepositoryException | ServiceException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(statusChart, "Eroare raport R4", e.getMessage());
        }
    }

    private String formatFullName(Utilizator user) {
        return user.getLastName() + " " + user.getFirstName();
    }
}