# Impulsa+Recibe

Proyecto de Desarrollo de Aplicaciones Multiplataforma (DAM), grupo 3.

Impulsa+Recibe es una aplicación Android que permite colaborar con campañas solidarias mediante donaciones simuladas. El usuario consigue puntos con sus aportaciones y puede utilizarlos para canjear regalos.

## Integrantes

- Adrián Velázquez García
- Alicia Pastor Campillo
- Ariela

## Funcionalidades

### Usuario

- Registro e inicio de sesión.
- Consulta de campañas activas y sus detalles.
- Creación y gestión de campañas propias.
- Donaciones simuladas y obtención de puntos.
- Catálogo y canje de regalos según los puntos y el stock disponible.
- Consulta del historial de donaciones y canjes.
- Edición del perfil, recuperación de contraseña y cierre de sesión.

### Administrador

- Consulta y gestión de campañas.
- Creación, edición y desactivación de regalos.
- Consulta de las donaciones registradas por los usuarios.

## Tecnologías

- Android Studio.
- Java para la lógica de la aplicación y XML para las pantallas.
- Firebase Authentication para la autenticación.
- Cloud Firestore para almacenar los datos.
- Gradle para gestionar la compilación y dependencias.
- Git y GitHub para el control de versiones.

## Instalación y configuración

1. Descargar o clonar la rama principal `master` del repositorio.
2. Abrir la carpeta raíz del proyecto con Android Studio.
3. Sincronizar Gradle y aceptar la instalación de los componentes del SDK necesarios. La configuración actual utiliza compileSdk 37, targetSdk 37 y minSdk 24.
4. Si se utiliza un proyecto Firebase distinto del original, registrar una aplicación Android con el identificador `com.g03.impulsarecibe`, activar la autenticación por correo y contraseña, crear Cloud Firestore y colocar el archivo de configuración `google-services.json` en la carpeta `app/`. No se deben incluir contraseñas ni claves privadas.
5. Publicar las reglas de seguridad del archivo `firestore.rules` en el proyecto Firebase que se vaya a utilizar.
6. Ejecutar la aplicación en un emulador o dispositivo Android compatible con conexión a Internet.

## Datos de prueba y roles

Con una cuenta nueva se puede iniciar sesión como usuario normal. El registro asigna el rol `donante`. Para probar la administración, una persona autorizada debe modificar el campo `rol` a `admin` en el documento del usuario correspondiente dentro de la colección `usuarios` de Firestore.

Si se utiliza una base de datos nueva, se pueden crear campañas y regalos desde la aplicación con los permisos adecuados. Las colecciones utilizadas son:

- `usuarios`
- `campanas`
- `donaciones`
- `regalos`
- `canjes`

Las donaciones y los canjes utilizan transacciones de Firestore para mantener relacionados los cambios de recaudación, puntos y stock.

## Organización del código

El código Java se encuentra en `app/src/main/java/com/g03/impulsarecibe/`. Las Activities gestionan las pantallas, los repositorios agrupan las operaciones con la base de datos y los adaptadores muestran los elementos de los listados. Los diseños XML se encuentran en `app/src/main/res/layout/`.

Las imágenes de campañas y regalos se guardan en `app/src/main/res/drawable-nodpi/`. La clase `ImagenesSolidarias.java` selecciona las imágenes locales a partir del nombre del regalo o de la campaña. Se han utilizado imágenes ilustrativas generadas con ayuda de IA.

## Alcance del proyecto

La aplicación es un prototipo académico: no realiza pagos reales ni envía regalos físicos. Entre las posibles mejoras futuras se encuentran la subida dinámica de fotografías, las notificaciones y la integración de un sistema de pagos.

Durante el desarrollo se ha utilizado asistencia de inteligencia artificial para apoyar la implementación, la interfaz y la documentación. La aplicación y los resultados de las pruebas deben revisarse y comprobarse antes de la entrega.
