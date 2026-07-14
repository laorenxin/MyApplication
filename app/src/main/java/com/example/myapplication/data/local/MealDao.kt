package com.example.myapplication.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MealDao {
    @Query("SELECT * FROM meals WHERE id = :id")
    suspend fun getMealById(id: Int): Meal?

    @Query("SELECT * FROM meals")
    suspend fun getAllMeals(): List<Meal>

    @Query("SELECT * FROM meals WHERE isFavorite = 1")
    suspend fun getFavoriteMeals(): List<Meal>

    // 商用级：支持全文搜索、分类、热量/价格区间过滤及动态排序
    @Query("""
        SELECT * FROM meals 
        WHERE (category = :category OR :category = '全部')
        AND (name LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%')
        AND (calories BETWEEN :minCal AND :maxCal)
        AND (price BETWEEN :minPrice AND :maxPrice)
        ORDER BY 
            CASE WHEN :orderBy = 'price_asc' THEN price END ASC,
            CASE WHEN :orderBy = 'price_desc' THEN price END DESC,
            CASE WHEN :orderBy = 'rating' THEN rating END DESC,
            CASE WHEN :orderBy = 'calories_asc' THEN calories END ASC,
            id ASC
    """)
    suspend fun advancedSearch(
        category: String, 
        query: String, 
        minCal: Int, 
        maxCal: Int,
        minPrice: Double,
        maxPrice: Double,
        orderBy: String
    ): List<Meal>

    @Query("SELECT * FROM meals WHERE isFavorite = 1")
    fun getFavoriteMealsFlow(): Flow<List<Meal>>

    @Update
    suspend fun updateMeal(meal: Meal)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(meals: List<Meal>)

    @Query("SELECT COUNT(*) FROM meals")
    suspend fun getCount(): Int
}
