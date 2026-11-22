# Gradle no descarga nada: bloqueo del ISP y mirror de Fabric

En algunos países (por ejemplo en España, en fines de semana con partidos de la liga) algunos proveedores de internet bloquean `maven.fabricmc.net` y sitios relacionados. Síntoma: Gradle falla al sincronizar o al ejecutar `runClient` / `build` con errores de conexión o de descarga, aunque el código esté bien.

La solución es redirigir esas descargas al mirror `https://maven3.fabricmc.net/`. Para no tener que pasar el script cada vez, se copia **una sola vez** a la carpeta global de Gradle y se aplica solo en todos los proyectos.

## Qué hace el script

Es un *init script* de Gradle: se ejecuta antes que el `build.gradle` y cambia cualquier repositorio `maven.fabricmc.net` por el mirror. También le indica a Fabric Loom que descargue Minecraft y sus librerías desde el mirror.

El script ya está en este proyecto: `tools/gradle/isp-fabric-mirror.gradle`.

## Opción A: copiarlo desde el proyecto (cmd de Windows)

Abre `cmd` en la raíz del proyecto y ejecuta:

```bat
mkdir "%USERPROFILE%\.gradle\init.d"
copy "tools\gradle\isp-fabric-mirror.gradle" "%USERPROFILE%\.gradle\init.d\isp-fabric-mirror.gradle"
```

Si `mkdir` dice que la carpeta ya existe, es normal: sigue con el `copy`.

## Opción B: crearlo a mano (si no tienes el archivo del proyecto)

1. Crea la carpeta `C:\Users\<tu usuario>\.gradle\init.d` si no existe (`mkdir "%USERPROFILE%\.gradle\init.d"`).
2. Abre un archivo nuevo en el Bloc de notas con:

   ```bat
   notepad "%USERPROFILE%\.gradle\init.d\isp-fabric-mirror.gradle"
   ```

   (te preguntará si quieres crearlo: di que sí.)
3. Pega este contenido y guarda:

```groovy
import org.gradle.api.artifacts.repositories.MavenArtifactRepository

def MIRROR = 'https://maven3.fabricmc.net/'
def BLOCKED = 'https://maven.fabricmc.net'
def EXPERIMENTAL = MIRROR + 'net/minecraft/experimental_versions.json'

def rewriteRepositories = { repositories ->
	repositories.withType(MavenArtifactRepository).configureEach { repo ->
		String url = repo.url.toString()

		if (url.startsWith(BLOCKED))
		{
			repo.setUrl(MIRROR)
		}
	}
}

gradle.beforeSettings { settings ->
	settings.ext.loom_fabric_repository = MIRROR
	settings.ext.loom_experimental_versions = EXPERIMENTAL
	rewriteRepositories(settings.pluginManagement.repositories)
}

gradle.beforeProject { project ->
	project.ext.loom_fabric_repository = MIRROR
	project.ext.loom_experimental_versions = EXPERIMENTAL
	rewriteRepositories(project.repositories)
	rewriteRepositories(project.buildscript.repositories)
}
```

Asegúrate de que el archivo se guardó como `.gradle` y no como `.gradle.txt` (el Bloc de notas a veces añade `.txt`; en el diálogo de guardar elige "Todos los archivos").

## Después de copiarlo

1. Cierra los procesos de Gradle que sigan abiertos: `gradlew --stop` (o `./gradlew --stop` en PowerShell).
2. Recarga Gradle en IntelliJ (botón de las dos flechas en la pestaña Gradle) y ejecuta de nuevo.

## Usarlo sin dejarlo global

Si no quieres que afecte a todos tus proyectos, no lo copies y pásalo solo cuando lo necesites:

```bat
gradlew runClientMaven3 --init-script tools\gradle\isp-fabric-mirror.gradle
```

(`runClientMaven3` y `buildMaven3` son alias de `runClient` y `build` definidos en `build.gradle`; el que redirige las descargas es el script, no el alias.)

## Quitarlo

Cuando ya no haga falta, borra el archivo:

```bat
del "%USERPROFILE%\.gradle\init.d\isp-fabric-mirror.gradle"
```

## Notas

- El script es global: afecta a **todos** los proyectos Gradle del usuario mientras esté en `init.d`. El mirror sigue funcionando cuando no hay bloqueo, así que no suele dar problemas.
- Si tras copiarlo sigue fallando, mira el mensaje real de error (en IntelliJ, pestaña **Build** o **Run**, bajo `What went wrong`): puede que el fallo no sea el bloqueo.
