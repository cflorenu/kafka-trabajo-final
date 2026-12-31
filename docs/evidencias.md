# Evidencias

| | |
|---|---|
| Fecha de las pruebas | 31/12/2026 |
| API - registrar pago | `POST https://forbes-joel-cleaning-monitor.trycloudflare.com/api/v1/payments` |
| API - consultar saldos | `GET https://forbes-joel-cleaning-monitor.trycloudflare.com/api/v1/search` |
| Kafdrop | `https://believed-period-changelog-mechanism.trycloudflare.com` |

## 1. Despliegue

La solución corre con Docker Compose en un equipo local y se publica con Cloudflare Tunnel.
No se desplegó en AWS; la propuesta está en la [guía de EC2](guia-ec2.md).

![Arquitectura](img/arquitectura.png)

### Contenedores en ejecución
Salida de `docker compose --profile tunel ps`:

```
SERVICE           IMAGE                                 STATUS
kafdrop           obsidiandynamics/kafdrop:4.2.0        Up 5 minutes
kafka             apache/kafka:3.9.1                    Up 5 minutes (healthy)
nginx             nginx:1.28-alpine                     Up 24 minutes
payments-api      kafka-trabajo-final-payments-api      Up 5 minutes (healthy)
payments-stream   kafka-trabajo-final-payments-stream   Up 5 minutes (healthy)
tunel-api         cloudflare/cloudflared:latest         Up 9 minutes
tunel-kafdrop     cloudflare/cloudflared:latest         Up 9 minutes
```

## 2. Pruebas de la API

| # | Tarjeta | Tipo | Monto | Partición | Offset | Saldo |
|---|---|---|---|---|---|---|
| 1 | 12345678 | A | 100.00 | 0 | 0 | 100.00 |
| 2 | 11223344 | A | 10.00 | 1 | 0 | 10.00 |
| 3 | 12345678 | C | 30.00 | 0 | 1 | 70.00 |
| 4 | 12345678 | X | 5.00 | - | - | Rechazado (400) |

### Registro de pagos
![POST payments](img/05-post-pagos.png)

### Saldos
`GET /api/v1/search`

![GET search](img/07-get-search.png)

## 3. Datos y offsets en Kafdrop

### Tópicos
![Tópicos](img/09-kafdrop-topicos.png)

### Offsets de `payments`
Hay 3 mensajes y el grupo `payments-stream` tiene lag 0: el stream los procesó todos.

![Detalle de payments](img/10-kafdrop-payments.png)

### Mensajes de `payments`
Partición 0: abono y consumo de la tarjeta 12345678.

![payments, partición 0](img/10-kafdrop-payments-p0.png)

Partición 1: abono de la tarjeta 11223344.

![payments, partición 1](img/10-kafdrop-payments-p1.png)

### Saldos publicados en `balances`
Los offsets 1 y 3 no aparecen porque son marcas de transacción de Kafka (`exactly_once_v2`).

![balances, partición 0](img/11-kafdrop-balances-p0.png)
