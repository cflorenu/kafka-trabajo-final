# Trabajo final - Kafka Developer

API que recibe pagos, los publica en Kafka y calcula el saldo de cada tarjeta con Kafka Streams.

```
                    docker compose
Cliente ─► Nginx :80 ─┬─ POST /api/v1/payments ─► payments-api ─► tópico "payments"
                      │                                                │
                      └─ GET  /api/v1/search ───► payments-stream ◄────┘
                                                  KTable: saldo por card_id
                                                       └─► tópico "balances"
Kafdrop :9000 ─► mensajes y offsets
```

| Carpeta | Contenido |
|---|---|
| [`docs/arquitectura.drawio`](docs/arquitectura.drawio) | Arquitectura desplegada ([imagen](docs/img/arquitectura.png)) |
| [`docs/arquitectura-aws.drawio`](docs/arquitectura-aws.drawio) | Arquitectura propuesta en AWS ([imagen](docs/img/arquitectura-aws.png)) |
| [`docs/guia-ec2.md`](docs/guia-ec2.md) | Propuesta de despliegue en AWS |
| [`docs/guia-tunel.md`](docs/guia-tunel.md) | Endpoint público con Cloudflare Tunnel |
| [`docs/evidencias.md`](docs/evidencias.md) | Capturas de los contenedores, la API y Kafdrop |
| `fuentes/payments-api` | API REST productora (Spring Boot) |
| `fuentes/payments-stream` | Kafka Streams, KTable y API de consulta |
| `fuentes/docker-compose.yml` | Kafka (KRaft), aplicaciones, Nginx y Kafdrop |

## Ejecutar

Solo se necesita Docker con Compose v2.

```bash
cd fuentes
docker compose up -d --build --wait nginx kafdrop
```

Los puertos se pueden cambiar con `HTTP_PORT` y `KAFDROP_PORT`.
Para detener: `docker compose down`. Con `-v` también se borran los datos.

## Probar con curl

`type`: `A` = abono (suma), `C` = consumo (resta).

```bash
curl -X POST http://localhost/api/v1/payments \
  -H 'Content-Type: application/json' \
  -d '{ "timestamp": 123123123, "card_id":"12345678", "amount":100.00, "type":"A" }'
# 202 {"status":"ACCEPTED","topic":"payments","partition":0,"offset":0}

curl -X POST http://localhost/api/v1/payments \
  -H 'Content-Type: application/json' \
  -d '{ "timestamp": 123123124, "card_id":"12345678", "amount":30.00, "type":"C" }'

curl http://localhost/api/v1/search
# 200 [{"card_id":"12345678","total":70.00}]

curl 'http://localhost/api/v1/search?card_id=12345678'   # una sola tarjeta
```

Para probar por internet se reemplaza `http://localhost` por la URL pública.

`/api/v1/accounts` es un alias de `/api/v1/search`.

| Código | Significado |
|---|---|
| 202 | Pago guardado en Kafka; el saldo se actualiza de forma asíncrona |
| 400 | Datos inválidos; la respuesta indica los campos |
| 503 | Kafka o los saldos aún no están disponibles |

Mensajes y offsets en Kafdrop: <http://localhost:9000/topic/payments>

## Decisiones

- **Clave `card_id`:** los pagos de una tarjeta se guardan en orden en la misma partición.
- **`BigDecimal`:** los montos no pierden decimales.
- **`exactly_once_v2`:** un reinicio del stream no suma dos veces un pago ya publicado.
- **Mensajes inválidos:** se registran en el log y se omiten, sin detener el stream.
- **Saldo negativo:** se permite, porque el enunciado no define un límite.

## Limitaciones

- Hay un solo broker, sin réplicas.
- `payments-stream` debe ejecutarse con una sola instancia: el GET solo lee su almacén local.
- Si un cliente reenvía el mismo POST, cuenta como otro pago: el JSON no incluye un identificador único.
- La API y Kafdrop no tienen autenticación, para facilitar la evaluación.

## Pruebas unitarias

```bash
cd fuentes/payments-api && mvn test
cd fuentes/payments-stream && mvn test
```
