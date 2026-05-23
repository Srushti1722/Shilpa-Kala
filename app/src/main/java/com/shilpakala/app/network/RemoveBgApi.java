package com.shilpakala.app.network;

import okhttp3.MultipartBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Header;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.Part;

public interface RemoveBgApi {
    @Multipart
    @POST("v1.0/removebg")
    Call<ResponseBody> removeBackground(
            @Header("X-Api-Key") String apiKey,
            @Part MultipartBody.Part image
    );
}
