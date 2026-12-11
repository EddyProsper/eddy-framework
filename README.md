# Eddy Santé — gestion des patients

Application monolithique Java 8 sur Eddy Framework, Servlet/JSP et H2. Les couches sont séparées : `controller` (routes et vues), `service` (sécurité), `repository` (SQL), `model` (comptes et profils). Le framework conserve son contrôleur frontal, le routage par annotations et la liaison des formulaires.

## Fonctionnalités du sprint

- Tables `account`, `doctor`, `patient`, `consultation`, `medication` et `prescription`, avec clés UUID.
- Connexion par e-mail et mot de passe haché avec sel et PBKDF2.
- Sessions, déconnexion et accès selon le rôle `MEDECIN` ou `PATIENT`.
- Le médecin voit uniquement ses patients, crée leurs comptes et consulte leurs profils.
- Le patient consulte son profil, demande une consultation et retrouve les réponses et ordonnances de son médecin.
- Le médecin traite les demandes et gère son catalogue de médicaments (ajout, modification, archivage). Chaque ordonnance conserve le nom du médicament au moment de la réponse.
- Chaque dossier patient affiche un QR code qui ouvre directement une fiche en lecture seule avec les informations du patient, les consultations, les réponses et les ordonnances. Ce lien est distinct de l'identifiant du patient.

## Premier démarrage

Prérequis : JDK 8, Maven, Tomcat 9 sur Windows. Configurez `JAVA_HOME` et `CATALINA_HOME` vers leurs dossiers d'installation et ajoutez Maven au `PATH`. Sur l'ordinateur de développement, le script reconnaît aussi les installations dans `C:\Dev`. Lancez `lancer-eddy.bat` depuis le dossier `eddy` : il compile, déploie, attend que l'application réponde, puis ouvre la page de connexion dans le navigateur. Une base neuve reçoit automatiquement les deux comptes de démonstration.

Pour créer le compte médecin sans passer par le formulaire, vous pouvez définir ces variables d'environnement avant de démarrer Tomcat :

```powershell
$env:EDDY_ADMIN_EMAIL = "medecin@example.com"
$env:EDDY_ADMIN_PASSWORD = "choisir-un-mot-de-passe"
$env:EDDY_ADMIN_NAME = "Dr Exemple"
$env:EDDY_ADMIN_SPECIALTY = "Médecine générale"
```

Le mot de passe est obligatoire, sans longueur minimale imposée. Le compte médecin initial n'a pas de mot de passe prédéfini et n'est créé que si la base est vide. Par défaut, la base persistante est `jdbc:h2:~/eddy-patients`; `EDDY_DB_URL` permet de choisir un autre emplacement H2.

La page de connexion affiche deux comptes de démonstration : `demo.medecin@eddy.test` / `medecin123` et `demo.patient@eddy.test` / `patient123`. Ils sont ajoutés sans modifier les comptes déjà présents. Les mots de passe des comptes existants sont hachés et ne peuvent pas être lus dans la base.

Pour la démonstration : connectez-vous comme médecin, ouvrez **Patients → Patient Démo** et montrez le QR code. Le lien encodé ouvre `/dossier/partage?token=...` directement, sans connexion, sur une page en lecture seule. Les pages privées de gestion, d'édition et de réponse médicale demandent toujours une connexion. Toute personne qui possède le QR code ou son lien peut lire cette fiche : ne le partagez qu'avec la personne concernée et n'y mettez pas de vraies données médicales pour la démonstration.

Un dépôt GitHub contient le code, pas un serveur en fonctionnement. Quand le dossier est ouvert sur le PC avec `localhost`, l'application place automatiquement l'adresse réseau du PC dans le QR code et l'affiche sous le lien. Le téléphone doit être sur le même Wi-Fi et pouvoir accéder au port 8080 du PC. Si le réseau isole les appareils ou si le pare-feu bloque Tomcat, le téléphone ne pourra pas ouvrir le lien malgré un QR code valide.

```powershell
cd eddy
mvn install
cd demo-app
mvn package
```

Déployez `demo-app/target/eddy-demo.war` dans Tomcat 9, ou utilisez `lancer-eddy.bat` depuis `eddy`. L'application est accessible à `http://localhost:8080/eddy-demo/`.

## Tests

Après compilation du WAR, `python demo-app/tests/test_e2e.py` lance un Tomcat et une base H2 temporaires, puis teste le premier démarrage, les mots de passe courts, les profils, les QR codes, les consultations, les ordonnances, les erreurs de formulaire et les droits d'accès. `node demo-app/tests/check_layout.mjs` vérifie avec Chrome que la page locale tient dans une largeur mobile de 390 px.

## Notes de sécurité

Cette application sert de base au sprint. Avant un usage avec de vraies données de santé, configurez HTTPS, des sauvegardes, un stockage chiffré, la gestion des secrets, une journalisation d'audit et une politique de conservation adaptée.
