# Retrofit / Gson 数据模型保持字段名，避免混淆后 JSON 映射失败
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.movie.ticket.data.model.** { *; }
-dontwarn okhttp3.**
-dontwarn retrofit2.**
