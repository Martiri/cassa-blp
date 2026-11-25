package it.agesci.cassablp.data.sheets

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

@Serializable
data class ValueRangeResponse(
    val range: String? = null,
    val values: List<List<String>> = emptyList()
)

@Serializable
data class BatchGetResponse(
    val spreadsheetId: String? = null,
    val valueRanges: List<ValueRangeResponse> = emptyList()
)

@Serializable
data class ValueRangeBody(
    val values: List<List<JsonElement>>
)

@Serializable
data class UpdateValuesResponse(
    val updatedCells: Int? = null
)

interface SheetsApiService {

    @GET("v4/spreadsheets/{spreadsheetId}/values:batchGet")
    suspend fun batchGetValues(
        @Header("Authorization") bearerToken: String,
        @Path("spreadsheetId") spreadsheetId: String,
        @Query("ranges") ranges: List<String>
    ): Response<BatchGetResponse>

    @GET("v4/spreadsheets/{spreadsheetId}/values/{range}")
    suspend fun getValues(
        @Header("Authorization") bearerToken: String,
        @Path("spreadsheetId", encoded = true) spreadsheetId: String,
        @Path("range") range: String
    ): Response<ValueRangeResponse>

    @POST("v4/spreadsheets/{spreadsheetId}/values/{range}:append")
    suspend fun appendValues(
        @Header("Authorization") bearerToken: String,
        @Path("spreadsheetId") spreadsheetId: String,
        @Path("range") range: String,
        @Query("valueInputOption") valueInputOption: String = "USER_ENTERED",
        @Query("insertDataOption") insertDataOption: String = "INSERT_ROWS",
        @Body body: ValueRangeBody
    ): Response<UpdateValuesResponse>

    @PUT("v4/spreadsheets/{spreadsheetId}/values/{range}")
    suspend fun updateValues(
        @Header("Authorization") bearerToken: String,
        @Path("spreadsheetId") spreadsheetId: String,
        @Path("range") range: String,
        @Query("valueInputOption") valueInputOption: String = "USER_ENTERED",
        @Body body: ValueRangeBody
    ): Response<UpdateValuesResponse>
}
