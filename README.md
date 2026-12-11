# Assistant Telegram : Relevés de compteurs

Assistant RAG (Retrieval-Augmented Generation) qui répond en français, sur Telegram, à des questions sur des relevés de compteurs électriques : consommations, historiques, anomalies et commentaires de techniciens. Le jeu de données cible comprend **100 000 relevés fictifs**. Les embeddings et le modèle de langage tournent **en local** ; seuls les échanges de messagerie transitent par Telegram.


## Sommaire

- [Technologies](#technologies)
- [Démarrage rapide](#démarrage-rapide)
- [Configuration](#configuration)
- [Utilisation](#utilisation)
- [Architecture](#architecture)
- [Gestion des échecs et reprise de l'indexation](#gestion-des-échecs-et-reprise-de-lindexation)
- [Structure du projet](#structure-du-projet)
- [Tests et livrables](#tests-et-livrables)
- [Sécurité](#sécurité)
- [Limites connues](#limites-connues)


## Technologies

Java 21 · Spring Boot 4.2 · Spring AI 2.1 · Maven · PostgreSQL 17 / pgvector · Ollama (`bge-m3`, `mistral:7b`) · TelegramBots · JUnit 5 / Mockito / AssertJ · JaCoCo.

## Démarrage rapide

**Prérequis** (Windows, PowerShell) : Java 21+, Maven, Docker Compose, Ollama démarré sur le port 11434, 16 Go de RAM et de l'espace disque. Placer le fichier de données dans `data/releves_compteurs_edf.csv`.

**Avant de commencer**, créer un bot avec BotFather, lui envoyer un message, puis récupérer votre `chat.id` (via `getUpdates`). Définir ensuite les deux variables d'environnement dans le terminal (voir [Configuration](#configuration)).

Depuis la racine du dépôt, cinq commandes lancent l'indexation puis le bot :

```powershell
docker compose up -d
ollama pull bge-m3
ollama pull mistral:7b
mvn spring-boot:run "-Dspring-boot.run.arguments=--app.indexation.enabled=true --app.indexation.limit=0 --app.indexation.batch-size=500"
mvn spring-boot:run "-Dspring-boot.run.arguments=--app.telegram.enabled=true --spring.main.keep-alive=true"
```

- La 4ᵉ commande indexe tout le fichier (`limit=0`). Sur un poste sans GPU, elle dure **plusieurs heures** : c'est normal, la progression s'affiche lot par lot.
- Pour un essai rapide, remplacer `--app.indexation.limit=0` par `--app.indexation.limit=2000`.
- L'indexation peut être interrompue et relancée avec la même commande : les relevés déjà présents sont ignorés, sans doublon.
- Lancer le bot (5ᵉ commande) une fois l'indexation terminée, puis envoyer `/start` ou `/aide` au bot.

## Configuration

Fichier : `src/main/resources/application.yml`.

**Variables d'environnement** (à définir une fois par terminal, jamais dans le dépôt) :

```powershell
$env:TELEGRAM_BOT_TOKEN="<jeton fourni par BotFather>"
$env:TELEGRAM_ALLOWED_CHAT_IDS="<chat.id>,<autre chat.id>"
```

| Variable | Rôle | Défaut |
|---|---|---|
| `TELEGRAM_BOT_TOKEN` | Jeton du bot | (vide : le bot refuse de démarrer) |
| `TELEGRAM_ALLOWED_CHAT_IDS` | Identifiants autorisés, séparés par des virgules | (vide) |
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | Connexion PostgreSQL | `jdbc:postgresql://localhost:5433/releves` / `tp` / `tp` |
| `OLLAMA_BASE_URL` | Adresse d'Ollama | `http://localhost:11434` |
| `CSV_PATH` | Fichier de relevés | `./data/releves_compteurs_edf.csv` |

**Paramètres de l'application** :

| Paramètre | Valeur par défaut |
|---|---|
| `app.indexation.enabled` | `false` |
| `app.indexation.batch-size` | 10 |
| `app.indexation.limit` | 20 (`0` = tout le fichier) |
| `app.rag.top-k` | 25 |
| `app.rag.similarity-threshold` | 0.0 |
| `app.telegram.enabled` | `false` |
| `app.telegram.workers` / `queue-capacity` | 4 / 50 |
| Index vectoriel / distance | `NONE` / cosinus |
| Dimensions des vecteurs | 1024 |

L'indexation et le bot sont désactivés par défaut. Le modèle d'embedding doit rester le même pour les documents et pour les questions.

## Utilisation

Commandes : `/start` (présentation) et `/aide` (exemples de questions).

Exemples de questions :

- « Quelle est la consommation du PDL 01016455098396 en mars 2025 ? »
- « Quelles anomalies ont été relevées à Lyon en 2025 ? »
- « Que disent les techniciens sur le PDL … ? »

Une question hors sujet (« Quelle est la capitale de l'Australie ? ») reçoit un refus poli. La réponse cite ses sources (PDL et date du relevé) et peut prendre de quelques secondes à plusieurs minutes selon la machine.

## Architecture

```mermaid
flowchart LR
    CSV[CSV] --> I[Indexation par lots] --> E[BGE-M3] --> DB[(pgvector)]
    T[Telegram] --> R[Service RAG] --> F[Filtres et similarité] --> DB
    R --> E
    DB --> P[Prompt augmenté] --> M[Mistral] --> T
```

- **Indexation** : un document par relevé, avec identifiant déterministe et métadonnées (PDL, année, mois, commune, anomalie). Lots transactionnels, nouvelles tentatives sur erreurs temporaires, reprise sans doublon.
- **RAG** : les filtres sont déduits de chaque question, la recherche est filtrée puis classée par similarité, et le modèle n'est pas appelé si aucun relevé n'est trouvé.
- **Mesures et choix techniques** (modèles, index vectoriel, filtres) : voir la [note d'analyse](livrables/note-analyse.pdf).

## Gestion des échecs et reprise de l'indexation

Stratégie retenue : **transaction par lot, nouvelles tentatives sur erreurs temporaires, arrêt immédiat (fail-fast) en cas d'échec définitif, reprise idempotente.**

| Situation | Comportement |
|---|---|
| Erreur pendant un lot | Le lot est annulé (rollback) ; les lots déjà validés restent en base. |
| Erreur temporaire (connexion perdue, PostgreSQL ou Ollama momentanément indisponible) | Jusqu'à 3 nouvelles tentatives, après 2, 4 puis 8 secondes. |
| Erreur permanente (dimensions d'embedding incompatibles, base mal configurée) | Arrêt immédiat, sans nouvelle tentative. |
| Échec définitif d'un lot | L'indexation s'arrête ; le numéro du lot, le nombre de tentatives et l'exception sont journalisés. Le lot n'est pas compté comme traité. |
| Reprise | Relancer la même commande. Pour chaque lot, les identifiants déjà présents sont ignorés ; seuls les relevés manquants sont envoyés au modèle d'embedding puis insérés. |

**Pourquoi fail-fast ?** Continuer après un lot en échec produirait une base incomplète qui aurait l'air d'une indexation réussie. L'arrêt garantit l'intégrité et la traçabilité, et l'UUID déterministe (dérivé de `id_releve`) rend la reprise sans doublon ni recalcul inutile, tant que le fichier source et le modèle d'embedding ne changent pas.

## Structure du projet

```
src/main/java/com/example/releves/
├── config/        propriétés et configuration Spring
├── releve/        lecture du CSV, validation, transformation en documents
├── indexation/    lots, reprise sans doublon, nouvelles tentatives
├── rag/           filtres, recherche, construction du prompt, génération
└── telegram/      client, gestionnaire de messages, long polling
src/main/resources/ application.yml, modèles de prompt
src/test/java/      tests unitaires (même arborescence)
compose.yaml        PostgreSQL 17 + pgvector
```

## Tests et livrables

```powershell
mvn clean verify
```

Le build échoue si la couverture JaCoCo des lignes passe sous 80 %.

- Rapport de tests : [`livrables/rapport-tests/`](livrables/rapport-tests/) (régénéré dans `target/surefire-reports/`)
- Rapport de couverture : [`livrables/rapport-jacoco/index.html`](livrables/rapport-jacoco/index.html) (régénéré dans `target/site/jacoco/`)
- Tableau de recette : [`livrables/recette.pdf`](livrables/recette.pdf)
- Note d'analyse : [`livrables/note-analyse.pdf`](livrables/note-analyse.pdf)

## Sécurité

- Le jeton du bot n'est jamais versionné : il est lu uniquement depuis `TELEGRAM_BOT_TOKEN`.
- Seuls les `chat.id` listés dans `TELEGRAM_ALLOWED_CHAT_IDS` reçoivent des réponses.
- Aucune donnée de relevé ne quitte la machine : embeddings et génération tournent en local.
- Les identifiants PostgreSQL du `compose.yaml` (`tp` / `tp`) sont réservés à un usage local.

## Limites connues

- Le RAG retrouve des relevés précis ; il ne calcule pas de totaux ni de comptages sur tout le fichier. Le bot refuse ces questions plutôt que d'avancer un chiffre calculé sur quelques relevés.
- Sans GPU, la génération est lente (de quelques secondes à plusieurs minutes) et Ollama traite les requêtes l'une après l'autre.

