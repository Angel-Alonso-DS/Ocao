# OCAO

**Proxy en Java que controla el uso de modelos de IA cuando varias aplicaciones comparten proveedor.**

![Java 25](https://img.shields.io/badge/Java-25-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot 4.2](https://img.shields.io/badge/Spring_Boot-4.2-6DB33F?logo=springboot&logoColor=white)
![PostgreSQL 17](https://img.shields.io/badge/PostgreSQL-17-4169E1?logo=postgresql&logoColor=white)
![Redis 7](https://img.shields.io/badge/Redis-7-DC382D?logo=redis&logoColor=white)
![Estado](https://img.shields.io/badge/estado-en_desarrollo-orange)

## El problema

Un equipo con varias aplicaciones que usan IA suele repartir la misma clave entre todas. Cuando llega el cobro no sabe qué proyecto gastó, no puede frenar al que se excede y paga otra vez por preguntas equivalentes.

OCAO se coloca entre esas aplicaciones y el modelo. Cada proyecto recibe su propia llave, y el objetivo es que el gateway aplique límites, proteja datos personales y registre el consumo en un solo lugar.

Ya existen herramientas de este tipo. Este es un proyecto personal para resolver a fondo problemas reales de backend: autenticación, concurrencia, caché y observabilidad.

## Estado actual

| Función | Estado |
| --- | --- |
| Endpoint `POST /v1/chat/completions` con formato compatible con OpenAI | Implementado |
| Conexión con modelos locales mediante Ollama | Implementado |
| Autenticación por llave de proyecto | Implementado |
| Validación de peticiones y errores con formato uniforme | Implementado |
| Límite de peticiones por proyecto con Redis | Siguiente |
| Filtrado de correos, teléfonos, RFC, CURP y tarjetas | Siguiente |
| Caché semántica con pgvector | Planeado |
| Registro de consumo, latencia y costo | Esquema listo, lógica pendiente |
| Panel de métricas en React y TypeScript | Planeado |

Las respuestas en streaming todavía no están soportadas.

## Arquitectura

```mermaid
flowchart TD
    A[Aplicación cliente] --> B[Autenticación por llave]
    B --> C[Límite de peticiones · Redis]
    C --> D[Filtrado de datos personales]
    D --> E{Caché semántica · pgvector}
    E -->|Acierto| R[Respuesta]
    E -->|Fallo| F[Enrutador · Spring AI]
    F --> G[Ollama]
    G --> R
    F -.-> H[(Registro de consumo · PostgreSQL)]

    classDef listo fill:#d5f5e3,stroke:#1e8449,color:#145a32
    classDef pendiente fill:#f4f4f4,stroke:#999999,color:#555555,stroke-dasharray:5 5
    class A,B,F,G,R listo
    class C,D,E,H pendiente
```

En verde, lo ya implementado. Con línea punteada, lo pendiente.

## Decisiones técnicas

- **Las llaves no se guardan en texto plano.** La base solo almacena su hash SHA-256 y un prefijo para identificarlas.
- **Contrato propio, separado de Spring AI.** Los DTO siguen el formato de OpenAI y no exponen clases de la librería, así que cambiarla no afecta a los clientes.
- **Hilos virtuales.** El gateway pasa casi todo el tiempo esperando al modelo. Los hilos virtuales permiten atender muchas esperas simultáneas con código secuencial.
- **Esquema versionado con Flyway.** Hibernate solo valida las tablas, nunca las modifica.
- **El historial de consumo se conserva.** La base impide borrar un proyecto que tenga registros de uso.
- **Modelo local por defecto.** Cualquiera puede probar el proyecto sin pagar una API.

## Stack

| Área | Tecnología |
| --- | --- |
| Backend | Java 25, Spring Boot 4.2, Spring AI 2.1, Spring Data JPA |
| Datos | PostgreSQL 17 con pgvector, Redis 7, Flyway |
| IA | Ollama con `llama3.2:1b` |
| Entorno | Docker Compose, Gradle, Nix (opcional) |

## Ejecución local

**Requisitos:** Docker con Compose y JDK 25. Con Nix, `nix develop` instala el JDK y Gradle.

**1. Levanta los servicios y descarga el modelo**

```bash
git clone https://github.com/Angel-Alonso-DS/Ocao.git
cd Ocao
cp .env.example .env
docker compose up -d
docker compose exec ollama ollama pull llama3.2:1b
```

**2. Inicia el gateway.** Al arrancar crea las tablas.

```bash
cd gateway
./gradlew bootRun
```

**3. Registra un proyecto de prueba** desde otra terminal, en la raíz del repositorio. El hash corresponde a la llave `sk-ocao-demo`, que solo debe usarse en local.

```bash
docker compose exec db psql -U postgres -d postgres_db -c "
INSERT INTO projects (name, api_key_hash, key_prefix, rate_limit_rpm)
VALUES ('demo', '4dd387f6c9490182242c78a44a9557ee443bda1970bec54b2bb36b303e071c65', 'sk-ocao-demo', 60);"
```

**4. Haz una petición**

```bash
curl http://localhost:8080/v1/chat/completions \
  -H "Authorization: Bearer sk-ocao-demo" \
  -H "Content-Type: application/json" \
  -d '{"messages": [{"role": "user", "content": "Explica qué es un proxy en una frase"}]}'
```

Sin una llave válida, el gateway responde `401`.

## Próximos pasos

1. Límite de peticiones con respuesta `429` y encabezado `Retry-After`.
2. Filtrado de datos personales antes de enviar el mensaje al modelo.
3. Pruebas de integración con Testcontainers, ejecutadas en CI.
4. Caché semántica, con medición de aciertos y de respuestas equivocadas.
5. Panel de consumo por proyecto.

## Autor

**Angel Alonso**, Junior Full Stack Developer · [GitHub](https://github.com/Angel-Alonso-DS) · [LinkedIn](https://www.linkedin.com/in/angel-alonso-ds/)
