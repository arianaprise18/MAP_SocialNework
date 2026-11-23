package ui;

import domain.Utilizator;
import domain.validation.ValidationException;
import repository.RepositoryException;
import service.ComunitatiService;
import service.PrietenieService;
import service.ServiceException;
import service.UtilizatorService;
import util.paging.Page;
import util.paging.Pageable;

import java.util.List;
import java.util.Scanner;

/**
 * Interactive console user interface for the social network application.
 * Supports paginated display of users and a user's friends.
 */
public class ConsoleUI {
    private final UtilizatorService utilizatorService;
    private final PrietenieService prietenieService;
    private final ComunitatiService comunitatiService;
    private final int pageSize;
    private final Scanner scanner = new Scanner(System.in);

    /**
     * Constructs the console UI with required services and configured page size.
     *
     * @param utilizatorService service managing users
     * @param prietenieService  service managing friendships
     * @param comunitatiService service computing network communities
     * @param pageSize          configured number of elements per page
     */
    public ConsoleUI(UtilizatorService utilizatorService,
                     PrietenieService prietenieService,
                     ComunitatiService comunitatiService,
                     int pageSize) {
        this.utilizatorService = utilizatorService;
        this.prietenieService = prietenieService;
        this.comunitatiService = comunitatiService;
        this.pageSize = pageSize;
    }

    /**
     * Starts the main interactive console loop.
     */
    public void start() {
        while (true) {
            printMenu();
            System.out.print("Alegeti optiunea: ");
            String opt = scanner.nextLine().trim();

            try {
                if ("1".equals(opt)) uiAddUtilizator();
                else if ("2".equals(opt)) uiRemoveUtilizator();
                else if ("3".equals(opt)) uiAddPrietenie();
                else if ("4".equals(opt)) uiRemovePrietenie();
                else if ("5".equals(opt)) uiShowUtilizatori();
                else if ("6".equals(opt)) uiShowPrietenii();
                else if ("7".equals(opt)) uiNrComunitati();
                else if ("8".equals(opt)) uiCeaMaiSociabilaComunitate();
                else if ("9".equals(opt)) uiShowPrieteniUtilizatorPaginat();
                else if ("0".equals(opt)) {
                    System.out.println("Final");
                    return;
                } else {
                    System.out.println("Optiune invalida! Incercati din nou.");
                }
            } catch (NumberFormatException e) {
                System.out.println("Eroare: ID-ul introdus trebuie sa fie un numar intreg valid!");
            } catch (ValidationException | ServiceException | RepositoryException | IllegalArgumentException e) {
                System.out.println("Eroare: " + e.getMessage());
            }
        }
    }

    private void printMenu() {
        System.out.println("\nMENIU");
        System.out.println("1. Adauga utilizator");
        System.out.println("2. Sterge utilizator");
        System.out.println("3. Adauga prieten");
        System.out.println("4. Sterge prieten");
        System.out.println("5. Afiseaza utilizatori (paginat)");
        System.out.println("6. Afiseaza prietenii");
        System.out.println("7. Numar de comunitati");
        System.out.println("8. Cea mai sociabila comunitate");
        System.out.println("9. Afiseaza prietenii unui utilizator (paginat)");
        System.out.println("0. Iesire");
    }

    private void uiAddUtilizator() {
        System.out.print("Introduceti adresa de Gmail: ");
        String gmail = scanner.nextLine().trim();
        System.out.print("Introduceti prenumele: ");
        String firstName = scanner.nextLine().trim();
        System.out.print("Introduceti numele: ");
        String lastName = scanner.nextLine().trim();

        Utilizator saved = utilizatorService.save(gmail, firstName, lastName);
        System.out.println("Utilizator salvat cu succes! ID generat de baza de date: " + saved.getId());
    }

    private void uiRemoveUtilizator() {
        System.out.print("Introduceti ID-ul utilizatorului de sters: ");
        Long id = Long.parseLong(scanner.nextLine().trim());
        Utilizator deleted = utilizatorService.delete(id);
        System.out.println("Utilizatorul a fost sters: " + deleted);
    }

    private void uiAddPrietenie() {
        System.out.print("Introduceti ID-ul primului utilizator: ");
        Long id1 = Long.parseLong(scanner.nextLine().trim());
        System.out.print("Introduceti ID-ul celui de-al doilea utilizator: ");
        Long id2 = Long.parseLong(scanner.nextLine().trim());

        prietenieService.save(id1, id2);
        System.out.println("Prietenie adaugata cu succes!");
    }

    private void uiRemovePrietenie() {
        System.out.print("Introduceti ID-ul primului utilizator: ");
        Long id1 = Long.parseLong(scanner.nextLine().trim());
        System.out.print("Introduceti ID-ul celui de-al doilea utilizator: ");
        Long id2 = Long.parseLong(scanner.nextLine().trim());

        prietenieService.delete(id1, id2);
        System.out.println("Prietenie stearsa cu succes!");
    }

    /**
     * Displays users page by page with forward/backward navigation.
     */
    private void uiShowUtilizatori() {
        int pageNumber = 0;
        while (true) {
            Page<Utilizator> page = utilizatorService.findAllOnPage(new Pageable(pageNumber, pageSize));
            int totalElements = page.getTotalNumberOfElements();
            int totalPages = Math.max(1, (totalElements + pageSize - 1) / pageSize);

            if (pageNumber >= totalPages) {
                pageNumber = totalPages - 1;
                page = utilizatorService.findAllOnPage(new Pageable(pageNumber, pageSize));
            }

            System.out.println("\nPagina " + (pageNumber + 1) + " din " + totalPages
                    + " (total utilizatori: " + totalElements + "):");
            boolean hasElements = false;
            for (Utilizator u : page.getElementsOnPage()) {
                System.out.println("  " + u);
                hasElements = true;
            }
            if (!hasElements) {
                System.out.println("  Nu exista utilizatori inregistrati.");
            }

            System.out.print("Navigare: [n] inainte, [p] inapoi, [q] inapoi la meniu: ");
            String cmd = scanner.nextLine().trim().toLowerCase();
            switch (cmd) {
                case "n" -> {
                    if (pageNumber < totalPages - 1) {
                        pageNumber++;
                    } else {
                        System.out.println("Sunteti deja pe ultima pagina!");
                    }
                }
                case "p" -> {
                    if (pageNumber > 0) {
                        pageNumber--;
                    } else {
                        System.out.println("Sunteti deja pe prima pagina!");
                    }
                }
                case "q" -> {
                    return;
                }
                default -> System.out.println("Comanda invalida! Folositi 'n', 'p' sau 'q'.");
            }
        }
    }

    private void uiShowPrietenii() {
        System.out.println("Lista prieteniilor:");
        prietenieService.findAll().forEach(System.out::println);
    }

    /**
     * Displays the friends of a given user page by page with forward/backward navigation.
     */
    private void uiShowPrieteniUtilizatorPaginat() {
        System.out.print("Introduceti ID-ul utilizatorului: ");
        Long userId = Long.parseLong(scanner.nextLine().trim());

        int pageNumber = 0;
        while (true) {
            Page<Utilizator> page = prietenieService.findFriendsOnPage(userId, new Pageable(pageNumber, pageSize));
            int totalElements = page.getTotalNumberOfElements();
            int totalPages = Math.max(1, (totalElements + pageSize - 1) / pageSize);

            if (pageNumber >= totalPages) {
                pageNumber = totalPages - 1;
                page = prietenieService.findFriendsOnPage(userId, new Pageable(pageNumber, pageSize));
            }

            System.out.println("\nPrietenii utilizatorului " + userId + " - Pagina " + (pageNumber + 1) + " din " + totalPages
                    + " (total prieteni: " + totalElements + "):");
            boolean hasElements = false;
            for (Utilizator friend : page.getElementsOnPage()) {
                System.out.println("  " + friend);
                hasElements = true;
            }
            if (!hasElements) {
                System.out.println("  Acest utilizator nu are prieteni.");
            }

            System.out.print("Navigare: [n] inainte, [p] inapoi, [q] inapoi la meniu: ");
            String cmd = scanner.nextLine().trim().toLowerCase();
            switch (cmd) {
                case "n" -> {
                    if (pageNumber < totalPages - 1) {
                        pageNumber++;
                    } else {
                        System.out.println("Sunteti deja pe ultima pagina!");
                    }
                }
                case "p" -> {
                    if (pageNumber > 0) {
                        pageNumber--;
                    } else {
                        System.out.println("Sunteti deja pe prima pagina!");
                    }
                }
                case "q" -> {
                    return;
                }
                default -> System.out.println("Comanda invalida! Folositi 'n', 'p' sau 'q'.");
            }
        }
    }

    private void uiNrComunitati() {
        System.out.println("Numarul de comunitati din retea: " + comunitatiService.getNrComunitati());
    }

    private void uiCeaMaiSociabilaComunitate() {
        List<Utilizator> membrii = comunitatiService.getCeaMaiSociabilaComunitate();
        if (membrii.isEmpty()) {
            System.out.println("Nu exista nicio comunitate in retea!");
            return;
        }
        System.out.println("Cea mai sociabila comunitate (membri):");
        membrii.forEach(System.out::println);
    }
}