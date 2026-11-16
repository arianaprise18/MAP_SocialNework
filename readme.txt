Laborator 5 - Persistenta in baza de date PostgreSQL (JDBC)

1. Justificare ON DELETE CASCADE vs. stergere explicita in service:
Pentru gestionarea stergerii prieteniilor la eliminarea unui utilizator am optat pentru constrangerea ON DELETE CASCADE la nivel de chei straine (fk_user1, fk_user2) in tabela friendships.
Avantaje:
- Integritate referentiala garantata atomic de sistemul de gestiune al bazelor de date (SGBD), eliminand riscul aparitiei inregistrarilor orfane chiar si in cazul unei intreruperi de conexiune intre doua interogari.
- Performanta superioara (o singura operatie DELETE in baza de date in loc de multiple interogari din aplicatie).
Totusi, pentru a pastra compatibilitatea si atunci cand aplicatia ruleaza in modurile MEMORY sau FILE (unde nu exista motor SQL), metoda delete din UtilizatorService curata si prieteniile din repository-ul activ inainte de stergerea utilizatorului.

2. Securitate si configurare:
- Toate interogarile JDBC utilizeaza PreparedStatement cu parametri pozitionali (?), prevenind atacurile de tip SQL Injection.
- Resursele JDBC (Connection, PreparedStatement, ResultSet) sunt gestionate exclusiv prin try-with-resources.
- Fisierul config.properties (ce contine credentialele reale) este exclus din versionare prin .gitignore, fiind furnizat sablonul config.example.properties.