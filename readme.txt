Laborator 6 - Paginare in PostgreSQL (Retea de socializare)



In cadrul acestui laborator am adaugat functionalitatea de paginare la nivel de baza de date (pentru modul repository.type=DATABASE) atat pentru lista utilizatorilor, cat si pentru lista prietenilor unui utilizator.



1. Pachetul util.paging si interfata PagingRepository

Am creat pachetul util.paging cu clasele Pageable (care retine pageNumber numerotat de la 0 si pageSize, validand pageNumber >= 0 si pageSize > 0 prin IllegalArgumentException) si Page<E> (care incapsuleaza elementele paginii curente si numarul total de elemente). In pachetul repository am adaugat interfata PagingRepository<ID, E>, care extinde Repository<ID, E> cu metoda findAllOnPage(Pageable pageable).



2. Paginarea in SQL (JDBC)

In UtilizatorDbRepository am implementat PagingRepository<Long, Utilizator>, executand pe aceeasi conexiune JDBC interogarile SELECT COUNT(*) si SELECT ... ORDER BY id LIMIT ? OFFSET ?.

In PrietenieDbRepository am adaugat metoda findFriendsOnPage(Long userId, Pageable pageable), care determina totalul prietenilor si extrage pagina ceruta printr-un singur SELECT cu JOIN users (folosind CASE WHEN f.id1 = ? THEN f.id2 ELSE f.id1 END), filtrat cu WHERE f.id1 = ? OR f.id2 = ? si paginat in SQL prin ORDER BY u.id LIMIT ? OFFSET ?.



3. Configurare, Service si Interfata Consola

Dimensiunea paginii este configurata prin proprietatea page.size din config.properties si citita prin metoda getPageSize() din RepositoryFactory. Stratul de servicii (UtilizatorService si PrietenieService) valideaza parametrii si deleaga cererile catre repository-urile JDBC fara a contine cod SQL, iar ConsoleUI afiseaza rezultatele pe pagini in formatul Pagina x din y, cu navigare inainte (n), inapoi (p) si revenire la meniu (q).