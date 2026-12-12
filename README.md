# Kata 5 — Balanceo de carga dinámico con NGINX y Consul

## 1. Objetivo de la entrega
Implementar un sistema distribuido donde **NGINX** actúa como punto de entrada único y balanceador de carga dinámico, enrutando peticiones hacia distintos bloques `upstream` según la ruta pública solicitada y descubriendo automáticamente las réplicas activas mediante los registros DNS SRV de **Consul**, permitiendo dar de alta y baja instancias sin reiniciar ni recargar NGINX.

---

## 2. Dependencias y versiones
* **Lenguaje:** Java (JDK 25)
* **Gestor de construcción:** Maven 3.9+
* **Librerías Java (`fibonacci-service`):**
  * Javalin `7.2.4`
  * Gson `2.14.0`
* **Infraestructura (Docker):**
  * NGINX `1.27.3` (soporte nativo de descubrimiento dinámico con `service` y `resolve`)
  * HashiCorp Consul `1.20`
  * Docker Engine y Docker Compose

---

## 3. Estructura de la entrega y clases principales

```text
kata5/
├── fibonacci-client/          # Módulo 1: Cliente HTTP de pruebas
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/main/java/kata5/
│       └── Main.java          # Envía peticiones alternas a v1 y v2 e imprime el nodo que responde (X-Node)
├── fibonacci-service/         # Módulo 2: Microservicio REST de cálculo de Fibonacci
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/main/java/kata5/
│       ├── Main.java          # Punto de entrada; lee parámetros (id, host, puerto, Consul, servicio)
│       └── Webservice.java    # Expone / y /health con Javalin y registra la réplica en Consul
├── load-balancer/             # Módulo 3: Despliegue e infraestructura
│   ├── compose.yaml           # Orquestación de Consul, NGINX, réplicas y cliente
│   └── webservice.conf        # Configuración de upstreams dinámicos y rutas en NGINX
├── .gitignore
└── README.md
```

## 4. Topología de red, puertos y versiones

Todos los componentes se despliegan en una red interna compartida de Docker Compose (`kata5-load-balancer`), comunicándose mediante sus nombres de servicio:

| Componente | Versión | Puerto interno | Puerto expuesto (Host) | Función |
| :--- | :--- | :--- | :--- | :--- |
| **NGINX** | `1.27.3` | `80` | `8080` | Proxy inverso y balanceador de carga público |
| **Consul** | `1.20` | `8500` (HTTP) / `8600` (DNS) | `8500` | Registro de servicios, *health checks* y resolución DNS SRV |
| **Réplicas `v1` (`f1-v1`, `f2-v1`, `f3-v1`)** | JDK 25 | `8080` | — | Instancias del servicio `fibonacci_service_v1` |
| **Réplicas `v2` (`f1-v2`, `f2-v2`)** | JDK 25 | `8080` | — | Instancias del servicio `fibonacci_service_v2` |
| **Cliente (`client`)** | JDK 25 | — | — | Genera tráfico continuo hacia `http://nginx:80` |

---

## 5. Correspondencia de rutas, upstreams y servicios en Consul

| Ruta pública (NGINX) | Bloque `upstream` | Servicio en Consul | Réplicas iniciales |
| :--- | :--- | :--- | :--- |
| `/api/v1/fibonacci/` | `fibonacci_v1` | `fibonacci_service_v1` | `f1-v1`, `f2-v1` |
| `/api/v2/fibonacci/` | `fibonacci_v2` | `fibonacci_service_v2` | `f1-v2`, `f2-v2` |

---

## 6. Cómo compilar y ejecutar

### Con Docker Compose (recomendado)
Los `Dockerfile` compilan automáticamente los proyectos Maven en una fase previa (*multi-stage build*). Desde la carpeta `load-balancer`:

```bash
cd load-balancer
docker compose up --build -d
```

* **Interfaz web de Consul:** `http://localhost:8500`
* **Endpoint v1:** `http://localhost:8080/api/v1/fibonacci/?n=6`
* **Endpoint v2:** `http://localhost:8080/api/v2/fibonacci/?n=6`

## 7. Comandos de verificación (reparto, baja y alta de réplicas)

Desde la carpeta `load-balancer`:

1. **Comprobar el reparto de peticiones en ambas rutas:**
   ```bash
   docker compose logs -f client
   ```
   *(En otra terminal, también se pueden hacer consultas puntuales con `curl.exe -i "http://localhost:8080/api/v1/fibonacci/?n=6"`).*

2. **Simular la baja (caída) de una réplica sin recargar NGINX:**
   ```bash
   docker compose stop f2-v1
   ```
   Tras ~5–10 segundos (intervalo de chequeo de Consul + caché DNS `valid=5s` en NGINX), `/api/v1/fibonacci/` pasa a ser atendido únicamente por `f1-v1`, mientras `/api/v2/fibonacci/` sigue alternando entre `f1-v2` y `f2-v2`.

3. **Dar de alta una nueva réplica con NGINX en marcha:**
   ```bash
   docker compose --profile extra up -d f3-v1
   ```
   Tras actualizarse el registro en Consul y expirar la caché DNS, `f3-v1` comienza a recibir peticiones junto a `f1-v1`.

4. **Detener y limpiar todo el entorno:**
   ```bash
   docker compose --profile extra down
   ```
## Enlace
https://drive.google.com/file/d/1qYEG7TE8qhiwzn3nY8EQAMYUQNWdquIH/view?usp=sharing 

## Evidencias
<img width="1824" height="272" alt="image" src="https://github.com/user-attachments/assets/8358a536-6a33-4699-b13b-dabdc87b07c4" />
<img width="1822" height="357" alt="image" src="https://github.com/user-attachments/assets/aeff5d9f-eab4-4889-8a3e-d47c5de69859" />
<img width="1820" height="374" alt="image" src="https://github.com/user-attachments/assets/a2058de2-09ae-405b-be48-65f59d1945c3" />
