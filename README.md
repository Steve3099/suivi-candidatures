# Suivi de candidatures

Application web pour suivre ses candidatures : où j'ai postulé, où j'en suis et qui je dois relancer.

![Tableau des candidatures](docs/tableau.png)

![Liste avec la frise des dates](docs/liste.png)

## Fonctionnalités

- Création de compte et connexion ; chaque utilisateur ne voit que ses candidatures.
- Ajout, modification et suppression d'une candidature.
- Origine de l'offre : LinkedIn, Indeed, Welcome to the Jungle, Apec, etc.
- Tableau avec une colonne par statut : on déplace une carte pour changer son statut.
- Suivi du statut : à envoyer, envoyée, entretien, offre reçue, refusée.
- Vue en liste, avec filtre par statut.
- Recherche par entreprise, poste, ville ou origine, sans tenir compte des accents ni de l'ordre des mots.
- Liste des relances à faire.
- Historique de chaque candidature : ajout, changements de statut, de dates et des autres champs.
- Import de changements repérés dans des e-mails : aperçu, choix des lignes, puis confirmation.
- Export Excel des candidatures envoyées entre deux dates.
- Dans la liste, frise commune à toutes les candidatures : date d'envoi, temps d'attente et relance, par rapport à aujourd'hui.

## Technologies

| Partie | Outils |
| --- | --- |
| API | Java 21, Spring Boot 4, Spring Security (JWT), Spring Data JPA, Apache POI |
| Interface | Angular 22, Angular CDK (glisser-déposer), TypeScript, RxJS |
| Base de données | PostgreSQL, Flyway |
| Tests | JUnit, MockMvc, Vitest |
| Outils | Docker Compose, GitHub Actions |

Projet développé avec l'assistance de Claude Code.

## Lancer l'application avec Docker

Il faut Docker Desktop.

1. Copiez `.env.example` sous le nom `.env`.
2. Dans `.env`, donnez à `JWT_SECRET` une valeur aléatoire d'au moins 32 caractères.
3. Lancez :

```
docker compose --profile app up --build
```

L'application est sur http://localhost:4200.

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
| GET | `/api/applications/summary` | Totaux par statut et relances à faire |
| GET | `/api/applications/{id}/history` | Lire l'historique |
| POST | `/api/email-import/preview` | Voir ce qu'un fichier de changements modifierait |
| POST | `/api/email-import` | Appliquer les changements confirmés |
| GET | `/api/applications/export?from=&to=` | Télécharger un fichier Excel |
| GET, PUT, DELETE | `/api/applications/{id}` | Lire, modifier, supprimer |
| POST | `/api/applications` | Ajouter |

Sauf pour `/api/auth`, chaque appel demande l'en-tête `Authorization: Bearer <jeton>`.

## Importer des changements

La page « E-mails » lit un fichier JSON. L'application n'accède jamais à la boîte mail.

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
