# DeportEA-Match





Este es mi Proyecto Intermodular de Fin de Ciclo para el \*\*CFGS de Desarrollo de Aplicaciones Multiplataforma (DAM)\*\* en \*\*ILERNA\*\*.



La idea de \*\*DeportEA Match\*\* nace de un problema bastante común: querer jugar un partido, salir a entrenar o hacer una ruta por tu zona con gente de tu mismo nivel y no tener grupo, o que se caiga alguien a última hora y te deje el plan colgado. Para solucionarlo, he desarrollado una aplicación móvil nativa para Android conectada a su propia API REST que permite organizar y apuntarse a quedadas deportivas, socioculturales o de ocio.



\## ¿Qué permite hacer la app?



\* \*\*Registro y login seguro:\*\* Alta de usuarios verificando el correo con un código de 6 dígitos que llega al email, recuperación de contraseña, claves cifradas con BCrypt y sesiones con tokens JWT.

\* \*\*Perfil socio-deportivo:\*\* Puedes elegir tus actividades favoritas entre un catálogo de 68 opciones (o añadir una personalizada), marcar tu nivel del 0 al 10, subir tu foto de perfil y ver tus estadísticas.

\* \*\*Crear y buscar eventos:\*\* Publicación de quedadas eligiendo categoría, nivel recomendado, plazas, fecha/hora y marcando el punto exacto de encuentro en Google Maps. En la pantalla principal se puede filtrar por texto, ciudad/zona, categoría, nivel o eventos con plazas libres.

\* \*\*Gestión de plazas y reglas de control:\*\* Las inscripciones quedan pendientes hasta que el organizador las acepta. El servidor controla que no se apunte más gente de la cuenta si dos personas entran a la vez, evita que te apuntes a dos eventos que se solapen en horario y bloquea las cancelaciones si faltan menos de 2 horas para empezar.

\* \*\*Tablón y red social:\*\* Cada evento tiene su propio tablón de comentarios para hablar con el grupo. Además, la app avisa con notificaciones cuando te aceptan en un plan o hay cambios, y permite agregar amigos para escribirse en un muro privado.

\* \*\*Valoraciones y denuncias:\*\* Cuando termina un evento, los asistentes pueden puntuarse de 1 a 5 estrellas. Si un usuario acumula dos denuncias en eventos distintos por no presentarse o mal comportamiento, su cuenta pasa automáticamente a revisión.



\## Tecnologías que he utilizado



\* \*\*Frontend (Android):\*\* Kotlin, Jetpack Compose, Material Design 3 (con tema claro y oscuro), Navigation 3, arquitectura MVVM (`StateFlow` y Corrutinas), Retrofit 3 + OkHttp + Gson, Glide Compose y Google Maps Compose / Geocoder.

\* \*\*Backend:\*\* Java 17, Spring Boot, Spring Security + JWT, Hibernate / Spring Data JPA y Maven.

\* \*\*Base de datos y servicios en la nube:\*\*

&#x20; \* Base de datos \*\*MySQL 8\*\* alojada en \*\*TiDB Cloud\*\*.

&#x20; \* Servidor API REST desplegado en \*\*Render\*\* (`https://deportea-match-backend.onrender.com`).

&#x20; \* Servicio de correo transaccional \*\*Brevo (API v3)\*\* para enviar los códigos de verificación y claves temporales por HTTPS.

\* \*\*Pruebas:\*\* JUnit 5 para pruebas unitarias en el servidor, Postman para probar los endpoints y seguridad de la API, y pruebas funcionales en emulador y móvil físico Android.



\## Estructura del repositorio



```text

DeportEA-Match/

├── Backend/        # Proyecto Spring Boot con la API REST, seguridad JWT y lógica de negocio

├── Frontend/       # Proyecto Android Studio en Kotlin con Jetpack Compose

├── docs/           # Diagramas (Casos de Uso, E-R, Clases, Arquitectura) y planificación Gantt

└── README.md       # Este archivo

