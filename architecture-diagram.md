# Rule Engine Platform - Architecture Diagram

```mermaid
flowchart TB
    subgraph Clients["Client Layer"]
        WEB["Web UI<br/>(Rule Builder)"]
        API_CLIENT["API Clients"]
        STREAM["Streaming Events<br/>(Kafka Producer)"]
    end

    subgraph Gateway["API Gateway Layer"]
        GW["API Gateway<br/>• Rate Limiting<br/>• Auth/JWT<br/>• Tenant Resolution"]
    end

    subgraph RuleEngine["Rule Engine Service"]
        direction TB
        subgraph Core["Execution Core"]
            COMPILER["Rule Compiler<br/>• DSL Parser<br/>• AST Generator<br/>• Expression Validator"]
            EXEC["Execution Engine<br/>• Sequential/Rete<br/>• Conflict Resolver<br/>• Priority Handler"]
            CACHE["Rule Cache<br/>• In-Memory Store<br/>• Hot Reload"]
        end
        
        subgraph Observability["Observability"]
            TRACE["Trace Generator<br/>• Execution Timeline<br/>• Rule Hit Graph"]
            EXPLAIN["Explainability<br/>• Why-Triggered<br/>• Why-Not-Triggered"]
        end

        subgraph Lifecycle["Lifecycle Management"]
            VERSION["Version Manager<br/>• Rollback Support<br/>• Diff Compare"]
            DEPLOY["Deployment Manager<br/>• Blue/Green<br/>• Canary Release"]
        end

        subgraph AI["GenAI Service"]
            NL2DSL["NL-to-DSL<br/>Converter"]
            OPTIMIZE["Rule Optimizer"]
            IMPACT["Impact Analyzer"]
            SUGGEST["Auto Suggester"]
        end
    end

    subgraph Messaging["Event Bus"]
        KAFKA["Apache Kafka<br/>• Rule Updates<br/>• Event Streaming<br/>• Cache Invalidation"]
    end

    subgraph Storage["Persistence Layer"]
        DB[("PostgreSQL<br/>• Rule Store<br/>• Audit Logs<br/>• Versions")]
        REDIS[("Redis Cache<br/>• Distributed Cache<br/>• Session State")]
    end

    subgraph External["External Services"]
        LLM["LLM Provider<br/>(OpenAI/Azure)"]
    end

    WEB --> GW
    API_CLIENT --> GW
    STREAM --> KAFKA
    
    GW --> COMPILER
    GW --> EXEC
    GW --> VERSION
    GW --> DEPLOY
    
    COMPILER --> CACHE
    EXEC --> CACHE
    EXEC --> TRACE
    TRACE --> EXPLAIN
    
    VERSION --> DB
    DEPLOY --> KAFKA
    
    KAFKA --> CACHE
    KAFKA --> EXEC
    
    CACHE --> REDIS
    
    NL2DSL --> LLM
    OPTIMIZE --> LLM
    IMPACT --> LLM
    SUGGEST --> LLM
    
    AI --> COMPILER
    AI --> EXEC

    classDef primary fill:#4A90D9,stroke:#2E5A8B,color:#fff
    classDef secondary fill:#67B26F,stroke:#3D6B41,color:#fff
    classDef storage fill:#E8A838,stroke:#B07D28,color:#fff
    classDef external fill:#9B59B6,stroke:#6C3483,color:#fff
    
    class COMPILER,EXEC,CACHE primary
    class TRACE,EXPLAIN,VERSION,DEPLOY secondary
    class DB,REDIS,KAFKA storage
    class LLM external
```

## Component Description

| Component | Description |
|-----------|-------------|
| **API Gateway** | Entry point with rate limiting, authentication, and tenant resolution |
| **Rule Compiler** | Parses DSL, generates AST, validates expressions |
| **Execution Engine** | Evaluates rules using Sequential or Rete algorithm |
| **Rule Cache** | In-memory hot-reloadable rule storage |
| **Trace Generator** | Creates execution timeline and rule hit graphs |
| **Explainability** | Provides why/why-not triggered explanations |
| **Version Manager** | Handles rule versioning and rollback |
| **Deployment Manager** | Manages blue/green and canary deployments |
| **GenAI Service** | NL-to-DSL conversion, optimization, impact analysis |
| **Kafka** | Event streaming for rule updates and cache invalidation |
| **PostgreSQL** | Persistent rule store with audit logs |
| **Redis** | Distributed cache for session state |
