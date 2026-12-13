# Trazo ML | Un clasificador al que puedes enseñar dibujando

Dibuja una figura con el mouse. Si el programa duda o te da otra etiqueta, pulsa **Enseñar este gesto** y escribe el nombre que quieres asignarle. Vuelve a dibujarla en otra zona y a otra escala. Puedes deshacer la última muestra guardada.

**Java 27 · Swing · Clasificación por vecino más cercano · Aprendizaje incremental**

## Ejecutar

```sh
mvn verify
java -jar target/trazo-ml.jar
```

Hay siete plantillas iniciales. Prueba una línea hacia la izquierda y después recórrela en sentido contrario. También puedes dibujar una marca de verificación, un pico o una Z. Cada ejemplo contiene un solo trazo continuo.

## Experimento reproducible

```sh
java -jar target/trazo-ml.jar --demo
```

La demostración compara una esquina ligeramente inclinada con un ejemplo ideal en forma de L. No utiliza ni modifica tus muestras personales.

| Estado | Candidato | Distancia | Margen sobre otra clase | Decisión |
| --- | --- | ---: | ---: | --- |
| Inicial | Derecha | 0.316 | 0.010 | Pedir revisión |
| Tras enseñar una L | Esquina | 0.013 | 0.303 | Aceptar |

Es una demostración con un gesto sintético. Para estimar el rendimiento real habría que separar ejemplos por persona y probar formas dibujadas por usuarios nuevos.

## Qué aprende

[GestureModel](src/main/java/dev/freddy/trazo/GestureModel.java) interpola 48 posiciones a lo largo de la trayectoria, centra el gesto y normaliza la escala conservando su proporción. Compara la distancia media entre puntos correspondientes. Mantiene la dirección, que permite distinguir izquierda y derecha.

Para cada etiqueta se queda con su ejemplo más cercano. Pide revisión si la distancia supera 0.15 o si la diferencia con la siguiente **etiqueta distinta** queda por debajo de 0.035. Son umbrales elegidos para este ejercicio. El margen no es una probabilidad.

La idea de comparar trazos normalizados se inspira en el [reconocedor de gestos de la Universidad de Washington](https://depts.washington.edu/acelab/proj/dollar/index.html). Esta implementación conserva rotación y dirección, ofrece corrección inmediata y guarda ejemplos normalizados mediante reemplazo atómico en `data/ejemplos.txt`. Usa una sola instancia al editar las muestras.

[Pruebas del clasificador](src/test/java/dev/freddy/trazo/GestureModelTest.java) para cambios de escala, velocidad irregular, inversión, empates, persistencia, deshacer y muestras vacías.

## Verificación

Usa JDK 27 y Maven 3.9 desde la carpeta del proyecto. `mvn verify` compila, empaqueta y ejecuta JUnit. Los datos de ejemplo son ficticios. El programa funciona localmente después de la compilación.
