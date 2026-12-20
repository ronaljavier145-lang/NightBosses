# NightBosses

Jefes en 3D para servidores Paper. No necesita ModelEngine: usa su propio paquete de recursos.

![Arenas](imagenes/arenas.png)

## Los jefes

| Rey Zombi | Guardián Oscuro | La Bestia | El Archimago |
|---|---|---|---|
| ![Rey](imagenes/rey.png) | ![Guardián](imagenes/guardian.png) | ![Bestia](imagenes/bestia.png) | ![Mago](imagenes/mago.png) |

## Qué trae

- Modelos 3D animados: gestos, caminar, golpes, hechizos, rugido y caída
- Música de pelea para cada jefe
- Armas y armaduras de cada jefe
- Cofre de recompensas, números de daño y ranking
- Editor dentro del juego

![Armas](imagenes/armas-3d.png)

## Instalación

1. Usa Paper 26.3 con Java 25.
2. Descarga el `.jar` desde [Releases](../../releases) y ponlo en `plugins`.
3. Reinicia el servidor. El paquete de recursos se ofrece solo al entrar.

## Comandos

| Comando | Qué hace |
|---|---|
| `/boss` | Jefe actual o el próximo |
| `/boss top` | Ranking de daño |
| `/boss editar` | Editor de jefes |
| `/boss spawn <id>` | Saca un jefe en su zona |
| `/boss aqui <id>` | Saca un jefe donde estás |
| `/boss llave <id> [jugador] [cantidad]` | Da una llave de invocación |
| `/boss arma <arma> [jugador]` | Da un arma: maza, espada, cuerno, baculo |
| `/boss armadura <set> [jugador]` | Da una armadura: rey, guardian, bestia, mago |
| `/boss stop` | Quita el jefe |
| `/boss reload` | Recarga la configuración |

Los comandos de administrador usan el permiso `nightbosses.admin`.

## Licencia

MIT