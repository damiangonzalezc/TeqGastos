package cl.duoc.teqgastos.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Copia local (caché) de un gasto del servidor. El id es el mismo que asigna ms-gastos.
 * La regla de comprobante único la garantiza el servidor; aquí se consulta para avisar antes.
 */
@Entity(
    tableName = "gastos",
    indices = [Index(value = ["proveedor", "numeroComprobante"]), Index("tecnicoEmail"), Index("estado")]
)
data class GastoEntity(
    @PrimaryKey val id: Long,
    val categoria: String,
    val medioPago: String,
    val monto: Int,
    val fechaEpochDay: Long,
    val proveedor: String,
    val numeroComprobante: String,
    val fotoUri: String,
    val latitud: Double?,
    val longitud: Double?,
    val estado: String,
    val observacion: String?,
    val tecnicoEmail: String,
    val registradoEpochDay: Long
)

/** Bitácora de auditoría descargada del servidor. */
@Entity(tableName = "historial", indices = [Index("gastoId")])
data class HistorialEntity(
    @androidx.room.PrimaryKey(autoGenerate = true) val id: Long = 0,
    val gastoId: Long,
    val estado: String,
    val usuarioEmail: String,
    val comentario: String?,
    val fecha: String
)
