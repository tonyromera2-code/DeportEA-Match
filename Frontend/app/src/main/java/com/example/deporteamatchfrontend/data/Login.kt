package com.example.deporteamatchfrontend.data


import com.google.gson.annotations.SerializedName

data class Login(
    @SerializedName("contrasena")
    val contrasena: String? = null,
    @SerializedName("correo")
    val correo: String? = null
)