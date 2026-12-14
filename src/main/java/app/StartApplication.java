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
import service.RaportService;
import service.ServiceException;
import service.UtilizatorService;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * JavaFX entry point that wires validators, repositories, services (including {@link RaportService}),
 * and launches the main social network window.
 */
public class StartApplication extends Application {

    /**
     * Application entry point delegating startup to the JavaFX runtime.
     *
     * @param args command-line arguments
     */
    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        try {
            Properties props = loadProperties();
            int pageSize = Integer.parseInt(props.getProperty("page.size", "3"));

            Validator<Utilizator> userValidator = new UtilizatorValidator();
            Validator<Prietenie> friendshipValidator = new PrietenieValidator();
            Validator<CererePrietenie> requestValidator = new CererePrietenieValidator();

            RepositoryFactory factory = new RepositoryFactory();
            Repository<Long, Utilizator> userRepo = factory.createUtilizatorRepository(userValidator);
            Repository<Tuple<Long, Long>, Prietenie> friendshipRepo = factory.createPrietenieRepository(friendshipValidator);
            Repository<Long, CererePrietenie> requestRepo = factory.createCererePrietenieRepository(requestValidator);

            UtilizatorService utilizatorService = new UtilizatorService(userRepo, friendshipRepo);
            PrietenieService prietenieService = new PrietenieService(friendshipRepo, userRepo);
            CererePrietenieService cererePrietenieService = new CererePrietenieService(requestRepo, userRepo, prietenieService);
            RaportService raportService = new RaportService(userRepo, friendshipRepo, requestRepo);

            FXMLLoader loader = new FXMLLoader(StartApplication.class.getResource("/views/main-view.fxml"));
            stage.setScene(new Scene(loader.load()));
            MainController controller = loader.getController();
            controller.setServices(utilizatorService, prietenieService, cererePrietenieService, raportService, pageSize);

            stage.setTitle("Retea de Socializare");
            stage.setMinWidth(900);
            stage.setMinHeight(580);
            stage.show();
        } catch (IOException | RepositoryException | ServiceException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(null, "Eroare pornire aplicatie", e.getMessage());
        }
    }

    private Properties loadProperties() throws IOException {
        Properties props = new Properties();
        try (InputStream in = StartApplication.class.getResourceAsStream("/config.properties")) {
            if (in == null) {
                throw new IOException("Fisierul /config.properties nu a fost gasit in src/main/resources!");
            }
            props.load(in);
        }
        return props;
    }
}