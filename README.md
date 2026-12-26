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
- **Comptes séparés** : chaque personne ne voit que ses candidatures.

### Liste et frise des dates

Chaque ligne montre la date d'envoi, le temps d'attente et la relance prévue, par rapport à aujourd'hui.

![Liste des candidatures avec une frise des dates](docs/liste.png)

### Historique

La fiche d'une candidature garde la trace de son ajout et de chaque modification.

![Fiche d'une candidature avec son historique](docs/historique.png)

### Mise à jour à partir des e-mails

L'application lit un fichier de changements repérés dans des e-mails et retrouve les candidatures concernées. Elle montre ce qui va changer, et rien n'est modifié avant la confirmation. Le même fichier peut être importé deux fois sans créer de doublon. L'application n'accède jamais à la boîte mail : le fichier est préparé à part, au [format décrit plus bas](#importer-des-changements).

![Aperçu des changements avant confirmation](docs/import.png)

## Technologies

| Partie | Outils |
| --- | --- |
| API | Java 21, Spring Boot 4, Spring Security (JWT), Spring Data JPA, Apache POI |
| Interface | Angular 22 (signals), Angular CDK (glisser-déposer), TypeScript, RxJS |
| Base de données | PostgreSQL, Flyway |
| Tests | JUnit, MockMvc, Vitest |
| Outils | Docker Compose, nginx, GitHub Actions |

## Organisation du code

```
backend/    API REST
  auth/         comptes, connexion et jetons
  application/  candidatures, recherche, historique et export Excel
  emailimport/  import des changements repérés dans les e-mails
  common/       erreurs et outils partagés
frontend/   interface Angular, avec les pages dans src/app
```

Quelques choix techniques :

- L'API ne garde pas de session : chaque appel porte un jeton JWT signé, valable 8 heures. Les mots de passe sont hachés avec BCrypt.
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

2. Dans `.env`, donnez à `JWT_SECRET` une valeur aléatoire d'au moins 32 caractères.
3. Lancez l'application :

   ```powershell
   docker compose --profile app up --build
   ```

L'application est sur http://localhost:4200. Créez un compte pour commencer.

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
| POST | `/api/email-import/preview` | Voir ce qu'un fichier de changements modifierait |
| POST | `/api/email-import` | Appliquer les changements confirmés |

Sauf pour `/api/auth`, chaque appel demande l'en-tête `Authorization: Bearer <jeton>`.

## Importer des changements

La page « E-mails » lit un fichier JSON. Il contient au plus 500 changements.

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
