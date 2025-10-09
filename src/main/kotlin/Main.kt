package org.example

import kotlinx.coroutines.*
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

data class Cliente(val id: Int, val nombre: String, var email: String, var activo: Boolean)

data class Pedido(val id: Int, val clienteId: Int, val productos: List<String>, var total: Double, var estado: EstadoPedido)

sealed class EstadoPedido {
    object Pendiente : EstadoPedido()
    data class Confirmado(val fechaConfirmacion: LocalDateTime) : EstadoPedido()
    data class Enviado(val codigoSeguimiento: String) : EstadoPedido()
    object Entregado : EstadoPedido()
    data class Cancelado(val razon: String) : EstadoPedido()
}

sealed class ResultadoOperacion {
    object Exito : ResultadoOperacion()
    data class Error(val mensaje: String) : ResultadoOperacion()
    object Procesando : ResultadoOperacion()
}

class ServicioPedidos {
    private val clientes = mapOf(
        1 to Cliente(1, "Carlos Rojas", "c.rojas@constructoraxp.com", true),
        2 to Cliente(2, "Isidora Diaz", "i.diaz@constructoraxp.com", false)
    )
    private val inventario = mutableMapOf(
        "Taladro Industrial" to 5, "Multímetro Digital" to 10, "Set de Llaves" to 20
    )
    private val precios = mapOf(
        "Taladro Industrial" to 85000.0, "Multímetro Digital" to 15000.0, "Set de Llaves" to 25000.0
    )

    suspend fun obtenerCliente(id: Int): Cliente? {
        println("Servicio: Buscando cliente con ID $id...")
        delay(500)
        return clientes[id]?.takeIf { it.activo }
    }

    fun calcularTotal(productos: List<String>): Double {
        return productos.sumOf { producto -> precios[producto] ?: 0.0 }
    }

    suspend fun validarInventario(productos: List<String>): ResultadoOperacion {
        println("Servicio: Validando stock para ${productos.size} productos...")
        delay(700)
        val productosSinStock = productos.filter { producto ->
            inventario.getOrDefault(producto, 0) < 1
        }
        return if (productosSinStock.isEmpty()) {
            ResultadoOperacion.Exito
        } else {
            ResultadoOperacion.Error("Stock insuficiente para: ${productosSinStock.joinToString()}")
        }
    }

    suspend fun guardarPedido(pedido: Pedido): ResultadoOperacion {
        println("Servicio: Intentando guardar el Pedido #${pedido.id} en la base de datos...")
        delay(1000)
        return if (pedido.total > 0) {
            pedido.productos.forEach { producto -> inventario[producto] = inventario.getOrDefault(producto, 0) - 1 }
            ResultadoOperacion.Exito
        } else {
            ResultadoOperacion.Error("No se puede guardar un pedido con total cero o productos inválidos.")
        }
    }
}

class ProcesadorPedidos(private val servicio: ServicioPedidos) {
    fun obtenerDescripcionEstado(estado: EstadoPedido): String {
        val formato = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
        return when (estado) {
            is EstadoPedido.Pendiente -> "El pedido está pendiente de confirmación."
            is EstadoPedido.Confirmado -> "Confirmado el ${estado.fechaConfirmacion.format(formato)}. Preparando para envío."
            is EstadoPedido.Enviado -> "Enviado con código de seguimiento: ${estado.codigoSeguimiento}."
            is EstadoPedido.Entregado -> "Pedido entregado exitosamente."
            is EstadoPedido.Cancelado -> "Cancelado. Razón: ${estado.razon}."
        }
    }

    suspend fun procesarNuevoPedido(pedidoId: Int, clienteId: Int, productosDeseados: List<String>): ResultadoOperacion {
        println("\n*>> Iniciando procesamiento asíncrono para el Pedido #$pedidoId <<*")

        val cliente = servicio.obtenerCliente(clienteId) ?: return ResultadoOperacion.Error("Cliente ID $clienteId no encontrado o está inactivo.")
        println("Cliente encontrado: ${cliente.nombre} (Estado: ${if (cliente.activo) "Activo" else "Inactivo"})")

        val total = servicio.calcularTotal(productosDeseados)
        if (total == 0.0) {
            return ResultadoOperacion.Error("No se pudo calcular el total. Los productos pueden ser inválidos.")
        }
        println("Total calculado: $$total")

        println("Sistema: Pedido #$pedidoId entrando a la fase de validación asíncrona.")
        val trabajoInventario = CoroutineScope(Dispatchers.Default).async {
            servicio.validarInventario(productosDeseados)
        }
        when (val resultadoInventario = trabajoInventario.await()) {
            is ResultadoOperacion.Error -> return resultadoInventario
            is ResultadoOperacion.Exito -> println("Verificación de inventario exitosa. Stock disponible.")
            is ResultadoOperacion.Procesando -> println("Advertencia: La verificación de inventario aún está en progreso. Asumiendo éxito.")
        }

        val nuevoPedido = Pedido(
            id = pedidoId,
            clienteId = clienteId,
            productos = productosDeseados,
            total = total,
            estado = EstadoPedido.Pendiente
        ).apply {
            println("Pedido #${this.id} creado con estado inicial: ${obtenerDescripcionEstado(this.estado)}")
        }

        val resultadoGuardado = servicio.guardarPedido(nuevoPedido)

        return when (resultadoGuardado) {
            is ResultadoOperacion.Exito -> {
                CoroutineScope(Dispatchers.Default).launch {
                    println("--- INICIO DE SEGUIMIENTO ASÍNCRONO PARA PEDIDO #${nuevoPedido.id} ---")
                    delay(300)
                    nuevoPedido.estado = EstadoPedido.Confirmado(LocalDateTime.now())
                    println("-> Nuevo Estado: ${obtenerDescripcionEstado(nuevoPedido.estado)}")

                    delay(500)
                    nuevoPedido.estado = EstadoPedido.Enviado("TRK-${nuevoPedido.id}${nuevoPedido.clienteId}")
                    println("-> Nuevo Estado: ${obtenerDescripcionEstado(nuevoPedido.estado)}")

                    delay(1200)
                    nuevoPedido.estado = EstadoPedido.Entregado
                    println("-> Nuevo Estado: ${obtenerDescripcionEstado(nuevoPedido.estado)}")
                    println("--- SEGUIMIENTO COMPLETADO PARA PEDIDO #${nuevoPedido.id} ---")
                }
                ResultadoOperacion.Exito
            }
            is ResultadoOperacion.Error -> resultadoGuardado
            else -> ResultadoOperacion.Error("Ocurrió un error desconocido al guardar el pedido.")
        }
    }
}

fun main() = runBlocking {
    val servicio = ServicioPedidos()
    val procesador = ProcesadorPedidos(servicio)

    val trabajoPedidoExitoso = launch {
        val productos = listOf("Taladro Industrial", "Multímetro Digital")
        val resultado = procesador.procesarNuevoPedido(
            pedidoId = 1001,
            clienteId = 1,
            productosDeseados = productos
        )
        when (resultado) {
            is ResultadoOperacion.Exito -> println("[Pedido 1001]: Procesamiento inicial completado exitosamente.")
            is ResultadoOperacion.Error -> println("[Pedido 1001]: El procesamiento falló. Razón: ${resultado.mensaje}")
            else -> {}
        }
    }

    val trabajoPedidoFallido = launch {
        val productos = listOf("Set de Llaves")
        val resultado = procesador.procesarNuevoPedido(
            pedidoId = 1002,
            clienteId = 2,
            productosDeseados = productos
        )
        when (resultado) {
            is ResultadoOperacion.Exito -> println("[Pedido 1002]: Procesamiento inicial completado exitosamente.")
            is ResultadoOperacion.Error -> println("[Pedido 1002]: El procesamiento falló. Razón: ${resultado.mensaje}")
            else -> {}
        }
    }

    println("\n\nEl hilo principal esperará 4 segundos para que los trabajos asíncronos terminen...")
    delay(4000)

    println("\n=============================================")
    println(" SIMULACIÓN DE GESTIÓN DE PEDIDOS FINALIZADA")
    println("=============================================")
}