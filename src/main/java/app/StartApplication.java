package app;

import controller.MainController;
import controller.MessageAlert;
import domain.CererePrietenie;
import domain.Prietenie;
import domain.Tuple;
import domain.Utilizator;
import domain.validation.CererePrietenieValidator;
import domain.validation.PrietenieValidator;
import domain.validation.UtilizatorValidator;
import domain.validation.ValidationException;
import domain.validation.Validator;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import repository.Repository;
import repository.RepositoryException;
import repository.RepositoryFactory;
import service.CererePrietenieService;
import service.PrietenieService;
import service.UtilizatorService;

import java.io.IOException;

/**
 * JavaFX application entry point creating repositories and services via {@link RepositoryFactory}
 * and injecting them into the main FXML controller.
 */
public class StartApplication extends Application {

    /**
     * Launches the JavaFX application.
     *
     * @param args command-line arguments
     */
    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        try {
            Validator<Utilizator> customRule = u -> {
                if (u.getFirstName().length() < 2) {
                    throw new ValidationException("Prenumele trebuie sa aiba cel putin 2 caractere!");
                }
            };

            Validator<Utilizator> userValidator = new UtilizatorValidator().andThen(customRule);
            Validator<Prietenie> friendshipValidator = new PrietenieValidator();
            Validator<CererePrietenie> requestValidator = new CererePrietenieValidator();

            RepositoryFactory factory = new RepositoryFactory();
            Repository<Long, Utilizator> userRepo = factory.createUtilizatorRepository(userValidator);
            Repository<Tuple<Long, Long>, Prietenie> friendshipRepo = factory.createPrietenieRepository(friendshipValidator);
            Repository<Long, CererePrietenie> requestRepo = factory.createCererePrietenieRepository(requestValidator);
            int pageSize = factory.getPageSize();

            UtilizatorService utilizatorService = new UtilizatorService(userRepo, friendshipRepo);
            PrietenieService prietenieService = new PrietenieService(friendshipRepo, userRepo);
            CererePrietenieService cererePrietenieService = new CererePrietenieService(requestRepo, userRepo, prietenieService);

            FXMLLoader loader = new FXMLLoader(StartApplication.class.getResource("/views/main-view.fxml"));
            stage.setScene(new Scene(loader.load()));
            MainController controller = loader.getController();
            controller.setServices(utilizatorService, prietenieService, cererePrietenieService, pageSize);
            stage.setTitle("Retea de Socializare");
            stage.show();
        } catch (IOException | IllegalArgumentException | RepositoryException e) {
            MessageAlert.showErrorMessage(null, "Eroare la pornire", e.getMessage());
        }
    }
}