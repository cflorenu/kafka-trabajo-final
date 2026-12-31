# Evidencias

| | |
|---|---|
| Alumno | NOMBRE_COMPLETO |
| Fecha de las pruebas | DD/MM/AAAA |
| API - registrar pago | `POST http://IP_PUBLICA/api/v1/payments` |
| API - consultar saldos | `GET http://IP_PUBLICA/api/v1/search` |
| Kafdrop | `http://IP_PUBLICA:9000` |

## 1. Configuración en AWS

### Instancia EC2
![Instancia EC2](img/01-ec2.png)

### Security Group
![Reglas de entrada](img/02-security-group.png)

### IP elástica
![IP elástica](img/03-ip-elastica.png)

### Contenedores en ejecución
Salida de `docker compose ps` en la EC2.

![Contenedores](img/04-contenedores.png)

## 2. Pruebas de la API

| # | Tarjeta | Tipo | Monto | Saldo esperado |
|---|---|---|---|---|
| 1 | 12345678 | A | 100.00 | 100.00 |
| 2 | 11223344 | A | 10.00 | 10.00 |
| 3 | 12345678 | C | 30.00 | 70.00 |

### Abono
![POST abono](img/05-post-abono.png)

### Consumo
![POST consumo](img/06-post-consumo.png)

### Saldos
![GET search](img/07-get-search.png)

### Dato inválido (`type` = X)
![Respuesta 400](img/08-post-invalido.png)

## 3. Datos y offsets en Kafdrop

### Tópicos
![Tópicos](img/09-kafdrop-topicos.png)

### Mensajes de `payments`
![Mensajes de payments](img/10-kafdrop-payments.png)

### Saldos publicados en `balances`
![Mensajes de balances](img/11-kafdrop-balances.png)
