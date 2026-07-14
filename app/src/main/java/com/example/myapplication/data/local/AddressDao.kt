package com.example.myapplication.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AddressDao {
    @Query("SELECT * FROM addresses WHERE userId = :userId")
    fun getAllAddresses(userId: String): Flow<List<Address>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAddress(address: Address)

    @Delete
    suspend fun deleteAddress(address: Address)

    @Query("UPDATE addresses SET isDefault = 0 WHERE userId = :userId")
    suspend fun resetDefaults(userId: String)

    @Query("UPDATE addresses SET isDefault = 1 WHERE id = :addressId AND userId = :userId")
    suspend fun setSingleDefault(addressId: Int, userId: String)

    @Transaction
    suspend fun setDefaultAddress(addressId: Int, userId: String) {
        resetDefaults(userId)
        setSingleDefault(addressId, userId)
    }
}
