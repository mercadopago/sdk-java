package com.mercadopago.resources.payment;

import lombok.Getter;

/**
 * Network references returned by an expanded payment gateway response.
 *
 * <p>Returned under {@code expanded.gateway.reference} when the create request sends the
 * header {@code X-Expand-Response-Nodes: gateway.reference}. The identifiers come back flat and
 * must be resent in {@code point_of_interaction.transaction_data.network_data} on the following
 * credential-on-file charges.
 */
@Getter
public class PaymentGatewayReference {
  /**
   * Card-network transaction identifier. Resend it as {@code network_data.transaction_id}.
   */
  private String networkTransactionId;

  /**
   * Card-network transaction link identifier (Mastercard only; absent for other networks).
   * Resend it as {@code network_data.transaction_link_id}.
   */
  private String networkTransactionLinkId;

  /**
   * Card-network transaction and link identifiers.
   *
   * @deprecated The API does not return {@code network_data} inside
   *     {@code expanded.gateway.reference}; this getter always returns {@code null} for real
   *     responses. Use {@link #getNetworkTransactionId()} and
   *     {@link #getNetworkTransactionLinkId()} instead. Kept for binary compatibility with 3.8.0.
   */
  @Deprecated
  private PaymentNetworkData networkData;
}
