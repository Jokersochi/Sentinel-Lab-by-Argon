package com.example.sentinel.data.remote.api

import com.example.sentinel.domain.model.Candle
import com.squareup.moshi.FromJson
import com.squareup.moshi.JsonReader
import com.squareup.moshi.JsonWriter
import com.squareup.moshi.ToJson

class BinanceKlineAdapter {
  @FromJson
  fun fromJson(reader: JsonReader): Candle {
    reader.beginArray()
    val timestamp = reader.nextLong()
    val open = reader.nextString().toDoubleOrNull() ?: 0.0
    val high = reader.nextString().toDoubleOrNull() ?: 0.0
    val low = reader.nextString().toDoubleOrNull() ?: 0.0
    val close = reader.nextString().toDoubleOrNull() ?: 0.0
    val volume = reader.nextString().toDoubleOrNull() ?: 0.0

    // Consume remaining elements of the kline array
    while (reader.hasNext()) {
      reader.skipValue()
    }
    reader.endArray()

    return Candle(
      timestamp = timestamp,
      open = open,
      high = high,
      low = low,
      close = close,
      volume = volume
    )
  }

  @ToJson
  fun toJson(writer: JsonWriter, value: Candle?) {
    if (value == null) {
      writer.nullValue()
      return
    }
    writer.beginArray()
    writer.value(value.timestamp)
    writer.value(value.open.toString())
    writer.value(value.high.toString())
    writer.value(value.low.toString())
    writer.value(value.close.toString())
    writer.value(value.volume.toString())
    writer.endArray()
  }
}
