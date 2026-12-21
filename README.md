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
3. Reinicia el servidor. El paquete de recursos es obligatorio: se pide al entrar y quien lo rechace no puede jugar.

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
| `/boss setspawn <id>` | El jefe saldrá donde estás |
| `/boss delspawn <id>` | Vuelve a salir al azar |
| `/boss horario <id\|general> 18:00 21:30` | Horas fijas |
| `/boss horario <id\|general> cada 60` | Cada 60 minutos |
| `/boss horario <id\|general> dias sabado domingo` | Solo esos días (`dias todos` para quitarlo) |
| `/boss horario <id\|general> quitar` | Quita el horario |
| `/boss wand` | Varita para marcar una zona |
| `/boss zona <id> [quitar]` | Pone o quita la zona del jefe |
| `/boss stop` | Quita el jefe |
| `/boss reload` | Recarga la configuración |

Los comandos de administrador usan el permiso `nightbosses.admin`.

## Zona y horario

Los dos son opcionales y también se cambian desde `/boss editar`.

- **Zona:** marca dos esquinas con la varita (clic izquierdo y derecho) y usa `/boss zona <id>`. El jefe sale dentro, no se escapa y solo ataca a quien esté dentro. Cuenta todo lo alto de la zona.
- **Opciones de zona:** `/boss zona <id> inventario|pvp|construir|volar si|no`, `activa pelea|siempre`, `efecto velocidad 1 30 5` (nivel, cada cuántos segundos y cuánto dura), `efecto quitar`, `bloquear ender_pearl` (o con el objeto en la mano) y `desbloquear todos`. Bloquear impide usarlo, comerlo, colocarlo o pegar con él; no impide llevar puesta una armadura.
- **Horario:** sin horario propio, el jefe usa el general de `config.yml` (`schedule`). El de cada jefe se guarda en `bosses.yml`.

## Licencia

MIT