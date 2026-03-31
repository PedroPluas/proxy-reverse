# Reverse Proxy con Nginx

Proyecto práctico para exponer una aplicación backend detrás de un **reverse proxy con Nginx**, utilizando **Docker Compose** para orquestar ambos servicios.

## Objetivo

Publicar una aplicación de forma más realista, colocando a **Nginx** como punto de entrada del tráfico HTTP y dejando el backend accesible únicamente desde la red interna de contenedores.

Este proyecto permite practicar:

- routing con Nginx
- publicación de servicios por puertos
- forwarding de headers HTTP
- separación entre capa pública y backend interno
- configuración reproducible con Docker Compose

---

## Arquitectura

```text
Cliente
  |
  v
localhost:80
  |
  v
Nginx (reverse proxy)
  |
  v
App Spring Boot (puerto interno 8080)
```

### Estructura del proyecto

```
proxy-reverse/
├── app/
│   ├── src/
│   ├── Dockerfile
│   └── pom.xml
├── nginx/
│   └── default.conf
├── docker-compose.yml
├── .gitignore
└── README.md
```

## Componentes

1. Backend Spring Boot

Aplicación mínima con dos endpoints de prueba:

- GET /hello
- GET /headers

2. Nginx

Recibe las peticiones en el puerto 80 y las reenvía al backend mediante configuración de reverse proxy.

3. Docker Compose

Orquesta ambos servicios y crea la red interna para que Nginx pueda comunicarse con la app usando el nombre del servicio.

## Flujo de la petición

1. El cliente realiza una solicitud a `http://localhost`
2. Nginx recibe la petición en el puerto 80
3. Nginx consulta su configuración
4. Nginx reenvía la solicitud al servicio `app` en el puerto 8080
5. El backend procesa la petición
6. Nginx devuelve la respuesta al cliente

## Configuración del reverse proxy

Archivo: `nginx/default.conf`

```nginx
server {
    listen 80;
    server_name localhost;

    location / {
        proxy_pass http://app:8080;
        proxy_http_version 1.1;

        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        proxy_set_header Connection "";
    }
}
```

### Explicación de la configuración

- `listen 80;` - Nginx escucha en el puerto público 80.
- `location / { ... }` - Todas las peticiones entrantes se enrutan al backend.
- `proxy_pass http://app:8080;` - Reenvía la petición al contenedor `app` en su puerto interno 8080.
- `proxy_set_header Host $host;` - Conserva el host original enviado por el cliente.
- `proxy_set_header X-Real-IP $remote_addr;` - Reenvía la IP del cliente hacia el backend.
- `proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;` - Mantiene trazabilidad de la cadena de IPs por las que pasó la petición.
- `proxy_set_header X-Forwarded-Proto $scheme;` - Informa al backend si la petición original fue HTTP o HTTPS.

## Configuración de Docker Compose

Archivo: `docker-compose.yml`

```yaml
services:
  app:
    build:
      context: ./app
    container_name: proxyapp
    expose:
      - "8080"

  nginx:
    image: nginx:1.27-alpine
    container_name: reverse-proxy
    ports:
      - "80:80"
    volumes:
      - ./nginx/default.conf:/etc/nginx/conf.d/default.conf:ro
    depends_on:
      - app
```

### Decisiones importantes

- La app usa `expose` en lugar de `ports`, por lo que no se publica directamente al host
- Solo Nginx expone un puerto hacia el exterior
- La comunicación entre servicios ocurre dentro de la red interna de Docker Compose

## Endpoints de prueba

### GET /hello

Permite comprobar que el backend responde correctamente a través del proxy.

Ejemplo:

```bash
curl http://localhost/hello
```

Respuesta esperada:

```json
{
  "message": "Hello from backend",
  "service": "proxyapp"
}
```

### GET /headers

Permite validar los headers reenviados por Nginx.

Ejemplo:

```bash
curl http://localhost/headers
```

Respuesta esperada aproximada:

```json
{
  "host": "localhost",
  "xRealIp": "172.18.0.1",
  "xForwardedFor": "172.18.0.1",
  "xForwardedProto": "http",
  "remoteAddr": "172.18.0.3"
}
```

> Los valores exactos pueden variar según el entorno. Lo importante es comprobar que los headers reenviados por Nginx llegan al backend.

## Cómo ejecutar el proyecto

1. Clonar el repositorio

```bash
git clone <URL_DEL_REPOSITORIO>
cd reverse-proxy-nginx
```

2. Levantar los servicios

```bash
docker compose up --build
```

3. Probar el acceso por Nginx

```bash
curl http://localhost/hello
curl http://localhost/headers
```

## Cómo verificar que la app no está expuesta directamente

Intenta acceder al backend por el puerto 8080 desde el host:

```bash
curl http://localhost:8080/hello
```

Ese acceso debería fallar, porque la aplicación no está publicada directamente. Solo Nginx expone el servicio.

Esto demuestra que el backend quedó detrás del reverse proxy.
