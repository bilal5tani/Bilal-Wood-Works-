package com.bilal.woodworks.data.local.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ClientDao {
    @Query("SELECT * FROM clients ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ClientEntity>>

    @Query("SELECT * FROM clients ORDER BY createdAt DESC")
    suspend fun getAllOnce(): List<ClientEntity>

    @Query("SELECT * FROM clients WHERE id = :id")
    suspend fun getById(id: String): ClientEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(client: ClientEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(clients: List<ClientEntity>)

    @Query("DELETE FROM clients WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM clients")
    suspend fun clearAll()
}

@Dao
interface OrderDao {
    @Query("SELECT * FROM orders ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders WHERE clientId = :clientId ORDER BY updatedAt DESC")
    fun observeForClient(clientId: String): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders ORDER BY updatedAt DESC")
    suspend fun getAllOnce(): List<OrderEntity>

    @Query("SELECT * FROM orders WHERE id = :id")
    suspend fun getById(id: String): OrderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(order: OrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(orders: List<OrderEntity>)

    @Query("DELETE FROM orders WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM orders")
    suspend fun clearAll()
}

@Dao
interface DesignDao {
    @Query("SELECT * FROM designs ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<DesignEntity>>

    @Query("SELECT * FROM designs WHERE orderId = :orderId ORDER BY revisionNumber DESC, updatedAt DESC")
    fun observeForOrder(orderId: String): Flow<List<DesignEntity>>

    @Query("SELECT * FROM designs ORDER BY updatedAt DESC")
    suspend fun getAllOnce(): List<DesignEntity>

    @Query("SELECT * FROM designs WHERE id = :id")
    suspend fun getById(id: String): DesignEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(design: DesignEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(designs: List<DesignEntity>)

    @Query("DELETE FROM designs WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM designs")
    suspend fun clearAll()
}

@Dao
interface QuotationDao {
    @Query("SELECT * FROM quotations ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<QuotationEntity>>

    @Query("SELECT * FROM quotations WHERE designId = :designId ORDER BY revisionNumber DESC")
    fun observeForDesign(designId: String): Flow<List<QuotationEntity>>

    @Query("SELECT * FROM quotations ORDER BY createdAt DESC")
    suspend fun getAllOnce(): List<QuotationEntity>

    @Query("SELECT * FROM quotations WHERE id = :id")
    suspend fun getById(id: String): QuotationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(quotation: QuotationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(quotations: List<QuotationEntity>)

    @Query("DELETE FROM quotations")
    suspend fun clearAll()
}

@Dao
interface PaymentDao {
    @Query("SELECT * FROM payments ORDER BY paidAt DESC")
    fun observeAll(): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments WHERE orderId = :orderId ORDER BY paidAt DESC")
    fun observeForOrder(orderId: String): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments ORDER BY paidAt DESC")
    suspend fun getAllOnce(): List<PaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(payment: PaymentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(payments: List<PaymentEntity>)

    @Query("DELETE FROM payments WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM payments")
    suspend fun clearAll()
}

@Dao
interface MaterialRateDao {
    @Query("SELECT * FROM material_rates ORDER BY category, name")
    fun observeAll(): Flow<List<MaterialRateEntity>>

    @Query("SELECT * FROM material_rates ORDER BY category, name")
    suspend fun getAllOnce(): List<MaterialRateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rate: MaterialRateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(rates: List<MaterialRateEntity>)

    @Query("DELETE FROM material_rates WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM material_rates")
    suspend fun clearAll()
}

@Dao
interface ShopRuleDao {
    @Query("SELECT * FROM shop_rules")
    fun observeAll(): Flow<List<ShopRuleEntity>>

    @Query("SELECT * FROM shop_rules")
    suspend fun getAllOnce(): List<ShopRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rule: ShopRuleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(rules: List<ShopRuleEntity>)

    @Query("DELETE FROM shop_rules")
    suspend fun clearAll()
}
