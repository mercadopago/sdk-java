package com.mercadopago.resources.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.mercadopago.exceptions.MPJsonParseException;
import com.mercadopago.serialization.Serializer;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class PaymentExpandedTest {

  @Test
  void gatewayReferenceHasNoNetworkData() {
    Field[] fields = PaymentGatewayReference.class.getDeclaredFields();
    Method[] methods = PaymentGatewayReference.class.getMethods();

    assertFalse(Arrays.stream(fields).anyMatch(f -> f.getName().equals("networkData")));
    assertFalse(Arrays.stream(methods).anyMatch(m -> m.getName().equals("getNetworkData")));
  }

  @Test
  void gatewayReferenceDeserializesFlatIdentifiers() throws MPJsonParseException {
    Payment payment =
        Serializer.deserializeFromJson(
            Payment.class,
            "{\"expanded\":{\"gateway\":{\"reference\":{\"network_transaction_id\":\"ABC123\",\"network_transaction_link_id\":\"550e8400\"}}}}");

    PaymentGatewayReference reference = payment.getExpanded().getGateway().getReference();
    assertEquals("ABC123", reference.getNetworkTransactionId());
    assertEquals("550e8400", reference.getNetworkTransactionLinkId());
  }

  @Test
  void gatewayReferenceDeserializesFlatMastercardIdentifiers() throws MPJsonParseException {
    Payment payment =
        Serializer.deserializeFromJson(
            Payment.class,
            "{\"expanded\":{\"gateway\":{\"reference\":{\"network_transaction_id\":\"MDSNGCVWM0917\",\"network_transaction_link_id\":\"Io20sTh_QtWjHMkJ047gmw\"}}},\"point_of_interaction\":null}");

    PaymentGatewayReference reference = payment.getExpanded().getGateway().getReference();
    assertEquals("MDSNGCVWM0917", reference.getNetworkTransactionId());
    assertEquals("Io20sTh_QtWjHMkJ047gmw", reference.getNetworkTransactionLinkId());
    assertNull(payment.getPointOfInteraction());
  }

  @Test
  void gatewayReferenceDeserializesVisaWithoutLinkId() throws MPJsonParseException {
    Payment payment =
        Serializer.deserializeFromJson(
            Payment.class,
            "{\"expanded\":{\"gateway\":{\"reference\":{\"network_transaction_id\":\"586061234567890\"}}}}");

    PaymentGatewayReference reference = payment.getExpanded().getGateway().getReference();
    assertEquals("586061234567890", reference.getNetworkTransactionId());
    assertNull(reference.getNetworkTransactionLinkId());
  }

  @Test
  void pointOfInteractionDeserializesLocation() throws MPJsonParseException {
    Payment payment =
        Serializer.deserializeFromJson(
            Payment.class,
            "{\"point_of_interaction\":{\"type\":\"CREDENTIAL_ON_FILE\",\"location\":{\"state_id\":\"AR-B\",\"source\":\"payer\"}}}");

    PaymentLocation location = payment.getPointOfInteraction().getLocation();
    assertEquals("AR-B", location.getStateId());
    assertEquals("payer", location.getSource());
  }

  @Test
  void pointOfInteractionWithoutLocation() throws MPJsonParseException {
    Payment payment =
        Serializer.deserializeFromJson(
            Payment.class, "{\"point_of_interaction\":{\"type\":\"CREDENTIAL_ON_FILE\"}}");

    assertNull(payment.getPointOfInteraction().getLocation());
  }
}
