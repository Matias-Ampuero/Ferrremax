# Ferremax Core - Motor de Procesamiento de Pedidos 🛠️

Este repositorio contiene la lógica central (Backend Core) simulada para el sistema de gestión **Ferremax**. El proyecto se enfoca en la implementación de **programación asíncrona** y **arquitectura limpia** utilizando Kotlin.

## 🚀 Características Técnicas
* **Lenguaje:** Kotlin (JVM).
* **Concurrencia:** Uso intensivo de **Corrutinas** (`async`, `launch`, `suspend`) para simular operaciones no bloqueantes (I/O) como consultas a base de datos y validación de stock.
* **Modelado de Estados:** Implementación de **Sealed Classes** para un manejo robusto y seguro de los estados del pedido (Pendiente, Confirmado, Enviado, Entregado).
* **Arquitectura:** Separación de responsabilidades entre Servicios (`ServicioPedidos`) y Procesadores de Flujo (`ProcesadorPedidos`).

## 📋 Funcionalidades Simuladas
1.  **Validación Asíncrona:** Verificación de stock en tiempo real sin bloquear el hilo principal.
2.  **Ciclo de Vida del Pedido:** Automatización de cambios de estado con tiempos de espera simulados (Delay).
3.  **Gestión de Errores:** Manejo controlado de fallos (stock insuficiente, cliente inactivo) mediante tipos de resultado (`ResultadoOperacion`).

## 💻 Cómo ejecutar
Este es un proyecto de consola. Para ver la simulación en acción:
1. Clonar el repositorio.
2. Abrir en IntelliJ IDEA o Android Studio.
3. Ejecutar el archivo `src/main/kotlin/Main.kt`.

---
*Proyecto desarrollado como parte del portafolio profesional de Matías Ampuero.*