package com.mercadopago.client.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.mercadopago.serialization.Serializer;
import org.junit.jupiter.api.Test;

class PaymentTransactionDataRequestTest {

  private static JsonObject transactionDataJson(PaymentTransactionDataRequest transactionData) {
    PaymentCreateRequest request =
        PaymentCreateRequest.builder()
            .pointOfInteraction(
                PaymentPointOfInteractionRequest.builder()
                    .type("CREDENTIAL_ON_FILE")
                    .transactionData(transactionData)
                    .build())
            .build();
    return Serializer.serializeToJson(request)
        .getAsJsonObject("point_of_interaction")
        .getAsJsonObject("transaction_data");
  }

  @Test
  void merchantInitiatedChargeSendsFirstTransactionFalseWhenInformed() {
    JsonObject json =
        transactionDataJson(
            PaymentTransactionDataRequest.builder()
                .firstTransaction(false)
                .storage("stored")
                .transactionInitiator("merchant")
                .build());

    assertTrue(json.has("first_transaction"));
    assertFalse(json.get("first_transaction").getAsBoolean());
    assertFalse(json.has("first_time_use"));
    assertEquals("stored", json.get("storage").getAsString());
    assertEquals("merchant", json.get("transaction_initiator").getAsString());
  }

  @Test
  void customerInitiatedChargeThatStoresTheCardSendsFirstTransactionTrue() {
    JsonObject json =
        transactionDataJson(
            PaymentTransactionDataRequest.builder()
                .firstTransaction(true)
                .storage("store")
                .transactionInitiator("customer")
                .build());

    assertTrue(json.get("first_transaction").getAsBoolean());
    assertFalse(json.has("first_time_use"));
  }

  @Test
  void firstTransactionIsNotInferredFromCredentialOnFileFields() {
    JsonObject json =
        transactionDataJson(
            PaymentTransactionDataRequest.builder()
                .storage("stored")
                .transactionInitiator("merchant")
                .build());

    assertFalse(json.has("first_transaction"));
    assertFalse(json.has("first_time_use"));
  }

  @Test
  void legacyRequestSendsFirstTimeUseFalseWhenInformed() {
    JsonObject json =
        transactionDataJson(
            PaymentTransactionDataRequest.builder()
                .firstTimeUse(false)
                .subscriptionId("sub_123")
                .build());

    assertTrue(json.has("first_time_use"));
    assertFalse(json.get("first_time_use").getAsBoolean());
    assertFalse(json.has("first_transaction"));
    assertEquals("sub_123", json.get("subscription_id").getAsString());
  }

  @Test
  void legacyRequestKeepsFirstTimeUseTrue() {
    JsonObject json =
        transactionDataJson(PaymentTransactionDataRequest.builder().firstTimeUse(true).build());

    assertTrue(json.get("first_time_use").getAsBoolean());
    assertFalse(json.has("first_transaction"));
  }

  @Test
  void bothFlagsAreSentWhenTheIntegratorInformsBoth() {
    JsonObject json =
        transactionDataJson(
            PaymentTransactionDataRequest.builder()
                .firstTimeUse(false)
                .firstTransaction(true)
                .build());

    assertFalse(json.get("first_time_use").getAsBoolean());
    assertTrue(json.get("first_transaction").getAsBoolean());
  }

  @Test
  void nullFlagsAreOmitted() {
    JsonObject json =
        transactionDataJson(
            PaymentTransactionDataRequest.builder()
                .firstTimeUse((Boolean) null)
                .firstTransaction((Boolean) null)
                .subscriptionId("sub_123")
                .build());

    assertFalse(json.has("first_time_use"));
    assertFalse(json.has("first_transaction"));
  }

  @Test
  void deprecatedPrimitiveGettersTreatNotInformedAsFalse() {
    PaymentTransactionDataRequest notInformed = PaymentTransactionDataRequest.builder().build();
    PaymentTransactionDataRequest informed =
        PaymentTransactionDataRequest.builder().firstTimeUse(true).firstTransaction(true).build();

    assertNull(notInformed.getFirstTimeUse());
    assertNull(notInformed.getFirstTransaction());
    assertFalse(notInformed.isFirstTimeUse());
    assertFalse(notInformed.isFirstTransaction());
    assertTrue(informed.isFirstTimeUse());
    assertTrue(informed.isFirstTransaction());
  }

  @Test
  void unsetFieldsAreNotSerializedAsNull() {
    JsonObject json =
        transactionDataJson(
            PaymentTransactionDataRequest.builder().transactionInitiator("merchant").build());

    assertFalse(json.has("storage"));
    assertFalse(json.has("network_data"));
    assertFalse(json.has("reference"));
  }

  @Test
  void nestedObjectsKeepSnakeCaseNaming() {
    JsonObject json =
        transactionDataJson(
            PaymentTransactionDataRequest.builder()
                .storage("stored")
                .transactionInitiator("merchant")
                .networkData(
                    PaymentNetworkDataRequest.builder()
                        .transactionId("MDSNGCVWM0917")
                        .transactionLinkId("Io20sTh_QtWjHMkJ047gmw")
                        .build())
                .subscriptionSequence(
                    PaymentSubscriptionSequenceRequest.builder().number(2).total(12).build())
                .build());

    JsonObject networkData = json.getAsJsonObject("network_data");
    assertEquals("MDSNGCVWM0917", networkData.get("transaction_id").getAsString());
    assertEquals("Io20sTh_QtWjHMkJ047gmw", networkData.get("transaction_link_id").getAsString());
    assertEquals(2, json.getAsJsonObject("subscription_sequence").get("number").getAsInt());
  }

  @Test
  void locationIsSentWhenInformed() {
    PaymentCreateRequest request =
        PaymentCreateRequest.builder()
            .pointOfInteraction(
                PaymentPointOfInteractionRequest.builder()
                    .type("CREDENTIAL_ON_FILE")
                    .subType("unscheduled")
                    .location(
                        PaymentLocationRequest.builder().stateId("MX-DIF").source("collector").build())
                    .build())
            .build();

    JsonObject location =
        Serializer.serializeToJson(request)
            .getAsJsonObject("point_of_interaction")
            .getAsJsonObject("location");
    assertEquals("MX-DIF", location.get("state_id").getAsString());
    assertEquals("collector", location.get("source").getAsString());
  }

  @Test
  void locationIsOmittedWhenNotInformed() {
    PaymentCreateRequest request =
        PaymentCreateRequest.builder()
            .pointOfInteraction(
                PaymentPointOfInteractionRequest.builder().type("CREDENTIAL_ON_FILE").build())
            .build();

    assertFalse(
        Serializer.serializeToJson(request).getAsJsonObject("point_of_interaction").has("location"));
  }
}
