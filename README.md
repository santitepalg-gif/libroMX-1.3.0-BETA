# Libro MX 1.4.0 (Forge 1.20.1)

Tecla **G** abre el libro. Todo corre del lado del servidor (progreso por jugador, guardado en el mundo),
así que funciona igual en servidores dedicados y en mundos individuales.

## Qué trae
- **Panel de misiones**: capítulos a la izquierda, árbol de misiones arrastrable, detalle con requisitos/recompensas y botón de reclamar.
  Tipos: Matar, Obtener, Craftear. Recompensas (items + XP), misiones padre (desbloqueo) y ocultas.
- **Creador para admins** (OP): título, descripción con colores/formato, vista previa, buscador de items/mobs, objetivos y recompensas.
- **Notificaciones personalizables**: avisos emergentes (toasts), sonidos y duración (config/libromx-client.toml y opciones en el libro).
- **Cambio de dificultad (solo texto)**: no cambia la dificultad real del juego.
- Comandos (OP): `/libromx aviso`, `/libromx craft`, `/libromx dificultad nueva|aplicar`, `/libromx quitar`, `/libromx mision reiniciar|completar`.

## Compilar
Necesitas JDK 17.
- Local: instala Gradle 8.8 y ejecuta `gradle build` → el jar queda en `build/libs/`.
- Sin instalar nada: sube esta carpeta a un repositorio de GitHub; la acción "Build Libro MX" (en `.github/workflows`) compila y
  publica el jar como artefacto `libromx-jar`.
