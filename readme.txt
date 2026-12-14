
RETEA DE SOCIALIZARE - LABORATORUL 8 (Rapoarte cu Stream-uri, GUI TabPane, Mockito)

1. DESCRIERE GENERALA

---------------------

Laboratorul 8 se integreaza direct peste proiectul din Laboratorul 7 (JavaFX GUI,

MVC + Observer, PostgreSQL, paginare, cereri de prietenie), fara a adauga tabele

noi in baza de date. Aplicatia adauga un modul complet de rapoarte calculate la

cerere cu Java Streams, o fereastra grafica dedicata (TabPane + grafice JavaFX)

si teste unitare JUnit 5 cu Mockito pentru CererePrietenieService.


2. RECORD-URI DTO (src/main/java/dto/report/)

Rezultatele rapoartelor sunt transmise catre GUI prin record-uri (nu prin Map-uri):

- HistoryEntry(LocalDateTime date, String type, String partner, String details) - R1

- UserStat(Utilizator user, long nrPrieteni)                                    - R2

- FriendSuggestion(Utilizator user, long prieteniComuni)                        - R3

- StatusCount(StatusCerere status, long count)                                  - R4 (PieChart)

- MonthCount(YearMonth month, long friendships)                                 - R4 (BarChart)





3. RAPORTSERVICE & JAVA STREAMS (src/main/java/service/RaportService.java)


- Service separat, instantiat in app.StartApplication alaturi de celelalte service-uri

  si injectat in MainController.

- Toate rapoartele sunt calculate exclusiv cu Java Streams si collect (fara bucle si

  fara forEach care adauga in liste exterioare).

- Pentru R2 si R3, prieteniile sunt incarcate o singura data si grupate intr-un

  Map<Long, Set<Long>> (utilizator -> prieteni) prin buildAdjacencyMap().



Rapoarte implementate:

- R1 (historyBetween): prieteniile create si cererile trimise/primite de utilizatorul

  curent intr-o perioada (inclusiv), concatenate cu Stream.concat si sortate cronologic.

- R2 (topUsersByFriends): top N utilizatori ordonati descrescator dupa numarul de

  prieteni; la egalitate, ordonati alfabetic dupa nume si prenume.

- R3 (friendSuggestions): prietenii prietenilor care nu sunt deja prieteni cu

  utilizatorul curent (excluzand utilizatorul insusi), ordonati descrescator dupa

  numarul de prieteni comuni (calculat cu flatMap + groupingBy + counting).

- R4 (requestsByStatus & friendshipsPerMonth): numarul de cereri pe fiecare status

  si numarul de prietenii noi pe luni, grupate in TreeMap (chei ordonate cronologic

  pe YearMonth).



4. INTERFATA GRAFICA PENTRU RAPOARTE (GUI)


- Butonul "Rapoarte" din main-view.fxml (MainController.onOpenReports) deschide

  fereastra modala rapoarte-view.fxml (RapoarteController) pentru utilizatorul curent.

- Fereastra foloseste un TabPane cu 4 tab-uri (R1: Istoric, R2: Top N, R3: Sugestii,

  R4: Statistici), cu calcul la cerere la apasarea butonului "Genereaza":

  * R1: DatePicker ("De la", "Pana la") + TableView

  * R2: Spinner pentru N + TableView

  * R3: TableView cu prietenii sugerati si numarul de prieteni comuni

  * R4: PieChart (cereri pe status) + BarChart (prietenii noi pe luni)

- Validari si erori tratate cu MessageAlert (fara exceptii neprinise):

  * perioada invalida (De la > Pana la) sau data lipsa

  * utilizator neselectat (pentru R1 si R3)

  * raport gol (ex. perioada fara activitate sau utilizator fara prieteni)

- Stilurile pentru TabPane, DatePicker, Spinner si grafice sunt adaugate in style.css.





5. TESTE UNITARE JUNIT 5 + MOCKITO (src/test/java/service/CererePrietenieServiceTest.java)


- Dependente configurate in build.gradle.kts: junit-jupiter si mockito-core.

- Repository-urile sunt inlocuite cu mock-uri Mockito (@Mock, when, verify, never());

  baza de date nu este accesata in teste.

- 6 teste implementate:

  1. sendRequestToSelfThrowsException (assertThrows + verify never save)

  2. sendDuplicatePendingRequestThrowsException (assertThrows + verify never save)

  3. sendDuplicatePendingRequestReverseDirectionThrowsException (assertThrows)

  4. approveRequestSetsStatusApprovedAndSavesFriendship (APPROVED + verify save prietenie)

  5. rejectRequestSetsStatusRejectedAndDoesNotSaveFriendship (REJECTED + verify never save prietenie)

  6. respondByNonRecipientThrowsException (assertThrows + verify never save/update)

