<div align="center">

# 🏥 Smart Healthcare

### Un hôpital connecté où quatre protocoles apprennent à travailler ensemble

*Projet du module **Service Oriented Computing**, 3ᵉ année ING GINF*

![Java](https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3-6DB33F?logo=springboot&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker&logoColor=white)
![SOAP](https://img.shields.io/badge/SOAP-JAX--WS-0B7268)
![REST](https://img.shields.io/badge/REST-OpenAPI-0B7268)
![GraphQL](https://img.shields.io/badge/GraphQL-Spring-E10098?logo=graphql&logoColor=white)
![gRPC](https://img.shields.io/badge/gRPC-Protobuf-244C5A)

</div>

---

> 🎤 **La présentation du projet** (13 slides, environ 13 minutes) :
> [📄 version PDF](presentation/Smart_Healthcare_Presentation.pdf) ·
> [🖥️ version HTML](presentation/index.html), à télécharger puis ouvrir dans un navigateur
> (← → pour naviguer, **N** pour les notes de l'orateur, **F** pour le plein écran)

## 💡 L'idée

Un capteur porté par un patient remarque que son cœur bat à 165 battements par minute.
À partir de là, plusieurs choses doivent se passer, vite et dans le bon ordre :

1. vérifier que le patient est bien couvert par la **CNAM** ;
2. lui réserver un **créneau d'urgence**, avec une ambulance si c'est grave ;
3. émettre une **feuille de soins** qui indique la part de la CNAM et la part du patient ;
4. prévenir le **médecin** sur son tableau de bord.

Dans un vrai hôpital, chacune de ces étapes vit dans un système différent, parfois vieux de vingt ans,
parfois tout neuf. C'est exactement ce que simule ce projet : **7 microservices**, **4 protocoles**,
et un **orchestrateur** qui les fait tous travailler ensemble.

On n'a pas cherché à choisir « le meilleur » protocole, mais à placer chacun là où il a du sens.

## 🧩 Le bon protocole au bon endroit

| Protocole | Pourquoi lui | Ce qu'il fait ici |
|---|---|---|
| **SOAP** | Contrat strict, XML normalisé : le monde des assurances et du legacy certifié | Droits CNAM, feuilles de soins, historique |
| **REST** | Simple, verbes HTTP, facile à consommer | Patients et rendez-vous (CRUD), créneaux d'urgence |
| **GraphQL** | Le client choisit exactement les champs dont il a besoin | Tableau de bord médical consolidé |
| **gRPC** | Binaire, HTTP/2, streaming dans les deux sens | Mesures IoT en continu et alertes en temps réel |

## 🏗️ Architecture

```mermaid
flowchart TB
    web["🖥️ Client web<br/>(navigateur)"]
    gw["🚪 API Gateway<br/>Spring Cloud Gateway · :8888"]
    orch["🧠 Orchestrateur<br/>:8094"]
    soap["📄 Dossier patient<br/>SOAP · :8091"]
    rest["📅 Rendez-vous<br/>REST · :8092"]
    gql["📊 Tableau de bord<br/>GraphQL · :8093"]
    grpc["📡 Télémétrie<br/>gRPC · :9090"]
    iot["⌚ Simulateur IoT<br/>4 capteurs"]

    web --> gw
    gw --> soap & rest & gql & orch
    orch --> soap & rest & gql
    iot -- "client streaming" --> grpc
    grpc -- "alertes (server streaming)" --> orch
```

Le navigateur ne parle qu'à la **Gateway**. C'est le point d'entrée unique, qui sert aussi le client web.
Le navigateur ne sait pas parler gRPC directement (HTTP/2 binaire), donc les mesures et les alertes
passent par l'orchestrateur, qui les expose en REST.

### Les 7 services

| Service | Protocole | Port | Son rôle |
|---|---|---|---|
| `soap-dossier-service` | SOAP (JAX-WS) | 8091 | Droits CNAM, feuilles de soins, historique, comparaison de garanties |
| `rest-rdv-service` | REST + OpenAPI | 8092 | Patients, rendez-vous, créneaux, ordonnances |
| `graphql-dashboard-service` | GraphQL | 8093 | Dossier consolidé, filtres, fiches d'intervention |
| `grpc-telemetry-service` | gRPC | 9090 | Reçoit les mesures, détecte les seuils, diffuse les alertes |
| `iot-sensor-simulator` | gRPC (client) | — | 4 capteurs virtuels (P001 à P004), une mesure toutes les 2 s |
| `orchestrator-service` | REST + clients des 4 | 8094 | Le chef d'orchestre du workflow d'urgence |
| `api-gateway` | Spring Cloud Gateway | 8888 | Point d'entrée unique et client web |

## 🚑 Le workflow d'une alerte, pas à pas

```mermaid
sequenceDiagram
    autonumber
    participant C as ⌚ Capteur
    participant T as 📡 Télémétrie (gRPC)
    participant O as 🧠 Orchestrateur
    participant S as 📄 SOAP
    participant R as 📅 REST
    participant G as 📊 GraphQL

    C->>T: Mesures en continu (FC, SpO2, T°, chute)
    T->>T: Seuil critique dépassé ?
    T-->>O: Alerte (stream)
    O->>S: verifierDroitsCNAM
    S-->>O: Couvert, taux de remboursement
    O->>R: POST /api/rendezvous/urgence
    R-->>O: Créneau (+ ambulance si CRITIQUE)
    O->>S: emettreFeuilleDeSoins
    S-->>O: Part CNAM / part patient
    O->>G: mutation creerIntervention
    G-->>O: Fiche visible par le médecin
```

**Quand une alerte se déclenche-t-elle ?** Fréquence cardiaque au-dessus de 140 ou en dessous de 40,
SpO2 sous 90 %, chute détectée, ou température au-dessus de 39,5 °C. La même alerte n'est pas
renvoyée pour le même patient pendant 60 secondes, pour éviter le spam.

**Et si un service tombe ?** Le workflow s'arrête et passe en statut `ECHEC`. L'étape qui a échoué
s'affiche en rouge avec son message d'erreur, et les étapes déjà faites restent visibles.

## 🚀 Lancer le projet

### Option 1 : avec Docker (recommandé)

Il faut que **Docker Desktop** soit démarré. Ensuite :

```bash
docker compose up --build -d --wait
```

Puis ouvre **http://localhost:8888**. 🎉

Chaque service a un *healthcheck* : l'orchestrateur et la Gateway attendent que les services
dont ils dépendent soient vraiment prêts avant de démarrer. Comme ça, la première alerte ne tombe pas dans le vide.

```bash
docker compose ps                     # l'état des 7 conteneurs
docker compose logs -f orchestrator   # suivre le workflow en direct
docker compose down                   # tout arrêter
```

> Le premier build prend quelques minutes, le temps de télécharger les images Maven et Java.
> Les lancements suivants prennent environ 30 secondes.

### Option 2 : sans Docker (Windows / PowerShell)

Il faut **Java 17** et **Maven**.

```powershell
.\start-local.ps1    # compile et ouvre une fenêtre par service
.\stop-local.ps1     # arrête tout
```

⚠️ Ne lance pas les deux options en même temps, sinon les ports seront déjà occupés.

## 🎬 Petite démo en 3 minutes

1. **Onglet Surveillance** : les constantes des 4 patients défilent en direct, envoyées par gRPC.
2. Choisis **P001 / TACHYCARDIE**, puis clique sur **« Simuler une alerte »** : les 5 étapes passent au vert une par une.
3. Recommence avec **P004** : ses droits CNAM ont expiré, donc il paie 100 % des soins.
4. **Onglet Tableau de bord** : la fiche d'intervention est là, servie par GraphQL.
5. Dans **BloomRPC**, importe `docs/telemetrie.proto`, connecte-toi à `localhost:9090` et envoie :
   ```json
   { "patientId": "P003", "frequenceCardiaque": 165, "spo2": 96, "temperature": 37.0 }
   ```
   Le workflow se lance tout seul, sans aucun clic.

## 👥 Patients de démonstration

| ID | Nom | Couverture CNAM |
|---|---|---|
| P001 | Ahmed Ben Salah | 80 % (filière publique) |
| P002 | Fatma Trabelsi | 100 % (APCI, affection lourde) |
| P003 | Mohamed Gharbi | 50 % (remboursement) |
| P004 | Sarra Jlassi | Droits expirés (0 %) |

## 📚 Les contrats (dossier `docs/`)

Chaque service publie son contrat, et chaque contrat peut se tester avec l'outil qui va avec :

| Fichier | Protocole | Tester en direct |
|---|---|---|
| `DossierPatientService.wsdl` | SOAP | SoapUI, ou http://localhost:8888/ws/dossier?wsdl |
| `openapi-rest-rdv.json` | REST | Swagger UI : http://localhost:8888/swagger-ui.html |
| `dashboard-schema.graphqls` | GraphQL | GraphiQL : http://localhost:8888/graphiql |
| `telemetrie.proto` | gRPC | BloomRPC sur `localhost:9090` |

Toutes les URLs de l'orchestrateur sont aussi accessibles, par exemple
`http://localhost:8888/api/workflows` pour l'historique des workflows en JSON.

## 📁 Organisation du dépôt

```
.
├── api-gateway/                 # Gateway + client web (HTML/CSS/JS)
├── soap-dossier-service/        # SOAP · dossier patient & CNAM
├── rest-rdv-service/            # REST · patients & rendez-vous
├── graphql-dashboard-service/   # GraphQL · tableau de bord
├── grpc-telemetry-service/      # gRPC · télémétrie & alertes
├── iot-sensor-simulator/        # 4 capteurs virtuels
├── orchestrator-service/        # le workflow d'urgence
├── docs/                        # WSDL, OpenAPI, SDL, .proto
├── presentation/                # les slides de la soutenance (HTML + PDF)
├── docker-compose.yml
├── start-local.ps1 / stop-local.ps1
└── TEST_PROJET_STEPS.txt        # le guide de test complet, étape par étape
```

## 🔭 Et après ?

Ce qu'on aimerait ajouter si le projet continuait :

- 🔐 **Sécurité** : authentification JWT sur la Gateway, TLS entre les services
- 💾 **Persistance** : une vraie base de données à la place des données en mémoire
- ☸️ **Résilience** : un déploiement Kubernetes, avec des reprises automatiques si un service tombe

---

<div align="center">

Fait avec ☕ et beaucoup de `docker compose up` par **Aweb Barouni**
Module *Service Oriented Computing*, ING GINF

</div>
