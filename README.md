# RDV Pro (Slotly)

Application de prise de rendez-vous en ligne pour les professionnels (salons, cabinets, coachs...).
Un professionnel configure son établissement, ses services et ses horaires ; ses clients réservent un créneau en ligne.

Projet d'apprentissage construit étape par étape, de Java / Angular jusqu'au cloud
(voir [le plan de build](docs/Plan_build_apprentissage_RDV_Pro.pdf)).

## Structure du dépôt (monorepo)

| Dossier     | Contenu                                                        |
|-------------|----------------------------------------------------------------|
| `backend/`  | API REST Spring Boot (Java 21, Maven), PostgreSQL + Flyway     |
| `frontend/` | Application web Angular, à générer en phase 1                  |
| `infra/`    | Docker Compose, puis Kubernetes et Terraform (phases 3, 7, 8)  |
| `docs/`     | Cahier des charges, document de conception, ADR, maquettes     |

## Prérequis

- JDK 21 (via SDKMAN), Maven (ou le wrapper `./mvnw` fourni)
- Node.js 22 LTS et Angular CLI
- Docker
- Git

## Démarrer en local

### Backend

```bash
cd backend
./mvnw spring-boot:run   # démarre PostgreSQL 16 (compose.yaml) puis l'API ; Flyway crée le schéma
./mvnw verify            # tests d'intégration sur un vrai PostgreSQL (Testcontainers, Docker requis)
```

Tu peux lancer l'appli depuis `backend/` ou depuis la racine (IntelliJ) : le `compose.yaml` de la racine inclut celui de `backend/`.

Documentation interactive de l'API (Swagger UI) : <http://localhost:8080/swagger-ui.html>.
Clique sur « Authorize » et saisis le compte provisoire défini dans `application.yaml`.

Le frontend sera ajouté plus tard dans la phase 1.

## Stratégie de branches (Git flow simplifié)

- `main` : code stable, uniquement ce qui est « livrable ». On n'y pousse jamais directement.
- `develop` : branche d'intégration, base de tout nouveau travail.
- `feature/<sujet>` : une fonctionnalité = une branche créée depuis `develop`, fusionnée par pull request.
- `fix/<sujet>` : correction de bug, même principe.
- Quand `develop` est stable, on la fusionne dans `main` par pull request (une « release »).

Les messages de commit suivent [Conventional Commits](https://www.conventionalcommits.org/fr/) :
`feat: ...`, `fix: ...`, `docs: ...`, `chore: ...`, `test: ...`, `refactor: ...`.

## Journal d'apprentissage

- **Phase 0** : création du monorepo (structure, docs, README) et stratégie de branches.
