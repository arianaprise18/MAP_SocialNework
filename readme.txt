RETEA DE SOCIALIZARE - LABORATORUL 7 (JavaFX GUI, MVC + Observer, Cereri de Prietenie)
1. DESCRIERE GENERALA
Laboratorul 7 extinde aplicatia "Retea de socializare" din Laboratorul 6

(persistenta PostgreSQL prin JDBC si paginare server-side cu LIMIT / OFFSET).

Interfata consola (ConsoleUI) a fost inlocuita cu o interfata grafica JavaFX

construita pe arhitectura MVC + Observer, iar aplicatia include acum sistemul

complet de cereri de prietenie (PENDING, APPROVED, REJECTED).

2. CONFIGURARE JAVAFX SI MODULE

- build.gradle.kts: configurat pluginul "org.openjfx.javafxplugin" (version 0.1.0)

  cu modulele "javafx.controls" si "javafx.fxml", driverul PostgreSQL JDBC si

  configuratia application (mainModule = "socialnetwork", mainClass = "app.StartApplication").

- src/main/java/module-info.java: defineste modulul "socialnetwork", dependentele

  (javafx.controls, javafx.fxml, java.sql, org.postgresql.jdbc) si deschide pachetele

  necesare pentru reflectia JavaFX (app, controller catre javafx.fxml; domain catre

  javafx.base pentru PropertyValueFactory).

- Ferestrele sunt definite declarativ in fisiere FXML (src/main/resources/views/):

  * main-view.fxml            - fereastra principala (utilizatori, prieteni, cereri)

  * edit-utilizator-view.fxml - fereastra modala pentru adaugare / modificare utilizator

  * style.css                 - tema vizuala JavaFX CSS


3. ARHITECTURA (MVC + OBSERVER)

- app.StartApplication: punctul de intrare JavaFX (extends Application). Creeaza

  validatorii, repository-urile (prin RepositoryFactory), citeste page.size din

  config.properties, construieste service-urile si le injecteaza in MainController

  prin metoda setter setServices(...).

- Controllerele (MainController, EditUtilizatorController) apeleaza exclusiv

  stratul Service, fara cod SQL si fara acces direct la Repository.

- Pattern-ul Observer (utils.observer, utils.events):

  * Observable<E extends Event> si Observer<E extends Event>

  * Event, ChangeEventType (ADD, UPDATE, DELETE), EntityChangeEvent

  * UtilizatorService, PrietenieService si CererePrietenieService implementeaza

    Observable<EntityChangeEvent> si notifica observatorii la fiecare modificare.

  * MainController implementeaza Observer<EntityChangeEvent>, se inregistreaza la

    service-uri si reincarca automat ObservableList-urile (utilizatori, prieteni,

    cereri primite, combo-box destinatari) la fiecare eveniment primit.



4. CERERI DE PRIETENIE (DOMAIN, SQL, REPOSITORY, SERVICE)

- Script SQL (sql/friend_requests.sql):

  * Tabela friend_requests (id BIGSERIAL PRIMARY KEY, from_id, to_id, status, date)

  * from_id si to_id sunt chei straine catre users(id) cu ON DELETE CASCADE

  * Constrangeri CHECK pentru status IN ('PENDING', 'APPROVED', 'REJECTED')

    si from_id <> to_id.

- Domain si validare:

  * domain.StatusCerere (enum: PENDING, APPROVED, REJECTED)

  * domain.CererePrietenie (extends Entity<Long>: id, from, to, status, date)

  * domain.validation.CererePrietenieValidator

- Repository:

  * repository.CererePrietenieDbRepository implementeaza Repository<Long, CererePrietenie>

    folosind JDBC (PreparedStatement, generare automata de chei, findReceivedByUser,

    existsPendingBetween).

  * RepositoryFactory contine metoda createCererePrietenieRepository(...).

- Reguli de business in CererePrietenieService:

  * Nu se poate trimite cerere catre sine.

  * Nu se poate trimite cerere catre un utilizator cu care exista deja prietenie.

  * Nu se poate trimite o cerere duplicata daca exista deja o cerere PENDING

    intre cei doi utilizatori (in oricare sens).

  * Doar destinatarul (to) poate raspunde la o cerere, o singura data (cat timp

    statusul este PENDING).

  * La aprobare (APPROVED), prietenia se salveaza automat prin PrietenieService

    si apare in lista de prieteni a ambilor utilizatori.


5. FUNCTIONALITATI GUI SI TRATAREA EXCEPTIILOR

- CRUD Utilizatori:

  * Tabel paginat (TableView) cu navigare "Inapoi" / "Inainte" si afisare "Pagina x din y".

  * Adaugare si modificare intr-o fereastra separata modala (EditUtilizatorController

    primeste utilizatorul selectat sau null la adaugare).

  * Stergere cu dialog de confirmare (YES / NO); tabelul si numarul de pagini se

    actualizeaza automat.

- Utilizator curent, Prieteni si Cereri:

  * Selectarea unui rand din tabelul de utilizatori il stabileste ca utilizator curent.

  * Se afiseaza prietenii utilizatorului curent (paginat, direct din SQL cu JOIN +

    LIMIT/OFFSET) cu posibilitate de stergere a prieteniei.

  * Trimiterea unei invitatii se face selectand destinatarul din ComboBox.

  * Cererile primite de utilizatorul curent apar in tabelul dedicat, cu butoane

    Accepta (APPROVED) si Respinge (REJECTED).

- Tratarea exceptiilor:

  * ValidationException, ServiceException, RepositoryException si IllegalArgumentException

    sunt prinse specific si afisate prin MessageAlert (mesaj clar, fara stack trace,

    fara catch gol si fara catch(Exception e)).

