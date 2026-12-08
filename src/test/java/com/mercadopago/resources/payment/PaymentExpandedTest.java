package com.mercadopago.resources.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.mercadopago.exceptions.MPJsonParseException;
import com.mercadopago.serialization.Serializer;
import org.junit.jupiter.api.Test;

class PaymentExpandedTest {

  @Test
  void gatewayReferenceDeserializesNetworkData() throws MPJsonParseException {
    Payment payment =
        Serializer.deserializeFromJson(
            Payment.class,
            "{\"expanded\":{\"gateway\":{\"reference\":{\"network_data\":{\"transaction_id\":\"ABC123\",\"transaction_link_id\":\"550e8400\"}}}}}");

    assertEquals("ABC123", payment.getExpanded().getGateway().getReference().getNetworkData().getTransactionId());
    assertEquals("550e8400", payment.getExpanded().getGateway().getReference().getNetworkData().getTransactionLinkId());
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
    assertNull(reference.getNetworkData());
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
}
