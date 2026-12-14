package controller;

import domain.CererePrietenie;
import domain.StatusCerere;
import domain.Utilizator;
import domain.validation.ValidationException;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import repository.RepositoryException;
import service.CererePrietenieService;
import service.PrietenieService;
import service.RaportService;
import service.ServiceException;
import service.UtilizatorService;
import util.paging.Page;
import util.paging.Pageable;
import utils.events.EntityChangeEvent;
import utils.observer.Observer;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Main GUI controller handling paginated users, paginated friends of the current user,
 * friend requests, and launching the reports window, automatically refreshing via {@link Observer}.
 */
public class MainController implements Observer<EntityChangeEvent> {
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @FXML
    private Label currentUserLabel;

    @FXML
    private TableView<Utilizator> userTable;
    @FXML
    private TableColumn<Utilizator, Long> idColumn;
    @FXML
    private TableColumn<Utilizator, String> firstNameColumn;
    @FXML
    private TableColumn<Utilizator, String> lastNameColumn;
    @FXML
    private TableColumn<Utilizator, String> gmailColumn;
    @FXML
    private Button previousUsersButton;
    @FXML
    private Button nextUsersButton;
    @FXML
    private Label usersPageLabel;
    @FXML
    private Button updateButton;
    @FXML
    private Button deleteButton;

    @FXML
    private TableView<Utilizator> friendTable;
    @FXML
    private TableColumn<Utilizator, Long> friendIdColumn;
    @FXML
    private TableColumn<Utilizator, String> friendFirstNameColumn;
    @FXML
    private TableColumn<Utilizator, String> friendLastNameColumn;
    @FXML
    private TableColumn<Utilizator, String> friendGmailColumn;
    @FXML
    private Button previousFriendsButton;
    @FXML
    private Button nextFriendsButton;
    @FXML
    private Label friendsPageLabel;
    @FXML
    private Button deleteFriendButton;

    @FXML
    private ComboBox<Utilizator> recipientComboBox;
    @FXML
    private Button sendRequestButton;

    @FXML
    private TableView<CererePrietenie> requestTable;
    @FXML
    private TableColumn<CererePrietenie, Long> reqIdColumn;
    @FXML
    private TableColumn<CererePrietenie, String> reqFromColumn;
    @FXML
    private TableColumn<CererePrietenie, String> reqStatusColumn;
    @FXML
    private TableColumn<CererePrietenie, String> reqDateColumn;
    @FXML
    private Button approveButton;
    @FXML
    private Button rejectButton;

    private final ObservableList<Utilizator> usersModel = FXCollections.observableArrayList();
    private final ObservableList<Utilizator> friendsModel = FXCollections.observableArrayList();
    private final ObservableList<CererePrietenie> requestsModel = FXCollections.observableArrayList();
    private final ObservableList<Utilizator> allUsersModel = FXCollections.observableArrayList();

    private UtilizatorService utilizatorService;
    private PrietenieService prietenieService;
    private CererePrietenieService cererePrietenieService;
    private RaportService raportService;
    private int pageSize;

    private int usersPageNumber = 0;
    private int usersTotalPages = 1;
    private int friendsPageNumber = 0;
    private int friendsTotalPages = 1;
    private Utilizator currentUser;

    /**
     * Configures table columns, button disable bindings, combo box rendering, and selection listeners.
     */
    @FXML
    private void initialize() {
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        firstNameColumn.setCellValueFactory(new PropertyValueFactory<>("firstName"));
        lastNameColumn.setCellValueFactory(new PropertyValueFactory<>("lastName"));
        gmailColumn.setCellValueFactory(new PropertyValueFactory<>("gmail"));
        userTable.setItems(usersModel);

        friendIdColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        friendFirstNameColumn.setCellValueFactory(new PropertyValueFactory<>("firstName"));
        friendLastNameColumn.setCellValueFactory(new PropertyValueFactory<>("lastName"));
        friendGmailColumn.setCellValueFactory(new PropertyValueFactory<>("gmail"));
        friendTable.setItems(friendsModel);

        reqIdColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        reqFromColumn.setCellValueFactory(cell -> new SimpleStringProperty(formatUser(cell.getValue().getFrom())));
        reqStatusColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getStatus().name()));
        reqDateColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getDate().format(DATE_FORMATTER)));
        requestTable.setItems(requestsModel);

        var noUserSelection = userTable.getSelectionModel().selectedItemProperty().isNull();
        updateButton.disableProperty().bind(noUserSelection);
        deleteButton.disableProperty().bind(noUserSelection);

        var noFriendSelection = friendTable.getSelectionModel().selectedItemProperty().isNull();
        deleteFriendButton.disableProperty().bind(noFriendSelection);

        var noRequestSelection = requestTable.getSelectionModel().selectedItemProperty().isNull();
        approveButton.disableProperty().bind(noRequestSelection);
        rejectButton.disableProperty().bind(noRequestSelection);

        configureRecipientComboBox();

        userTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                currentUser = newVal;
                friendsPageNumber = 0;
                updateCurrentUserHeader();
                loadFriendsPage();
                loadReceivedRequests();
            }
        });
    }

    /**
     * Injects application services and pagination size, registering this controller as an observer.
     *
     * @param utilizatorService      user service
     * @param prietenieService       friendship service
     * @param cererePrietenieService friend request service
     * @param raportService          reports service
     * @param pageSize               number of rows per page
     */
    public void setServices(UtilizatorService utilizatorService,
                            PrietenieService prietenieService,
                            CererePrietenieService cererePrietenieService,
                            RaportService raportService,
                            int pageSize) {
        this.utilizatorService = utilizatorService;
        this.prietenieService = prietenieService;
        this.cererePrietenieService = cererePrietenieService;
        this.raportService = raportService;
        this.pageSize = pageSize;

        utilizatorService.addObserver(this);
        prietenieService.addObserver(this);
        cererePrietenieService.addObserver(this);

        refreshAll();
    }

    @Override
    public void update(EntityChangeEvent event) {
        refreshAll();
    }

    private void refreshAll() {
        loadAllUsers();
        loadUsersPage();
        syncCurrentUser();
        updateCurrentUserHeader();
        loadFriendsPage();
        loadReceivedRequests();
    }

    private void loadAllUsers() {
        try {
            List<Utilizator> all = new ArrayList<>();
            utilizatorService.findAll().forEach(all::add);
            allUsersModel.setAll(all);
        } catch (RepositoryException | ServiceException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(userTable, "Eroare incarcare utilizatori", e.getMessage());
        }
    }

    private void loadUsersPage() {
        try {
            Page<Utilizator> page = utilizatorService.findAllOnPage(new Pageable(usersPageNumber, pageSize));
            usersTotalPages = Math.max(1, (page.getTotalNumberOfElements() + pageSize - 1) / pageSize);
            if (usersPageNumber >= usersTotalPages) {
                usersPageNumber = usersTotalPages - 1;
                page = utilizatorService.findAllOnPage(new Pageable(usersPageNumber, pageSize));
            }
            List<Utilizator> users = new ArrayList<>();
            page.getElementsOnPage().forEach(users::add);
            usersModel.setAll(users);
        } catch (ValidationException | ServiceException | RepositoryException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(userTable, "Eroare baza de date", e.getMessage());
        }
        usersPageLabel.setText("Pagina " + (usersPageNumber + 1) + " din " + usersTotalPages);
        previousUsersButton.setDisable(usersPageNumber == 0);
        nextUsersButton.setDisable(usersPageNumber >= usersTotalPages - 1);
    }

    private void syncCurrentUser() {
        if (currentUser == null) {
            return;
        }
        Optional<Utilizator> refreshed = utilizatorService.findOne(currentUser.getId());
        if (refreshed.isEmpty()) {
            currentUser = null;
            return;
        }
        currentUser = refreshed.get();
        for (Utilizator u : usersModel) {
            if (u.getId().equals(currentUser.getId())) {
                userTable.getSelectionModel().select(u);
                break;
            }
        }
    }

    private void updateCurrentUserHeader() {
        boolean hasUser = currentUser != null;
        sendRequestButton.setDisable(!hasUser);
        if (!hasUser) {
            currentUserLabel.setText("Utilizator curent: selectati un rand din tabel");
        } else {
            currentUserLabel.setText("Utilizator curent: " + currentUser.getFirstName() + " "
                    + currentUser.getLastName() + " (ID " + currentUser.getId() + ")");
        }
    }

    private void loadFriendsPage() {
        if (currentUser == null) {
            friendsModel.clear();
            friendsPageLabel.setText("Pagina 1 din 1");
            previousFriendsButton.setDisable(true);
            nextFriendsButton.setDisable(true);
            return;
        }
        try {
            Page<Utilizator> page = prietenieService.findFriendsOnPage(
                    currentUser.getId(), new Pageable(friendsPageNumber, pageSize));
            friendsTotalPages = Math.max(1, (page.getTotalNumberOfElements() + pageSize - 1) / pageSize);
            if (friendsPageNumber >= friendsTotalPages) {
                friendsPageNumber = friendsTotalPages - 1;
                page = prietenieService.findFriendsOnPage(
                        currentUser.getId(), new Pageable(friendsPageNumber, pageSize));
            }
            List<Utilizator> friends = new ArrayList<>();
            page.getElementsOnPage().forEach(friends::add);
            friendsModel.setAll(friends);
        } catch (ValidationException | ServiceException | RepositoryException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(friendTable, "Eroare incarcare prieteni", e.getMessage());
        }
        friendsPageLabel.setText("Pagina " + (friendsPageNumber + 1) + " din " + friendsTotalPages);
        previousFriendsButton.setDisable(friendsPageNumber == 0);
        nextFriendsButton.setDisable(friendsPageNumber >= friendsTotalPages - 1);
    }

    private void loadReceivedRequests() {
        if (currentUser == null) {
            requestsModel.clear();
            return;
        }
        try {
            List<CererePrietenie> received = cererePrietenieService.findReceivedRequests(currentUser.getId());
            requestsModel.setAll(received);
        } catch (ServiceException | RepositoryException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(requestTable, "Eroare incarcare cereri", e.getMessage());
        }
    }

    private String formatUser(Long userId) {
        for (Utilizator u : allUsersModel) {
            if (u.getId().equals(userId)) {
                return u.getId() + " - " + u.getFirstName() + " " + u.getLastName();
            }
        }
        return "ID " + userId;
    }

    private void configureRecipientComboBox() {
        recipientComboBox.setItems(allUsersModel);
        recipientComboBox.setCellFactory(listView -> new ListCell<>() {
            @Override
            protected void updateItem(Utilizator item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item.getId() + " - " + item.getFirstName() + " " + item.getLastName()
                            + " (" + item.getGmail() + ")");
                }
            }
        });
        recipientComboBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(Utilizator item) {
                if (item == null) {
                    return "";
                }
                return item.getId() + " - " + item.getFirstName() + " " + item.getLastName();
            }

            @Override
            public Utilizator fromString(String s) {
                return null;
            }
        });
    }

    @FXML
    private void onPreviousUsers() {
        if (usersPageNumber > 0) {
            usersPageNumber--;
            loadUsersPage();
        }
    }

    @FXML
    private void onNextUsers() {
        if (usersPageNumber < usersTotalPages - 1) {
            usersPageNumber++;
            loadUsersPage();
        }
    }

    @FXML
    private void onPreviousFriends() {
        if (friendsPageNumber > 0) {
            friendsPageNumber--;
            loadFriendsPage();
        }
    }

    @FXML
    private void onNextFriends() {
        if (friendsPageNumber < friendsTotalPages - 1) {
            friendsPageNumber++;
            loadFriendsPage();
        }
    }

    @FXML
    private void onAdd() {
        openForm(null, "Adauga utilizator");
    }

    @FXML
    private void onUpdate() {
        Utilizator selected = userTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            openForm(selected, "Modifica utilizator");
        }
    }

    @FXML
    private void onDelete() {
        Utilizator selected = userTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        boolean confirmed = MessageAlert.showConfirmation(
                userTable,
                "Stergere utilizator",
                "Stergeti utilizatorul \"" + selected.getFirstName() + " " + selected.getLastName()
                        + "\" (ID " + selected.getId() + ")?"
        );
        if (!confirmed) {
            return;
        }
        try {
            utilizatorService.delete(selected.getId());
            MessageAlert.showInfoMessage(userTable, "Utilizator sters",
                    selected.getFirstName() + " " + selected.getLastName() + " a fost sters.");
        } catch (ValidationException | ServiceException | RepositoryException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(userTable, "Stergere esuata", e.getMessage());
        }
    }

    @FXML
    private void onDeleteFriend() {
        Utilizator selectedFriend = friendTable.getSelectionModel().getSelectedItem();
        if (currentUser == null || selectedFriend == null) {
            return;
        }
        boolean confirmed = MessageAlert.showConfirmation(
                friendTable,
                "Stergere prietenie",
                "Stergeti prietenia dintre " + currentUser.getFirstName() + " si " + selectedFriend.getFirstName() + "?"
        );
        if (!confirmed) {
            return;
        }
        try {
            prietenieService.delete(currentUser.getId(), selectedFriend.getId());
        } catch (ValidationException | ServiceException | RepositoryException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(friendTable, "Stergere esuata", e.getMessage());
        }
    }

    @FXML
    private void onSendRequest() {
        if (currentUser == null) {
            MessageAlert.showErrorMessage(userTable, "Utilizator neselectat",
                    "Selectati mai intai utilizatorul curent din tabel!");
            return;
        }
        Utilizator recipient = recipientComboBox.getSelectionModel().getSelectedItem();
        if (recipient == null) {
            MessageAlert.showErrorMessage(recipientComboBox, "Destinatar lipsa",
                    "Alegeti destinatarul cererii din lista!");
            return;
        }
        try {
            cererePrietenieService.sendRequest(currentUser.getId(), recipient.getId());
            MessageAlert.showInfoMessage(
                    recipientComboBox,
                    "Cerere trimisa",
                    "Cerere de prietenie trimisa catre " + recipient.getFirstName() + " "
                            + recipient.getLastName() + " (status: PENDING)."
            );
        } catch (ValidationException | ServiceException | RepositoryException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(recipientComboBox, "Cerere refuzata", e.getMessage());
        }
    }

    @FXML
    private void onApproveRequest() {
        respondToSelectedRequest(StatusCerere.APPROVED);
    }

    @FXML
    private void onRejectRequest() {
        respondToSelectedRequest(StatusCerere.REJECTED);
    }

    private void respondToSelectedRequest(StatusCerere newStatus) {
        CererePrietenie selectedRequest = requestTable.getSelectionModel().getSelectedItem();
        if (currentUser == null || selectedRequest == null) {
            return;
        }
        try {
            cererePrietenieService.respondToRequest(selectedRequest.getId(), currentUser.getId(), newStatus);
            String msg;
            if (newStatus == StatusCerere.APPROVED) {
                msg = "Cererea a fost aprobata si prietenia a fost salvata!";
            } else {
                msg = "Cererea a fost respinsa (REJECTED).";
            }
            MessageAlert.showInfoMessage(requestTable, "Raspuns inregistrat", msg);
        } catch (ValidationException | ServiceException | RepositoryException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(requestTable, "Actiune refuzata", e.getMessage());
        }
    }

    /**
     * Opens the modal Reports window for the currently selected user.
     */
    @FXML
    private void onOpenReports() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/rapoarte-view.fxml"));
            Stage dialog = new Stage();
            dialog.setScene(new Scene(loader.load()));
            RapoarteController controller = loader.getController();
            controller.setService(raportService, currentUser);
            Stage owner = (Stage) userTable.getScene().getWindow();
            dialog.initOwner(owner);
            dialog.initModality(Modality.WINDOW_MODAL);
            dialog.setTitle("Rapoarte");
            dialog.showAndWait();
        } catch (IOException e) {
            MessageAlert.showErrorMessage(userTable, "Eroare fereastra",
                    "Nu s-a putut deschide fereastra de rapoarte: " + e.getMessage());
        }
    }

    private void openForm(Utilizator utilizator, String title) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/edit-utilizator-view.fxml"));
            Stage dialog = new Stage();
            dialog.setScene(new Scene(loader.load()));
            EditUtilizatorController controller = loader.getController();
            controller.setService(utilizatorService, utilizator);
            Stage owner = (Stage) userTable.getScene().getWindow();
            dialog.initOwner(owner);
            dialog.initModality(Modality.WINDOW_MODAL);
            dialog.setTitle(title);
            dialog.setResizable(false);
            dialog.showAndWait();
        } catch (IOException e) {
            MessageAlert.showErrorMessage(userTable, "Eroare fereastra",
                    "Nu s-a putut deschide formularul: " + e.getMessage());
        }
    }
}