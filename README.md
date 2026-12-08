# SmartNotes

Proyecto del Grupo 4 de Desarrollo de Aplicaciones.

Sistema web transaccional para la gestión y estandarización de notas de corrección (Universidad Fidélitas, SC-403).

- **Aplicación desplegada:** https://smartnotes-oxdz.onrender.com
- **Repositorio:** https://github.com/Doomkiller62911/SmartNotes

> La aplicación está alojada en la capa gratuita de Render, así que la primera carga puede tardar más de un minuto mientras el servicio se activa.

## Integrantes

- Suri Nicole González Chaves 
- María Celeste Jara Sánchez 
- Nikolas Loaiza Van Ginkel 
- Nasshary Youshualy Navarro 
Williams 

## Tecnologías

- Java 21, Spring Boot, Spring MVC, Spring Security
- Spring Data JPA / Hibernate
- MySQL 8 (en producción, alojado en Aiven)
- Thymeleaf y Bootstrap
- Firebase Storage (almacenamiento de evidencias)
- Spring Mail (notificaciones por correo)
- Internacionalización (español e inglés)
- Docker y Render (despliegue)

## Requisitos

- Java 21
- Maven
- MySQL 8
- Una cuenta de Firebase con Storage habilitado (solo si se quiere probar la subida de evidencias en local)

## Exportación PDF

La generación ocurre en NotaPdfService. El controlador NotaPdfController recibe la ruta /notas/{id}/pdf y solicita
el PDF al servicio. El servicio busca la nota, impide exportar si está en BORRADOR y usa OpenPDF para construir
el documento en memoria con ByteArrayOutputStream.

El PDF contiene:
- Número de nota y fecha/hora en que se generó el PDF.
- Estado, plantilla, categoría, fecha del error, fecha de emisión y fecha de registro.
- Nombre, número de empleado, puesto y área del Team Member.
- Descripción del error, corrección realizada, evidencia objetiva y texto generado.
- Nombre de los archivos adjuntos y tamaño aproximado en KB.
- Persona que elaboró la nota y, si existe, persona y fecha de revisión.
- Motivo de rechazo cuando corresponde.

El PDF se construye en el backend con OpenPDF porque el servidor ya tiene
los datos de la nota y puede generar un documento consistente. La recuperación usa un token
aleatorio temporal enviado por correo; no se envía la contraseña anterior ni se guarda en texto
plano.

## Cómo ejecutar el proyecto en local

1. Abrir MySQL y ejecutar el script `Script_SmartNotes.sql` (crea la base de datos `smartnotes`, las tablas y los datos de prueba).
2. Configurar la conexión y los servicios externos (ver la sección *Configuración*).
3. Ejecutar la clase `SmartNotesApplication` (o `mvn spring-boot:run`).
4. Abrir http://localhost:8080 e iniciar sesión con alguno de los usuarios de prueba.

## Configuración

La aplicación lee su configuración de variables de entorno, definidas en `src/main/resources/application.properties`:

| Variable | Descripción |
|---|---|
| `DB_URL` | URL JDBC de MySQL, por ejemplo `jdbc:mysql://localhost:3306/smartnotes` |
| `DB_USERNAME` | Usuario de la base de datos |
| `DB_PASSWORD` | Contraseña de la base de datos |
| `FIREBASE_BUCKET` | Nombre del bucket de Firebase Storage, sin `gs://` |
| `FIREBASE_JSON` | Ruta al archivo JSON de la cuenta de servicio de Firebase (en Render: `/etc/secrets/FIREBASE_JSON`) |
| `MAIL_USER` | Cuenta de correo que envía las notificaciones |
| `MAIL_PASSWORD` | Contraseña o clave de aplicación del correo |
| `PORT` | Puerto del servidor (por defecto 8080 en local) |

Nunca se deben subir al repositorio contraseñas ni el JSON de Firebase.

## Despliegue en Render

1. El servicio se construye con el `Dockerfile` del repositorio.
2. En *Environment* se definen las variables de la tabla anterior.
3. El JSON de la cuenta de servicio de Firebase se guarda como *Secret File* con el nombre `FIREBASE_JSON`.
4. La base de datos MySQL está alojada en Aiven.

## Usuarios de prueba

Todos usan la misma contraseña de demostración definida en el script SQL.

| Usuario | Perfil |
|---|---|
| admin | ADMIN |
| ljimenez | LIDER |
| cmendoza | SUPERVISOR |
| asolano | QC |
| daraya | RELEASE |

El menú, las vistas y las acciones disponibles cambian según el perfil del usuario.

## Módulos

- **Autenticación y roles:** inicio de sesión con Spring Security y control de acceso por perfil.
- **Usuarios y roles:** mantenimiento de usuarios y asignación de perfil.
- **Categorías, variables y plantillas:** definición de las plantillas de notas de corrección, con sus variables y los roles que pueden usarlas.
- **Equipo (Team Members):** registro del personal asociado a las notas.
- **Notas de corrección:** tabla transaccional principal del sistema; creación, seguimiento y consulta de notas.
- **Evidencias:** adjuntar archivos a cada nota, almacenados en Firebase Storage.
- **Notificaciones:** envío de correos con Spring Mail.
- **Internacionalización:** interfaz en español e inglés, con selector de idioma.

## Estructura (MVC)

- `domain`: entidades JPA (Rol, Usuario, Categoria, TeamMember, Plantilla, Variable, PlantillaVariable, PlantillaRol, NotaCorreccion, Evidencia, entre otras).
- `repository`: acceso a datos con Spring Data JPA.
- `service`: lógica de negocio (incluye `UsuarioDetailsService` para el inicio de sesión y `FirebaseStorageService` para las evidencias).
- `controller`: controladores MVC.
- `resources/templates`: vistas Thymeleaf con Bootstrap (`general/fragmentos.html` tiene el head, encabezado y footer compartidos).
- `resources/messages*.properties`: textos en español e inglés.

## Base de datos

El script `Script_SmartNotes.sql` crea todas las tablas y los datos de prueba. La tabla transaccional principal es `nota_correccion`.
