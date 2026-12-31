# Endpoint público con Cloudflare Tunnel

Alternativa al [despliegue en EC2](guia-ec2.md): los contenedores corren en un equipo local y
Cloudflare entrega una URL pública `https` para la API y otra para Kafdrop. No requiere cuenta
ni abrir puertos en el router.

![Arquitectura](img/arquitectura.png)

```bash
cd fuentes
docker compose --profile tunel up -d --build
docker compose logs tunel-api tunel-kafdrop | grep trycloudflare.com
```

Probar desde otra red:

```bash
curl https://URL_API/api/v1/search
```

Kafdrop: `https://URL_KAFDROP/topic/payments`

- El equipo debe permanecer encendido, sin suspenderse y con internet.
- Las URL cambian cada vez que se reinicia un contenedor de túnel.
- Es un servicio de pruebas de Cloudflare, sin garantía de disponibilidad.

Para cerrar el acceso público sin detener la solución:

```bash
docker compose --profile tunel stop tunel-api tunel-kafdrop
```
