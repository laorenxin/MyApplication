package com.example.myapplication.data

import com.example.myapplication.data.local.Address
import com.example.myapplication.data.local.AddressDao
import kotlinx.coroutines.flow.Flow

class AddressRepository(private val addressDao: AddressDao) {
    
    fun getAddressesForUser(userId: String): Flow<List<Address>> = 
        addressDao.getAllAddresses(userId)

    suspend fun addAddress(address: Address) {
        addressDao.insertAddress(address)
    }

    suspend fun deleteAddress(address: Address) {
        addressDao.deleteAddress(address)
    }

    suspend fun setDefaultAddress(addressId: Int, userId: String) {
        addressDao.setDefaultAddress(addressId, userId)
    }
}
