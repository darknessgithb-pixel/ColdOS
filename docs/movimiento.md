# Guía de movimiento de ColdOS

## Reglas
1. Todo se puede interrumpir a mitad.
2. La animación hereda la velocidad del dedo.
3. Muelles (springs), no duraciones fijas.
4. Animar posición, escala y opacidad; evitar recalcular el diseño.
5. A 120 Hz hay 8,3 ms por fotograma.
6. La vibración llega justo cuando el elemento "aterriza".

## Valores iniciales (por ajustar probando)
| Acción            | Amortiguación | Rigidez |
|-------------------|---------------|---------|
| Pulsar icono      | 0.90          | 900     |
| Abrir app         | 0.85          | 380     |
| Volver al inicio  | 0.80          | 300     |
| Panel de control  | 0.85          | 450     |
| Rebote al final   | 0.90          | 200     |

Al pulsar, el icono baja a una escala de 0.94.
