# Despliegue en AWS (EC2)

![Arquitectura en AWS](img/arquitectura-aws.png)

Propuesta de despliegue en la nube. La entrega actual usa la [guía del túnel](guia-tunel.md).

Todo corre en una sola EC2 con Docker Compose. Kafka no se publica a internet: solo se
accede a la API (puerto 80) y a Kafdrop (puerto 9000).

## 1. Crear la instancia

En la consola de AWS, región `us-east-1`: **EC2 > Launch instance**.

| Campo | Valor |
|---|---|
| Name | `kafka-trabajo-final` |
| AMI | Ubuntu Server 24.04 LTS (64-bit x86) |
| Instance type | `t3.medium` (2 vCPU, 4 GB) |
| Key pair | Crear una nueva y guardar el `.pem` fuera del repositorio |
| Auto-assign public IP | Enable |
| Storage | 20 GB gp3 |

Si la cuenta es del plan gratuito y no permite `t3.medium`, sirve `c7i-flex.large`, que
también tiene 4 GB. Con `t3.micro` o `t3.small` no alcanza la memoria para compilar y
ejecutar todos los contenedores.

En **Network settings > Edit**, crear un Security Group con estas reglas de entrada:

| Tipo | Puerto | Origen | Uso |
|---|---|---|---|
| SSH | 22 | My IP | Administración |
| HTTP | 80 | 0.0.0.0/0 | API |
| Custom TCP | 9000 | 0.0.0.0/0 | Kafdrop |

En **Advanced details > User data**, pegar lo siguiente y lanzar la instancia:

```bash
#!/bin/bash
apt-get update
apt-get install -y docker.io docker-compose-v2 docker-buildx git curl
systemctl enable --now docker
usermod -aG docker ubuntu
```

## 2. Asignar una IP elástica

**EC2 > Elastic IPs > Allocate**, y luego **Actions > Associate** con la instancia. Así la
dirección no cambia si la máquina se apaga.

## 3. Desplegar

```bash
ssh -i mi-llave.pem ubuntu@IP_PUBLICA

cloud-init status --wait      # espera a que termine la instalación de Docker
docker compose version

git clone https://github.com/cflorenu/kafka-trabajo-final.git
cd kafka-trabajo-final/fuentes
docker compose up -d --build --wait nginx kafdrop
docker compose ps
```

Si `docker` responde *permission denied*, cerrar la sesión SSH y volver a entrar.

## 4. Probar desde otra máquina

```bash
curl -X POST http://IP_PUBLICA/api/v1/payments \
  -H 'Content-Type: application/json' \
  -d '{ "timestamp": 123123123, "card_id":"12345678", "amount":100.00, "type":"A" }'

curl http://IP_PUBLICA/api/v1/search
```

- Saldos: `http://IP_PUBLICA/api/v1/search`
- Kafdrop: `http://IP_PUBLICA:9000`

Es `http`, no `https`.

## Operación

| Acción | Comando |
|---|---|
| Ver logs | `docker compose logs -f payments-stream` |
| Actualizar | `git pull && docker compose up -d --build --wait nginx kafdrop` |
| Detener sin perder datos | `docker compose down` |

Si la EC2 se reinicia, los contenedores vuelven a levantar solos. Los saldos tardan alrededor
de un minuto en estar disponibles.

## Problemas frecuentes

| Síntoma | Revisar |
|---|---|
| La página no carga | Reglas 80 y 9000 del Security Group, y que la URL use `http` |
| No conecta por SSH | La IP propia cambió: actualizar la regla 22 |
| El GET responde 502 o 503 | El stream está iniciando: esperar un minuto y revisar `docker compose ps` |
| Contenedores que se cierran | Memoria disponible con `free -h` |

## Eliminar los recursos

Al terminar la evaluación: **Terminate** de la instancia y después **Release** de la IP
elástica. La IP y el disco se siguen cobrando aunque la máquina esté apagada.
