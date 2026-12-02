package cl.duoc.teqgastos.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface GastoDao {

    @Query("SELECT * FROM gastos ORDER BY registradoEpochDay DESC, id DESC")
    fun observarTodos(): Flow<List<GastoEntity>>

    @Query("SELECT * FROM gastos WHERE tecnicoEmail = :email ORDER BY registradoEpochDay DESC, id DESC")
    fun observarPorTecnico(email: String): Flow<List<GastoEntity>>

    @Query("SELECT * FROM gastos WHERE estado IN (:estados) ORDER BY registradoEpochDay DESC, id DESC")
    fun observarPorEstados(estados: List<String>): Flow<List<GastoEntity>>

    @Query("SELECT * FROM gastos WHERE id = :id")
    fun observarPorId(id: Long): Flow<GastoEntity?>

    @Query("SELECT * FROM gastos WHERE id = :id")
    suspend fun obtenerPorId(id: Long): GastoEntity?

    @Query(
        "SELECT COUNT(*) FROM gastos " +
            "WHERE proveedor = :proveedor AND numeroComprobante = :numero AND id != :excluirId"
    )
    suspend fun contarComprobante(proveedor: String, numero: String, excluirId: Long): Int

    @Upsert
    suspend fun upsert(gasto: GastoEntity)

    @Upsert
    suspend fun upsertTodos(gastos: List<GastoEntity>)

    @Query("DELETE FROM gastos")
    suspend fun borrarTodos()

    @Query("DELETE FROM gastos WHERE id = :id")
    suspend fun borrar(id: Long)

    // ---------- historial ----------
    @Query("SELECT * FROM historial WHERE gastoId = :gastoId ORDER BY fecha ASC, id ASC")
    fun observarHistorial(gastoId: Long): Flow<List<HistorialEntity>>

    @Query("DELETE FROM historial WHERE gastoId = :gastoId")
    suspend fun borrarHistorial(gastoId: Long)

    @Insert
    suspend fun insertarHistorial(eventos: List<HistorialEntity>)
}
