# Suivi de candidatures

Application web pour suivre sa recherche d'emploi : où j'ai postulé, où j'en suis et quelles entreprises je dois relancer.

Elle est faite avec **Java 21, Spring Boot 4, Angular 22 et PostgreSQL**, et se lance avec Docker Compose. Projet personnel, développé avec l'assistance de Claude Code.

![Tableau avec une colonne par statut et une carte par candidature](docs/tableau.png)

*Les captures d'écran montrent des données fictives.*

## Fonctionnalités

- **Tableau** : une colonne par statut (à envoyer, envoyée, entretien, offre reçue, refusée). On déplace une carte pour changer son statut.
- **Relances** : les candidatures sans réponse dont la date de relance est atteinte sont signalées.
- **Recherche** par entreprise, poste, ville ou origine de l'offre. « java nice » trouve les postes Java à Nice ; les accents, les majuscules et l'ordre des mots ne comptent pas.
- **Origine de l'offre** : LinkedIn, Indeed, Welcome to the Jungle, Apec, HelloWork, etc.
- **Export Excel** des candidatures envoyées entre deux dates.
- **Mode nuit** : il suit le réglage du système, puis le choix fait dans le menu.
- **Comptes séparés** : chaque personne ne voit que ses candidatures.

### Mode nuit

![Tableau en mode nuit](docs/nuit.png)

### Liste et frise des dates

Chaque ligne montre la date d'envoi, le temps d'attente et la relance prévue, par rapport à aujourd'hui.

![Liste des candidatures avec une frise des dates](docs/liste.png)

### Historique

La fiche d'une candidature garde la trace de son ajout et de chaque modification.

![Fiche d'une candidature avec son historique](docs/historique.png)

### Mise à jour à partir des e-mails

Un bouton lit la boîte mail et propose les nouvelles candidatures et les refus trouvés dans les messages de LinkedIn, Indeed, HelloWork, Apec, France Travail et des principaux logiciels de recrutement. Rien n'est modifié avant la confirmation, et lire deux fois les mêmes e-mails ne crée pas de doublon. Les messages ambigus, comme une possible invitation à un entretien, sont signalés sans proposer de changement.

La boîte est ouverte en lecture seule (IMAP) : aucun e-mail n'est modifié, envoyé ni marqué comme lu. On peut aussi importer un fichier, au [format décrit plus bas](#importer-des-changements).

![Aperçu des changements avant confirmation](docs/import.png)

## Technologies

| Partie | Outils |
| --- | --- |
| API | Java 21, Spring Boot 4, Spring Security (JWT), Spring Data JPA, Angus Mail (IMAP), jsoup, Apache POI |
| Interface | Angular 22 (signals), Angular CDK (glisser-déposer), TypeScript, RxJS |
| Base de données | PostgreSQL, Flyway |
| Tests | JUnit, MockMvc, GreenMail, Vitest |
| Outils | Docker Compose, nginx, GitHub Actions |

## Organisation du code

```
backend/    API REST
  auth/         comptes, connexion et jetons
  application/  candidatures, recherche, historique et export Excel
  mailbox/      lecture de la boîte mail et reconnaissance des e-mails
  emailimport/  aperçu et application des changements trouvés
  common/       erreurs et outils partagés
frontend/   interface Angular, avec les pages dans src/app
```

Quelques choix techniques :

- L'API ne garde pas de session : chaque appel porte un jeton JWT signé, valable 8 heures. Les mots de passe sont hachés avec BCrypt.
- Le mot de passe de la boîte mail est chiffré (AES-GCM) avec une clé absente de la base. L'API ne le renvoie jamais et ne l'écrit pas dans ses journaux.
- Les e-mails sont reconnus par des règles simples et testées, sans service extérieur : leur contenu reste dans l'application.
- Flyway crée et fait évoluer les tables ; Hibernate vérifie seulement qu'elles correspondent au code.
- Les tests de l'API utilisent une vraie base PostgreSQL. Ils vérifient notamment qu'une personne ne peut pas atteindre les candidatures d'une autre.
- GitHub Actions lance les tests et la compilation à chaque envoi sur `main` et à chaque pull request.

## Lancer l'application avec Docker

Il faut Git et Docker Desktop. Les commandes sont pour PowerShell.

1. Récupérez le projet :

   ```powershell
   git clone https://github.com/Steve3099/suivi-candidatures.git
   cd suivi-candidatures
   Copy-Item .env.example .env
   ```

2. Dans `.env`, donnez à `JWT_SECRET` et à `MAIL_ENCRYPTION_KEY` deux valeurs aléatoires différentes, d'au moins 32 caractères chacune.
3. Lancez l'application :

   ```powershell
   docker compose --profile app up --build
   ```

L'application est sur http://localhost:4200. Créez un compte pour commencer.

## Connecter une boîte Gmail

1. Activez la validation en deux étapes de votre compte Google.
2. Créez un [mot de passe d'application](https://myaccount.google.com/apppasswords). Le mot de passe habituel ne fonctionne pas.
3. Dans l'application, ouvrez « Paramètres », saisissez votre adresse et ce mot de passe, puis enregistrez.
4. Ouvrez « E-mails » et choisissez « Lire mes e-mails ».

Le serveur et le port se changent pour les autres boîtes qui acceptent IMAP avec un mot de passe.

## Développer en local

Il faut Java 21, Node.js 24 et Docker Desktop. Les commandes sont pour PowerShell, chacune dans son terminal.

```powershell
# 1. La base de données, sur le port 5434
docker compose up -d db

# 2. L'API, sur le port 8080
cd backend
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"

# 3. L'interface, sur http://localhost:4200
cd frontend
npm ci
npm start
```

Sous macOS ou Linux, remplacez `.\mvnw.cmd` par `sh mvnw`.

## Lancer les tests

La base de données doit être démarrée. Les tests de l'API utilisent un schéma séparé, nommé `test`.

```powershell
cd backend
.\mvnw.cmd test

cd ..\frontend
npm test -- --watch=false
```

## API

| Méthode | Adresse | Rôle |
| --- | --- | --- |
| POST | `/api/auth/register` | Créer un compte |
| POST | `/api/auth/login` | Se connecter |
| GET | `/api/applications?status=&q=&followUpDue=` | Lister et filtrer |
| POST | `/api/applications` | Ajouter |
| GET, PUT, DELETE | `/api/applications/{id}` | Lire, modifier, supprimer |
| GET | `/api/applications/{id}/history` | Lire l'historique |
| GET | `/api/applications/summary` | Totaux par statut et relances à faire |
| GET | `/api/applications/export?from=&to=` | Télécharger un fichier Excel |
| GET, PUT, DELETE | `/api/mailbox/settings` | Lire, enregistrer, supprimer la connexion à la boîte mail |
| POST | `/api/mailbox/scan?days=` | Lire la boîte et proposer des changements |
| POST | `/api/email-import/preview` | Voir ce qu'un fichier de changements modifierait |
| POST | `/api/email-import` | Appliquer les changements confirmés |

Sauf pour `/api/auth`, chaque appel demande l'en-tête `Authorization: Bearer <jeton>`.

## Importer des changements

La page « E-mails » lit aussi un fichier JSON. Il contient au plus 500 changements.

```json
{
  "origin": "EMAIL",
  "changes": [
    {
      "ref": 1,
      "company": "Entreprise A",
      "position": "Développeur Java",
      "location": "Nice",
      "source": "LINKEDIN",
      "status": "INTERVIEW",
      "appliedOn": "2026-12-16",
      "eventOn": "2026-12-20",
      "notes": "Entretien par téléphone"
    }
  ]
}
```

`location`, `source`, `appliedOn` et `notes` peuvent valoir `null`.

## Limites connues

- Pas de limite au nombre de tentatives de connexion.
- Pas de réinitialisation du mot de passe.
- La liste n'est pas paginée.
- Les règles de lecture des e-mails suivent la forme actuelle des messages : un site qui change ses modèles peut ne plus être reconnu.
- Le serveur de la boîte mail est librement choisi : il faudrait en limiter la liste avant de mettre l'application en ligne pour d'autres personnes.
