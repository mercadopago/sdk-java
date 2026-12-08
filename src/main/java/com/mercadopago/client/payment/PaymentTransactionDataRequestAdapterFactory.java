package com.mercadopago.client.payment;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.TypeAdapter;
import com.google.gson.TypeAdapterFactory;
import com.google.gson.reflect.TypeToken;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import java.io.IOException;

/**
 * Gson adapter that applies the credential-on-file serialization rule to
 * {@link PaymentTransactionDataRequest}.
 *
 * <p>The request keeps primitive {@code boolean} fields for backward compatibility, so Gson would
 * always emit both {@code first_time_use} and {@code first_transaction}. This adapter keeps only
 * the flag that belongs to the integration type:
 *
 * <ul>
 *   <li><b>Credential on file</b> ({@code storage} or {@code transaction_initiator} set, or
 *       {@code first_transaction} is {@code true}): emits {@code first_transaction} even when
 *       {@code false}, because the API requires it on every charge of the chain, and omits
 *       {@code first_time_use}.
 *   <li><b>Legacy</b> (none of the above): emits {@code first_time_use} and omits
 *       {@code first_transaction}.
 * </ul>
 *
 * <p>Every other field is serialized by Gson's reflective adapter, so the naming policy of the
 * calling {@link Gson} instance (snake_case in {@code Serializer}) is preserved.
 */
final class PaymentTransactionDataRequestAdapterFactory implements TypeAdapterFactory {

  static final String FIRST_TIME_USE_FIELD = "firstTimeUse";
  static final String FIRST_TRANSACTION_FIELD = "firstTransaction";

  @Override
  @SuppressWarnings("unchecked")
  public <T> TypeAdapter<T> create(Gson gson, TypeToken<T> type) {
    if (!PaymentTransactionDataRequest.class.isAssignableFrom(type.getRawType())) {
      return null;
    }
    TypeAdapter<PaymentTransactionDataRequest> delegate =
        gson.getDelegateAdapter(this, TypeToken.get(PaymentTransactionDataRequest.class));
    TypeAdapter<JsonElement> elementAdapter = gson.getAdapter(JsonElement.class);
    String firstTimeUseName = translatedName(gson, FIRST_TIME_USE_FIELD);
    String firstTransactionName = translatedName(gson, FIRST_TRANSACTION_FIELD);

    return (TypeAdapter<T>)
        new TypeAdapter<PaymentTransactionDataRequest>() {
          @Override
          public void write(JsonWriter out, PaymentTransactionDataRequest value)
              throws IOException {
            if (value == null) {
              out.nullValue();
              return;
            }
            JsonObject json = delegate.toJsonTree(value).getAsJsonObject();
            if (isCredentialOnFile(value)) {
              json.remove(firstTimeUseName);
            } else {
              json.remove(firstTransactionName);
            }
            elementAdapter.write(out, json);
          }

          @Override
          public PaymentTransactionDataRequest read(JsonReader in) throws IOException {
            return delegate.read(in);
          }
        };
  }

  /**
   * Returns whether the request belongs to a credential-on-file integration. Empty strings are
   * treated as unset, matching the Go SDK rule.
   */
  static boolean isCredentialOnFile(PaymentTransactionDataRequest value) {
    return value.isFirstTransaction()
        || isSet(value.getStorage())
        || isSet(value.getTransactionInitiator());
  }

  private static boolean isSet(String value) {
    return value != null && !value.isEmpty();
  }

  private static String translatedName(Gson gson, String fieldName) {
    try {
      return gson.fieldNamingStrategy()
          .translateName(PaymentTransactionDataRequest.class.getDeclaredField(fieldName));
    } catch (NoSuchFieldException e) {
      throw new IllegalStateException("Missing field " + fieldName, e);
    }
  }
}
